package be.stepire.authservice.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * HTTP-clients naar de score-, walk-, group- en map-service. Die praten enkel in het interne
 * netwerk: de gateway stuurt {@code /api/internal/**} nooit door.
 */
@Configuration
public class ServiceClientsConfig {

  /**
   * Client naar de score-service.
   *
   * @param url adres van de score-service
   * @param timeout hoe lang we wachten
   * @return de client
   */
  @Bean
  public RestClient scoreRestClient(
      @Value("${stepire.services.score-url}") String url,
      @Value("${stepire.services.timeout}") Duration timeout) {
    return client(url, timeout);
  }

  /**
   * Client naar de walk-service.
   *
   * @param url adres van de walk-service
   * @param timeout hoe lang we wachten
   * @return de client
   */
  @Bean
  public RestClient walkRestClient(
      @Value("${stepire.services.walk-url}") String url,
      @Value("${stepire.services.timeout}") Duration timeout) {
    return client(url, timeout);
  }

  /**
   * Client naar de group-service.
   *
   * @param url adres van de group-service
   * @param timeout hoe lang we wachten
   * @return de client
   */
  @Bean
  public RestClient groupRestClient(
      @Value("${stepire.services.group-url}") String url,
      @Value("${stepire.services.timeout}") Duration timeout) {
    return client(url, timeout);
  }

  /**
   * Client naar de map-service (voorstellen voor straatverhalen wissen).
   *
   * @param url adres van de map-service
   * @param timeout hoe lang we wachten
   * @return de client
   */
  @Bean
  public RestClient mapRestClient(
      @Value("${stepire.services.map-url}") String url,
      @Value("${stepire.services.timeout}") Duration timeout) {
    return client(url, timeout);
  }

  private RestClient client(String baseUrl, Duration timeout) {
    HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
    JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
    factory.setReadTimeout(timeout);
    return RestClient.builder().requestFactory(factory).baseUrl(baseUrl).build();
  }
}
