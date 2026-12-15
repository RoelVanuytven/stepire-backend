package be.stepire.scoreservice.service;

import be.stepire.scoreservice.dto.FcmCredentials;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import java.util.Optional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Leest het sleutelbestand van het Firebase-serviceaccount (JSON uit de Firebase-console). Het
 * bestand staat enkel op de server (Kubernetes-Secret), nooit in Git.
 */
public final class FcmCredentialsLoader {

  private FcmCredentialsLoader() {}

  /**
   * Leest het bestand.
   *
   * @param file pad naar het bestand, of leeg
   * @return de gegevens, of leeg als er geen (bruikbaar) bestand is
   */
  public static Optional<FcmCredentials> load(String file) {
    if (file == null || file.isBlank() || !Files.isReadable(Path.of(file))) {
      return Optional.empty();
    }
    try {
      return parse(Files.readString(Path.of(file)));
    } catch (IOException ex) {
      return Optional.empty();
    }
  }

  /**
   * Leest de inhoud van het bestand.
   *
   * @param json de inhoud
   * @return de gegevens, of leeg als er iets ontbreekt
   */
  public static Optional<FcmCredentials> parse(String json) {
    try {
      JsonNode node = JsonMapper.builder().build().readTree(json);
      String projectId = node.path("project_id").asString(null);
      String email = node.path("client_email").asString(null);
      String pem = node.path("private_key").asString(null);
      String tokenUri = node.path("token_uri").asString("https://oauth2.googleapis.com/token");
      if (projectId == null || email == null || pem == null) {
        return Optional.empty();
      }
      String base64 =
          pem.replace("-----BEGIN PRIVATE KEY-----", "")
              .replace("-----END PRIVATE KEY-----", "")
              .replaceAll("\\s", "");
      byte[] der = Base64.getDecoder().decode(base64);
      return Optional.of(
          new FcmCredentials(
              projectId,
              email,
              KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(der)),
              tokenUri));
    } catch (GeneralSecurityException | RuntimeException ex) {
      return Optional.empty();
    }
  }
}
