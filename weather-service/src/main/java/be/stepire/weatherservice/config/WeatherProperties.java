package be.stepire.weatherservice.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Instellingen van de weather-service ({@code stepire.weather.*}).
 *
 * @param userAgent naam waarmee we ons bij de weerbronnen voorstellen (MET Norway eist dat)
 * @param timeout hoe lang we hoogstens op één weerbron wachten
 * @param multiplier vermenigvuldiger bij regen of vrieskou (ter info voor de app; de punten zelf
 *     rekent de score-service met dezelfde waarde)
 * @param frostBelowCelsius onder deze temperatuur is het vrieskou
 * @param maxFramesPerWalk hoeveel radarbeelden we hoogstens bekijken voor één wandeling
 * @param libreWxrUrl adres van LibreWXR (radar)
 * @param libreWxrZoom zoomniveau van de radartegels (8 = ongeveer 380 m per pixel in België)
 * @param libreWxrColorScheme kleurenschema van de tegels; enkel doorzichtig of niet telt
 * @param operaUrl adres van de opslag met de radarbeelden van EUMETNET OPERA (reserve)
 * @param operaRainFromDbz vanaf deze reflectiviteit (dBZ) telt een OPERA-beeld als regen
 * @param metNorwayUrl adres van de uurvoorspelling van MET Norway (temperatuur)
 * @param openWeatherMapUrl adres van het weer van nu bij OpenWeatherMap (reserve)
 * @param openWeatherMapApiKey sleutel voor OpenWeatherMap; leeg = reserve niet gebruiken. Staat
 *     enkel op de server, nooit in Git
 */
@Validated
@ConfigurationProperties(prefix = "stepire.weather")
public record WeatherProperties(
    @NotBlank String userAgent,
    @NotNull Duration timeout,
    double multiplier,
    double frostBelowCelsius,
    @Min(1) int maxFramesPerWalk,
    @NotBlank String libreWxrUrl,
    @Min(1) @Max(12) int libreWxrZoom,
    int libreWxrColorScheme,
    @NotBlank String operaUrl,
    double operaRainFromDbz,
    @NotBlank String metNorwayUrl,
    @NotBlank String openWeatherMapUrl,
    String openWeatherMapApiKey) {}
