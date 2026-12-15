package be.stepire.apigateway.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Snelheidsgrenzen van de gateway ({@code stepire.rate-limit.*} in application.yml).
 *
 * <p>Elke grens werkt als een emmer met tokens (token bucket): een verzoek kost {@code
 * requestedTokens} tokens, er komen er elke seconde {@code replenishRate} bij en er passen er
 * hoogstens {@code burstCapacity} in. Is de emmer leeg, dan volgt 429.
 *
 * @param player grens per ingelogde speler (alle paden met token)
 * @param open grens per IP-adres voor de open paden (registreren, inloggen, status)
 */
@Validated
@ConfigurationProperties(prefix = "stepire.rate-limit")
public record RateLimitProperties(@NotNull @Valid Limit player, @NotNull @Valid Limit open) {

  /**
   * Eén grens.
   *
   * @param replenishRate tokens die er per seconde bijkomen
   * @param burstCapacity hoeveel tokens er hoogstens klaarstaan (de piek)
   * @param requestedTokens wat één verzoek kost; meer dan 1 maakt de grens strenger dan 1 per
   *     seconde
   */
  public record Limit(
      @Min(1) int replenishRate, @Min(1) int burstCapacity, @Min(1) int requestedTokens) {}
}
