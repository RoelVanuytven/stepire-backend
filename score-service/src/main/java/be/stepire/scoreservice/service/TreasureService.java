package be.stepire.scoreservice.service;

import be.stepire.scoreservice.config.DailyRules;
import be.stepire.scoreservice.config.ScoreRules;
import be.stepire.scoreservice.dto.MapStreet;
import be.stepire.scoreservice.dto.TreasureResponse;
import be.stepire.scoreservice.exception.InvalidLocationException;
import be.stepire.scoreservice.model.GameEventType;
import be.stepire.scoreservice.model.StreetScore;
import be.stepire.scoreservice.model.Treasure;
import be.stepire.scoreservice.repository.StreetScoreRepository;
import be.stepire.scoreservice.repository.TreasureRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * De schatkist: elke dag één per speler, in een straat waar hij nog nooit punten haalde, binnen een
 * straal rond zijn plaats. Wandelt hij die dag door die straat, dan krijgt hij er punten bij.
 *
 * <p>De keuze ligt vast per speler en dag (geen toeval dat verandert bij elke vraag).
 */
@Service
@RequiredArgsConstructor
public class TreasureService {

  /** Een straat moet minstens zo lang zijn om een kist te krijgen. */
  static final int MIN_STREET_METERS = 50;

  private static final double METERS_PER_DEGREE = 111_320;

  private final TreasureRepository treasureRepository;
  private final StreetScoreRepository scoreRepository;
  private final MapClient mapClient;
  private final GameEventService gameEvents;
  private final DailyRules dailyRules;
  private final ScoreRules rules;
  private final Clock clock;

  /**
   * De kist van vandaag; kiest er een als dat nog niet gebeurde.
   *
   * @param playerId de speler
   * @param lat breedtegraad van de speler
   * @param lon lengtegraad van de speler
   * @return de kist, of leeg als er geen nieuwe straat in de buurt ligt
   */
  @Transactional
  public Optional<TreasureResponse> today(String playerId, Double lat, Double lon) {
    if (lat == null || lon == null || Math.abs(lat) > 90 || Math.abs(lon) > 180) {
      throw new InvalidLocationException();
    }
    LocalDate day = LocalDate.now(clock.withZone(rules.zone()));
    Optional<Treasure> chosen = treasureRepository.findByPlayerIdAndDay(playerId, day);
    if (chosen.isEmpty()) {
      chosen = choose(playerId, day, lat, lon).map(treasureRepository::save);
    }
    return chosen.map(treasure -> toResponse(treasure, day));
  }

  /**
   * Kijkt of de speler de kist van {@code day} in deze straat vindt.
   *
   * @param playerId de speler
   * @param day de dag van de wandeling
   * @param streetId een straat waar hij punten haalde
   * @return de punten voor de kist, of 0
   */
  public int claim(String playerId, LocalDate day, String streetId) {
    Optional<Treasure> treasure = treasureRepository.findByPlayerIdAndDay(playerId, day);
    if (treasure.isEmpty()
        || treasure.get().getFoundAt() != null
        || !treasure.get().getStreetId().equals(streetId)) {
      return 0;
    }
    Treasure found = treasure.get();
    found.setFoundAt(clock.instant());
    treasureRepository.save(found);
    int points = dailyRules.treasurePoints();
    gameEvents.add(
        playerId, GameEventType.TREASURE_FOUND, streetId, found.getStreetName(), null, points);
    return points;
  }

  private Optional<Treasure> choose(String playerId, LocalDate day, double lat, double lon) {
    double radius = dailyRules.treasureRadiusMeters();
    double dLat = radius / METERS_PER_DEGREE;
    double dLon = radius / (METERS_PER_DEGREE * Math.cos(Math.toRadians(lat)));
    Set<String> walked =
        scoreRepository.findByPlayerId(playerId).stream()
            .map(StreetScore::getStreetId)
            .collect(Collectors.toSet());
    List<Candidate> candidates =
        mapClient.streetsIn(lon - dLon, lat - dLat, lon + dLon, lat + dLat).stream()
            .filter(street -> !walked.contains(street.streetId()))
            .filter(street -> street.lengthMeters() >= MIN_STREET_METERS)
            .map(Candidate::of)
            .filter(Objects::nonNull)
            .filter(c -> GeoMath.haversine(lat, lon, c.lat(), c.lon()) <= radius)
            .sorted(Comparator.comparing(c -> c.street().streetId()))
            .toList();
    if (candidates.isEmpty()) {
      return Optional.empty();
    }
    Candidate pick =
        candidates.get(Math.floorMod(Objects.hash(playerId, day.toString()), candidates.size()));
    return Optional.of(
        Treasure.builder()
            .playerId(playerId)
            .day(day)
            .streetId(pick.street().streetId())
            .streetName(pick.street().name())
            .lon(pick.lon())
            .lat(pick.lat())
            .build());
  }

  private TreasureResponse toResponse(Treasure treasure, LocalDate day) {
    Instant midnight = day.plusDays(1).atStartOfDay(rules.zone()).toInstant();
    return new TreasureResponse(
        treasure.getStreetId(),
        treasure.getStreetName(),
        List.of(treasure.getLon(), treasure.getLat()),
        midnight,
        treasure.getFoundAt() != null,
        dailyRules.treasurePoints());
  }

  /** Een straat met de plaats van de kist: het middelste punt van de langste lijn. */
  private record Candidate(MapStreet street, double lon, double lat) {

    static Candidate of(MapStreet street) {
      if (street.lines() == null) {
        return null;
      }
      return street.lines().stream()
          .filter(line -> line != null && !line.isEmpty())
          .max(Comparator.comparingInt(List::size))
          .map(line -> line.get(line.size() / 2))
          .filter(point -> point.size() >= 2)
          .map(point -> new Candidate(street, point.get(0), point.get(1)))
          .orElse(null);
    }
  }
}
