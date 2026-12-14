package be.stepire.mapservice.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** HTTP-client naar de score-service, voor de eigenaars van de straten. */
@Configuration
public class OwnerClientConfig {

  /**
   * Client met een korte wachttijd: de kaart mag niet trager worden omdat de score-service traag
   * is. Zonder antwoord tonen we de straten zonder kleur.
   *
   * @param url adres van de score-service
   * @param timeout hoe lang we wachten
   * @return de client
   */
  @Bean
  public RestClient scoreRestClient(
      @Value("${stepire.services.score-url}") String url,
      @Value("${stepire.services.score-timeout}") Duration timeout) {
    HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build();
    JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
    factory.setReadTimeout(timeout);
    return RestClient.builder().requestFactory(factory).baseUrl(url).build();
  }
}
