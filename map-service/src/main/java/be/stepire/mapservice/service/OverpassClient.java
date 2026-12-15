package be.stepire.mapservice.service;

import be.stepire.mapservice.config.MapProperties;
import be.stepire.mapservice.dto.OverpassResponse;
import be.stepire.mapservice.exception.OverpassUnavailableException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Vraagt gegevens op bij Overpass, de zoekdienst van OpenStreetMap.
 *
 * <p>De publieke servers zijn gratis en daardoor vaak overbelast of even buiten dienst. Daarom
 * proberen we ze één voor één en controleren we elk antwoord: sommige servers geven bij een storing
 * toch status 200, maar dan met een foutpagina of zonder gegevens.
 *
 * <p>Sinds 0.17.0 (heel België) begint elke vraag bij de volgende server in de lijst, zodat de
 * honderden vragen verdeeld worden en geen enkele server ons te veel ziet.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OverpassClient {

  private final RestClient overpassRestClient;
  private final MapProperties properties;
  private final AtomicInteger nextServer = new AtomicInteger();

  /**
   * Haalt de grens, de deelgemeenten en alle wegen met een naam van één gemeente op.
   *
   * @param nisCode officiële code van de gemeente
   * @return het antwoord van de eerste server die bruikbare gegevens gaf
   * @throws OverpassUnavailableException als geen enkele server bruikbare gegevens gaf
   */
  public OverpassResponse fetchMunicipality(String nisCode) {
    return ask(buildQuery(nisCode), this::hasElements, "Geen enkele Overpass-server antwoordde");
  }

  /**
   * Haalt de lijst van alle Belgische gemeenten op (naam, NIS-code en kader, zonder straten).
   *
   * @return het antwoord van de eerste server die bruikbare gegevens gaf
   * @throws OverpassUnavailableException als geen enkele server bruikbare gegevens gaf
   */
  public OverpassResponse fetchCatalog() {
    return ask(buildCatalogQuery(), this::hasElements, "Lijst van gemeenten niet opgehaald");
  }

  /**
   * Haalt alle wegen met een naam én etymologie van één gemeente op (enkel de eigenschappen).
   *
   * @param nisCode officiële code van de gemeente
   * @return het antwoord (mag leeg zijn: niet elke gemeente heeft etymologie)
   * @throws OverpassUnavailableException als geen enkele server een volledig antwoord gaf
   */
  public OverpassResponse fetchEtymology(String nisCode) {
    return ask(
        buildEtymologyQuery(nisCode),
        response -> response.elements() != null && response.remark() == null,
        "Etymologie niet opgehaald");
  }

  String buildEtymologyQuery(String nisCode) {
    return """
    [out:json][timeout:90];
    rel["boundary"="administrative"]["admin_level"="8"]["ref:INS"="%s"];
    map_to_area->.gebied;
    (
      way(area.gebied)["highway"]["name"]["name:etymology:wikidata"];
      way(area.gebied)["highway"]["name"]["name:etymology"];
    );
    out tags;
    """
        .formatted(nisCode);
  }

  String buildQuery(String nisCode) {
    return """
    [out:json][timeout:120];
    rel["boundary"="administrative"]["admin_level"="8"]["ref:INS"="%s"]->.gemeente;
    .gemeente out geom;
    .gemeente map_to_area->.gebied;
    rel(area.gebied)["boundary"="administrative"]["admin_level"="9"];
    out geom;
    way(area.gebied)["highway"]["name"]
      ["highway"!~"^(motorway|motorway_link|trunk|trunk_link|construction|proposed)$"];
    out geom;
    """
        .formatted(nisCode);
  }

  /** Alle gemeenten (admin_level 8 met een NIS-code) binnen België, met hun kader. */
  String buildCatalogQuery() {
    return """
    [out:json][timeout:120];
    area["ISO3166-1"="BE"]["admin_level"="2"]->.land;
    rel(area.land)["boundary"="administrative"]["admin_level"="8"]["ref:INS"];
    out tags bb;
    """;
  }

  /**
   * Stelt een vraag aan de servers, te beginnen bij de volgende in de rij, tot er een bruikbaar
   * antwoord komt.
   */
  private OverpassResponse ask(String query, Predicate<OverpassResponse> usable, String failure) {
    List<String> servers = properties.overpassServers();
    int start = Math.floorMod(nextServer.getAndIncrement(), servers.size());
    List<String> problems = new ArrayList<>();
    for (int i = 0; i < servers.size(); i++) {
      String server = servers.get((start + i) % servers.size());
      try {
        OverpassResponse response = post(server, query);
        if (response != null && usable.test(response)) {
          log.info("Overpass: {} elementen van {}", response.elements().size(), server);
          return response;
        }
        problems.add(server + ": leeg of onvolledig antwoord" + remarkOf(response));
      } catch (RestClientException ex) {
        problems.add(server + ": " + ex.getMessage());
      }
      log.warn("Overpass-server gaf geen bruikbaar antwoord: {}", problems.getLast());
    }
    throw new OverpassUnavailableException(failure + ": " + String.join(" | ", problems));
  }

  private OverpassResponse post(String server, String query) {
    MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
    form.add("data", query);
    return overpassRestClient
        .post()
        .uri(server)
        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
        .accept(MediaType.APPLICATION_JSON)
        .body(form)
        .retrieve()
        .body(OverpassResponse.class);
  }

  private boolean hasElements(OverpassResponse response) {
    return response.elements() != null
        && !response.elements().isEmpty()
        && response.remark() == null;
  }

  private String remarkOf(OverpassResponse response) {
    return response != null && response.remark() != null ? " (" + response.remark() + ")" : "";
  }
}
