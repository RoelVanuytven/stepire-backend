package be.stepire.scoreservice.dto;

import java.time.Instant;
import java.util.List;

/**
 * De schatkist van vandaag voor de app ({@code GET /treasure}).
 *
 * @param streetId de straat met de kist
 * @param streetName naam van de straat
 * @param position {@code [lon, lat]} van de kist
 * @param expiresAt middernacht, daarna verdwijnt de kist
 * @param found {@code true} als je ze vandaag al vond
 * @param points punten voor de kist
 */
public record TreasureResponse(
    String streetId,
    String streetName,
    List<Double> position,
    Instant expiresAt,
    boolean found,
    int points) {}
