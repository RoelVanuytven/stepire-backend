package be.stepire.mapservice;

import be.stepire.mapservice.repository.DistrictRepository;
import be.stepire.mapservice.repository.MunicipalityRepository;
import be.stepire.mapservice.repository.StoryDateRepository;
import be.stepire.mapservice.repository.StorySuggestionRepository;
import be.stepire.mapservice.repository.StreetRepository;
import be.stepire.mapservice.repository.StreetStoryRepository;
import be.stepire.mapservice.repository.StreetWayRepository;
import be.stepire.mapservice.service.OverpassClient;
import be.stepire.mapservice.service.OwnerClient;
import be.stepire.mapservice.service.StoryNotifier;
import be.stepire.mapservice.service.WikiClient;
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
 * Basis voor alle integratietests: start de hele service met een echte MySQL in een container
 * (Testcontainers). Heeft Docker nodig; draait met {@code mvn verify}.
 *
 * <p>Het automatisch inladen staat uit en Overpass is nagemaakt: een test gaat nooit het internet
 * op. Elke test begint met een lege databank.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureMetrics
@Import(TestcontainersConfiguration.class)
@TestPropertySource(
    properties = {"stepire.map.load-on-startup=false", "stepire.map.catalog-enabled=false"})
public abstract class AbstractIT {

  @Autowired protected MockMvc mockMvc;
  @Autowired protected MunicipalityRepository municipalityRepository;
  @Autowired protected DistrictRepository districtRepository;
  @Autowired protected StreetRepository streetRepository;

  @MockitoBean protected OverpassClient overpassClient;

  /** De score-service is nagemaakt; zonder afspraak zijn alle straten vrij. */
  @MockitoBean protected OwnerClient ownerClient;

  /** Wikidata en Wikipedia zijn nagemaakt. */
  @MockitoBean protected WikiClient wikiClient;

  /** De melding aan de score-service over voorstellen is nagemaakt. */
  @MockitoBean protected StoryNotifier storyNotifier;

  @Autowired protected StreetStoryRepository storyRepository;
  @Autowired protected StoryDateRepository storyDateRepository;
  @Autowired protected StorySuggestionRepository suggestionRepository;
  @Autowired protected StreetWayRepository streetWayRepository;

  @BeforeEach
  void emptyDatabase() {
    suggestionRepository.deleteAll();
    storyDateRepository.deleteAll();
    storyRepository.deleteAll();
    streetRepository.deleteAll();
    districtRepository.deleteAll();
    streetWayRepository.deleteAllInBatch();
    municipalityRepository.deleteAll();
  }
}
