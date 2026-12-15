package be.stepire.walkservice.dto;

import java.time.Instant;
import java.util.List;

/**
 * Wat de walk-service naar de score-service stuurt om punten te laten berekenen.
 *
 * @param walkId sleutel van de wandeling (dezelfde wandeling twee keer sturen telt maar één keer)
 * @param playerId de speler
 * @param startedAt begin van de wandeling
 * @param endedAt einde van de wandeling
 * @param points de ruwe GPS-punten
 * @param weatherBonus NONE, RAIN of FROST; de score-service rekent er de vermenigvuldiging mee
 * @param groupMultiplier groepsbonus (1,2 tot 1,5), of null zonder groepswandeling
 */
public record ScoreWalkRequest(
    String walkId,
    String playerId,
    Instant startedAt,
    Instant endedAt,
    List<GpsPointRequest> points,
    String weatherBonus,
    Double groupMultiplier) {}
