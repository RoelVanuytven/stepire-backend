package be.stepire.scoreservice.service;

import be.stepire.scoreservice.dto.MapMunicipality;
import be.stepire.scoreservice.repository.StreetOwnerRepository;
import be.stepire.scoreservice.repository.StreetScoreRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Vult de provincie in bij punten en eigenaars van vóór 0.12.0 (voor de rankings per provincie).
 * Probeert het 1 minuut na de start en daarna om de 10 minuten, tot de map-service antwoordde.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProvinceBackfill {

  private final MapClient mapClient;
  private final StreetScoreRepository scoreRepository;
  private final StreetOwnerRepository ownerRepository;
  private boolean done;

  /** Eén poging. */
  @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT10M")
  @Transactional
  public void run() {
    if (done) {
      return;
    }
    List<MapMunicipality> municipalities = mapClient.municipalities();
    if (municipalities.isEmpty()) {
      return;
    }
    int rows = 0;
    for (MapMunicipality municipality : municipalities) {
      if (municipality.provinceId() == null) {
        continue;
      }
      rows +=
          scoreRepository.fillProvince(municipality.municipalityId(), municipality.provinceId());
      rows +=
          ownerRepository.fillProvince(municipality.municipalityId(), municipality.provinceId());
    }
    done = true;
    log.info("Provincie aangevuld in {} rijen", rows);
  }
}
