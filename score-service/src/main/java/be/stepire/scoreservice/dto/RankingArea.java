package be.stepire.scoreservice.dto;

/**
 * Eén gebied met een eigen ranking: een straat, een deelgemeente of een gemeente.
 *
 * @param level het niveau
 * @param areaId de sleutel uit de map-service ({@code streetId}, {@code districtId} of {@code
 *     municipalityId})
 */
public record RankingArea(RankingLevel level, String areaId) {

  /**
   * De sleutel van de sorted set in Redis, bv. {@code ranking:district:balen-olmen:empire}.
   *
   * @param type rijk of punten
   * @return de sleutel
   */
  public String key(RankingType type) {
    return "ranking:" + level.path() + ":" + areaId + ":" + type.path();
  }
}
