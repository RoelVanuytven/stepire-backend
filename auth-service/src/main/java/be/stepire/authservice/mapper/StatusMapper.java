package be.stepire.authservice.mapper;

import be.stepire.authservice.dto.StatusResponse;
import java.time.Instant;
import org.springframework.stereotype.Component;

/** Bouwt het {@link StatusResponse}-antwoord op. */
@Component
public class StatusMapper {

  /**
   * Maakt een statusantwoord.
   *
   * @param service naam van de service
   * @param version versie van de service
   * @param time tijdstip van het antwoord
   * @return het antwoord voor de API
   */
  public StatusResponse toResponse(String service, String version, Instant time) {
    return StatusResponse.builder().service(service).version(version).time(time).build();
  }
}
