package be.stepire.groupservice.service;

import be.stepire.groupservice.config.GroupWalkRules;
import be.stepire.groupservice.dto.PlayerPosition;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Wie wandelde samen? Per minuut vergelijken we de plaatsen: twee spelers zijn samen in een minuut
 * als ze binnen 40 m van elkaar waren (of één minuut ernaast, voor wie net iets later doorstuurt).
 * Na 15 minuten samen zijn ze voor elkaar aanwezig.
 */
@Component
@RequiredArgsConstructor
public class PresenceCalculator {

  private static final double EARTH_RADIUS_METERS = 6_371_000;

  private final GroupWalkRules rules;

  /**
   * Met wie wandelde de speler minstens 15 minuten samen?
   *
   * @param playerId de speler
   * @param positions alle plaatsen van de groepswandeling
   * @return de andere spelers met wie hij samen was
   */
  public Set<String> companionsOf(String playerId, Collection<PlayerPosition> positions) {
    Map<Instant, PlayerPosition> mine = new HashMap<>();
    Map<String, Map<Instant, PlayerPosition>> others = new HashMap<>();
    for (PlayerPosition position : positions) {
      if (position.playerId().equals(playerId)) {
        mine.put(position.minute(), position);
      } else {
        others
            .computeIfAbsent(position.playerId(), id -> new HashMap<>())
            .put(position.minute(), position);
      }
    }
    Set<String> companions = new LinkedHashSet<>();
    others.forEach((other, theirs) -> {
      long together = mine.values().stream().filter(p -> isNear(p, theirs)).count();
      if (together >= rules.presenceMinutes()) {
        companions.add(other);
      }
    });
    return companions;
  }

  /**
   * Alle spelers die met minstens één andere deelnemer 15 minuten samen waren.
   *
   * @param positions alle plaatsen van de groepswandeling
   * @return de aanwezige spelers
   */
  public Set<String> presentPlayers(Collection<PlayerPosition> positions) {
    List<String> players = positions.stream().map(PlayerPosition::playerId).distinct().toList();
    return players.stream()
        .filter(player -> !companionsOf(player, positions).isEmpty())
        .collect(Collectors.toCollection(LinkedHashSet::new));
  }

  private boolean isNear(PlayerPosition mine, Map<Instant, PlayerPosition> theirs) {
    for (long shift = -60; shift <= 60; shift += 60) {
      PlayerPosition other = theirs.get(mine.minute().plusSeconds(shift));
      if (other != null && distance(mine, other) <= rules.presenceMeters()) {
        return true;
      }
    }
    return false;
  }

  private static double distance(PlayerPosition a, PlayerPosition b) {
    double dLat = Math.toRadians(b.lat() - a.lat());
    double dLon = Math.toRadians(b.lon() - a.lon());
    double h =
        Math.sin(dLat / 2) * Math.sin(dLat / 2)
            + Math.cos(Math.toRadians(a.lat()))
                * Math.cos(Math.toRadians(b.lat()))
                * Math.sin(dLon / 2)
                * Math.sin(dLon / 2);
    return 2 * EARTH_RADIUS_METERS * Math.asin(Math.sqrt(h));
  }
}
