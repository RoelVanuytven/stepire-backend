package be.stepire.scoreservice;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import be.stepire.scoreservice.repository.GameEventRepository;
import be.stepire.scoreservice.repository.PlayerDayRepository;
import be.stepire.scoreservice.repository.PlayerShieldRepository;
import be.stepire.scoreservice.repository.PlayerStatsRepository;
import be.stepire.scoreservice.repository.PushDeviceRepository;
import be.stepire.scoreservice.repository.ScoredWalkRepository;
import be.stepire.scoreservice.repository.StreetOwnerRepository;
import be.stepire.scoreservice.repository.StreetScoreRepository;
import be.stepire.scoreservice.repository.TreasureRepository;
import be.stepire.scoreservice.service.MapClient;
import be.stepire.scoreservice.service.PlayerClient;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Basis voor alle integratietests: de hele service met een echte MySQL en Redis in containers. De
 * map-service (straten) en de auth-service (namen) zijn nagemaakt; de straten komen uit {@link
 * TestStreets}. Elke test begint met een lege databank en een lege Redis.
 */
// Geen gouden straten in de integratietests: anders hangen de punten af van de datum.
@SpringBootTest(properties = "stepire.score.daily.golden-every=0")
@AutoConfigureMockMvc
@AutoConfigureMetrics
@Import(TestcontainersConfiguration.class)
public abstract class AbstractIT {

  @Autowired protected MockMvc mockMvc;
  @Autowired protected StreetScoreRepository scoreRepository;
  @Autowired protected StreetOwnerRepository ownerRepository;
  @Autowired protected ScoredWalkRepository scoredWalkRepository;
  @Autowired protected GameEventRepository eventRepository;
  @Autowired protected TreasureRepository treasureRepository;
  @Autowired protected PlayerDayRepository dayRepository;
  @Autowired protected PlayerShieldRepository shieldRepository;
  @Autowired protected PlayerStatsRepository statsRepository;
  @Autowired protected PushDeviceRepository deviceRepository;

  @Autowired protected StringRedisTemplate redis;

  @MockitoBean protected MapClient mapClient;
  @MockitoBean protected PlayerClient playerClient;

  @BeforeEach
  void emptyDatabaseAndKnownStreets() {
    scoreRepository.deleteAll();
    ownerRepository.deleteAll();
    scoredWalkRepository.deleteAll();
    eventRepository.deleteAll();
    treasureRepository.deleteAll();
    dayRepository.deleteAll();
    shieldRepository.deleteAll();
    statsRepository.deleteAll();
    deviceRepository.deleteAll();
    redis.execute(
        (RedisCallback<Void>)
            connection -> {
              connection.serverCommands().flushAll();
              return null;
            });
    when(mapClient.streetsAround(any())).thenReturn(TestStreets.all());
  }
}
