package be.stepire.apigateway.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Instellingen voor het controleren van tokens ({@code stepire.jwt.*}). Het geheim is hetzelfde als
 * op de auth-service en komt uit de omgevingsvariabele {@code JWT_SECRET}. Zonder geldig geheim
 * start de gateway niet.
 *
 * @param secret geheim waarmee tokens ondertekend zijn (minstens 32 tekens)
 */
@Validated
@ConfigurationProperties(prefix = "stepire.jwt")
public record JwtProperties(
    @NotBlank(message = "JWT_SECRET ontbreekt")
        @Size(min = 32, message = "JWT_SECRET moet minstens 32 tekens lang zijn")
        String secret) {}
