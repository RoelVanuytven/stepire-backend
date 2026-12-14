package be.stepire.authservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import be.stepire.authservice.config.JwtProperties;
import be.stepire.authservice.config.SecurityBeansConfig;
import be.stepire.authservice.model.Player;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

/** Unit test van {@link TokenService}: klopt de inhoud van het token en de handtekening? */
class TokenServiceUnitTest {

  private static final String SECRET = "unit-test-geheim-van-minstens-32-tekens";
  private static final Instant NOW = Instant.now().truncatedTo(ChronoUnit.SECONDS);

  private final JwtProperties jwtProperties = new JwtProperties(SECRET, 30);
  private final TokenService tokenService =
      new TokenService(
          new SecurityBeansConfig().jwtEncoder(jwtProperties),
          jwtProperties,
          Clock.fixed(NOW, ZoneOffset.UTC));

  private final Player player =
      Player.builder().playerId("11111111-2222-3333-4444-555555555555").playerName("Stap").build();

  @Test
  void testTokenContainsPlayerIdNameAndExpiry() {
    // Act
    String token = tokenService.createToken(player);

    // Assert
    Jwt jwt = decoderFor(SECRET).decode(token);
    assertEquals("11111111-2222-3333-4444-555555555555", jwt.getSubject());
    assertEquals("Stap", jwt.getClaimAsString("name"));
    assertEquals(NOW, jwt.getIssuedAt());
    assertEquals(NOW.plus(Duration.ofDays(30)), jwt.getExpiresAt());
  }

  @Test
  void testTokenIsRejectedWithAnotherSecret() {
    // Act
    String token = tokenService.createToken(player);

    // Assert
    JwtDecoder otherDecoder = decoderFor("een-heel-ander-geheim-van-32-tekens-of-meer");
    assertThrows(JwtException.class, () -> otherDecoder.decode(token));
  }

  private static JwtDecoder decoderFor(String secret) {
    SecretKeySpec key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    return NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
  }
}
