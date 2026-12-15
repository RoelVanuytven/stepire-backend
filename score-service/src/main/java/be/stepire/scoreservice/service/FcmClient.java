package be.stepire.scoreservice.service;

import be.stepire.scoreservice.dto.FcmCredentials;
import be.stepire.scoreservice.dto.PushResult;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.Signature;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Verstuurt pushmeldingen via Firebase Cloud Messaging (HTTP v1). Meldt zich aan met het
 * serviceaccount: een zelf ondertekende JWT (RS256) wordt bij Google omgeruild voor een
 * toegangstoken van een uur, dat we bewaren tot net voor het verloopt.
 *
 * <p>Zonder sleutelbestand staat push uit ({@link #isEnabled()}); de rest van de app werkt dan
 * gewoon, met de meldingen in de lijst.
 */
@Slf4j
public class FcmClient {

  static final String SCOPE = "https://www.googleapis.com/auth/firebase.messaging";
  static final String SEND_URL = "https://fcm.googleapis.com/v1/projects/%s/messages:send";

  private final Optional<FcmCredentials> credentials;
  private final RestClient restClient;
  private final Clock clock;
  private final JsonMapper json = JsonMapper.builder().build();
  private String accessToken;
  private Instant validUntil = Instant.EPOCH;

  /**
   * Maakt de client.
   *
   * @param credentials het serviceaccount, of leeg (push uit)
   * @param restClient HTTP-client
   * @param clock klok
   */
  public FcmClient(Optional<FcmCredentials> credentials, RestClient restClient, Clock clock) {
    this.credentials = credentials;
    this.restClient = restClient;
    this.clock = clock;
  }

  /**
   * Staat push aan?
   *
   * @return true als er een serviceaccount is
   */
  public boolean isEnabled() {
    return credentials.isPresent();
  }

  /**
   * Verstuurt één melding naar één gsm.
   *
   * @param token token van de gsm
   * @param title titel
   * @param body tekst
   * @return hoe het afliep
   */
  public PushResult send(String token, String title, String body) {
    if (credentials.isEmpty()) {
      return PushResult.FAILED;
    }
    Map<String, Object> message =
        Map.of(
            "message",
            Map.of(
                "token", token,
                "notification", Map.of("title", title, "body", body),
                "android", Map.of("priority", "high")));
    try {
      restClient
          .post()
          .uri(SEND_URL.formatted(credentials.get().projectId()))
          .header("Authorization", "Bearer " + accessToken())
          .contentType(MediaType.APPLICATION_JSON)
          .body(message)
          .retrieve()
          .toBodilessEntity();
      return PushResult.SENT;
    } catch (HttpClientErrorException ex) {
      HttpStatusCode status = ex.getStatusCode();
      if (status.value() == 404 || ex.getResponseBodyAsString().contains("UNREGISTERED")) {
        return PushResult.INVALID_TOKEN;
      }
      log.warn("Push geweigerd ({}): {}", status.value(), ex.getMessage());
      return PushResult.FAILED;
    } catch (RestClientException | IllegalStateException ex) {
      log.warn("Push niet verstuurd: {}", ex.getMessage());
      return PushResult.FAILED;
    }
  }

  /** Een geldig toegangstoken; vraagt een nieuw als het (bijna) verlopen is. */
  synchronized String accessToken() {
    Instant now = clock.instant();
    if (accessToken != null && now.isBefore(validUntil)) {
      return accessToken;
    }
    FcmCredentials account = credentials.orElseThrow();
    MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
    form.add("grant_type", "urn:ietf:params:oauth:grant-type:jwt-bearer");
    form.add("assertion", signedJwt(account, now));
    JsonNode answer =
        restClient
            .post()
            .uri(account.tokenUri())
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .body(form)
            .retrieve()
            .body(JsonNode.class);
    String token = answer == null ? null : answer.path("access_token").asString(null);
    if (token == null) {
      throw new IllegalStateException("Geen toegangstoken van Google");
    }
    accessToken = token;
    validUntil = now.plusSeconds(Math.max(60, answer.path("expires_in").asLong(3600) - 120));
    return accessToken;
  }

  /** De JWT waarmee het serviceaccount zich aanmeldt (geldig 1 uur). */
  String signedJwt(FcmCredentials account, Instant now) {
    Base64.Encoder base64 = Base64.getUrlEncoder().withoutPadding();
    String header =
        base64.encodeToString(
            "{\"alg\":\"RS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
    Map<String, Object> claims =
        Map.of(
            "iss", account.clientEmail(),
            "scope", SCOPE,
            "aud", account.tokenUri(),
            "iat", now.getEpochSecond(),
            "exp", now.getEpochSecond() + 3600);
    String payload =
        base64.encodeToString(json.writeValueAsString(claims).getBytes(StandardCharsets.UTF_8));
    String unsigned = header + "." + payload;
    try {
      Signature signer = Signature.getInstance("SHA256withRSA");
      signer.initSign(account.privateKey());
      signer.update(unsigned.getBytes(StandardCharsets.UTF_8));
      return unsigned + "." + base64.encodeToString(signer.sign());
    } catch (GeneralSecurityException ex) {
      throw new IllegalStateException("JWT niet te ondertekenen", ex);
    }
  }
}
