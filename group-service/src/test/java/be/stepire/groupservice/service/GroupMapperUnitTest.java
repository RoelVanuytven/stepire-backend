package be.stepire.groupservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import be.stepire.groupservice.dto.GroupResponse;
import be.stepire.groupservice.dto.PlayerSummary;
import be.stepire.groupservice.mapper.GroupMapper;
import be.stepire.groupservice.model.GroupMember;
import be.stepire.groupservice.model.WalkGroup;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Unit tests: groepen omzetten voor de app. */
class GroupMapperUnitTest {

  private final GroupMapper mapper = new GroupMapper();
  private final WalkGroup group =
      WalkGroup.builder().groupId("g-1").name("Chiro").ownerId("o").build();

  @Test
  void testDetailPutsTheOwnerFirstAndKnowsMe() {
    List<GroupMember> members =
        List.of(
            GroupMember.builder().playerId("a").build(),
            GroupMember.builder().playerId("o").build());
    Map<String, PlayerSummary> players =
        Map.of(
            "a", new PlayerSummary("a", "Aster", "#C4552D"),
            "o", new PlayerSummary("o", "Olaf", "#8A6A88"));

    GroupResponse response = mapper.toDetail(group, members, players, "a");

    assertEquals("Olaf", response.ownerName());
    assertEquals(2, response.memberCount());
    assertTrue(response.isMember());
    assertFalse(response.isOwner());
    assertEquals("Olaf", response.members().getFirst().playerName());
    assertTrue(response.members().getFirst().isOwner());
  }

  @Test
  void testListHasNoMembersAndUnknownOwnerGetsAPlaceholder() {
    GroupResponse response = mapper.toResponse(group, Map.of(), 3, false, "x");

    assertNull(response.members());
    assertEquals("Onbekende speler", response.ownerName());
    assertEquals(3, response.memberCount());
  }
}
