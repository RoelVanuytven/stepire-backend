package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.OwnerInfo;
import be.stepire.mapservice.dto.OwnersRequest;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Vraagt de eigenaars van straten op bij de score-service. Lukt dat niet, dan geven we een lege
 * lijst: de kaart werkt dan nog, alleen zonder kleuren.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OwnerClient {

  private final RestClient scoreRestClient;

  /**
   * De eigenaars van straten.
   *
   * @param streetIds de straten
   * @return eigenaar per streetId; vrije straten ontbreken
   */
  public Map<String, OwnerInfo> owners(List<String> streetIds) {
    if (streetIds.isEmpty()) {
      return Map.of();
    }
    try {
      OwnerInfo[] owners =
          scoreRestClient
              .post()
              .uri("/api/internal/owners")
              .contentType(MediaType.APPLICATION_JSON)
              .body(new OwnersRequest(streetIds))
              .retrieve()
              .body(OwnerInfo[].class);
      if (owners == null) {
        return Map.of();
      }
      return Arrays.stream(owners)
          .collect(Collectors.toMap(OwnerInfo::streetId, Function.identity(), (a, b) -> a));
    } catch (RestClientException ex) {
      log.warn("Eigenaars niet beschikbaar: {}", ex.getMessage());
      return Map.of();
    }
  }

  /**
   * Welke van deze straten de speler al eens wandelde (dan zijn ze niet meer nieuw voor hem).
   *
   * @param playerId de speler
   * @param streetIds de straten
   * @return de straten waar hij al punten haalde; alles bij een fout (dan beloven we geen x2)
   */
  public Set<String> knownStreets(String playerId, List<String> streetIds) {
    if (streetIds.isEmpty()) {
      return Set.of();
    }
    try {
      String[] known =
          scoreRestClient
              .post()
              .uri("/api/internal/players/{playerId}/known-streets", playerId)
              .contentType(MediaType.APPLICATION_JSON)
              .body(new OwnersRequest(streetIds))
              .retrieve()
              .body(String[].class);
      return known == null ? Set.of() : Set.of(known);
    } catch (RestClientException ex) {
      log.warn("Gekende straten niet beschikbaar: {}", ex.getMessage());
      return Set.copyOf(streetIds);
    }
  }
}
