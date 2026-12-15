package be.stepire.mapservice.service;

import be.stepire.mapservice.config.MapProperties;
import be.stepire.mapservice.config.MunicipalitySeed;
import be.stepire.mapservice.model.Municipality;
import be.stepire.mapservice.repository.MunicipalityRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Leest de straatverhalen in: zo komen verhalen die iemand in OpenStreetMap (bv. via MapComplete)
 * aanvulde vanzelf in de app. Staat uit wanneer het automatisch inladen uit staat (tests).
 *
 * <p>Sinds 0.17.0 (heel België) één gemeente per beurt, om de 2 minuten: de gemeente waarvan de
 * verhalen het langst geleden (of nog nooit) opgehaald zijn. Elke gemeente komt zo om de 7 dagen
 * terug. Mislukt het, dan komt die gemeente na een uur opnieuw aan de beurt.
 */
@Slf4j
@Component
public class StoryJob {

  /** Na een mislukking opnieuw na zo lang. */
  static final Duration RETRY_AFTER_FAILURE = Duration.ofHours(1);

  private final MapProperties properties;
  private final MunicipalityRepository municipalityRepository;
  private final StoryImporter storyImporter;
  private final Clock clock;
  private final Duration refresh;

  /**
   * Maakt de taak.
   *
   * @param properties instellingen
   * @param municipalityRepository gemeenten
   * @param storyImporter leest de verhalen van één gemeente in
   * @param clock klok
   * @param refresh hoe lang de verhalen van een gemeente goed blijven
   */
  public StoryJob(
      MapProperties properties,
      MunicipalityRepository municipalityRepository,
      StoryImporter storyImporter,
      Clock clock,
      @Value("${stepire.map.story-refresh:P7D}") Duration refresh) {
    this.properties = properties;
    this.municipalityRepository = municipalityRepository;
    this.storyImporter = storyImporter;
    this.clock = clock;
    this.refresh = refresh;
  }

  /** Taak: de verhalen van de volgende gemeente ophalen (als er een aan de beurt is). */
  @Scheduled(
      initialDelayString = "${stepire.map.story-initial-delay:PT3M}",
      fixedDelayString = "${stepire.map.story-pause:PT2M}")
  public void run() {
    if (!properties.loadOnStartup()) {
      return;
    }
    Instant now = clock.instant();
    Optional<Municipality> next =
        municipalityRepository.findFirstByLoadedAtIsNotNullOrderByStoriesAtAscNameAsc();
    if (next.isEmpty()
        || (next.get().getStoriesAt() != null
            && next.get().getStoriesAt().isAfter(now.minus(refresh)))) {
      return;
    }
    Municipality municipality = next.get();
    try {
      storyImporter.importMunicipality(
          new MunicipalitySeed(
              municipality.getId(),
              municipality.getName(),
              municipality.getNisCode(),
              municipality.getProvince()));
      municipalityRepository.markStories(municipality.getId(), now);
    } catch (RuntimeException ex) {
      log.warn(
          "Straatverhalen {} mislukt, over een uur opnieuw: {}",
          municipality.getName(),
          ex.getMessage());
      municipalityRepository.markStories(
          municipality.getId(), now.minus(refresh).plus(RETRY_AFTER_FAILURE));
    }
  }
}
