package be.stepire.mapservice.service;

import be.stepire.mapservice.config.MapProperties;
import be.stepire.mapservice.config.MunicipalitySeed;
import be.stepire.mapservice.dto.MunicipalityData;
import be.stepire.mapservice.dto.RawWay;
import be.stepire.mapservice.dto.StreetDraft;
import be.stepire.mapservice.model.Municipality;
import be.stepire.mapservice.repository.MunicipalityRepository;
import be.stepire.mapservice.repository.StreetWayRepository;
import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Laadt de straten van België gemeente per gemeente in via Overpass en bewaart ze.
 *
 * <p>Sinds 0.17.0 werkt dit als een wachtrij: om de 15 seconden (na de vorige) neemt de taak de
 * volgende gemeente uit {@link LoadQueue}. Elke gemeente wordt één keer ingeladen en blijft daarna
 * in de databank. Mislukt een gemeente (Overpass overbelast), dan wacht die gemeente even en gaat
 * de rij verder met de volgende. Na een herstart gaat de rij verder waar ze was: de stand staat in
 * de tabel {@code municipality}. Zo hoeft niemand iets met de hand te starten.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MapDataLoader {

  /** Zoveel OSM-id's per vraag aan de databank (een IN-lijst mag niet eindeloos lang zijn). */
  private static final int ID_CHUNK = 1000;

  private final MapProperties properties;
  private final MunicipalityRepository municipalityRepository;
  private final StreetWayRepository streetWayRepository;
  private final LoadQueue loadQueue;
  private final OverpassClient overpassClient;
  private final OverpassParser overpassParser;
  private final StreetAssembler streetAssembler;
  private final MunicipalityImporter municipalityImporter;
  private final Clock clock;

  /** Taak: de volgende gemeente uit de rij inladen (als er een klaarstaat). */
  @Scheduled(
      initialDelayString = "${stepire.map.load-initial-delay:PT40S}",
      fixedDelayString = "${stepire.map.load-pause:PT15S}")
  public void loadNext() {
    if (!properties.loadOnStartup()) {
      return;
    }
    loadQueue.next().ifPresent(this::tryLoad);
  }

  /**
   * Probeert één gemeente in te laden; een mislukking wordt genoteerd en gelogd, niet gegooid.
   *
   * @param municipality de gemeente uit de rij
   * @return true als het gelukt is
   */
  boolean tryLoad(Municipality municipality) {
    municipalityRepository.markAttempt(municipality.getId(), clock.instant());
    MunicipalitySeed seed =
        new MunicipalitySeed(
            municipality.getId(),
            municipality.getName(),
            municipality.getNisCode(),
            municipality.getProvince());
    try {
      int streets = load(seed);
      log.info(
          "{} ingeladen: {} straten (nog {} in de rij)",
          seed.name(),
          streets,
          loadQueue.remaining());
      return true;
    } catch (RuntimeException ex) {
      log.warn("{} inladen mislukt, later opnieuw: {}", seed.name(), ex.getMessage());
      return false;
    }
  }

  /**
   * Laadt één gemeente in en vervangt wat er al van die gemeente in de databank stond.
   *
   * @param seed de gemeente
   * @return het aantal straten
   */
  public int load(MunicipalitySeed seed) {
    MunicipalityData data =
        overpassParser.parse(seed, overpassClient.fetchMunicipality(seed.nisCode()));
    Set<Long> claimed = claimedElsewhere(seed.id(), data.ways());
    List<StreetDraft> streets = streetAssembler.assemble(data, claimed);
    municipalityImporter.store(seed, data, streets);
    return streets.size();
  }

  /** De wegen uit het antwoord die een andere (eerder ingeladen) gemeente al heeft. */
  private Set<Long> claimedElsewhere(String municipalityId, List<RawWay> ways) {
    List<Long> ids = ways.stream().map(RawWay::osmId).distinct().toList();
    Set<Long> claimed = new HashSet<>();
    for (int from = 0; from < ids.size(); from += ID_CHUNK) {
      List<Long> chunk = ids.subList(from, Math.min(from + ID_CHUNK, ids.size()));
      claimed.addAll(streetWayRepository.findClaimedElsewhere(chunk, municipalityId));
    }
    return claimed;
  }
}
