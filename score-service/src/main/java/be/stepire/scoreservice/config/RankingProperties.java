package be.stepire.scoreservice.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Instellingen van de rankings ({@code stepire.score.rankings.*}).
 *
 * @param maxEntries hoeveel spelers een ranking hoogstens toont
 * @param timeToLive hoe lang een ranking in Redis blijft staan; daarna wordt ze bij de volgende
 *     vraag opnieuw uit MySQL opgebouwd
 */
@Validated
@ConfigurationProperties(prefix = "stepire.score.rankings")
public record RankingProperties(@Min(1) int maxEntries, @NotNull Duration timeToLive) {}
