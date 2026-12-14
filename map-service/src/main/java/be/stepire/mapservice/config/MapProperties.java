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
 * @param overpassTimeout hoe lang we op één Overpass-server wachten
 * @param overpassServers adressen van de Overpass-servers, in de volgorde waarin we ze proberen
 * @param municipalities de gemeenten van het speelgebied
 */
@Validated
@ConfigurationProperties(prefix = "stepire.map")
public record MapProperties(
    boolean loadOnStartup,
    @NotNull Duration overpassTimeout,
    @NotEmpty List<String> overpassServers,
    @NotEmpty @Valid List<MunicipalitySeed> municipalities) {}
