package be.stepire.scoreservice.service;

import be.stepire.scoreservice.dto.BadgeResponse;
import be.stepire.scoreservice.dto.ShieldStatus;
import be.stepire.scoreservice.model.PlayerStats;
import be.stepire.scoreservice.repository.StreetOwnerRepository;
import be.stepire.scoreservice.repository.StreetScoreRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * De badges van een speler, telkens berekend uit wat al bewaard is (geen aparte tabel met behaalde
 * badges): straten, eigenaarschap, tellers en het schild.
 */
@Service
@RequiredArgsConstructor
public class BadgeService {

  private final StreetScoreRepository scoreRepository;
  private final StreetOwnerRepository ownerRepository;
  private final StatsRecorder statsRecorder;
  private final DailyRulesService dailyRulesService;

  /**
   * Alle badges, behaald of niet.
   *
   * @param playerId de speler
   * @return de badges in een vaste volgorde
   */
  @Transactional(readOnly = true)
  public List<BadgeResponse> badges(String playerId) {
    PlayerStats stats = statsRecorder.of(playerId);
    ShieldStatus shield = dailyRulesService.status(playerId);
    int streets = scoreRepository.findByPlayerId(playerId).size();
    int owned = (int) ownerRepository.countByPlayerId(playerId);
    int loyal = stats.getShieldsEarned() > 0 || shield.active() ? 7 : shield.activeStreakDays();
    return List.of(
        badge("ONTDEKKER", "Ontdekker", "Wandel in 25 verschillende straten", streets, 25),
        badge("VEROVERAAR", "Veroveraar", "Wees eigenaar van 10 straten", owned, 10),
        badge(
            "STRAATKENNER",
            "Straatkenner",
            "Wandel 10 keer een straat (bijna) helemaal",
            stats.getFullStreets(),
            10),
        badge("TROUW", "Trouw", "Wees 7 dagen op rij actief", loyal, 7),
        badge("REGENRIDDER", "Regenridder", "Wandel 3 keer in de regen", stats.getRainWalks(), 3),
        badge("IJSBEER", "IJsbeer", "Wandel bij vriesweer", stats.getFrostWalks(), 1),
        badge(
            "PLOEGSPELER",
            "Ploegspeler",
            "Wandel 3 keer samen met de groepsbonus",
            stats.getGroupWalks(),
            3),
        badge("SCHATZOEKER", "Schatzoeker", "Vind 5 schatkisten", stats.getTreasures(), 5),
        badge(
            "GOUDZOEKER", "Goudzoeker", "Wandel in een gouden straat", stats.getGoldenStreets(), 1),
        badge(
            "GESCHIEDSCHRIJVER",
            "Geschiedschrijver",
            "Laat een straatverhaal goedkeuren",
            stats.getStoriesApproved() == null ? 0 : stats.getStoriesApproved(),
            1));
  }

  private static BadgeResponse badge(
      String id, String name, String description, int progress, int target) {
    return new BadgeResponse(
        id, name, description, progress >= target, Math.min(progress, target), target);
  }
}
