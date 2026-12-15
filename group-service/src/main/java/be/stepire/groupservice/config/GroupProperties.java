package be.stepire.groupservice.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Instellingen van de group-service ({@code stepire.group.*}).
 *
 * @param authServiceUrl adres van de auth-service (namen en kleuren van spelers)
 * @param timeout hoe lang we op de auth-service wachten
 * @param maxResults hoeveel groepen een zoekopdracht hoogstens teruggeeft
 */
@Validated
@ConfigurationProperties(prefix = "stepire.group")
public record GroupProperties(
    @NotBlank String authServiceUrl, @NotNull Duration timeout, @Min(1) int maxResults) {}
