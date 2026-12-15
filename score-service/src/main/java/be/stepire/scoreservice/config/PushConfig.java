package be.stepire.scoreservice.config;

import be.stepire.scoreservice.service.FcmClient;
import be.stepire.scoreservice.service.FcmCredentialsLoader;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Pushmeldingen via Firebase Cloud Messaging. Het sleutelbestand van het serviceaccount komt uit
 * {@code FIREBASE_CREDENTIALS_FILE} (op de server een Kubernetes-Secret); zonder bestand staat push
 * uit.
 */
@Slf4j
@Configuration
public class PushConfig {

  /**
   * De client voor Firebase.
   *
   * @param file pad naar het sleutelbestand, of leeg
   * @param clock klok
   * @return de client (uit als er geen bruikbaar bestand is)
   */
  @Bean
  public FcmClient fcmClient(
      @Value("${stepire.score.push.credentials-file:}") String file, Clock clock) {
    HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
    factory.setReadTimeout(Duration.ofSeconds(10));
    FcmClient client =
        new FcmClient(
            FcmCredentialsLoader.load(file),
            RestClient.builder().requestFactory(factory).build(),
            clock);
    log.info("Pushmeldingen: {}", client.isEnabled() ? "aan" : "uit (geen sleutelbestand)");
    return client;
  }
}
