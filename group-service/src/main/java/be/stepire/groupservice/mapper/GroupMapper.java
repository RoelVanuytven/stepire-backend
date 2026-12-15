package be.stepire.groupservice.mapper;

import be.stepire.groupservice.dto.GroupMemberResponse;
import be.stepire.groupservice.dto.GroupResponse;
import be.stepire.groupservice.dto.PlayerSummary;
import be.stepire.groupservice.model.GroupMember;
import be.stepire.groupservice.model.WalkGroup;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Zet groepen en leden om naar wat de app krijgt. */
@Component
public class GroupMapper {

  /** Naam als de auth-service een speler niet (meer) kent. */
  static final String UNKNOWN = "Onbekende speler";

  /** Kleur als de auth-service een speler niet (meer) kent. */
  static final String UNKNOWN_COLOR = "#8FA58C";

  /**
   * Een groep in een lijst (zonder leden).
   *
   * @param group de groep
   * @param players namen en kleuren van de spelers
   * @param memberCount aantal leden
   * @param isMember of de vrager lid is
   * @param me de vrager
   * @return de groep voor de app
   */
  public GroupResponse toResponse(
      WalkGroup group,
      Map<String, PlayerSummary> players,
      long memberCount,
      boolean isMember,
      String me) {
    return response(group, players, memberCount, isMember, me, null);
  }

  /**
   * Eén groep met haar leden.
   *
   * @param group de groep
   * @param members de leden
   * @param players namen en kleuren van de leden
   * @param me de vrager
   * @return de groep voor de app, met de eigenaar als eerste lid
   */
  public GroupResponse toDetail(
      WalkGroup group, List<GroupMember> members, Map<String, PlayerSummary> players, String me) {
    boolean isMember = members.stream().anyMatch(member -> member.getPlayerId().equals(me));
    List<GroupMemberResponse> memberResponses =
        members.stream()
            .sorted((a, b) -> Boolean.compare(isOwner(group, b), isOwner(group, a)))
            .map(member -> toMember(group, member, players.get(member.getPlayerId())))
            .toList();
    return response(group, players, members.size(), isMember, me, memberResponses);
  }

  private GroupResponse response(
      WalkGroup group,
      Map<String, PlayerSummary> players,
      long memberCount,
      boolean isMember,
      String me,
      List<GroupMemberResponse> members) {
    PlayerSummary owner = players.get(group.getOwnerId());
    return new GroupResponse(
        group.getGroupId(),
        group.getName(),
        group.getDescription(),
        owner == null ? UNKNOWN : owner.playerName(),
        memberCount,
        isMember,
        group.getOwnerId().equals(me),
        group.getCreatedAt(),
        members);
  }

  private GroupMemberResponse toMember(WalkGroup group, GroupMember member, PlayerSummary player) {
    return new GroupMemberResponse(
        player == null ? UNKNOWN : player.playerName(),
        player == null ? UNKNOWN_COLOR : player.color(),
        isOwner(group, member));
  }

  private boolean isOwner(WalkGroup group, GroupMember member) {
    return group.getOwnerId().equals(member.getPlayerId());
  }
}
