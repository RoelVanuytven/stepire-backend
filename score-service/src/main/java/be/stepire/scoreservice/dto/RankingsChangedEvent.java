package be.stepire.scoreservice.dto;

import java.util.Set;

/**
 * Bericht binnen de service: de punten of eigenaars in deze gebieden zijn gewijzigd. De {@code
 * RankingIndexer} bouwt hun rankings in Redis opnieuw op zodra de transactie bewaard is.
 *
 * @param areas de gewijzigde gebieden
 */
public record RankingsChangedEvent(Set<RankingArea> areas) {}
