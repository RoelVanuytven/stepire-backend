package be.stepire.mapservice.service;

import be.stepire.mapservice.config.MapProperties;
import be.stepire.mapservice.config.MunicipalitySeed;
import be.stepire.mapservice.dto.GeoPoint;
import be.stepire.mapservice.model.Municipality;
import be.stepire.mapservice.repository.MunicipalityRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Kiest welke gemeente als volgende ingeladen wordt (sinds 0.17.0).
 *
 * <p>Volgorde:
 *
 * <ol>
 *   <li>gemeenten waar iemand speelt terwijl de kaart nog ontbreekt (oudste vraag eerst);
 *   <li>gemeenten die al ingeladen zijn met oudere regels (bv. de grensfout van vóór 0.17.0);
 *   <li>het thuisgebied uit de instellingen;
 *   <li>de rest van België, de dichtste bij het thuisgebied eerst (in ringen eromheen).
 * </ol>
 *
 * <p>Na een mislukte poging wacht een gemeente eerst: 10 minuten, dan telkens dubbel zo lang, tot
 * hoogstens 6 uur. Zo blijft één kapotte gemeente de rest niet tegenhouden.
 */
@Component
@RequiredArgsConstructor
public class LoadQueue {

  /** Wachttijd na de eerste mislukking. */
  static final Duration FIRST_RETRY = Duration.ofMinutes(10);

  /** Langste wachttijd tussen twee pogingen. */
  static final Duration LONGEST_RETRY = Duration.ofHours(6);

  private final MunicipalityRepository repository;
  private final MapProperties properties;
  private final GeometryCalculator geometry;
  private final Clock clock;

  /**
   * De volgende gemeente om in te laden.
   *
   * @return de gemeente, of leeg als er niets (meer) klaarstaat
   */
  public Optional<Municipality> next() {
    Instant now = clock.instant();
    List<Municipality> ready =
        repository.findLoadCandidates(MunicipalityImporter.LOADER_VERSION).stream()
            .filter(municipality -> mayTry(municipality, now))
            .toList();
    if (ready.isEmpty()) {
      return Optional.empty();
    }
    Set<String> home =
        properties.municipalities().stream().map(MunicipalitySeed::id).collect(Collectors.toSet());
    List<GeoPoint> homeCenters = homeCenters(home);
    Comparator<Municipality> order =
        Comparator.comparingInt((Municipality m) -> group(m, home))
            .thenComparing(
                Municipality::getRequestedAt, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparingDouble(m -> distanceToHome(m, homeCenters))
            .thenComparing(Municipality::getNisCode);
    return ready.stream().min(order);
  }

  /**
   * Hoeveel gemeenten nog (opnieuw) ingeladen moeten worden, ook die even moeten wachten.
   *
   * @return het aantal
   */
  public int remaining() {
    return repository.findLoadCandidates(MunicipalityImporter.LOADER_VERSION).size();
  }

  /**
   * Mag deze gemeente nu geprobeerd worden, of wacht ze nog na een mislukking?
   *
   * @param municipality de gemeente
   * @param now nu
   * @return true als ze aan de beurt mag komen
   */
  boolean mayTry(Municipality municipality, Instant now) {
    int attempts = municipality.getLoadAttempts() == null ? 0 : municipality.getLoadAttempts();
    if (attempts == 0 || municipality.getLastAttemptAt() == null) {
      return true;
    }
    return !municipality.getLastAttemptAt().plus(waitAfter(attempts)).isAfter(now);
  }

  /**
   * Wachttijd na een aantal mislukte pogingen.
   *
   * @param attempts aantal mislukte pogingen (minstens 1)
   * @return 10 min, 20 min, 40 min, … tot hoogstens 6 uur
   */
  static Duration waitAfter(int attempts) {
    int doublings = Math.min(attempts - 1, 10);
    Duration wait = FIRST_RETRY.multipliedBy(1L << doublings);
    return wait.compareTo(LONGEST_RETRY) > 0 ? LONGEST_RETRY : wait;
  }

  private int group(Municipality municipality, Set<String> home) {
    if (municipality.getLoadedAt() == null && municipality.getRequestedAt() != null) {
      return 0;
    }
    if (municipality.getLoadedAt() != null) {
      return 1;
    }
    return home.contains(municipality.getId()) ? 2 : 3;
  }

  private List<GeoPoint> homeCenters(Set<String> home) {
    return repository.findAllById(home).stream()
        .filter(m -> m.getLoadedAt() != null || m.hasBounds())
        .map(m -> new GeoPoint(m.getCenterLon(), m.getCenterLat()))
        .toList();
  }

  private double distanceToHome(Municipality municipality, List<GeoPoint> homeCenters) {
    if (homeCenters.isEmpty() || !municipality.hasBounds()) {
      return Double.MAX_VALUE;
    }
    GeoPoint center = new GeoPoint(municipality.getCenterLon(), municipality.getCenterLat());
    return homeCenters.stream()
        .mapToDouble(home -> geometry.distanceMeters(home, center))
        .min()
        .orElse(Double.MAX_VALUE);
  }
}
