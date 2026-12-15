package be.stepire.groupservice.service;

import be.stepire.groupservice.config.GroupWalkRules;
import be.stepire.groupservice.dto.ClubRankingEntryResponse;
import be.stepire.groupservice.dto.PlayerMonthTotal;
import be.stepire.groupservice.exception.InvalidRankingException;
import be.stepire.groupservice.model.GroupMember;
import be.stepire.groupservice.model.WalkGroup;
import be.stepire.groupservice.repository.GroupMemberRepository;
import be.stepire.groupservice.repository.WalkGroupRepository;
import java.time.Clock;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * De ranking van de verenigingen (groepen).
 *
 * <ul>
 *   <li>month: maandscore = gemiddelde punten per deelnemer deze maand (deelnemer = lid met punten
 *       deze maand). Zo telt een kleine, actieve club evenveel als een grote.
 *   <li>empire: kaartstand = lengte van de straten van alle leden samen.
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class ClubRankingService {

  /** Hoeveel groepen de ranking hoogstens toont. */
  static final int MAX_ENTRIES = 100;

  private final WalkGroupRepository groupRepository;
  private final GroupMemberRepository memberRepository;
  private final ScoreClient scoreClient;
  private final GroupWalkRules rules;
  private final Clock clock;

  /**
   * De ranking.
   *
   * @param playerId de vrager (voor {@code isMine})
   * @param type month of empire
   * @return de groepen, de beste eerst
   */
  @Transactional(readOnly = true)
  public List<ClubRankingEntryResponse> ranking(String playerId, String type) {
    boolean byMonth = type == null || type.isBlank() || "month".equals(type);
    if (!byMonth && !"empire".equals(type)) {
      throw new InvalidRankingException();
    }
    Map<Long, List<GroupMember>> members =
        memberRepository.findAll().stream()
            .collect(Collectors.groupingBy(member -> member.getGroup().getId()));
    YearMonth month = YearMonth.now(clock.withZone(ZoneId.of(rules.timeZone())));
    Map<String, PlayerMonthTotal> totals =
        scoreClient.monthTotals(
            members.values().stream()
                .flatMap(List::stream)
                .map(GroupMember::getPlayerId)
                .distinct()
                .toList(),
            month);
    List<Row> rows = new ArrayList<>();
    for (WalkGroup group : groupRepository.findAll()) {
      rows.add(Row.of(group, members.getOrDefault(group.getId(), List.of()), totals, playerId));
    }
    Comparator<Row> order =
        byMonth
            ? Comparator.comparingLong(Row::monthScore)
                .thenComparingLong(Row::empireMeters)
                .reversed()
            : Comparator.comparingLong(Row::empireMeters)
                .thenComparingLong(Row::monthScore)
                .reversed();
    List<Row> sorted =
        rows.stream()
            .sorted(order.thenComparing(row -> row.group().getName()))
            .limit(MAX_ENTRIES)
            .toList();
    List<ClubRankingEntryResponse> entries = new ArrayList<>();
    for (int i = 0; i < sorted.size(); i++) {
      Row row = sorted.get(i);
      entries.add(
          new ClubRankingEntryResponse(
              i + 1,
              row.group().getGroupId(),
              row.group().getName(),
              row.memberCount(),
              row.activeMembers(),
              row.monthScore(),
              row.empireMeters(),
              row.isMine()));
    }
    return entries;
  }

  /** De cijfers van één groep. */
  private record Row(
      WalkGroup group,
      int memberCount,
      int activeMembers,
      long monthScore,
      long empireMeters,
      boolean isMine) {

    static Row of(
        WalkGroup group,
        List<GroupMember> members,
        Map<String, PlayerMonthTotal> totals,
        String playerId) {
      long points = 0;
      long empire = 0;
      int active = 0;
      for (GroupMember member : members) {
        PlayerMonthTotal total = totals.get(member.getPlayerId());
        if (total != null) {
          empire += total.empireMeters();
          if (total.monthPoints() > 0) {
            points += total.monthPoints();
            active++;
          }
        }
      }
      boolean mine = members.stream().anyMatch(m -> m.getPlayerId().equals(playerId));
      return new Row(
          group,
          members.size(),
          active,
          active == 0 ? 0 : Math.round((double) points / active),
          empire,
          mine);
    }
  }
}
