package be.stepire.apigateway;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** Maakt tokens voor de tests, op dezelfde manier als de auth-service dat doet. */
final class TestTokens {

  /** Testgeheim van 32+ tekens; enkel voor tests. */
  static final String SECRET = "test-geheim-enkel-voor-tests-0123456789";

  private TestTokens() {}

  /**
   * Maakt een token.
   *
   * @param secret geheim om mee te ondertekenen
   * @param playerId de speler (sub)
   * @param expiresAt vervaltijdstip
   * @return het token als tekst
   */
  static String create(String secret, String playerId, Instant expiresAt) {
    SecretKeySpec key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    NimbusJwtEncoder encoder =
        NimbusJwtEncoder.withSecretKey(key).algorithm(MacAlgorithm.HS256).build();
    JwtClaimsSet claims =
        JwtClaimsSet.builder()
            .subject(playerId)
            .issuedAt(expiresAt.minusSeconds(3600))
            .expiresAt(expiresAt)
            .build();
    JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
    return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
  }
}
