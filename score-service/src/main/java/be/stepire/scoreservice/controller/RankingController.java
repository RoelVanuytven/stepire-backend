package be.stepire.scoreservice.controller;

import be.stepire.scoreservice.dto.RankingEntryResponse;
import be.stepire.scoreservice.service.RankingQueryService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Rankings voor de app. De gateway zet {@code /rankings/**} om naar {@code /api/rankings/**} en zet
 * de speler in de header {@code X-Player-Id}.
 */
@RestController
@RequestMapping("/api/rankings")
@RequiredArgsConstructor
public class RankingController {

  private final RankingQueryService rankingQueryService;

  /**
   * De ranking van een straat, deelgemeente of gemeente.
   *
   * @param level {@code street}, {@code district} of {@code municipality}
   * @param areaId sleutel van het gebied
   * @param type {@code empire} (standaard) of {@code points}
   * @param q deel van een spelersnaam (optioneel)
   * @param playerId de speler (van de gateway)
   * @return de ranking, de beste eerst
   */
  @GetMapping("/{level}/{areaId}")
  public List<RankingEntryResponse> ranking(
      @PathVariable String level,
      @PathVariable String areaId,
      @RequestParam(required = false) String type,
      @RequestParam(required = false) String q,
      @RequestHeader("X-Player-Id") String playerId) {
    return rankingQueryService.ranking(level, areaId, type, q, playerId);
  }
}
