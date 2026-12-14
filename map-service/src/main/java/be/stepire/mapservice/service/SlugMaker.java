package be.stepire.mapservice.service;

import java.text.Normalizer;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Maakt van een naam een sleutel in kleine letters zonder accenten of spaties, bv.
 * "Sint-Jozefslaan" wordt "sint-jozefslaan" en "Kapelstraat (Olmen)" wordt "kapelstraat-olmen".
 */
@Component
public class SlugMaker {

  private static final int MAX_LENGTH = 90;

  /**
   * Zet een naam om naar een sleutel.
   *
   * @param name de naam
   * @return de sleutel; "naamloos" als er niets bruikbaars overblijft
   */
  public String slug(String name) {
    String withoutAccents =
        Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    String slug =
        withoutAccents
            .toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9]+", "-")
            .replaceAll("^-+|-+$", "");
    if (slug.isEmpty()) {
      return "naamloos";
    }
    return slug.length() > MAX_LENGTH ? slug.substring(0, MAX_LENGTH) : slug;
  }
}
