package be.stepire.walkservice;

import be.stepire.walkservice.dto.GpsPointRequest;
import be.stepire.walkservice.dto.PointsBreakdownResponse;
import be.stepire.walkservice.dto.ScoreWalkResponse;
import be.stepire.walkservice.dto.WalkRequest;
import be.stepire.walkservice.dto.WalkStreetResponse;
import be.stepire.walkservice.service.TrackBuilder;
import be.stepire.walkservice.service.TrackSimplifier;
import be.stepire.walkservice.service.WalkCompactor;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

/** Vaste testgegevens: een korte wandeling in Olmen en het antwoord van de score-service. */
public final class TestWalks {

  /** Begin van de testwandeling: 14 december 2026, 15:00 in België. */
  public static final Instant START = Instant.parse("2026-12-14T14:00:00Z");

  private TestWalks() {}

  /**
   * Een wandeling van [count] punten, 10 seconden en ongeveer 12 meter uit elkaar.
   *
   * @param name naam, of null
   * @param count aantal punten
   * @return het verzoek
   */
  public static WalkRequest walk(String name, int count) {
    return walk(name, count, START);
  }

  /**
   * Zoals {@link #walk(String, int)}, maar met een eigen begin: twee wandelingen van dezelfde
   * speler met hetzelfde begin zijn voor de server één wandeling (sinds 0.20.0).
   *
   * @param name naam, of null
   * @param count aantal punten
   * @param start begin van de wandeling
   * @return het verzoek
   */
  public static WalkRequest walk(String name, int count, Instant start) {
    List<GpsPointRequest> points = new ArrayList<>();
    for (int i = 0; i < count; i++) {
      points.add(new GpsPointRequest(51.17, 5.17 + i * 0.00017, start.plusSeconds(10L * i), 6));
    }
    return new WalkRequest(name, start, start.plusSeconds(10L * count), points);
  }

  /**
   * Antwoord van de score-service met één veroverde straat.
   *
   * @return het antwoord
   */
  public static ScoreWalkResponse scored() {
    return new ScoreWalkResponse(
        480,
        96,
        List.of(new WalkStreetResponse("balen-olmen-kerkstraat", "Kerkstraat", 96, true, 100)),
        new PointsBreakdownResponse(38, 9, 49, 0, 0, 0, 0, 0));
  }

  /**
   * De compactor zoals in de service (3 m speling, punten tot 25 m nauwkeurigheid).
   *
   * @return een compactor met een vaste klok
   */
  public static WalkCompactor compactor() {
    return new WalkCompactor(
        new TrackSimplifier(), new TrackBuilder(), Clock.fixed(START, ZoneOffset.UTC), 3, 25);
  }
}
