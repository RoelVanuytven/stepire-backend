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
import java.time.Clock;
import java.util.HashMap;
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
 */
@Service
@RequiredArgsConstructor
public class MunicipalityImporter {

  private final MunicipalityRepository municipalityRepository;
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

    GeoPoint center = data.bounds().center();
    Municipality municipality =
        municipalityRepository.save(
            Municipality.builder()
                .id(seed.id())
                .name(seed.name())
                .province(seed.province())
                .centerLon(round(center.lon()))
                .centerLat(round(center.lat()))
                .loadedAt(clock.instant())
                .build());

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
  }

  /** Vijf cijfers na de komma (ongeveer één meter) is genoeg voor een middelpunt. */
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
