package be.stepire.authservice.config;

import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/**
 * Bouwstenen voor de beveiliging: wachtwoorden hashen en tokens ondertekenen.
 *
 * <p>De auth-service gebruikt enkel deze twee onderdelen van Spring Security, niet de volledige
 * filterketen: het controleren van tokens gebeurt op de gateway.
 */
@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityBeansConfig {

  /**
   * Hasht wachtwoorden met BCrypt (elke hash krijgt een eigen salt).
   *
   * @return de encoder
   */
  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  /**
   * Ondertekent tokens met HMAC-SHA256 en het gedeelde geheim.
   *
   * @param jwtProperties instellingen met het geheim
   * @return de encoder voor JWT's
   */
  @Bean
  public JwtEncoder jwtEncoder(JwtProperties jwtProperties) {
    SecretKey key =
        new SecretKeySpec(jwtProperties.secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    return NimbusJwtEncoder.withSecretKey(key).algorithm(MacAlgorithm.HS256).build();
  }
}
