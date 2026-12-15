package be.stepire.weatherservice.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Stelt de klok ter beschikking als bean, zodat tests een vaste tijd kunnen gebruiken. */
@Configuration
public class ClockConfig {

  /**
   * De systeemklok in UTC.
   *
   * @return de klok
   */
  @Bean
  public Clock clock() {
    return Clock.systemUTC();
  }
}
