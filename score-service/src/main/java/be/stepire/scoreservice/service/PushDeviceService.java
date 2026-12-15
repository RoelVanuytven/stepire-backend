package be.stepire.scoreservice.service;

import be.stepire.scoreservice.dto.DeviceRequest;
import be.stepire.scoreservice.model.PushDevice;
import be.stepire.scoreservice.repository.PushDeviceRepository;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Aan- en afmelden van gsm's voor pushmeldingen. */
@Service
@RequiredArgsConstructor
public class PushDeviceService {

  private final PushDeviceRepository deviceRepository;
  private final Clock clock;

  /**
   * Meldt een gsm aan. Stond het token bij een andere speler (iemand anders logde in op dezelfde
   * gsm), dan verhuist het.
   *
   * @param playerId de speler
   * @param request token en platform
   */
  @Transactional
  public void register(String playerId, DeviceRequest request) {
    PushDevice device =
        deviceRepository
            .findByToken(request.token())
            .orElseGet(() -> PushDevice.builder().token(request.token()).build());
    device.setPlayerId(playerId);
    device.setPlatform(request.platform());
    device.setLastSeenAt(clock.instant());
    deviceRepository.save(device);
  }

  /**
   * Meldt een gsm af (uitloggen).
   *
   * @param playerId de speler
   * @param token het token
   */
  public void unregister(String playerId, String token) {
    deviceRepository.deleteByPlayerIdAndToken(playerId, token);
  }
}
