package be.stepire.groupservice.mapper;

import be.stepire.groupservice.dto.GroupWalkParticipantResponse;
import be.stepire.groupservice.dto.GroupWalkResponse;
import be.stepire.groupservice.dto.PlayerSummary;
import be.stepire.groupservice.model.GroupWalk;
import be.stepire.groupservice.model.GroupWalkParticipant;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/** Zet een groepswandeling om naar het antwoord voor de app. */
@Component
public class GroupWalkMapper {

  /** Inhoud van de QR-code: deze link plus de code. */
  public static final String JOIN_LINK_PREFIX = "stepire://groepswandeling/";

  /**
   * Maakt het antwoord.
   *
   * @param walk de groepswandeling
   * @param endedAt einde (ook als ze vanzelf afliep), of null zolang ze loopt
   * @param participants de deelnemers
   * @param players namen en kleuren
   * @param present wie aanwezig is
   * @param playerId de vrager
   * @return het antwoord
   */
  public GroupWalkResponse toResponse(
      GroupWalk walk,
      Instant endedAt,
      List<GroupWalkParticipant> participants,
      Map<String, PlayerSummary> players,
      Set<String> present,
      String playerId) {
    List<GroupWalkParticipantResponse> people =
        participants.stream()
            .map(p -> {
              PlayerSummary player = players.get(p.getPlayerId());
              return new GroupWalkParticipantResponse(
                  player == null ? "Onbekende speler" : player.playerName(),
                  player == null ? "#8FA58C" : player.color(),
                  present.contains(p.getPlayerId()));
            })
            .toList();
    return new GroupWalkResponse(
        walk.getGroupWalkId(),
        walk.getGroup().getGroupId(),
        walk.getGroup().getName(),
        walk.getCode(),
        JOIN_LINK_PREFIX + walk.getCode(),
        walk.getStartedAt(),
        endedAt,
        walk.getHostPlayerId().equals(playerId),
        people);
  }
}
