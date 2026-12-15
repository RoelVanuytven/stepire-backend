package be.stepire.scoreservice.dto;

import java.util.Arrays;
import java.util.Optional;

/** Het niveau van een ranking, met de titel voor wie er het grootste rijk heeft. */
public enum RankingLevel {

  /** Eén straat; de nummer 1 op rijk is de eigenaar. */
  STREET("street", "Eigenaar"),

  /** Een deelgemeente (bv. Olmen). */
  DISTRICT("district", "Baron"),

  /** Een gemeente (bv. Balen). */
  MUNICIPALITY("municipality", "Burgemeester"),

  /** Een provincie (bv. antwerpen). */
  PROVINCE("province", "Gouverneur"),

  /** Het hele land (areaId {@code be}). */
  COUNTRY("country", "Koning");

  private final String path;
  private final String title;

  RankingLevel(String path, String title) {
    this.path = path;
    this.title = title;
  }

  /**
   * Hoe het niveau in de URL en in de Redis-sleutel staat.
   *
   * @return bv. {@code district}
   */
  public String path() {
    return path;
  }

  /**
   * De titel van de nummer 1 op rijk.
   *
   * @return bv. {@code Baron}
   */
  public String title() {
    return title;
  }

  /**
   * Zoekt het niveau bij een stuk URL.
   *
   * @param path bv. {@code district}
   * @return het niveau, of leeg als het onbekend is
   */
  public static Optional<RankingLevel> fromPath(String path) {
    return Arrays.stream(values()).filter(level -> level.path.equals(path)).findFirst();
  }
}
