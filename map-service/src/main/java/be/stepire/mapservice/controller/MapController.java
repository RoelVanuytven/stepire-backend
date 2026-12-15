package be.stepire.mapservice.controller;

import be.stepire.mapservice.dto.LoopResponse;
import be.stepire.mapservice.dto.MunicipalityResponse;
import be.stepire.mapservice.dto.StreetResponse;
import be.stepire.mapservice.service.LoopService;
import be.stepire.mapservice.service.MapService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints van de kaart. Via de gateway bereikbaar als {@code /map/**}; de gateway laat enkel
 * verzoeken met een geldig token door.
 */
@RestController
@RequestMapping("/api/map")
@RequiredArgsConstructor
public class MapController {

  private final MapService mapService;
  private final LoopService loopService;

  /**
   * Alle gemeenten (ook die nog in de wachtrij staan) met hun deelgemeenten.
   *
   * @return de gemeenten
   */
  @GetMapping("/municipalities")
  public List<MunicipalityResponse> getMunicipalities() {
    return mapService.getMunicipalities();
  }

  /**
   * Alle straten van één gemeente, om offline te bewaren in de app.
   *
   * @param municipalityId de gemeente
   * @return de straten met hun eigenaar
   */
  @GetMapping("/municipalities/{municipalityId}/streets")
  public List<StreetResponse> getMunicipalityStreets(@PathVariable String municipalityId) {
    return mapService.getMunicipalityStreets(municipalityId);
  }

  /**
   * De straten in het zichtbare stuk van de kaart.
   *
   * @param bbox het gebied als "minLon,minLat,maxLon,maxLat"
   * @return de straten; header {@code X-Map-Complete: false} als er in het gebied nog een gemeente
   *     in de wachtrij staat (sinds 0.17.0)
   */
  @GetMapping("/streets")
  public ResponseEntity<List<StreetResponse>> getStreets(@RequestParam String bbox) {
    List<StreetResponse> streets = mapService.getStreets(bbox);
    return ResponseEntity.ok()
        .header(MapService.COMPLETE_HEADER, String.valueOf(mapService.isComplete(bbox)))
        .body(streets);
  }

  /**
   * Lussen rond een plaats (lusplanner).
   *
   * @param playerId de speler (van de gateway)
   * @param lat breedtegraad van de start
   * @param lon lengtegraad van de start
   * @param km gewenste lengte in km (0,5 tot 15, standaard 4)
   * @param minPoints minstens zoveel verwachte punten (10 tot 3000), in plaats van km
   * @return hoogstens 3 lussen, de beste eerst
   */
  @GetMapping("/loops")
  public List<LoopResponse> getLoops(
      @RequestHeader("X-Player-Id") String playerId,
      @RequestParam(required = false) Double lat,
      @RequestParam(required = false) Double lon,
      @RequestParam(required = false) Double km,
      @RequestParam(required = false) Integer minPoints) {
    return loopService.plan(playerId, lat, lon, km, minPoints);
  }
}
