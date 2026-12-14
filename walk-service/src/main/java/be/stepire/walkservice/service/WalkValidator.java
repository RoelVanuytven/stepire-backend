package be.stepire.walkservice.service;

import be.stepire.walkservice.exception.InvalidWalkException;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Component;

/** Controleert wat de validatie van de velden niet kan: de tijden van de wandeling. */
@Component
public class WalkValidator {

  /** Langste wandeling die we aanvaarden. */
  static final Duration MAX_DURATION = Duration.ofHours(12);

  /**
   * Controleert begin en einde.
   *
   * @param startedAt begin
   * @param endedAt einde
   * @throws InvalidWalkException als het einde niet na het begin ligt of de wandeling te lang is
   */
  public void validate(Instant startedAt, Instant endedAt) {
    if (!endedAt.isAfter(startedAt)) {
      throw new InvalidWalkException("Het einde van de wandeling moet na het begin liggen");
    }
    if (Duration.between(startedAt, endedAt).compareTo(MAX_DURATION) > 0) {
      throw new InvalidWalkException("Een wandeling duurt hoogstens 12 uur");
    }
  }
}
