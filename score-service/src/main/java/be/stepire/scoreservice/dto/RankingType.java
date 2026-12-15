package be.stepire.scoreservice.dto;

import java.util.Arrays;
import java.util.Optional;

/** Waarop een ranking sorteert. */
public enum RankingType {

  /** Rijk: de totale lengte van de straten in jouw kleur (de hoofdranking). */
  EMPIRE("empire"),

  /** Alle punten die je in het gebied verdiende. */
  POINTS("points");

  private final String path;

  RankingType(String path) {
    this.path = path;
  }

  /**
   * Hoe het type in de URL en in de Redis-sleutel staat.
   *
   * @return bv. {@code empire}
   */
  public String path() {
    return path;
  }

  /**
   * Zoekt het type bij de waarde van {@code ?type=}. Leeg betekent rijk.
   *
   * @param path bv. {@code points}, of null
   * @return het type, of leeg als het onbekend is
   */
  public static Optional<RankingType> fromPath(String path) {
    if (path == null || path.isBlank()) {
      return Optional.of(EMPIRE);
    }
    return Arrays.stream(values()).filter(type -> type.path.equals(path)).findFirst();
  }
}
