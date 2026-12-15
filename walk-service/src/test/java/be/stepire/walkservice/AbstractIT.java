package be.stepire.walkservice;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import be.stepire.walkservice.repository.WalkRepository;
import be.stepire.walkservice.service.ScoreClient;
import be.stepire.walkservice.service.WeatherClient;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Basis voor alle integratietests: de hele service met een echte MongoDB in een container. De
 * score-service en de weather-service zijn nagemaakt (standaard geen weerbonus) en de geplande taak
 * staat uit. Elke test begint met een lege collectie.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureMetrics
@Import(TestcontainersConfiguration.class)
@TestPropertySource(
    properties = {"stepire.walk.retry-enabled=false", "stepire.walk.compact.job-enabled=false"})
public abstract class AbstractIT {

  /** Speler A. */
  protected static final String PLAYER_A = "aaaaaaaa-0000-0000-0000-000000000001";

  /** Speler B. */
  protected static final String PLAYER_B = "bbbbbbbb-0000-0000-0000-000000000002";

  @Autowired protected MockMvc mockMvc;
  @Autowired protected WalkRepository walkRepository;

  @MockitoBean protected ScoreClient scoreClient;
  @MockitoBean protected WeatherClient weatherClient;

  @BeforeEach
  void emptyDatabase() {
    walkRepository.deleteAll();
    when(weatherClient.bonusFor(any(), any(), any())).thenReturn(WeatherClient.NONE);
  }
}
