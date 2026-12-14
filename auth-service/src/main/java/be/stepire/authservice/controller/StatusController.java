package be.stepire.authservice.controller;

import be.stepire.authservice.dto.StatusResponse;
import be.stepire.authservice.service.StatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Status-endpoint van de auth-service. Via de gateway bereikbaar als GET /auth/status. */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class StatusController {

  private final StatusService statusService;

  /**
   * Toont dat de service draait.
   *
   * @return naam, versie en tijdstip
   */
  @GetMapping("/status")
  public StatusResponse getStatus() {
    return statusService.getStatus();
  }
}
