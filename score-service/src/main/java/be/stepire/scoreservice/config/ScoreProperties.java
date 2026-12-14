package be.stepire.scoreservice.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Instellingen van de score-service ({@code stepire.score.*}).
 *
 * @param mapServiceUrl adres van de map-service
 * @param authServiceUrl adres van de auth-service
 * @param timeout hoe lang we op een andere service wachten
 * @param rules de spelregels
 */
@Validated
@ConfigurationProperties(prefix = "stepire.score")
public record ScoreProperties(
    @NotBlank String mapServiceUrl,
    @NotBlank String authServiceUrl,
    @NotNull Duration timeout,
    @NotNull @Valid ScoreRules rules) {}
