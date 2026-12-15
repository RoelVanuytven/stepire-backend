package be.stepire.apigateway.config;

import be.stepire.apigateway.security.UnauthorizedEntryPoint;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * Beveiliging van de gateway: de enige plaats waar tokens gecontroleerd worden.
 *
 * <p>Open zonder token: registreren, inloggen en de status ({@code /auth/**}), de
 * gezondheidscontrole en de meetwaarden voor Prometheus. Die laatste twee draaien op de aparte
 * beheerpoort 9083, die van buitenaf niet bereikbaar is. Al de rest vraagt een geldig token in de
 * header {@code Authorization: Bearer <token>}.
 */
@Configuration
@EnableWebFluxSecurity
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {

  /**
   * De regels: welke paden open zijn en welke een token vragen.
   *
   * @param http de bouwer van Spring Security
   * @param entryPoint bepaalt het antwoord bij een ontbrekend of ongeldig token
   * @return de filterketen
   */
  @Bean
  public SecurityWebFilterChain securityWebFilterChain(
      ServerHttpSecurity http, UnauthorizedEntryPoint entryPoint) {
    return http
        // Geen cookies of sessies: elk verzoek draagt zijn eigen token, dus CSRF speelt niet.
        .csrf(ServerHttpSecurity.CsrfSpec::disable)
        .authorizeExchange(exchange ->
            exchange
                // Preflight van de browser (CORS) heeft nooit een token.
                .pathMatchers(HttpMethod.OPTIONS)
                .permitAll()
                .pathMatchers("/auth/**", "/actuator/health/**", "/actuator/prometheus")
                .permitAll()
                .anyExchange()
                .authenticated())
        .oauth2ResourceServer(server -> server.authenticationEntryPoint(entryPoint).jwt(jwt -> {}))
        .exceptionHandling(handling -> handling.authenticationEntryPoint(entryPoint))
        .build();
  }

  /**
   * Controleert de handtekening (HMAC-SHA256) en de vervaldatum van een token.
   *
   * @param jwtProperties instellingen met het geheim
   * @return de decoder voor JWT's
   */
  @Bean
  public ReactiveJwtDecoder reactiveJwtDecoder(JwtProperties jwtProperties) {
    SecretKey key =
        new SecretKeySpec(jwtProperties.secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    return NimbusReactiveJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
  }
}
