package be.stepire.scoreservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import be.stepire.scoreservice.dto.FcmCredentials;
import be.stepire.scoreservice.dto.PushResult;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Optional;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Unit tests van de client naar Firebase Cloud Messaging, met nagemaakte servers van Google. */
class FcmClientUnitTest {

  private static final String TOKEN_URI = "https://oauth2.googleapis.com/token";
  private static final String SEND =
      "https://fcm.googleapis.com/v1/projects/stepire-test/messages:send";

  private KeyPair keys;
  private MockRestServiceServer google;
  private FcmClient client;

  @BeforeEach
  void setUp() throws Exception {
    KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
    generator.initialize(2048);
    keys = generator.generateKeyPair();
    RestClient.Builder builder = RestClient.builder();
    google = MockRestServiceServer.bindTo(builder).build();
    client =
        new FcmClient(
            Optional.of(
                new FcmCredentials(
                    "stepire-test",
                    "push@stepire-test.iam.gserviceaccount.com",
                    keys.getPrivate(),
                    TOKEN_URI)),
            builder.build(),
            Clock.fixed(Instant.parse("2026-12-15T10:00:00Z"), ZoneOffset.UTC));
  }

  @Test
  void testSendAsksOneAccessTokenAndSendsTheMessage() {
    google
        .expect(requestTo(TOKEN_URI))
        .andExpect(content().string(Matchers.containsString("grant_type=urn")))
        .andRespond(
            withSuccess(
                "{\"access_token\":\"tok\",\"expires_in\":3600}", MediaType.APPLICATION_JSON));
    google
        .expect(requestTo(SEND))
        .andExpect(header("Authorization", "Bearer tok"))
        .andExpect(jsonPath("$.message.token").value("gsm-1"))
        .andExpect(
            jsonPath("$.message.notification.body").value("Fien heeft de Kerkstraat veroverd."))
        .andRespond(withSuccess());
    google.expect(requestTo(SEND)).andRespond(withSuccess());

    assertEquals(
        PushResult.SENT, client.send("gsm-1", "Stepire", "Fien heeft de Kerkstraat veroverd."));
    assertEquals(PushResult.SENT, client.send("gsm-2", "Stepire", "Tweede, zelfde toegangstoken."));
    google.verify();
  }

  @Test
  void testUnknownTokenIsInvalidAndOtherErrorsFail() {
    google
        .expect(requestTo(TOKEN_URI))
        .andRespond(
            withSuccess(
                "{\"access_token\":\"tok\",\"expires_in\":3600}", MediaType.APPLICATION_JSON));
    google
        .expect(requestTo(SEND))
        .andRespond(
            withStatus(HttpStatus.NOT_FOUND).body("{\"error\":{\"status\":\"NOT_FOUND\"}}"));
    google
        .expect(requestTo(SEND))
        .andRespond(
            withStatus(HttpStatus.BAD_REQUEST)
                .body("{\"error\":{\"details\":[{\"errorCode\":\"UNREGISTERED\"}]}}"));
    google.expect(requestTo(SEND)).andRespond(withStatus(HttpStatus.FORBIDDEN));

    assertEquals(PushResult.INVALID_TOKEN, client.send("weg", "t", "b"));
    assertEquals(PushResult.INVALID_TOKEN, client.send("weg-2", "t", "b"));
    assertEquals(PushResult.FAILED, client.send("x", "t", "b"));
  }

  @Test
  void testJwtIsSignedWithTheServiceAccountKey() throws Exception {
    String jwt =
        client.signedJwt(
            new FcmCredentials("p", "push@p.iam.gserviceaccount.com", keys.getPrivate(), TOKEN_URI),
            Instant.parse("2026-12-15T10:00:00Z"));
    String[] parts = jwt.split("\\.");
    String claims = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);

    assertEquals(3, parts.length);
    assertTrue(claims.contains("\"iss\":\"push@p.iam.gserviceaccount.com\""));
    assertTrue(claims.contains(FcmClient.SCOPE));
    Signature verifier = Signature.getInstance("SHA256withRSA");
    verifier.initVerify(keys.getPublic());
    verifier.update((parts[0] + "." + parts[1]).getBytes(StandardCharsets.UTF_8));
    assertTrue(verifier.verify(Base64.getUrlDecoder().decode(parts[2])));
  }

  @Test
  void testWithoutCredentialsPushIsOff() {
    FcmClient off = new FcmClient(Optional.empty(), RestClient.create(), Clock.systemUTC());

    assertFalse(off.isEnabled());
    assertEquals(PushResult.FAILED, off.send("x", "t", "b"));
  }

  @Test
  void testCredentialsAreReadFromTheServiceAccountFile() {
    String pem =
        "-----BEGIN PRIVATE KEY-----\\n"
            + Base64.getMimeEncoder()
                .encodeToString(keys.getPrivate().getEncoded())
                .replace("\r\n", "\\n")
            + "\\n-----END PRIVATE KEY-----\\n";
    String json =
        "{\"type\":\"service_account\",\"project_id\":\"stepire-test\","
            + "\"client_email\":\"push@stepire-test.iam.gserviceaccount.com\","
            + "\"private_key\":\""
            + pem
            + "\"}";

    FcmCredentials read = FcmCredentialsLoader.parse(json).orElseThrow();

    assertEquals("stepire-test", read.projectId());
    assertEquals(TOKEN_URI, read.tokenUri());
    assertEquals(keys.getPrivate(), read.privateKey());
    assertTrue(FcmCredentialsLoader.parse("{\"project_id\":\"x\"}").isEmpty());
    assertTrue(FcmCredentialsLoader.load("/bestaat/niet.json").isEmpty());
    assertTrue(FcmCredentialsLoader.load("").isEmpty());
  }
}
