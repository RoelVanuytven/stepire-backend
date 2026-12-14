package be.stepire.mapservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Startpunt van de map-service: gemeenten, deelgemeenten en straten van het speelgebied. */
@SpringBootApplication
public class MapServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(MapServiceApplication.class, args);
  }
}
