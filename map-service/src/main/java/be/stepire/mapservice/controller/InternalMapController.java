package be.stepire.mapservice.controller;

import be.stepire.mapservice.dto.StreetResponse;
import be.stepire.mapservice.service.MapService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Interne endpoints voor andere services. De gateway stuurt {@code /api/internal/**} nooit door.
 */
@RestController
@RequestMapping("/api/internal")
@RequiredArgsConstructor
public class InternalMapController {

  private final MapService mapService;

  /**
   * De straten in een gebied met hun lijnen, zonder eigenaars (voor de score-service).
   *
   * @param bbox het gebied als "minLon,minLat,maxLon,maxLat"
   * @return de straten; header {@code X-Map-Complete: false} als er in het gebied nog een gemeente
   *     in de wachtrij staat (sinds 0.17.0)
   */
  @GetMapping("/streets")
  public ResponseEntity<List<StreetResponse>> getStreets(@RequestParam String bbox) {
    List<StreetResponse> streets = mapService.getStreetsWithoutOwners(bbox);
    return ResponseEntity.ok()
        .header(MapService.COMPLETE_HEADER, String.valueOf(mapService.isComplete(bbox)))
        .body(streets);
  }
}
