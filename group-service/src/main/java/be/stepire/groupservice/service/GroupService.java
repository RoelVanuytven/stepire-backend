package be.stepire.groupservice.service;

import be.stepire.groupservice.dto.GroupRequest;
import be.stepire.groupservice.dto.GroupResponse;
import be.stepire.groupservice.exception.GroupNameTakenException;
import be.stepire.groupservice.exception.NotGroupOwnerException;
import be.stepire.groupservice.exception.OwnerCannotLeaveException;
import be.stepire.groupservice.model.GroupMember;
import be.stepire.groupservice.model.GroupWalk;
import be.stepire.groupservice.model.WalkGroup;
import be.stepire.groupservice.repository.GroupMemberRepository;
import be.stepire.groupservice.repository.GroupWalkParticipantRepository;
import be.stepire.groupservice.repository.GroupWalkPingRepository;
import be.stepire.groupservice.repository.GroupWalkRepository;
import be.stepire.groupservice.repository.WalkGroupRepository;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Groepen beheren: aanmaken, aanpassen, verwijderen, aansluiten en verlaten.
 *
 * <ul>
 *   <li>Wie een groep aanmaakt, is eigenaar en meteen lid.
 *   <li>Enkel de eigenaar mag de groep aanpassen of verwijderen ({@code NOT_GROUP_OWNER}).
 *   <li>Namen zijn uniek ({@code GROUP_NAME_TAKEN}) en zonder scheldwoorden ({@code
 *       NAME_NOT_ALLOWED}).
 *   <li>Aansluiten of verlaten als je al lid of geen lid bent, is geen fout.
 *   <li>De eigenaar kan niet vertrekken ({@code OWNER_CANNOT_LEAVE}): enkel verwijderen.
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class GroupService {

  private final WalkGroupRepository groupRepository;
  private final GroupMemberRepository memberRepository;
  private final GroupWalkRepository walkRepository;
  private final GroupWalkParticipantRepository participantRepository;
  private final GroupWalkPingRepository pingRepository;
  private final GroupQueryService queryService;
  private final GroupNameValidator nameValidator;
  private final Clock clock;

  /**
   * Maakt een groep aan; de maker wordt eigenaar en lid.
   *
   * @param playerId de maker
   * @param request naam en uitleg
   * @return de nieuwe groep met haar leden
   */
  @Transactional
  public GroupResponse create(String playerId, GroupRequest request) {
    String name = checkName(request.name(), null);
    WalkGroup group =
        groupRepository.save(
            WalkGroup.builder()
                .groupId(UUID.randomUUID().toString())
                .name(name)
                .description(clean(request.description()))
                .ownerId(playerId)
                .createdAt(clock.instant())
                .build());
    addMember(group, playerId);
    return queryService.detail(group, playerId);
  }

  /**
   * Past naam en uitleg aan (enkel de eigenaar).
   *
   * @param playerId de vrager
   * @param groupId de groep
   * @param request nieuwe naam en uitleg
   * @return de aangepaste groep
   */
  @Transactional
  public GroupResponse update(String playerId, String groupId, GroupRequest request) {
    WalkGroup group = ownedGroup(playerId, groupId);
    group.setName(checkName(request.name(), groupId));
    group.setDescription(clean(request.description()));
    return queryService.detail(groupRepository.save(group), playerId);
  }

  /**
   * Verwijdert een groep met al haar lidmaatschappen (enkel de eigenaar).
   *
   * @param playerId de vrager
   * @param groupId de groep
   */
  @Transactional
  public void delete(String playerId, String groupId) {
    WalkGroup group = ownedGroup(playerId, groupId);
    deleteGroupWalks(group);
    memberRepository.deleteByGroup(group);
    groupRepository.delete(group);
  }

  /**
   * Sluit aan bij een groep. Al lid? Dan verandert er niets.
   *
   * @param playerId de speler
   * @param groupId de groep
   * @return de groep met de speler als lid
   */
  @Transactional
  public GroupResponse join(String playerId, String groupId) {
    WalkGroup group = queryService.find(groupId);
    if (memberRepository.findByGroupAndPlayerId(group, playerId).isEmpty()) {
      addMember(group, playerId);
    }
    return queryService.detail(group, playerId);
  }

  /**
   * Verlaat een groep. Geen lid? Dan verandert er niets.
   *
   * @param playerId de speler
   * @param groupId de groep
   */
  @Transactional
  public void leave(String playerId, String groupId) {
    WalkGroup group = queryService.find(groupId);
    if (group.getOwnerId().equals(playerId)) {
      throw new OwnerCannotLeaveException();
    }
    memberRepository.findByGroupAndPlayerId(group, playerId).ifPresent(memberRepository::delete);
  }

  /**
   * Wist alles van een speler (zijn account is verwijderd): zijn eigen groepen en al zijn
   * lidmaatschappen.
   *
   * @param playerId de speler
   */
  @Transactional
  public void deleteAllOf(String playerId) {
    pingRepository.deleteByPlayerId(playerId);
    participantRepository.deleteByPlayerId(playerId);
    for (WalkGroup group : groupRepository.findByOwnerId(playerId)) {
      deleteGroupWalks(group);
      memberRepository.deleteByGroup(group);
      groupRepository.delete(group);
    }
    memberRepository.deleteByPlayerId(playerId);
  }

  private void deleteGroupWalks(WalkGroup group) {
    List<GroupWalk> walks = walkRepository.findByGroup(group);
    if (!walks.isEmpty()) {
      pingRepository.deleteByGroupWalkIn(walks);
      participantRepository.deleteByGroupWalkIn(walks);
      walkRepository.deleteByGroup(group);
    }
  }

  private WalkGroup ownedGroup(String playerId, String groupId) {
    WalkGroup group = queryService.find(groupId);
    if (!group.getOwnerId().equals(playerId)) {
      throw new NotGroupOwnerException();
    }
    return group;
  }

  private String checkName(String rawName, String ownGroupId) {
    String name = rawName.trim();
    nameValidator.validate(name);
    boolean taken =
        ownGroupId == null
            ? groupRepository.existsByNameIgnoreCase(name)
            : groupRepository.existsByNameIgnoreCaseAndGroupIdNot(name, ownGroupId);
    if (taken) {
      throw new GroupNameTakenException();
    }
    return name;
  }

  private void addMember(WalkGroup group, String playerId) {
    memberRepository.save(
        GroupMember.builder().group(group).playerId(playerId).joinedAt(clock.instant()).build());
  }

  private String clean(String text) {
    return text == null || text.isBlank() ? null : text.trim();
  }
}
