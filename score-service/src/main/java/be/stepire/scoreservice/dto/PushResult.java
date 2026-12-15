package be.stepire.scoreservice.dto;

/** Hoe het versturen van één push afliep. */
public enum PushResult {
  /** Verstuurd. */
  SENT,
  /** Het token bestaat niet meer (app verwijderd): weggooien. */
  INVALID_TOKEN,
  /** Iets anders liep mis (netwerk, Firebase): later niet opnieuw. */
  FAILED
}
