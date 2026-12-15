package be.stepire.groupservice.service;

import be.stepire.groupservice.config.GroupProperties;
import be.stepire.groupservice.dto.GroupCount;
import be.stepire.groupservice.dto.GroupResponse;
import be.stepire.groupservice.dto.PlayerSummary;
import be.stepire.groupservice.exception.GroupNotFoundException;
import be.stepire.groupservice.mapper.GroupMapper;
import be.stepire.groupservice.model.GroupMember;
import be.stepire.groupservice.model.WalkGroup;
import be.stepire.groupservice.repository.GroupMemberRepository;
import be.stepire.groupservice.repository.WalkGroupRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Groepen opzoeken: een lijst (zoeken op naam, enkel de eigen groepen) of één groep met leden. */
@Service
@RequiredArgsConstructor
public class GroupQueryService {

  private final WalkGroupRepository groupRepository;
  private final GroupMemberRepository memberRepository;
  private final PlayerClient playerClient;
  private final GroupMapper groupMapper;
  private final GroupProperties properties;

  /**
   * Groepen op naam, hoogstens 100.
   *
   * @param playerId de vrager
   * @param query deel van de naam, of leeg voor alle groepen
   * @param mine true = enkel groepen waar de vrager lid van is
   * @return de groepen, zonder leden
   */
  @Transactional(readOnly = true)
  public List<GroupResponse> list(String playerId, String query, boolean mine) {
    String pattern = "%" + (query == null ? "" : query.trim().toLowerCase(Locale.ROOT)) + "%";
    Limit limit = Limit.of(properties.maxResults());
    List<WalkGroup> groups =
        mine
            ? groupRepository.searchMine(pattern, playerId, limit)
            : groupRepository.search(pattern, limit);
    if (groups.isEmpty()) {
      return List.of();
    }
    List<Long> ids = groups.stream().map(WalkGroup::getId).toList();
    Map<Long, Long> counts =
        memberRepository.countPerGroup(ids).stream()
            .collect(Collectors.toMap(GroupCount::groupDbId, GroupCount::count));
    Set<Long> memberOf = new HashSet<>(memberRepository.groupIdsOfMember(playerId, ids));
    Map<String, PlayerSummary> owners =
        playerClient.lookup(groups.stream().map(WalkGroup::getOwnerId).toList());
    return groups.stream()
        .map(group ->
            groupMapper.toResponse(
                group,
                owners,
                counts.getOrDefault(group.getId(), 0L),
                memberOf.contains(group.getId()),
                playerId))
        .toList();
  }

  /**
   * Eén groep met haar leden.
   *
   * @param playerId de vrager
   * @param groupId de groep
   * @return de groep
   * @throws GroupNotFoundException als ze niet bestaat
   */
  @Transactional(readOnly = true)
  public GroupResponse get(String playerId, String groupId) {
    return detail(find(groupId), playerId);
  }

  /**
   * Eén groep met haar leden (ook voor de antwoorden na aanmaken, aanpassen en aansluiten).
   *
   * @param group de groep
   * @param playerId de vrager
   * @return de groep
   */
  GroupResponse detail(WalkGroup group, String playerId) {
    List<GroupMember> members = memberRepository.findByGroupOrderByJoinedAtAsc(group);
    Map<String, PlayerSummary> players =
        playerClient.lookup(members.stream().map(GroupMember::getPlayerId).toList());
    return groupMapper.toDetail(group, members, players, playerId);
  }

  /**
   * Zoekt een groep op haar publieke sleutel.
   *
   * @param groupId de sleutel
   * @return de groep
   * @throws GroupNotFoundException als ze niet bestaat
   */
  WalkGroup find(String groupId) {
    return groupRepository.findByGroupId(groupId).orElseThrow(GroupNotFoundException::new);
  }
}
