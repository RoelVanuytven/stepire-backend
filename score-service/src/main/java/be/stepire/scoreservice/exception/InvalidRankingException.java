package be.stepire.scoreservice.exception;

import org.springframework.http.HttpStatus;

/** Onbekend niveau of type in {@code /rankings/{level}/{areaId}?type=}. */
public class InvalidRankingException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public InvalidRankingException() {
    super(
        HttpStatus.BAD_REQUEST,
        "INVALID_RANKING",
        "Niveau moet street, district of municipality zijn en type empire of points");
  }
}
