package be.stepire.groupservice.dto;

/**
 * Aantal leden van een groep, rechtstreeks uit een groepeer-query.
 *
 * @param groupDbId intern id van de groep
 * @param count aantal leden
 */
public record GroupCount(Long groupDbId, Long count) {}
