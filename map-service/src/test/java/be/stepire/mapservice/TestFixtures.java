package be.stepire.mapservice;

import be.stepire.mapservice.config.MunicipalitySeed;
import be.stepire.mapservice.dto.OverpassResponse;
import java.io.IOException;
import java.io.InputStream;
import tools.jackson.databind.json.JsonMapper;

/**
 * Gedeelde testgegevens: een nagemaakt antwoord van Overpass voor de verzonnen gemeente Testgem.
 */
public final class TestFixtures {

  /** De verzonnen gemeente: een vierkant met twee deelgemeenten (Westdorp en Oostdorp). */
  public static final MunicipalitySeed TESTGEM =
      new MunicipalitySeed("testgem", "Testgem", "99999", "Antwerpen");

  private TestFixtures() {}

  /**
   * Leest {@code overpass/testgem.json}.
   *
   * @return het nagemaakte antwoord
   */
  public static OverpassResponse overpassResponse() {
    try (InputStream in = TestFixtures.class.getResourceAsStream("/overpass/testgem.json")) {
      return JsonMapper.builder().build().readValue(in, OverpassResponse.class);
    } catch (IOException ex) {
      throw new IllegalStateException("Kan het testbestand niet lezen", ex);
    }
  }
}
