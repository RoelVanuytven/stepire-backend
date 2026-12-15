package be.stepire.mapservice.dto;

/**
 * Eén gemeente uit de lijst van alle Belgische gemeenten (nog zonder straten).
 *
 * @param nisCode officiele NIS-code (ref:INS)
 * @param name naam (Nederlandse naam als die er is)
 * @param province provincie, afgeleid uit de NIS-code (Brussel als eigen gebied)
 * @param bounds kader rond de gemeente
 */
public record CatalogEntry(String nisCode, String name, String province, GeoBounds bounds) {}
