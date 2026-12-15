package be.stepire.groupservice.service;

import java.security.SecureRandom;
import java.util.function.Predicate;
import org.springframework.stereotype.Component;

/** Maakt codes van 6 tekens voor groepswandelingen, zonder 0/O en 1/I (die verwarren). */
@Component
public class GroupWalkCodeGenerator {

  /** De tekens van een code. */
  static final String CHARACTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

  private static final int LENGTH = 6;

  private final SecureRandom random = new SecureRandom();

  /**
   * Een nieuwe code die nog niet in gebruik is.
   *
   * @param isTaken zegt of een code al gebruikt wordt door een lopende groepswandeling
   * @return de code
   */
  public String newCode(Predicate<String> isTaken) {
    for (int attempt = 0; attempt < 20; attempt++) {
      StringBuilder code = new StringBuilder();
      for (int i = 0; i < LENGTH; i++) {
        code.append(CHARACTERS.charAt(random.nextInt(CHARACTERS.length())));
      }
      if (!isTaken.test(code.toString())) {
        return code.toString();
      }
    }
    throw new IllegalStateException("Geen vrije code gevonden");
  }
}
