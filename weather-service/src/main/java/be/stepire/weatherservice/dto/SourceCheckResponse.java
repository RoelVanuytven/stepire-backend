package be.stepire.weatherservice.dto;

/**
 * Resultaat van de controle van één weerbron (voor de rooktest op de server).
 *
 * @param source naam van de bron
 * @param status OK, FOUT of OVERGESLAGEN
 * @param detail wat de bron gaf, of wat er misliep
 */
public record SourceCheckResponse(String source, String status, String detail) {}
