package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.GeoBounds;
import be.stepire.mapservice.model.Municipality;
import be.stepire.mapservice.repository.MunicipalityRepository;
import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Zegt of de kaart van een gebied volledig is (sinds 0.17.0).
 *
 * <p>Zolang een gemeente in de wachtrij staat, ontbreken haar straten. Een wandeling daar zou 0
 * punten krijgen; daarom vraagt de score-service eerst of het gebied volledig is en wacht ze anders
 * (de wandeling blijft PENDING). Elke vraag over een onvolledig gebied zet de ontbrekende gemeenten
 * vooraan in de rij: waar gespeeld wordt, komt de kaart het eerst.
 *
 * <p>Zolang de lijst van België er nog niet is (de eerste minuut na de eerste start), weten we niet
 * welke gemeenten ontbreken: dan is het antwoord voorzichtig "niet volledig".
 */
@Service
@RequiredArgsConstructor
public class MapCoverage {

  private final MunicipalityRepository repository;
  private final MunicipalityCatalog catalog;
  private final Clock clock;

  /**
   * Zijn alle straten in dit gebied ingeladen?
   *
   * @param area het gebied
   * @return true als geen enkele gemeente in het gebied nog wacht
   */
  public boolean isComplete(GeoBounds area) {
    if (!catalog.isReady()) {
      return false;
    }
    List<Municipality> waiting =
        repository.findWaitingInBounds(area.minLon(), area.minLat(), area.maxLon(), area.maxLat());
    if (waiting.isEmpty()) {
      return true;
    }
    List<String> notYetRequested =
        waiting.stream().filter(m -> m.getRequestedAt() == null).map(Municipality::getId).toList();
    if (!notYetRequested.isEmpty()) {
      repository.markRequested(notYetRequested, clock.instant());
    }
    return false;
  }
}
