package be.stepire.groupservice.dto;

/**
 * Eén vereniging (groep) in de ranking.
 *
 * @param rank plaats
 * @param groupId de groep
 * @param name naam
 * @param memberCount aantal leden
 * @param activeMembers leden met punten deze maand
 * @param monthScore gemiddelde punten per deelnemer deze maand
 * @param empireMeters straten van alle leden samen
 * @param isMine de vrager is lid
 */
public record ClubRankingEntryResponse(
    int rank,
    String groupId,
    String name,
    int memberCount,
    int activeMembers,
    long monthScore,
    long empireMeters,
    boolean isMine) {}
