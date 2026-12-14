package be.stepire.authservice;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Basis voor alle integratietests: start de hele service met een echte MySQL in een container
 * (Testcontainers). Heeft Docker nodig; draait met {@code mvn verify}.
 *
 * <p>Alle tests delen dezelfde instellingen, zodat Spring de service maar één keer hoeft te
 * starten. Het JWT-geheim hier is een testwaarde, geen echt geheim.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = "stepire.jwt.secret=" + AbstractIT.TEST_JWT_SECRET)
public abstract class AbstractIT {

  /** Testgeheim van 32+ tekens; enkel voor tests. */
  public static final String TEST_JWT_SECRET = "test-geheim-enkel-voor-tests-0123456789";

  @Autowired protected MockMvc mockMvc;
}
