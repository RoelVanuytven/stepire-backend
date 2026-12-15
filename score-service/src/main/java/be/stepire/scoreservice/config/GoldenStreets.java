package be.stepire.scoreservice.config;

import java.time.LocalDate;

/**
 * Gouden straten: elke dag is ±1 op de {@code every} straten goud (x3 punten). De keuze is een
 * vaste rekensom (SplitMix64) op de sleutel van de straat en de datum, zodat de map-service (die ze
 * goud kleurt) en de score-service (die de punten geeft) zonder overleg dezelfde straten kiezen.
 * Dezelfde klasse staat in beide services; pas ze samen aan.
 */
public final class GoldenStreets {

  /** Vermenigvuldiging voor een gouden straat. */
  public static final int MULTIPLIER = 3;

  private GoldenStreets() {}

  /**
   * Is deze straat vandaag goud?
   *
   * @param streetId de straat
   * @param day de dag (Europe/Brussels)
   * @param every gemiddeld 1 op zoveel straten is goud; 0 = geen gouden straten
   * @return true als ze goud is
   */
  public static boolean isGolden(String streetId, LocalDate day, int every) {
    if (every <= 0) {
      return false;
    }
    long x = streetId.hashCode() * 0x9E3779B97F4A7C15L + day.toEpochDay() * 0xBF58476D1CE4E5B9L;
    x = (x ^ (x >>> 30)) * 0xBF58476D1CE4E5B9L;
    x = (x ^ (x >>> 27)) * 0x94D049BB133111EBL;
    x = x ^ (x >>> 31);
    return Math.floorMod(x, (long) every) == 0;
  }
}
