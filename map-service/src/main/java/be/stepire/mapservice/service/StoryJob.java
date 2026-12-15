package be.stepire.mapservice.service;

import be.stepire.mapservice.config.MapProperties;
import be.stepire.mapservice.config.MunicipalitySeed;
import be.stepire.mapservice.repository.MunicipalityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Leest de straatverhalen in, kort na het starten en daarna elke dag: zo komen verhalen die iemand
 * in OpenStreetMap (bv. via MapComplete) aanvulde vanzelf in de app. Staat uit wanneer het
 * automatisch inladen uit staat (tests).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StoryJob {

  private final MapProperties properties;
  private final MunicipalityRepository municipalityRepository;
  private final StoryImporter storyImporter;

  /** Elke ingeladen gemeente; een fout bij één gemeente houdt de andere niet tegen. */
  @Scheduled(
      initialDelayString = "${stepire.map.story-initial-delay:PT3M}",
      fixedDelayString = "${stepire.map.story-refresh:PT24H}")
  public void run() {
    if (!properties.loadOnStartup()) {
      return;
    }
    for (MunicipalitySeed seed : properties.municipalities()) {
      if (!municipalityRepository.existsByIdAndLoadedAtIsNotNull(seed.id())) {
        continue;
      }
      try {
        storyImporter.importMunicipality(seed);
      } catch (RuntimeException ex) {
        log.warn("Straatverhalen {} mislukt, morgen opnieuw: {}", seed.name(), ex.getMessage());
      }
    }
  }
}
