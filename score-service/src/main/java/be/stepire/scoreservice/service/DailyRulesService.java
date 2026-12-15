package be.stepire.scoreservice.service;

import be.stepire.scoreservice.config.DailyRules;
import be.stepire.scoreservice.dto.RankingArea;
import be.stepire.scoreservice.dto.RankingsChangedEvent;
import be.stepire.scoreservice.dto.ShieldStatus;
import be.stepire.scoreservice.dto.StreetArea;
import be.stepire.scoreservice.model.GameEventType;
import be.stepire.scoreservice.model.PlayerShield;
import be.stepire.scoreservice.model.StreetScore;
import be.stepire.scoreservice.repository.PlayerShieldRepository;
import be.stepire.scoreservice.repository.StreetScoreRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * De 1%-regel en het schild, per speler per dag.
 *
 * <ul>
 *   <li>Actieve dag (minstens 500 m in de straten): de reeks gaat +1. Na 7 actieve dagen op rij
 *       krijg je een schild (hoogstens één tegelijk).
 *   <li>Inactieve dag: de reeks valt terug op 0. Met een schild gebeurt er verder niets (het schild
 *       is op); zonder schild verlies je in elke straat 1% van je punten (minstens 1). Wie daardoor
 *       een straat kwijtraakt, krijgt een melding.
 * </ul>
 *
 * Een dag telt nooit twee keer ({@link PlayerShield#getCheckedDay()}).
 */
@Service
@RequiredArgsConstructor
public class DailyRulesService {

  private final StreetScoreRepository scoreRepository;
  private final PlayerShieldRepository shieldRepository;
  private final ActivityRecorder activityRecorder;
  private final OwnershipService ownershipService;
  private final GameEventService gameEvents;
  private final DailyRules dailyRules;
  private final Clock clock;
  private final ApplicationEventPublisher events;
  private final StatsRecorder statsRecorder;

  /**
   * Verwerkt één afgelopen dag voor één speler.
   *
   * @param playerId de speler
   * @param day de dag die voorbij is
   */
  @Transactional
  public void processPlayer(String playerId, LocalDate day) {
    PlayerShield shield =
        shieldRepository
            .findById(playerId)
            .orElseGet(() -> PlayerShield.builder().playerId(playerId).build());
    if (shield.getCheckedDay() != null && !shield.getCheckedDay().isBefore(day)) {
      return;
    }
    boolean active = activityRecorder.metersOn(playerId, day) >= dailyRules.activeDayMeters();
    if (active) {
      shield.setStreakDays(shield.getStreakDays() + 1);
      if (!shield.isHasShield() && shield.getStreakDays() % dailyRules.shieldAfterDays() == 0) {
        shield.setHasShield(true);
        gameEvents.add(playerId, GameEventType.SHIELD_EARNED, null, null, null, null);
        statsRecorder.update(
            playerId, stats -> stats.setShieldsEarned(stats.getShieldsEarned() + 1));
      }
    } else {
      shield.setStreakDays(0);
      if (shield.isHasShield()) {
        shield.setHasShield(false);
        gameEvents.add(playerId, GameEventType.SHIELD_USED, null, null, null, null);
      } else {
        decay(playerId);
      }
    }
    shield.setCheckedDay(day);
    shieldRepository.save(shield);
  }

  /**
   * Schild en reeks van een speler.
   *
   * @param playerId de speler
   * @return de stand
   */
  @Transactional(readOnly = true)
  public ShieldStatus status(String playerId) {
    Optional<PlayerShield> shield = shieldRepository.findById(playerId);
    boolean active = shield.map(PlayerShield::isHasShield).orElse(false);
    int streak = shield.map(PlayerShield::getStreakDays).orElse(0);
    int every = dailyRules.shieldAfterDays();
    return new ShieldStatus(active, streak, active ? 0 : every - streak % every);
  }

  private void decay(String playerId) {
    int lost = 0;
    Set<RankingArea> changedAreas = new LinkedHashSet<>();
    for (StreetScore score : scoreRepository.findByPlayerId(playerId)) {
      if (score.getPoints() <= 0) {
        continue;
      }
      int minus = Math.max(1, score.getPoints() * dailyRules.decayPercent() / 100);
      score.setPoints(score.getPoints() - minus);
      scoreRepository.save(score);
      lost += minus;
      StreetArea street =
          new StreetArea(
              score.getStreetId(),
              score.getDistrictId(),
              score.getMunicipalityId(),
              score.getLengthMeters(),
              score.getProvinceId());
      boolean wasOwner =
          ownershipService.ownerOf(score.getStreetId()).equals(Optional.of(playerId));
      Optional<String> owner = ownershipService.recompute(street, clock.instant());
      if (wasOwner && owner.isPresent() && !owner.get().equals(playerId)) {
        gameEvents.streetLost(playerId, owner.get(), score.getStreetId(), score.getStreetName());
      }
      changedAreas.addAll(street.rankingAreas());
    }
    if (lost > 0) {
      gameEvents.add(playerId, GameEventType.STREETS_DECAYED, null, null, null, -lost);
      events.publishEvent(new RankingsChangedEvent(changedAreas));
    }
  }
}
