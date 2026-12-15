package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.GeoBounds;
import be.stepire.mapservice.dto.MunicipalityResponse;
import be.stepire.mapservice.dto.OwnerInfo;
import be.stepire.mapservice.dto.StreetDates;
import be.stepire.mapservice.dto.StreetResponse;
import be.stepire.mapservice.exception.MunicipalityNotFoundException;
import be.stepire.mapservice.mapper.MunicipalityMapper;
import be.stepire.mapservice.mapper.StreetMapper;
import be.stepire.mapservice.model.District;
import be.stepire.mapservice.model.Municipality;
import be.stepire.mapservice.model.Street;
import be.stepire.mapservice.repository.DistrictRepository;
import be.stepire.mapservice.repository.MunicipalityRepository;
import be.stepire.mapservice.repository.StreetRepository;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Wat de app over de kaart kan opvragen: de gemeenten en de straten in een gebied. */
@Service
@RequiredArgsConstructor
public class MapService {

  /** Header bij straten: {@code false} als er in het gebied nog een gemeente wacht (0.17.0). */
  public static final String COMPLETE_HEADER = "X-Map-Complete";

  private final MunicipalityRepository municipalityRepository;
  private final DistrictRepository districtRepository;
  private final StreetRepository streetRepository;
  private final BboxParser bboxParser;
  private final MunicipalityMapper municipalityMapper;
  private final StreetMapper streetMapper;
  private final OwnerClient ownerClient;
  private final GoldenStreetChecker goldenStreetChecker;
  private final StreetAnniversaries anniversaries;
  private final MapCoverage mapCoverage;

  /**
   * Alle gemeenten op naam: de ingeladen en (sinds 0.17.0) ook die nog in de wachtrij staan ({@code
   * loaded = false}, zonder deelgemeenten en met lengte 0).
   *
   * @return de gemeenten
   */
  @Transactional(readOnly = true)
  public List<MunicipalityResponse> getMunicipalities() {
    Map<String, List<District>> districtsPerMunicipality =
        districtRepository.findAllByOrderByNameAsc().stream()
            .collect(Collectors.groupingBy(District::getMunicipalityId));
    List<Municipality> municipalities =
        municipalityRepository.findAllByOrderByNameAsc().stream()
            .filter(m -> m.getLoadedAt() != null || m.hasBounds())
            .toList();
    Map<String, Long> lengths = lengths(municipalities);
    return municipalities.stream()
        .map(municipality ->
            municipalityMapper.toResponse(
                municipality,
                districtsPerMunicipality.getOrDefault(municipality.getId(), List.of()),
                lengths.getOrDefault(municipality.getId(), 0L)))
        .toList();
  }

  /**
   * Is de kaart in dit gebied volledig, of wacht er nog een gemeente in de rij? (sinds 0.17.0)
   *
   * @param bbox het gebied als {@code minLon,minLat,maxLon,maxLat}
   * @return true als alle straten in het gebied ingeladen zijn
   */
  public boolean isComplete(String bbox) {
    return mapCoverage.isComplete(bboxParser.parse(bbox));
  }

  /**
   * Totale straatlengte per gemeente: bewaard bij het inladen; enkel voor gemeenten van vóór 0.17.0
   * (nog zonder bewaarde lengte) wordt ze nog opgeteld.
   */
  private Map<String, Long> lengths(List<Municipality> municipalities) {
    boolean missing =
        municipalities.stream()
            .anyMatch(m -> m.getLoadedAt() != null && m.getTotalLengthMeters() == null);
    Map<String, Long> lengths = new HashMap<>();
    if (missing) {
      streetRepository
          .sumLengthPerMunicipality()
          .forEach(sum -> lengths.put(sum.municipalityId(), sum.totalLengthMeters()));
    }
    for (Municipality municipality : municipalities) {
      if (municipality.getTotalLengthMeters() != null) {
        lengths.put(municipality.getId(), municipality.getTotalLengthMeters());
      }
    }
    return lengths;
  }

  @Transactional(readOnly = true)
  public List<StreetResponse> getStreets(String bbox) {
    List<Street> streets = findStreets(bbox);
    Map<String, String> provinces = provinceIds(streets);
    List<String> ids = streets.stream().map(Street::getStreetId).toList();
    Map<String, OwnerInfo> owners = ownerClient.owners(ids);
    Map<String, StreetDates> dates = anniversaries.forStreets(ids);
    return streets.stream()
        .map(street -> toResponse(street, owners.get(street.getStreetId()), provinces, dates))
        .toList();
  }

  /**
   * De straten in een gebied, zonder eigenaars (voor de score-service, die de eigenaars zelf
   * bijhoudt).
   *
   * @param bbox het gebied als "minLon,minLat,maxLon,maxLat"
   * @return de straten die het gebied raken, op naam
   */
  @Transactional(readOnly = true)
  public List<StreetResponse> getStreetsWithoutOwners(String bbox) {
    List<Street> streets = findStreets(bbox);
    Map<String, String> provinces = provinceIds(streets);
    Map<String, StreetDates> dates =
        anniversaries.forStreets(streets.stream().map(Street::getStreetId).toList());
    return streets.stream().map(street -> toResponse(street, null, provinces, dates)).toList();
  }

  /**
   * Alle straten van één ingeladen gemeente, met hun eigenaar (voor "Download mijn gemeente").
   *
   * @param municipalityId de gemeente
   * @return de straten, op naam
   * @throws MunicipalityNotFoundException als de gemeente niet ingeladen is
   */
  @Transactional(readOnly = true)
  public List<StreetResponse> getMunicipalityStreets(String municipalityId) {
    boolean loaded =
        municipalityRepository
            .findById(municipalityId)
            .map(municipality -> municipality.getLoadedAt() != null)
            .orElse(false);
    if (!loaded) {
      throw new MunicipalityNotFoundException();
    }
    List<Street> streets = streetRepository.findByMunicipality(municipalityId);
    Map<String, String> provinces = provinceIds(streets);
    List<String> ids = streets.stream().map(Street::getStreetId).toList();
    Map<String, OwnerInfo> owners = ownerClient.owners(ids);
    Map<String, StreetDates> dates = anniversaries.forStreets(ids);
    return streets.stream()
        .map(street -> toResponse(street, owners.get(street.getStreetId()), provinces, dates))
        .toList();
  }

  private StreetResponse toResponse(
      Street street,
      OwnerInfo owner,
      Map<String, String> provinces,
      Map<String, StreetDates> dates) {
    String municipalityId =
        street.getDistrict() == null ? null : street.getDistrict().getMunicipalityId();
    StreetDates streetDates = dates.get(street.getStreetId());
    return streetMapper.toResponse(
        street,
        owner,
        municipalityId == null ? null : provinces.get(municipalityId),
        goldenStreetChecker.isGoldenToday(street.getStreetId()),
        anniversaries.birthdayToday(streetDates),
        streetDates);
  }

  /** Per gemeente haar provincie (een handvol gemeenten: telkens opnieuw lezen is goedkoop). */
  /** Provincie per gemeente, enkel voor de gemeenten van deze straten (niet heel België). */
  private Map<String, String> provinceIds(List<Street> streets) {
    Set<String> municipalityIds =
        streets.stream()
            .filter(street -> street.getDistrict() != null)
            .map(street -> street.getDistrict().getMunicipalityId())
            .collect(Collectors.toSet());
    Map<String, String> provinces = new HashMap<>();
    for (Municipality municipality : municipalityRepository.findAllById(municipalityIds)) {
      String province = MunicipalityMapper.provinceId(municipality.getProvince());
      if (province != null) {
        provinces.put(municipality.getId(), province);
      }
    }
    return provinces;
  }

  private List<Street> findStreets(String bbox) {
    GeoBounds bounds = bboxParser.parse(bbox);
    return streetRepository.findInBounds(
        bounds.minLon(), bounds.minLat(), bounds.maxLon(), bounds.maxLat());
  }
}
