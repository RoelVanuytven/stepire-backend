package be.stepire.walkservice.dto;

import java.time.Instant;
import java.util.List;
import lombok.Builder;

/**
 * Een wandeling zoals de app ze krijgt.
 *
 * @param walkId sleutel
 * @param name naam
 * @param note notitie, of null
 * @param startedAt begin
 * @param endedAt einde
 * @param status SCORED of PENDING (punten nog niet berekend)
 * @param distanceMeters afstand die meetelt
 * @param points totaal aantal punten
 * @param weatherBonus NONE, RAIN of FROST
 * @param streets de straten met punten
 * @param breakdown opbouw van de punten; null zolang ze niet berekend zijn
 * @param groupSize aantal aanwezigen bij een groepswandeling (jij meegeteld), of null
 * @param track het spoor als [lon, lat]-punten; null in de lijst
 */
@Builder
public record WalkResponse(
    String walkId,
    String name,
    String note,
    Instant startedAt,
    Instant endedAt,
    String status,
    int distanceMeters,
    int points,
    String weatherBonus,
    List<WalkStreetResponse> streets,
    PointsBreakdownResponse breakdown,
    Integer groupSize,
    List<List<Double>> track) {}
