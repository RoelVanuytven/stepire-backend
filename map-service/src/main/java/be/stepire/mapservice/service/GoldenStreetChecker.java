package be.stepire.mapservice.service;

import be.stepire.mapservice.config.GoldenStreets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Welke straten vandaag goud zijn (x3 punten). Zelfde regel en zelfde instelling als in de
 * score-service ({@code golden-every}), zodat de kaart de straten kleurt die ook echt x3 geven.
 */
@Component
public class GoldenStreetChecker {

  private static final ZoneId ZONE = ZoneId.of("Europe/Brussels");

  private final Clock clock;
  private final int every;

  /**
   * Maakt de controle.
   *
   * @param clock de klok
   * @param every gemiddeld 1 op zoveel straten is goud; 0 = uit
   */
  public GoldenStreetChecker(Clock clock, @Value("${stepire.map.golden-every:150}") int every) {
    this.clock = clock;
    this.every = every;
  }

  /**
   * Is de straat vandaag goud?
   *
   * @param streetId de straat
   * @return true als ze goud is
   */
  public boolean isGoldenToday(String streetId) {
    return GoldenStreets.isGolden(streetId, LocalDate.now(clock.withZone(ZONE)), every);
  }
}
