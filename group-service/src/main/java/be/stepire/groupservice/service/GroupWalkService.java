package be.stepire.groupservice.service;

import be.stepire.groupservice.config.GroupWalkRules;
import be.stepire.groupservice.dto.GroupWalkResponse;
import be.stepire.groupservice.dto.PingRequest;
import be.stepire.groupservice.dto.PlayerPosition;
import be.stepire.groupservice.dto.PlayerSummary;
import be.stepire.groupservice.dto.PresenceResponse;
import be.stepire.groupservice.exception.GroupWalkNotFoundException;
import be.stepire.groupservice.exception.NotGroupMemberException;
import be.stepire.groupservice.exception.NotGroupWalkHostException;
import be.stepire.groupservice.mapper.GroupWalkMapper;
import be.stepire.groupservice.model.GroupMember;
import be.stepire.groupservice.model.GroupWalk;
import be.stepire.groupservice.model.GroupWalkParticipant;
import be.stepire.groupservice.model.GroupWalkPing;
import be.stepire.groupservice.model.WalkGroup;
import be.stepire.groupservice.repository.GroupMemberRepository;
import be.stepire.groupservice.repository.GroupWalkParticipantRepository;
import be.stepire.groupservice.repository.GroupWalkPingRepository;
import be.stepire.groupservice.repository.GroupWalkRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Groepswandelingen: starten (leden), meedoen met de code (wordt ook lid), plaatsen om de minuut,
 * afsluiten en de aanwezigheid voor de groepsbonus.
 */
@Service
@RequiredArgsConstructor
public class GroupWalkService {

  private final GroupWalkRepository walkRepository;
  private final GroupWalkParticipantRepository participantRepository;
  private final GroupWalkPingRepository pingRepository;
  private final GroupMemberRepository memberRepository;
  private final GroupQueryService queryService;
  private final PresenceCalculator presenceCalculator;
  private final PlayerClient playerClient;
  private final GroupWalkCodeGenerator codeGenerator;
  private final GroupWalkMapper walkMapper;
  private final GroupWalkRules rules;
  private final Clock clock;

  /**
   * Start een groepswandeling, of geeft de lopende terug.
   *
   * @param playerId wie start (moet lid zijn)
   * @param groupId de groep
   * @return de groepswandeling
   */
  @Transactional
  public GroupWalkResponse start(String playerId, String groupId) {
    WalkGroup group = queryService.find(groupId);
    if (memberRepository.findByGroupAndPlayerId(group, playerId).isEmpty()) {
      throw new NotGroupMemberException();
    }
    GroupWalk walk =
        walkRepository
            .findFirstByGroupAndEndedAtIsNullAndStartedAtAfterOrderByStartedAtDesc(
                group, openSince())
            .orElseGet(() -> walkRepository.save(newWalk(group, playerId)));
    addParticipant(walk, playerId);
    return toResponse(walk, playerId);
  }

  /**
   * "Ik wandel mee": doet mee met de code en wordt lid van de groep.
   *
   * @param playerId de speler
   * @param code de code (hoofdletters maken niet uit)
   * @return de groepswandeling
   */
  @Transactional
  public GroupWalkResponse join(String playerId, String code) {
    GroupWalk walk =
        walkRepository
            .findFirstByCodeAndEndedAtIsNullAndStartedAtAfterOrderByStartedAtDesc(
                code.trim().toUpperCase(Locale.ROOT), openSince())
            .orElseThrow(GroupWalkNotFoundException::new);
    if (memberRepository.findByGroupAndPlayerId(walk.getGroup(), playerId).isEmpty()) {
      memberRepository.save(
          GroupMember.builder()
              .group(walk.getGroup())
              .playerId(playerId)
              .joinedAt(clock.instant())
              .build());
    }
    addParticipant(walk, playerId);
    return toResponse(walk, playerId);
  }

  /**
   * Eén groepswandeling.
   *
   * @param playerId de vrager
   * @param groupWalkId de sleutel
   * @return de groepswandeling
   */
  @Transactional(readOnly = true)
  public GroupWalkResponse get(String playerId, String groupWalkId) {
    return toResponse(find(groupWalkId), playerId);
  }

  /**
   * Bewaart de plaats van een deelnemer voor deze minuut.
   *
   * @param playerId de deelnemer
   * @param groupWalkId de groepswandeling (moet lopen)
   * @param request de plaats
   */
  @Transactional
  public void ping(String playerId, String groupWalkId, PingRequest request) {
    GroupWalk walk = find(groupWalkId);
    if (!isOpen(walk) || !participantRepository.existsByGroupWalkAndPlayerId(walk, playerId)) {
      throw new GroupWalkNotFoundException();
    }
    Instant minute = clock.instant().truncatedTo(ChronoUnit.MINUTES);
    GroupWalkPing ping =
        pingRepository
            .findByGroupWalkAndPlayerIdAndMinute(walk, playerId, minute)
            .orElseGet(() ->
                GroupWalkPing.builder().groupWalk(walk).playerId(playerId).minute(minute).build());
    ping.setLat(request.lat());
    ping.setLon(request.lon());
    pingRepository.save(ping);
  }

  /**
   * Sluit een groepswandeling af (enkel wie ze startte).
   *
   * @param playerId de speler
   * @param groupWalkId de groepswandeling
   */
  @Transactional
  public void end(String playerId, String groupWalkId) {
    GroupWalk walk = find(groupWalkId);
    if (!walk.getHostPlayerId().equals(playerId)) {
      throw new NotGroupWalkHostException();
    }
    if (walk.getEndedAt() == null) {
      walk.setEndedAt(clock.instant());
      walkRepository.save(walk);
    }
  }

  /**
   * Aanwezigheid en groepsbonus van een speler (walk-service, bij het bewaren).
   *
   * @param groupWalkId de groepswandeling
   * @param playerId de speler
   * @return aantal aanwezigen en de bonus; 1 en x1 als hij niet meedeed
   */
  @Transactional(readOnly = true)
  public PresenceResponse presence(String groupWalkId, String playerId) {
    GroupWalk walk = walkRepository.findByGroupWalkId(groupWalkId).orElse(null);
    if (walk == null || !participantRepository.existsByGroupWalkAndPlayerId(walk, playerId)) {
      return new PresenceResponse(1, 1.0);
    }
    Set<String> companions = presenceCalculator.companionsOf(playerId, positions(walk));
    int count = companions.isEmpty() ? 1 : companions.size() + 1;
    return new PresenceResponse(count, rules.bonusFor(count));
  }

  private GroupWalk find(String groupWalkId) {
    return walkRepository
        .findByGroupWalkId(groupWalkId)
        .orElseThrow(GroupWalkNotFoundException::new);
  }

  private boolean isOpen(GroupWalk walk) {
    return walk.getEndedAt() == null && walk.getStartedAt().isAfter(openSince());
  }

  private Instant openSince() {
    return clock.instant().minus(rules.maxDuration());
  }

  private GroupWalk newWalk(WalkGroup group, String playerId) {
    return GroupWalk.builder()
        .groupWalkId(UUID.randomUUID().toString())
        .group(group)
        .hostPlayerId(playerId)
        .code(
            codeGenerator.newCode(code ->
                walkRepository
                    .findFirstByCodeAndEndedAtIsNullAndStartedAtAfterOrderByStartedAtDesc(
                        code, openSince())
                    .isPresent()))
        .startedAt(clock.instant())
        .build();
  }

  private void addParticipant(GroupWalk walk, String playerId) {
    if (!participantRepository.existsByGroupWalkAndPlayerId(walk, playerId)) {
      participantRepository.save(
          GroupWalkParticipant.builder()
              .groupWalk(walk)
              .playerId(playerId)
              .joinedAt(clock.instant())
              .build());
    }
  }

  private List<PlayerPosition> positions(GroupWalk walk) {
    return pingRepository.findByGroupWalk(walk).stream()
        .map(p -> new PlayerPosition(p.getPlayerId(), p.getMinute(), p.getLat(), p.getLon()))
        .toList();
  }

  private GroupWalkResponse toResponse(GroupWalk walk, String playerId) {
    List<GroupWalkParticipant> participants =
        participantRepository.findByGroupWalkOrderByJoinedAtAsc(walk);
    Map<String, PlayerSummary> players =
        playerClient.lookup(participants.stream().map(GroupWalkParticipant::getPlayerId).toList());
    Instant endedAt =
        walk.getEndedAt() != null || isOpen(walk)
            ? walk.getEndedAt()
            : walk.getStartedAt().plus(rules.maxDuration());
    return walkMapper.toResponse(
        walk,
        endedAt,
        participants,
        players,
        presenceCalculator.presentPlayers(positions(walk)),
        playerId);
  }
}
