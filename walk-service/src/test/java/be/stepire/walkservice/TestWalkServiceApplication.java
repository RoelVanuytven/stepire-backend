package be.stepire.walkservice;

import org.springframework.boot.SpringApplication;

/** Start de service lokaal met een MongoDB-container, zonder eigen databank. */
public class TestWalkServiceApplication {

  public static void main(String[] args) {
    SpringApplication.from(WalkServiceApplication::main)
        .with(TestcontainersConfiguration.class)
        .run(args);
  }
}
