package be.stepire.weatherservice.dto;

import java.time.Instant;

/**
 * Het nieuwste radarbeeld voor de kaart in de app.
 *
 * @param tileUrl adres van de tegels met {@code {z}}, {@code {x}} en {@code {y}} (256 pixels)
 * @param time tijd van het beeld
 * @param attribution bronvermelding om op de kaart te tonen
 */
public record RadarResponse(String tileUrl, Instant time, String attribution) {}
