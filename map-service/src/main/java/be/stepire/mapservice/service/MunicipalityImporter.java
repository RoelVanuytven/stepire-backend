package be.stepire.mapservice.service;

import be.stepire.mapservice.config.MunicipalitySeed;
import be.stepire.mapservice.dto.DistrictArea;
import be.stepire.mapservice.dto.GeoPoint;
import be.stepire.mapservice.dto.MunicipalityData;
import be.stepire.mapservice.dto.StreetDraft;
import be.stepire.mapservice.model.District;
import be.stepire.mapservice.model.Municipality;
import be.stepire.mapservice.model.Street;
import be.stepire.mapservice.repository.DistrictRepository;
import be.stepire.mapservice.repository.MunicipalityRepository;
import be.stepire.mapservice.repository.StreetRepository;
import be.stepire.mapservice.repository.StreetWayRepository;
import be.stepire.mapservice.repository.StreetWayWriter;
import java.time.Clock;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Bewaart één ingeladen gemeente in de databank: de gemeente, haar deelgemeenten en haar straten.
 *
 * <p>Alles gebeurt in één transactie. Loopt er iets mis, dan blijft de databank zoals ze was en
 * probeert het inladen het later opnieuw.
 *
 * <p>Sinds 0.17.0 bewaren we ook welke OSM-wegen bij de gemeente horen ({@code street_way}), het
 * kader, de totale lengte en met welke versie van de inlaadregels ze ingeladen is.
 */
@Service
@RequiredArgsConstructor
public class MunicipalityImporter {

  /**
   * Versie van de inlaadregels. 1 = tot 0.16.0; 2 = grensregel (midden van de weg, één gemeente per
   * weg). Een gemeente met een lagere versie wordt vanzelf opnieuw ingeladen.
   */
  public static final int LOADER_VERSION = 2;

  private final MunicipalityRepository municipalityRepository;
  private final StreetWayRepository streetWayRepository;
  private final StreetWayWriter streetWayWriter;
  private final DistrictRepository districtRepository;
  private final StreetRepository streetRepository;
  private final GeometryCodec geometryCodec;
  private final Clock clock;

  /**
   * Vervangt de gegevens van een gemeente door de nieuw ingeladen gegevens.
   *
   * @param seed de gemeente uit de instellingen
   * @param data grens en deelgemeenten uit Overpass
   * @param streets de samengestelde straten
   */
  @Transactional
  public void store(MunicipalitySeed seed, MunicipalityData data, List<StreetDraft> streets) {
    streetRepository.deleteByMunicipality(seed.id());
    districtRepository.deleteByMunicipality(seed.id());
    streetWayRepository.deleteByMunicipality(seed.id());

    Municipality municipality =
        municipalityRepository
            .findById(seed.id())
            .orElseGet(() -> Municipality.builder().id(seed.id()).build());
    GeoPoint center = data.bounds().center();
    municipality.setName(seed.name());
    municipality.setProvince(seed.province());
    municipality.setNisCode(seed.nisCode());
    municipality.setCenterLon(round(center.lon()));
    municipality.setCenterLat(round(center.lat()));
    municipality.setMinLon(round(data.bounds().minLon()));
    municipality.setMinLat(round(data.bounds().minLat()));
    municipality.setMaxLon(round(data.bounds().maxLon()));
    municipality.setMaxLat(round(data.bounds().maxLat()));
    municipality.setLoadedAt(clock.instant());
    municipality.setLoaderVersion(LOADER_VERSION);
    municipality.setLoadAttempts(0);
    municipality.setRequestedAt(null);
    municipality.setTotalLengthMeters(streets.stream().mapToLong(StreetDraft::lengthMeters).sum());
    municipality = municipalityRepository.save(municipality);

    Map<String, District> districts = new HashMap<>();
    for (DistrictArea area : data.districts()) {
      District district =
          District.builder()
              .id(area.districtId())
              .municipality(municipality)
              .name(area.name())
              .build();
      districts.put(area.districtId(), districtRepository.save(district));
    }
    streetRepository.saveAll(
        streets.stream().map(draft -> toStreet(draft, districts.get(draft.districtId()))).toList());
    streetWayWriter.insert(
        seed.id(),
        List.copyOf(
            streets.stream()
                .flatMap(draft -> draft.osmIds().stream())
                .collect(Collectors.toCollection(LinkedHashSet::new))));
  }

  private double round(double degrees) {
    return Math.round(degrees * 100_000) / 100_000.0;
  }

  private Street toStreet(StreetDraft draft, District district) {
    return Street.builder()
        .streetId(draft.streetId())
        .district(district)
        .name(draft.name())
        .lengthMeters(draft.lengthMeters())
        .geometry(geometryCodec.encode(draft.lines()))
        .minLon(draft.bounds().minLon())
        .minLat(draft.bounds().minLat())
        .maxLon(draft.bounds().maxLon())
        .maxLat(draft.bounds().maxLat())
        .osmIds(draft.osmIds().stream().map(String::valueOf).collect(Collectors.joining(",")))
        .build();
  }
}
