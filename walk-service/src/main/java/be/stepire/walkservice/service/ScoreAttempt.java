package be.stepire.walkservice.service;

/** Uitkomst van één poging om de punten van een wandeling te laten berekenen. */
public enum ScoreAttempt {

  /** De punten zijn berekend. */
  SCORED,

  /**
   * De kaart van de buurt wordt nog ingeladen (MAP_NOT_READY, sinds 0.17.0). De score-service werkt
   * wel: andere wandelingen kunnen gewoon verder.
   */
  MAP_NOT_READY,

  /** De score-service antwoordt niet (of fout): later opnieuw, ook voor de andere wandelingen. */
  UNAVAILABLE
}
