package be.stepire.mapservice.model;

/** Stand van een voorstel voor een straatverhaal. */
public enum SuggestionStatus {
  /** Wacht op een beheerder. */
  PENDING,
  /** Goedgekeurd: het is het verhaal van de straat geworden. */
  APPROVED,
  /** Afgekeurd. */
  REJECTED
}
