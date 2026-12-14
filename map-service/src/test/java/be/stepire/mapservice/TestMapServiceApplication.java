package be.stepire.mapservice;

import org.springframework.boot.SpringApplication;

/** Start de service lokaal met een MySQL-container, zonder eigen databank. */
public class TestMapServiceApplication {

  public static void main(String[] args) {
    SpringApplication.from(MapServiceApplication::main)
        .with(TestcontainersConfiguration.class)
        .run(args);
  }
}
