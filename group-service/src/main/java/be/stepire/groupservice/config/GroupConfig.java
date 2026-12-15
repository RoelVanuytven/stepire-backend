package be.stepire.groupservice.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Zet de instellingen en de HTTP-client naar de auth-service klaar. */
@Configuration
@EnableConfigurationProperties({GroupProperties.class, GroupWalkRules.class})
public class GroupConfig {

  /**
   * Client naar de auth-service (namen en kleuren van spelers). Praat enkel in het interne netwerk:
   * de gateway stuurt {@code /api/internal/**} nooit door.
   *
   * @param properties de instellingen
   * @return de client
   */
  @Bean
  public RestClient authRestClient(GroupProperties properties) {
    HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
    factory.setReadTimeout(properties.timeout());
    return RestClient.builder()
        .requestFactory(factory)
        .baseUrl(properties.authServiceUrl())
        .build();
  }

  /**
   * Client naar de score-service (punten per maand en rijk van de leden).
   *
   * @param rules de regels met het adres
   * @param properties de instellingen (time-out)
   * @return de client
   */
  @Bean
  public RestClient scoreRestClient(GroupWalkRules rules, GroupProperties properties) {
    HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
    factory.setReadTimeout(properties.timeout());
    return RestClient.builder().requestFactory(factory).baseUrl(rules.scoreServiceUrl()).build();
  }
}
