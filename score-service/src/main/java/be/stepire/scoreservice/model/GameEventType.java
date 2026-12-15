package be.stepire.scoreservice.model;

/** Soorten meldingen voor een speler. */
public enum GameEventType {
  /** Iemand anders veroverde jouw straat. */
  STREET_LOST,
  /** 1%-regel: een dag niet actief, punten kwijt. */
  STREETS_DECAYED,
  /** Zeven actieve dagen op rij: schild verdiend. */
  SHIELD_EARNED,
  /** Het schild ving een inactieve dag op. */
  SHIELD_USED,
  /** De schatkist van vandaag gevonden. */
  TREASURE_FOUND
}
