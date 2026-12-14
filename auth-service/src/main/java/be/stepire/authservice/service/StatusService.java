package be.stepire.authservice.service;

import be.stepire.authservice.dto.StatusResponse;
import be.stepire.authservice.mapper.StatusMapper;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Geeft de status van de service terug. */
@Service
@RequiredArgsConstructor
public class StatusService {

  private final StatusMapper statusMapper;
  private final Clock clock;

  @Value("${spring.application.name}")
  private String serviceName;

  @Value("${stepire.version:dev}")
  private String version;

  /**
   * Bouwt de huidige status op.
   *
   * @return naam, versie en tijdstip
   */
  public StatusResponse getStatus() {
    return statusMapper.toResponse(serviceName, version, clock.instant());
  }
}
