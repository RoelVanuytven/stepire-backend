package be.stepire.weatherservice.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Zet de instellingen en de HTTP-client naar de weerbronnen klaar. */
@Configuration
@EnableConfigurationProperties(WeatherProperties.class)
public class WeatherConfig {

  /**
   * Eén HTTP-client voor alle weerbronnen, met een herkenbare User-Agent en vaste wachttijden. Elke
   * bron geeft zelf haar volledige adres mee.
   *
   * @param properties de instellingen
   * @return de client
   */
  @Bean
  public RestClient weatherRestClient(WeatherProperties properties) {
    HttpClient httpClient =
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
    factory.setReadTimeout(properties.timeout());
    return RestClient.builder()
        .requestFactory(factory)
        .defaultHeader(HttpHeaders.USER_AGENT, properties.userAgent())
        .build();
  }
}
