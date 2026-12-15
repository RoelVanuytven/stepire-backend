package be.stepire.groupservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import be.stepire.groupservice.dto.GroupRequest;
import be.stepire.groupservice.exception.GroupNameTakenException;
import be.stepire.groupservice.exception.NameNotAllowedException;
import be.stepire.groupservice.exception.NotGroupOwnerException;
import be.stepire.groupservice.exception.OwnerCannotLeaveException;
import be.stepire.groupservice.model.GroupMember;
import be.stepire.groupservice.model.WalkGroup;
import be.stepire.groupservice.repository.GroupMemberRepository;
import be.stepire.groupservice.repository.GroupWalkParticipantRepository;
import be.stepire.groupservice.repository.GroupWalkPingRepository;
import be.stepire.groupservice.repository.GroupWalkRepository;
import be.stepire.groupservice.repository.WalkGroupRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Unit tests: groepen beheren. */
@ExtendWith(MockitoExtension.class)
class GroupServiceUnitTest {

  private static final Instant NOW = Instant.parse("2026-12-15T08:00:00Z");
  private static final String OWNER = "owner-1";
  private static final String OTHER = "other-2";

  @Mock private WalkGroupRepository groupRepository;
  @Mock private GroupMemberRepository memberRepository;
  @Mock private GroupQueryService queryService;
  @Mock private GroupWalkRepository walkRepository;
  @Mock private GroupWalkParticipantRepository participantRepository;
  @Mock private GroupWalkPingRepository pingRepository;

  private GroupService service;

  @BeforeEach
  void setUp() {
    service =
        new GroupService(
            groupRepository,
            memberRepository,
            walkRepository,
            participantRepository,
            pingRepository,
            queryService,
            new GroupNameValidator(),
            Clock.fixed(NOW, ZoneOffset.UTC));
  }

  private WalkGroup group() {
    return WalkGroup.builder().id(7L).groupId("g-1").name("Chiro").ownerId(OWNER).build();
  }

  @Test
  void testCreateMakesTheCreatorOwnerAndMember() {
    // Arrange
    when(groupRepository.existsByNameIgnoreCase("Chiro zondag")).thenReturn(false);
    when(groupRepository.save(any(WalkGroup.class))).thenAnswer(call -> call.getArgument(0));

    // Act
    service.create(OWNER, new GroupRequest("  Chiro zondag ", "  "));

    // Assert
    ArgumentCaptor<WalkGroup> saved = ArgumentCaptor.forClass(WalkGroup.class);
    verify(groupRepository).save(saved.capture());
    assertEquals("Chiro zondag", saved.getValue().getName());
    assertNull(saved.getValue().getDescription());
    assertEquals(OWNER, saved.getValue().getOwnerId());
    assertEquals(NOW, saved.getValue().getCreatedAt());
    ArgumentCaptor<GroupMember> member = ArgumentCaptor.forClass(GroupMember.class);
    verify(memberRepository).save(member.capture());
    assertEquals(OWNER, member.getValue().getPlayerId());
  }

  @Test
  void testNameTakenOrNotAllowedIsRefused() {
    when(groupRepository.existsByNameIgnoreCase("Chiro")).thenReturn(true);

    assertThrows(
        GroupNameTakenException.class,
        () -> service.create(OWNER, new GroupRequest("Chiro", null)));
    assertThrows(
        NameNotAllowedException.class,
        () -> service.create(OWNER, new GroupRequest("klootzakken", null)));
    verify(groupRepository, never()).save(any());
  }

  @Test
  void testOnlyTheOwnerMayUpdateOrDelete() {
    when(queryService.find("g-1")).thenReturn(group());

    assertThrows(
        NotGroupOwnerException.class,
        () -> service.update(OTHER, "g-1", new GroupRequest("Nieuw", null)));
    assertThrows(NotGroupOwnerException.class, () -> service.delete(OTHER, "g-1"));
    verify(groupRepository, never()).delete(any());
  }

  @Test
  void testUpdateMayKeepItsOwnName() {
    WalkGroup group = group();
    when(queryService.find("g-1")).thenReturn(group);
    when(groupRepository.existsByNameIgnoreCaseAndGroupIdNot("Chiro", "g-1")).thenReturn(false);
    when(groupRepository.save(group)).thenReturn(group);

    service.update(OWNER, "g-1", new GroupRequest("Chiro", "Elke zondag om 10 u"));

    assertEquals("Elke zondag om 10 u", group.getDescription());
  }

  @Test
  void testDeleteRemovesMembersFirst() {
    WalkGroup group = group();
    when(queryService.find("g-1")).thenReturn(group);

    service.delete(OWNER, "g-1");

    verify(memberRepository).deleteByGroup(group);
    verify(groupRepository).delete(group);
  }

  @Test
  void testJoinTwiceAddsOnlyOneMembership() {
    WalkGroup group = group();
    when(queryService.find("g-1")).thenReturn(group);
    when(memberRepository.findByGroupAndPlayerId(group, OTHER))
        .thenReturn(Optional.of(GroupMember.builder().playerId(OTHER).build()));

    service.join(OTHER, "g-1");

    verify(memberRepository, never()).save(any());
  }

  @Test
  void testOwnerCannotLeave() {
    when(queryService.find("g-1")).thenReturn(group());

    assertThrows(OwnerCannotLeaveException.class, () -> service.leave(OWNER, "g-1"));
  }

  @Test
  void testDeleteAllOfPlayerRemovesHisGroupsAndMemberships() {
    WalkGroup group = group();
    when(groupRepository.findByOwnerId(OWNER)).thenReturn(List.of(group));

    service.deleteAllOf(OWNER);

    verify(memberRepository).deleteByGroup(group);
    verify(groupRepository).delete(group);
    verify(memberRepository).deleteByPlayerId(OWNER);
  }
}
