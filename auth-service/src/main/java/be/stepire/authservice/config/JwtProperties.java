package be.stepire.authservice.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Instellingen voor de tokens ({@code stepire.jwt.*}). Het geheim komt uit de omgevingsvariabele
 * {@code JWT_SECRET} en staat nooit in Git. Zonder geldig geheim start de service niet.
 *
 * @param secret geheim waarmee tokens ondertekend worden (minstens 32 tekens)
 * @param validityDays aantal dagen dat een token geldig blijft
 */
@Validated
@ConfigurationProperties(prefix = "stepire.jwt")
public record JwtProperties(
    @NotBlank(message = "JWT_SECRET ontbreekt")
        @Size(min = 32, message = "JWT_SECRET moet minstens 32 tekens lang zijn")
        String secret,
    @Min(1) int validityDays) {}
