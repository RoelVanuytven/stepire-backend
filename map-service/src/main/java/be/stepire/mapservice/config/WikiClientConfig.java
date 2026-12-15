package be.stepire.mapservice.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * HTTP-client voor Wikidata en Wikipedia (straatverhalen). Wikimedia vraagt dat elke toepassing
 * zegt wie ze is (User-Agent met een contactadres); zonder volgt een weigering.
 */
@Configuration
public class WikiClientConfig {

  /**
   * De client: korte wachttijden, want het inlezen gebeurt in de achtergrond en een straat zonder
   * verhaal is geen ramp.
   *
   * @return de client
   */
  @Bean
  public RestClient wikiRestClient() {
    HttpClient httpClient =
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
    factory.setReadTimeout(Duration.ofSeconds(20));
    return RestClient.builder()
        .requestFactory(factory)
        .defaultHeader(HttpHeaders.USER_AGENT, MapConfig.USER_AGENT)
        .build();
  }
}
