package be.stepire.authservice;

import org.springframework.boot.SpringApplication;

/** Start de service lokaal met een MySQL-container, zonder eigen databank. */
public class TestAuthServiceApplication {

  public static void main(String[] args) {
    SpringApplication.from(AuthServiceApplication::main)
        .with(TestcontainersConfiguration.class)
        .run(args);
  }
}
