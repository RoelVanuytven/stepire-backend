package be.stepire.weatherservice.service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import org.springframework.stereotype.Component;

/**
 * Kiest de radarbeelden die bij een wandeling horen.
 *
 * <ul>
 *   <li>Alle beelden tijdens de wandeling (met 5 minuten speling aan beide kanten).
 *   <li>Zijn het er te veel, dan evenredig verspreid (eerste en laatste altijd).
 *   <li>Is er geen enkel (korte wandeling, of "nu"), dan het beeld dat het dichtst bij het midden
 *       ligt, als het hoogstens 15 minuten verschilt.
 * </ul>
 */
@Component
public class FrameSelector {

  /** Speling rond begin en einde. */
  static final Duration MARGIN = Duration.ofMinutes(5);

  /** Hoe ver het dichtste beeld hoogstens van het midden mag liggen. */
  static final Duration NEAREST = Duration.ofMinutes(15);

  /**
   * Kiest de beelden.
   *
   * @param frames de beschikbare beelden
   * @param timeOf geeft het tijdstip van een beeld
   * @param from begin van de wandeling
   * @param to einde van de wandeling
   * @param max hoeveel beelden hoogstens
   * @param <T> soort beeld
   * @return de gekozen beelden, oudste eerst; leeg als er geen passend beeld is
   */
  public <T> List<T> select(
      List<T> frames, Function<T, Instant> timeOf, Instant from, Instant to, int max) {
    List<T> sorted = new ArrayList<>(frames);
    sorted.sort(Comparator.comparing(timeOf));
    Instant start = from.minus(MARGIN);
    Instant end = to.plus(MARGIN);
    List<T> inside =
        sorted.stream()
            .filter(frame -> !timeOf.apply(frame).isBefore(start))
            .filter(frame -> !timeOf.apply(frame).isAfter(end))
            .toList();
    if (inside.isEmpty()) {
      Instant middle = from.plus(Duration.between(from, to).dividedBy(2));
      return sorted.stream()
          .filter(frame -> distance(timeOf.apply(frame), middle).compareTo(NEAREST) <= 0)
          .min(Comparator.comparing(frame -> distance(timeOf.apply(frame), middle)))
          .map(List::of)
          .orElse(List.of());
    }
    return spread(inside, max);
  }

  private <T> List<T> spread(List<T> frames, int max) {
    if (frames.size() <= max) {
      return frames;
    }
    if (max == 1) {
      return List.of(frames.get(frames.size() / 2));
    }
    List<T> result = new ArrayList<>();
    for (int i = 0; i < max; i++) {
      result.add(frames.get((int) Math.round((double) i * (frames.size() - 1) / (max - 1))));
    }
    return result;
  }

  private Duration distance(Instant a, Instant b) {
    return Duration.between(a, b).abs();
  }
}
