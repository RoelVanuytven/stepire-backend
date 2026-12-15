package be.stepire.scoreservice.repository;

import be.stepire.scoreservice.model.PlayerShield;
import org.springframework.data.jpa.repository.JpaRepository;

/** Schild en actieve reeks per speler. */
public interface PlayerShieldRepository extends JpaRepository<PlayerShield, String> {}
