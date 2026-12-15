package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import be.stepire.mapservice.dto.CatalogEntry;
import be.stepire.mapservice.dto.GeoBounds;
import be.stepire.mapservice.dto.OverpassBounds;
import be.stepire.mapservice.dto.OverpassElement;
import be.stepire.mapservice.dto.OverpassResponse;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Unit tests van het lezen van de lijst van Belgische gemeenten. */
class CatalogParserUnitTest {

  private static final OverpassBounds BOX = new OverpassBounds(51.1, 5.1, 51.2, 5.3);

  private final CatalogParser parser = new CatalogParser();

  @Test
  void testMunicipalityGetsNameProvinceAndBox() {
    List<CatalogEntry> entries =
        parser.parse(response(relation(Map.of("name", "Balen", "ref:INS", "13003"), BOX)));

    assertEquals(
        List.of(
            new CatalogEntry("13003", "Balen", "Antwerpen", new GeoBounds(5.1, 51.1, 5.3, 51.2))),
        entries);
  }

  @Test
  void testDutchNameIsPreferred() {
    List<CatalogEntry> entries =
        parser.parse(
            response(
                relation(Map.of("name", "Liège", "name:nl", "Luik", "ref:INS", "62063"), BOX)));

    assertEquals("Luik", entries.getFirst().name());
    assertEquals("Luik", entries.getFirst().province());
  }

  @Test
  void testElementsWithoutCodeNameOrBoxAreSkipped() {
    List<CatalogEntry> entries =
        parser.parse(
            response(
                relation(Map.of("name", "Zonder code"), BOX),
                relation(Map.of("name", "Raar", "ref:INS", "ABC"), BOX),
                relation(Map.of("ref:INS", "13008"), BOX),
                relation(Map.of("name", "Geen kader", "ref:INS", "13025"), null),
                relation(Map.of("name", "Dubbel", "ref:INS", "13003"), BOX),
                relation(Map.of("name", "Dubbel bis", "ref:INS", "13003"), BOX)));

    assertEquals(1, entries.size());
    assertEquals("Dubbel", entries.getFirst().name());
  }

  @Test
  void testProvinceFollowsFromNisCode() {
    assertEquals("Brussel", CatalogParser.province("21004"));
    assertEquals("Vlaams-Brabant", CatalogParser.province("24062"));
    assertEquals("Waals-Brabant", CatalogParser.province("25072"));
    assertEquals("West-Vlaanderen", CatalogParser.province("31005"));
    assertEquals("Oost-Vlaanderen", CatalogParser.province("44021"));
    assertEquals("Henegouwen", CatalogParser.province("55004"));
    assertEquals("Limburg", CatalogParser.province("71022"));
    assertEquals("Luxemburg", CatalogParser.province("85001"));
    assertEquals("Namen", CatalogParser.province("92094"));
    assertNull(CatalogParser.province("00001"));
  }

  private OverpassResponse response(OverpassElement... elements) {
    return new OverpassResponse(List.of(elements), null);
  }

  private OverpassElement relation(Map<String, String> tags, OverpassBounds bounds) {
    return new OverpassElement("relation", 1, tags, null, null, bounds);
  }
}
