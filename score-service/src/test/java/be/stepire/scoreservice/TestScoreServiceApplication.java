package be.stepire.scoreservice;

import org.springframework.boot.SpringApplication;

/** Start de service lokaal met een MySQL-container, zonder eigen databank. */
public class TestScoreServiceApplication {

  public static void main(String[] args) {
    SpringApplication.from(ScoreServiceApplication::main)
        .with(TestcontainersConfiguration.class)
        .run(args);
  }
}
