package be.stepire.walkservice.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Instellingen van de walk-service ({@code stepire.walk.*}).
 *
 * @param scoreServiceUrl adres van de score-service, bv. http://score-service:8085
 * @param scoreTimeout hoe lang we op de score-service wachten
 * @param retryEnabled wandelingen zonder punten automatisch opnieuw laten berekenen
 */
@Validated
@ConfigurationProperties(prefix = "stepire.walk")
public record WalkProperties(
    @NotBlank String scoreServiceUrl, @NotNull Duration scoreTimeout, boolean retryEnabled) {}
