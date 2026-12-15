package be.stepire.scoreservice.service;

import be.stepire.scoreservice.dto.RankedPlayer;
import be.stepire.scoreservice.dto.RankingType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.ToLongFunction;
import org.springframework.stereotype.Component;

/**
 * Zet de twee rankings van een gebied (rijk en punten, elk al gesorteerd door Redis) samen in één
 * lijst en beslist wie de titel krijgt.
 *
 * <ul>
 *   <li>Volgorde: eerst op het gekozen type; bij een gelijke stand beslist het andere getal.
 *   <li>Titel: de speler met het grootste rijk (bij gelijk rijk de meeste punten), ook als de lijst
 *       op punten sorteert. Wie geen rijk heeft, krijgt nooit een titel.
 * </ul>
 */
@Component
public class RankingOrder {

  /**
   * Alle spelers van het gebied in rankingvolgorde.
   *
   * @param type waarop gesorteerd wordt
   * @param empire rijk per speler, in de volgorde van Redis
   * @param points punten per speler, in de volgorde van Redis
   * @return de spelers, de beste eerst
   */
  public List<RankedPlayer> order(
      RankingType type, Map<String, Long> empire, Map<String, Long> points) {
    Map<String, Long> primary = type == RankingType.EMPIRE ? empire : points;
    Map<String, Long> secondary = type == RankingType.EMPIRE ? points : empire;
    Set<String> playerIds = new LinkedHashSet<>(primary.keySet());
    playerIds.addAll(secondary.keySet());
    List<RankedPlayer> players = new ArrayList<>();
    for (String playerId : playerIds) {
      players.add(
          new RankedPlayer(
              playerId, empire.getOrDefault(playerId, 0L), points.getOrDefault(playerId, 0L)));
    }
    players.sort(comparator(type));
    return players;
  }

  /**
   * Wie de titel van het gebied krijgt.
   *
   * @param players de spelers van het gebied
   * @return de speler met het grootste rijk, of leeg als niemand een rijk heeft
   */
  public Optional<String> titleHolder(List<RankedPlayer> players) {
    return players.stream()
        .filter(player -> player.empireMeters() > 0)
        .min(comparator(RankingType.EMPIRE))
        .map(RankedPlayer::playerId);
  }

  private Comparator<RankedPlayer> comparator(RankingType type) {
    ToLongFunction<RankedPlayer> first =
        type == RankingType.EMPIRE ? RankedPlayer::empireMeters : RankedPlayer::points;
    ToLongFunction<RankedPlayer> second =
        type == RankingType.EMPIRE ? RankedPlayer::points : RankedPlayer::empireMeters;
    return Comparator.comparingLong(first)
        .reversed()
        .thenComparing(Comparator.comparingLong(second).reversed());
  }
}
