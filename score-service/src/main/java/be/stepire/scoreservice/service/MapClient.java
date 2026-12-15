package be.stepire.scoreservice.service;

import be.stepire.scoreservice.dto.MapJubilee;
import be.stepire.scoreservice.dto.MapMunicipality;
import be.stepire.scoreservice.dto.MapStreet;
import be.stepire.scoreservice.dto.TrackSegment;
import be.stepire.scoreservice.exception.MapNotReadyException;
import be.stepire.scoreservice.exception.MapUnavailableException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Haalt de straten rond een wandeling op bij de map-service (intern endpoint, zonder eigenaars).
 *
 * <p>De map-service geeft hoogstens een gebied van 0,10 op 0,065 graden. Een lange wandeling vragen
 * we daarom in stukken op.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MapClient {

  /** Extra rand rond het spoor (ongeveer 40 m), zodat straten aan de rand meedoen. */
  /** Header van de map-service: {@code false} = er wacht nog een gemeente in het gebied. */
  static final String COMPLETE_HEADER = "X-Map-Complete";

  static final double MARGIN = 0.0005;

  /** Grootste stuk per verzoek, net onder de grens van de map-service. */
  static final double MAX_LON_SPAN = 0.09;

  /** Grootste stuk per verzoek (hoogte). */
  static final double MAX_LAT_SPAN = 0.06;

  private final RestClient mapRestClient;

  /**
   * De straten rond de stukken spoor.
   *
   * @param segments de stukken die meetellen (minstens één)
   * @return de straten, elk één keer
   * @throws MapUnavailableException als de map-service niet antwoordt
   * @throws MapNotReadyException als de kaart van het gebied nog niet volledig is (0.17.0)
   */
  public List<MapStreet> streetsAround(List<TrackSegment> segments) {
    double minLon = Double.MAX_VALUE;
    double minLat = Double.MAX_VALUE;
    double maxLon = -Double.MAX_VALUE;
    double maxLat = -Double.MAX_VALUE;
    for (TrackSegment segment : segments) {
      for (var p : List.of(segment.from(), segment.to())) {
        minLon = Math.min(minLon, p.lon());
        minLat = Math.min(minLat, p.lat());
        maxLon = Math.max(maxLon, p.lon());
        maxLat = Math.max(maxLat, p.lat());
      }
    }
    return collect(minLon - MARGIN, minLat - MARGIN, maxLon + MARGIN, maxLat + MARGIN, true);
  }

  /**
   * Alle straten in een rechthoek (in stukken die de map-service aanvaardt).
   *
   * @param minLon west
   * @param minLat zuid
   * @param maxLon oost
   * @param maxLat noord
   * @return de straten, elk één keer
   * @throws MapUnavailableException als de map-service niet antwoordt
   */
  public List<MapStreet> streetsIn(double minLon, double minLat, double maxLon, double maxLat) {
    return collect(minLon, minLat, maxLon, maxLat, false);
  }

  /**
   * Haalt de straten per vak op en voegt ze samen.
   *
   * @param mustBeComplete true = fout als een vak nog niet volledig is (voor het scoren)
   */
  private List<MapStreet> collect(
      double minLon, double minLat, double maxLon, double maxLat, boolean mustBeComplete) {
    Map<String, MapStreet> streets = new LinkedHashMap<>();
    for (String bbox : tiles(minLon, minLat, maxLon, maxLat)) {
      ResponseEntity<MapStreet[]> answer = fetch(bbox);
      if (mustBeComplete && "false".equals(answer.getHeaders().getFirst(COMPLETE_HEADER))) {
        log.info("Kaart van {} nog niet volledig: punten later", bbox);
        throw new MapNotReadyException();
      }
      MapStreet[] result = answer.getBody();
      for (MapStreet street : result == null ? new MapStreet[0] : result) {
        streets.putIfAbsent(street.streetId(), street);
      }
    }
    return new ArrayList<>(streets.values());
  }

  /** Deelt een rechthoek op in stukken die de map-service aanvaardt. */
  List<String> tiles(double minLon, double minLat, double maxLon, double maxLat) {
    List<String> tiles = new ArrayList<>();
    for (double lon = minLon; lon < maxLon; lon += MAX_LON_SPAN) {
      for (double lat = minLat; lat < maxLat; lat += MAX_LAT_SPAN) {
        tiles.add(
            String.format(
                Locale.ROOT,
                "%.5f,%.5f,%.5f,%.5f",
                lon,
                lat,
                Math.min(lon + MAX_LON_SPAN, maxLon),
                Math.min(lat + MAX_LAT_SPAN, maxLat)));
      }
    }
    return tiles;
  }

  private ResponseEntity<MapStreet[]> fetch(String bbox) {
    try {
      return mapRestClient
          .get()
          .uri("/api/internal/streets?bbox={bbox}", bbox)
          .retrieve()
          .toEntity(MapStreet[].class);
    } catch (RestClientException ex) {
      log.warn("Straten ophalen mislukt voor {}: {}", bbox, ex.getMessage());
      throw new MapUnavailableException();
    }
  }

  /**
   * Straten met een rond jubileum op een dag (x5).
   *
   * @param day de dag
   * @return de straten, of leeg als de map-service niet antwoordt
   */
  public List<MapJubilee> jubilees(LocalDate day) {
    try {
      MapJubilee[] result =
          mapRestClient
              .get()
              .uri("/api/internal/stories/jubilees?date={date}", day.toString())
              .retrieve()
              .body(MapJubilee[].class);
      return result == null ? List.of() : Arrays.asList(result);
    } catch (RestClientException ex) {
      log.warn("Jubilea ophalen mislukt: {}", ex.getMessage());
      return List.of();
    }
  }

  /**
   * De ingeladen gemeenten met hun provincie.
   *
   * @return de gemeenten, of leeg als de map-service niet antwoordt
   */
  public List<MapMunicipality> municipalities() {
    try {
      MapMunicipality[] result =
          mapRestClient
              .get()
              .uri("/api/map/municipalities")
              .retrieve()
              .body(MapMunicipality[].class);
      return result == null ? List.of() : Arrays.asList(result);
    } catch (RestClientException ex) {
      log.warn("Gemeenten ophalen mislukt: {}", ex.getMessage());
      return List.of();
    }
  }
}
