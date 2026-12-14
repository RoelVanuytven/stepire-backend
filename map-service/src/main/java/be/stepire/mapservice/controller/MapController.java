package be.stepire.mapservice.controller;

import be.stepire.mapservice.dto.MunicipalityResponse;
import be.stepire.mapservice.dto.StreetResponse;
import be.stepire.mapservice.service.MapService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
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

  /**
   * De ingeladen gemeenten met hun deelgemeenten.
   *
   * @return de gemeenten
   */
  @GetMapping("/municipalities")
  public List<MunicipalityResponse> getMunicipalities() {
    return mapService.getMunicipalities();
  }

  /**
   * De straten in het zichtbare stuk van de kaart.
   *
   * @param bbox het gebied als "minLon,minLat,maxLon,maxLat"
   * @return de straten
   */
  @GetMapping("/streets")
  public List<StreetResponse> getStreets(@RequestParam String bbox) {
    return mapService.getStreets(bbox);
  }
}
