package be.stepire.authservice.dto;

import java.time.Instant;
import lombok.Builder;

/**
 * Antwoord van het status-endpoint: toont dat de service draait en welke versie.
 *
 * @param service naam van de service
 * @param version versie uit de build
 * @param time tijdstip van het antwoord (UTC)
 */
@Builder
public record StatusResponse(String service, String version, Instant time) {}
