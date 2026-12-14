package be.stepire.authservice.service;

import be.stepire.authservice.config.JwtProperties;
import be.stepire.authservice.model.Player;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/**
 * Maakt het token (JWT) dat een speler krijgt na registreren of inloggen.
 *
 * <p>In het token staat wie de speler is ({@code sub} = playerId) en tot wanneer het geldig is. De
 * gateway controleert bij elk verzoek de handtekening en de vervaldatum.
 */
@Service
@RequiredArgsConstructor
public class TokenService {

  /** Naam van de uitgever in het token. */
  public static final String ISSUER = "stepire-auth-service";

  private final JwtEncoder jwtEncoder;
  private final JwtProperties jwtProperties;
  private final Clock clock;

  /**
   * Maakt een ondertekend token voor een speler.
   *
   * @param player de speler die inlogt
   * @return het token als tekst
   */
  public String createToken(Player player) {
    Instant now = clock.instant();
    JwtClaimsSet claims =
        JwtClaimsSet.builder()
            .issuer(ISSUER)
            .subject(player.getPlayerId())
            .claim("name", player.getPlayerName())
            .issuedAt(now)
            .expiresAt(now.plus(Duration.ofDays(jwtProperties.validityDays())))
            .build();
    JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
    return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
  }
}
