package be.stepire.mapservice.service;

import be.stepire.mapservice.config.MapProperties;
import be.stepire.mapservice.config.MunicipalitySeed;
import be.stepire.mapservice.dto.CatalogEntry;
import be.stepire.mapservice.dto.GeoBounds;
import be.stepire.mapservice.exception.OverpassUnavailableException;
import be.stepire.mapservice.model.Municipality;
import be.stepire.mapservice.repository.MunicipalityRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * De lijst van alle Belgische gemeenten (sinds 0.17.0).
 *
 * <p>Kort na het starten zetten we eerst het thuisgebied uit de instellingen in de tabel, daarna
 * halen we bij Overpass de lijst van alle gemeenten op (NIS-code, naam, kader; zonder straten).
 * Elke gemeente die er nog niet in stond, komt in de wachtrij van {@link MapDataLoader}. Mislukt
 * het, dan proberen we het 10 minuten later opnieuw; lukt het, dan pas na 7 dagen.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MunicipalityCatalog {

  /** Minder gemeenten in het antwoord = onvolledig (België heeft er ±565). */
  static final int MINIMUM_MUNICIPALITIES = 400;

  /** Hoe lang een gelukte lijst geldig blijft. */
  static final Duration REFRESH = Duration.ofDays(7);

  private final MapProperties properties;
  private final MunicipalityRepository repository;
  private final OverpassClient overpassClient;
  private final CatalogParser parser;
  private final SlugMaker slugMaker;
  private final Clock clock;
  private volatile Instant lastSuccess;

  /** Taak: thuisgebied klaarzetten en de lijst ophalen als dat nodig is. */
  @Scheduled(
      initialDelayString = "${stepire.map.catalog-initial-delay:PT10S}",
      fixedDelayString = "${stepire.map.catalog-retry-delay:PT10M}")
  public void refreshIfNeeded() {
    if (!properties.loadOnStartup()) {
      return;
    }
    registerSeeds();
    if (!properties.catalogEnabled()
        || (lastSuccess != null && lastSuccess.isAfter(clock.instant().minus(REFRESH)))) {
      return;
    }
    try {
      log.info("Lijst van gemeenten bijgewerkt: {} gemeenten", refresh());
    } catch (RuntimeException ex) {
      log.warn("Lijst van gemeenten niet opgehaald, over 10 minuten opnieuw: {}", ex.getMessage());
    }
  }

  /**
   * Zet de gemeenten van het thuisgebied in de tabel (als ze er nog niet staan).
   *
   * <p>Een bestaande rij krijgt enkel een ontbrekende NIS-code of provincie bij.
   */
  public void registerSeeds() {
    for (MunicipalitySeed seed : properties.municipalities()) {
      Optional<Municipality> found = repository.findById(seed.id());
      if (found.isEmpty()) {
        repository.save(
            Municipality.builder()
                .id(seed.id())
                .name(seed.name())
                .province(seed.province())
                .nisCode(seed.nisCode())
                .build());
      } else if (found.get().getNisCode() == null || found.get().getProvince() == null) {
        Municipality municipality = found.get();
        municipality.setNisCode(seed.nisCode());
        municipality.setProvince(seed.province());
        repository.save(municipality);
      }
    }
  }

  /**
   * Haalt de lijst op en werkt de tabel bij.
   *
   * @return het aantal gemeenten in de lijst
   * @throws OverpassUnavailableException als Overpass geen of een onvolledige lijst gaf
   */
  public int refresh() {
    List<CatalogEntry> entries = parser.parse(overpassClient.fetchCatalog());
    if (entries.size() < MINIMUM_MUNICIPALITIES) {
      throw new OverpassUnavailableException(
          "Onvolledige lijst: maar " + entries.size() + " gemeenten");
    }
    entries.forEach(this::upsert);
    lastSuccess = clock.instant();
    return entries.size();
  }

  /**
   * Weten we welke gemeenten er bestaan? Zolang niet, kunnen we niet zeggen of een gebied volledig
   * is.
   *
   * @return true als de lijst binnen is (of als enkel het thuisgebied gebruikt wordt)
   */
  public boolean isReady() {
    return !properties.catalogEnabled()
        || lastSuccess != null
        || repository.countByNisCodeIsNotNull() >= MINIMUM_MUNICIPALITIES;
  }

  private void upsert(CatalogEntry entry) {
    GeoBounds b = entry.bounds();
    Optional<Municipality> existing = repository.findByNisCode(entry.nisCode());
    if (existing.isPresent()) {
      repository.updateFromCatalog(
          existing.get().getId(),
          entry.name(),
          entry.province(),
          entry.nisCode(),
          b.minLon(),
          b.minLat(),
          b.maxLon(),
          b.maxLat());
      return;
    }
    repository.save(
        Municipality.builder()
            .id(freeId(entry))
            .name(entry.name())
            .province(entry.province())
            .nisCode(entry.nisCode())
            .minLon(b.minLon())
            .minLat(b.minLat())
            .maxLon(b.maxLon())
            .maxLat(b.maxLat())
            .centerLon(b.center().lon())
            .centerLat(b.center().lat())
            .build());
  }

  /**
   * Sleutel uit de naam; is die al bezet door een andere gemeente, dan met de NIS-code erachter.
   */
  private String freeId(CatalogEntry entry) {
    String id = slugMaker.slug(entry.name());
    return repository.existsById(id) ? id + "-" + entry.nisCode() : id;
  }
}
