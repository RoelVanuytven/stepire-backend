package be.stepire.authservice.service;

import be.stepire.authservice.exception.InvalidPlayerNameException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * Scheldwoordfilter voor spelersnamen. Andere spelers zien de naam op de kaart en in de rankings,
 * dus grove woorden weigeren we.
 *
 * <p>De woordenlijst staat in {@code src/main/resources/blocked-names.txt} (één woord per regel) en
 * is eenvoudig aan te vullen. Ook vermommingen met cijfers (bv. {@code k1ut}) worden herkend.
 */
@Component
public class PlayerNameValidator {

  private static final String WORD_LIST = "blocked-names.txt";

  private final List<String> blockedWords;

  /** Laadt de woordenlijst één keer bij het starten. */
  public PlayerNameValidator() {
    this.blockedWords = loadWords();
  }

  /**
   * Controleert een spelersnaam.
   *
   * @param playerName de gevraagde naam
   * @throws InvalidPlayerNameException als er een geweigerd woord in zit
   */
  public void validate(String playerName) {
    String normalized = normalize(playerName);
    boolean isBlocked = blockedWords.stream().anyMatch(normalized::contains);
    if (isBlocked) {
      throw new InvalidPlayerNameException("Deze spelersnaam is niet toegelaten");
    }
  }

  /** Kleine letters, cijfers terug naar de letter waar ze op lijken, leestekens weg. */
  private static String normalize(String value) {
    return value
        .toLowerCase(Locale.ROOT)
        .replace('0', 'o')
        .replace('1', 'i')
        .replace('3', 'e')
        .replace('4', 'a')
        .replace('5', 's')
        .replace('7', 't')
        .replaceAll("[^a-z]", "");
  }

  private static List<String> loadWords() {
    ClassPathResource resource = new ClassPathResource(WORD_LIST);
    try (BufferedReader reader =
        new BufferedReader(
            new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
      return reader
          .lines()
          .map(String::trim)
          .filter(line -> !line.isEmpty() && !line.startsWith("#"))
          .map(PlayerNameValidator::normalize)
          .toList();
    } catch (IOException ex) {
      throw new UncheckedIOException("Kan " + WORD_LIST + " niet lezen", ex);
    }
  }
}
