package be.stepire.mapservice.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Instellingen van de map-service ({@code stepire.map.*}).
 *
 * @param loadOnStartup straten inladen zodra de service draait (uit in de tests)
 * @param catalogEnabled de lijst van alle Belgische gemeenten ophalen en ze één voor één inladen
 *     (sinds 0.17.0; uit = enkel de gemeenten hieronder)
 * @param overpassTimeout hoe lang we op één Overpass-server wachten
 * @param overpassServers adressen van de Overpass-servers; elke vraag begint bij de volgende
 * @param municipalities het thuisgebied: deze gemeenten komen eerst, daarna de rest van België in
 *     ringen eromheen
 */
@Validated
@ConfigurationProperties(prefix = "stepire.map")
public record MapProperties(
    boolean loadOnStartup,
    boolean catalogEnabled,
    @NotNull Duration overpassTimeout,
    @NotEmpty List<String> overpassServers,
    @Valid List<MunicipalitySeed> municipalities) {

  /** Zonder thuisgebied: een lege lijst in plaats van null. */
  public MapProperties {
    municipalities = municipalities == null ? List.of() : List.copyOf(municipalities);
  }
}
