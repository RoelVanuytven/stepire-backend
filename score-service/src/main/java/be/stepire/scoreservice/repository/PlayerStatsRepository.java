package be.stepire.scoreservice.repository;

import be.stepire.scoreservice.model.PlayerStats;
import org.springframework.data.jpa.repository.JpaRepository;

/** Tellers voor de badges, per speler. */
public interface PlayerStatsRepository extends JpaRepository<PlayerStats, String> {}
