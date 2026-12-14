package be.stepire.walkservice.service;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** Bedenkt een naam voor een wandeling zonder naam: "Wandeling van 14 december". */
@Component
public class WalkNamer {

  private static final ZoneId BRUSSELS = ZoneId.of("Europe/Brussels");
  private static final DateTimeFormatter DATE =
      DateTimeFormatter.ofPattern("d MMMM", Locale.forLanguageTag("nl-BE"));

  /**
   * Geeft de naam die de speler koos, of een naam met de datum.
   *
   * @param requested naam uit het verzoek (mag leeg zijn)
   * @param startedAt begin van de wandeling
   * @return de naam
   */
  public String nameFor(String requested, Instant startedAt) {
    if (requested != null && !requested.isBlank()) {
      return requested.trim();
    }
    return "Wandeling van " + DATE.format(startedAt.atZone(BRUSSELS));
  }
}
