package be.stepire.scoreservice.service;

import be.stepire.scoreservice.config.RankingProperties;
import be.stepire.scoreservice.dto.PlayerSummary;
import be.stepire.scoreservice.dto.RankedPlayer;
import be.stepire.scoreservice.dto.RankingArea;
import be.stepire.scoreservice.dto.RankingEntryResponse;
import be.stepire.scoreservice.dto.RankingLevel;
import be.stepire.scoreservice.dto.RankingType;
import be.stepire.scoreservice.exception.InvalidRankingException;
import be.stepire.scoreservice.repository.RankingRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Geeft de ranking van een straat, deelgemeente of gemeente.
 *
 * <ol>
 *   <li>Niveau en type controleren ({@code INVALID_RANKING}).
 *   <li>Staat de ranking niet (meer) in Redis, dan eerst opbouwen uit MySQL.
 *   <li>Rijk en punten lezen uit Redis en samenzetten ({@link RankingOrder}).
 *   <li>Namen en kleuren opvragen bij de auth-service (onbekend = "Onbekende speler"), zoeken op
 *       naam, hoogstens 100 lijnen.
 * </ol>
 */
@Service
@RequiredArgsConstructor
public class RankingQueryService {

  /** Naam voor een speler die de auth-service niet kent. */
  static final String UNKNOWN_NAME = "Onbekende speler";

  /** Kleur voor een speler die de auth-service niet kent (salie). */
  static final String UNKNOWN_COLOR = "#8FA58C";

  private final RankingRepository rankingRepository;
  private final RankingIndexer rankingIndexer;
  private final RankingOrder rankingOrder;
  private final PlayerClient playerClient;
  private final RankingProperties properties;

  /**
   * De ranking van een gebied.
   *
   * @param levelPath {@code street}, {@code district} of {@code municipality}
   * @param areaId sleutel van het gebied
   * @param typePath {@code empire} (standaard) of {@code points}
   * @param query deel van een spelersnaam, of null
   * @param playerId de speler die vraagt (voor {@code isMe})
   * @return de lijnen van de ranking, de beste eerst
   */
  public List<RankingEntryResponse> ranking(
      String levelPath, String areaId, String typePath, String query, String playerId) {
    RankingLevel level = RankingLevel.fromPath(levelPath).orElseThrow(InvalidRankingException::new);
    RankingType type = RankingType.fromPath(typePath).orElseThrow(InvalidRankingException::new);
    RankingArea area = new RankingArea(level, areaId);
    if (!rankingRepository.exists(area.key(RankingType.POINTS))) {
      rankingIndexer.refresh(area);
    }
    List<RankedPlayer> players =
        rankingOrder.order(
            type,
            rankingRepository.readDescending(area.key(RankingType.EMPIRE)),
            rankingRepository.readDescending(area.key(RankingType.POINTS)));
    Optional<String> titleHolder = rankingOrder.titleHolder(players);
    Map<String, PlayerSummary> names =
        playerClient.lookup(players.stream().map(RankedPlayer::playerId).toList());
    String search = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
    List<RankingEntryResponse> result = new ArrayList<>();
    int rank = 0;
    for (RankedPlayer player : players) {
      PlayerSummary summary = names.getOrDefault(player.playerId(), unknown(player.playerId()));
      rank++;
      if (result.size() < properties.maxEntries() && matches(summary, search)) {
        boolean hasTitle = titleHolder.filter(player.playerId()::equals).isPresent();
        result.add(toEntry(rank, player, summary, hasTitle ? level.title() : null, playerId));
      }
    }
    return result;
  }

  /**
   * Een speler die de auth-service (nu) niet kent, bv. omdat die even niet antwoordt. Hij blijft in
   * de ranking staan, zodat de plaatsen kloppen.
   */
  private PlayerSummary unknown(String playerId) {
    return new PlayerSummary(playerId, UNKNOWN_NAME, UNKNOWN_COLOR);
  }

  private boolean matches(PlayerSummary summary, String search) {
    return search.isEmpty()
        || (summary.playerName() != null
            && summary.playerName().toLowerCase(Locale.ROOT).contains(search));
  }

  private RankingEntryResponse toEntry(
      int rank, RankedPlayer player, PlayerSummary summary, String title, String me) {
    return new RankingEntryResponse(
        rank,
        summary.playerName(),
        summary.color(),
        player.empireMeters(),
        player.points(),
        title,
        player.playerId().equals(me));
  }
}
