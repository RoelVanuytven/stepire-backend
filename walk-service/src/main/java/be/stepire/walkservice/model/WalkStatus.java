package be.stepire.walkservice.model;

/** Zijn de punten van een wandeling al berekend? */
public enum WalkStatus {
  /** De score-service heeft de punten berekend. */
  SCORED,
  /** Nog niet: de score-service was niet bereikbaar. Wordt automatisch opnieuw geprobeerd. */
  PENDING
}
