package be.stepire.mapservice.service;

import be.stepire.mapservice.config.MapProperties;
import be.stepire.mapservice.config.MunicipalitySeed;
import be.stepire.mapservice.dto.MunicipalityData;
import be.stepire.mapservice.dto.StreetDraft;
import be.stepire.mapservice.repository.MunicipalityRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Laadt de straten van het speelgebied één keer in via Overpass en bewaart ze.
 *
 * <p>De taak start kort nadat de service draait en komt daarna om de tien minuten terug. Een
 * gemeente die al ingeladen is, slaat ze over: zodra alles er is, doet de taak dus niets meer.
 * Mislukt een gemeente (Overpass overbelast), dan blijft de service gewoon werken en volgt er later
 * een nieuwe poging. Zo hoeft niemand iets met de hand te starten.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MapDataLoader {

  private final MapProperties properties;
  private final MunicipalityRepository municipalityRepository;
  private final OverpassClient overpassClient;
  private final OverpassParser overpassParser;
  private final StreetAssembler streetAssembler;
  private final MunicipalityImporter municipalityImporter;

  /** Laadt elke gemeente in die nog niet in de databank staat. */
  @Scheduled(
      initialDelayString = "${stepire.map.load-initial-delay:PT5S}",
      fixedDelayString = "${stepire.map.load-retry-delay:PT10M}")
  public void loadMissingMunicipalities() {
    if (!properties.loadOnStartup()) {
      return;
    }
    for (MunicipalitySeed seed : properties.municipalities()) {
      if (municipalityRepository.existsByIdAndLoadedAtIsNotNull(seed.id())) {
        continue;
      }
      try {
        int streets = load(seed);
        log.info("{} ingeladen: {} straten", seed.name(), streets);
      } catch (RuntimeException ex) {
        log.warn("{} inladen mislukt, later opnieuw: {}", seed.name(), ex.getMessage());
      }
    }
  }

  /**
   * Laadt één gemeente in: opvragen, ontleden, straten samenstellen en bewaren.
   *
   * @param seed de gemeente uit de instellingen
   * @return het aantal bewaarde straten
   */
  public int load(MunicipalitySeed seed) {
    MunicipalityData data =
        overpassParser.parse(seed, overpassClient.fetchMunicipality(seed.nisCode()));
    List<StreetDraft> streets = streetAssembler.assemble(data.districts(), data.ways());
    municipalityImporter.store(seed, data, streets);
    return streets.size();
  }
}
