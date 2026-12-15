package be.stepire.scoreservice.controller;

import be.stepire.scoreservice.dto.DeviceRequest;
import be.stepire.scoreservice.service.PushDeviceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Gsm's aan- en afmelden voor pushmeldingen. Via de gateway: {@code /notifications/devices}. */
@RestController
@RequestMapping("/api/notifications/devices")
@RequiredArgsConstructor
public class PushController {

  private final PushDeviceService pushDeviceService;

  /**
   * Meldt deze gsm aan.
   *
   * @param playerId de speler (van de gateway)
   * @param request token en platform
   */
  @PostMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void register(
      @RequestHeader("X-Player-Id") String playerId, @Valid @RequestBody DeviceRequest request) {
    pushDeviceService.register(playerId, request);
  }

  /**
   * Meldt deze gsm af (bij uitloggen).
   *
   * @param playerId de speler (van de gateway)
   * @param token het token van Firebase
   */
  @DeleteMapping("/{token}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void unregister(
      @RequestHeader("X-Player-Id") String playerId, @PathVariable String token) {
    pushDeviceService.unregister(playerId, token);
  }
}
