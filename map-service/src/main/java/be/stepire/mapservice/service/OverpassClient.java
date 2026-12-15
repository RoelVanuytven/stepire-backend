package be.stepire.mapservice.service;

import be.stepire.mapservice.config.MapProperties;
import be.stepire.mapservice.dto.OverpassResponse;
import be.stepire.mapservice.exception.OverpassUnavailableException;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Vraagt de gegevens van één gemeente op bij Overpass, de zoekdienst van OpenStreetMap.
 *
 * <p>De publieke servers zijn gratis en daardoor vaak overbelast of even buiten dienst. Daarom
 * proberen we ze één voor één en controleren we elk antwoord: sommige servers geven bij een storing
 * toch status 200, maar dan met een foutpagina of zonder gegevens.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OverpassClient {

  private final RestClient overpassRestClient;
  private final MapProperties properties;

  /**
   * Haalt de grens, de deelgemeenten en alle wegen met een naam van één gemeente op.
   *
   * @param nisCode officiële code van de gemeente
   * @return het antwoord van de eerste server die bruikbare gegevens gaf
   * @throws OverpassUnavailableException als geen enkele server bruikbare gegevens gaf
   */
  public OverpassResponse fetchMunicipality(String nisCode) {
    String query = buildQuery(nisCode);
    List<String> problems = new ArrayList<>();
    for (String server : properties.overpassServers()) {
      try {
        OverpassResponse response = post(server, query);
        if (isUsable(response)) {
          log.info("Overpass: {} elementen van {}", response.elements().size(), server);
          return response;
        }
        problems.add(server + ": leeg of onvolledig antwoord" + remarkOf(response));
      } catch (RestClientException ex) {
        problems.add(server + ": " + ex.getMessage());
      }
      log.warn("Overpass-server gaf geen bruikbaar antwoord: {}", problems.getLast());
    }
    throw new OverpassUnavailableException(
        "Geen enkele Overpass-server antwoordde bruikbaar: " + String.join(" | ", problems));
  }

  /**
   * Haalt de wegen van één gemeente op die een etymologie hebben ({@code name:etymology:wikidata}
   * of {@code name:etymology}): enkel hun id en eigenschappen, geen punten. Een lege lijst is hier
   * een geldig antwoord (nog niemand vulde iets in).
   *
   * @param nisCode officiële code van de gemeente
   * @return het antwoord van de eerste server die antwoordde zonder fout
   * @throws OverpassUnavailableException als geen enkele server bruikbaar antwoordde
   */
  public OverpassResponse fetchEtymology(String nisCode) {
    String query = buildEtymologyQuery(nisCode);
    List<String> problems = new ArrayList<>();
    for (String server : properties.overpassServers()) {
      try {
        OverpassResponse response = post(server, query);
        if (response != null && response.elements() != null && response.remark() == null) {
          return response;
        }
        problems.add(server + ": onvolledig antwoord" + remarkOf(response));
      } catch (RestClientException ex) {
        problems.add(server + ": " + ex.getMessage());
      }
    }
    throw new OverpassUnavailableException(
        "Etymologie niet opgehaald: " + String.join(" | ", problems));
  }

  /**
   * Zoekopdracht voor de etymologie: wegen met een naam en een van beide sleutels.
   *
   * @param nisCode officiële code van de gemeente
   * @return de zoekopdracht
   */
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

  /**
   * De zoekopdracht in Overpass QL. Drie delen: de gemeentegrens, de deelgemeenten (niveau 9)
   * binnen de gemeente, en alle wegen met een naam. Snelwegen en wegen in aanleg laten we weg: daar
   * kan je niet wandelen.
   *
   * @param nisCode officiële code van de gemeente
   * @return de zoekopdracht
   */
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

  /** Bruikbaar = er zijn elementen en Overpass meldt niet dat de zoekopdracht afgebroken is. */
  private boolean isUsable(OverpassResponse response) {
    return response != null
        && response.elements() != null
        && !response.elements().isEmpty()
        && response.remark() == null;
  }

  private String remarkOf(OverpassResponse response) {
    return response != null && response.remark() != null ? " (" + response.remark() + ")" : "";
  }
}
