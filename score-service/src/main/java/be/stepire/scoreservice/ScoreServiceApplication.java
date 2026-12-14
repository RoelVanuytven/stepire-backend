package be.stepire.scoreservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Startpunt van de score-service: punten per straat en de eigenaar van elke straat. */
@SpringBootApplication
public class ScoreServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(ScoreServiceApplication.class, args);
  }
}
