package be.stepire.weatherservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Startpunt van de weather-service: de weerbonus (regen of vrieskou) op een plaats en tijdstip. */
@SpringBootApplication
public class WeatherServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(WeatherServiceApplication.class, args);
  }
}
