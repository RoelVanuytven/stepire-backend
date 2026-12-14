package be.stepire.walkservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Startpunt van de walk-service: de wandelingen van de spelers en hun GPS-sporen. */
@SpringBootApplication
public class WalkServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(WalkServiceApplication.class, args);
  }
}
