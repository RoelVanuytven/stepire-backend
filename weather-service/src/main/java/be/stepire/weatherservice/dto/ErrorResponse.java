package be.stepire.weatherservice.dto;

import java.time.Instant;
import lombok.Builder;

/**
 * Vaste vorm van elke foutmelding van de API, zodat de app fouten altijd op dezelfde manier kan
 * tonen.
 *
 * @param status HTTP-statuscode
 * @param code korte, vaste foutcode (bv. VALIDATION_ERROR)
 * @param message uitleg voor de gebruiker
 * @param time tijdstip van de fout (UTC)
 */
@Builder
public record ErrorResponse(int status, String code, String message, Instant time) {}
