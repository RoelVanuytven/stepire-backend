package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import be.stepire.mapservice.dto.Anniversary;
import be.stepire.mapservice.dto.NamesakeInfo;
import be.stepire.mapservice.model.StoryDateKind;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Unit tests van het lezen van Wikidata-items. */
class WikidataParserUnitTest {

  private final WikidataParser parser = new WikidataParser();
  private final JsonMapper json = JsonMapper.builder().build();

  /** Een persoon: geboren op de dag, sterfjaar enkel tot op het jaar (telt niet), nl-artikel. */
  static final String PERSON =
      """
      {"entities":{"Q2183476":{"id":"Q2183476",
        "labels":{"nl":{"value":"Pieter Coutereel"},"en":{"value":"Pieter Coutereel (en)"}},
        "descriptions":{"nl":{"value":"Vlaams politicus"}},
        "claims":{
          "P569":[{"rank":"normal","mainsnak":{"datavalue":{"value":
            {"time":"+1350-03-19T00:00:00Z","precision":11}}}}],
          "P570":[{"rank":"normal","mainsnak":{"datavalue":{"value":
            {"time":"+1400-00-00T00:00:00Z","precision":9}}}}],
          "P841":[{"rank":"normal","mainsnak":{"datavalue":{"value":{"id":"Q2297"}}}}]
        },
        "sitelinks":{"nlwiki":{"title":"Pieter Coutereel"},"enwiki":{"title":"Pieter C"}}}}}
      """;

  @Test
  void testParsesNameDescriptionArticleAndDayPreciseDates() {
    NamesakeInfo info = parser.parse(read(PERSON)).orElseThrow();

    assertEquals("Q2183476", info.wikidataId());
    assertEquals("Pieter Coutereel", info.title());
    assertEquals("Vlaams politicus", info.description());
    assertEquals("nl", info.wikipediaLang());
    assertEquals("Pieter Coutereel", info.wikipediaTitle());
    assertEquals(List.of(new Anniversary(StoryDateKind.GEBOORTE, 3, 19, 1350)), info.dates());
    assertEquals(List.of("Q2297"), info.feastDayItems());
  }

  @Test
  void testPreferredRankWinsAndEventUsesPointInTime() {
    String battle =
        """
        {"entities":{"Q48314":{"id":"Q48314","labels":{"en":{"value":"Battle of Waterloo"}},
          "claims":{"P585":[
            {"rank":"normal","mainsnak":{"datavalue":{"value":{"time":"+1815-06-17T00:00:00Z","precision":11}}}},
            {"rank":"preferred","mainsnak":{"datavalue":{"value":{"time":"+1815-06-18T00:00:00Z","precision":11}}}}]},
          "sitelinks":{"enwiki":{"title":"Battle of Waterloo"}}}}}
        """;

    NamesakeInfo info = parser.parse(read(battle)).orElseThrow();

    assertEquals("Battle of Waterloo", info.title());
    assertNull(info.description());
    assertEquals("en", info.wikipediaLang());
    assertEquals(List.of(new Anniversary(StoryDateKind.GEBEURTENIS, 6, 18, 1815)), info.dates());
  }

  @Test
  void testFeastDayItemBecomesDayWithoutYear() {
    String march19 =
        "{\"entities\":{\"Q2297\":{\"id\":\"Q2297\",\"labels\":{\"en\":{\"value\":\"March 19\"}}}}}";

    assertEquals(
        new Anniversary(StoryDateKind.FEESTDAG, 3, 19, null),
        parser.parseFeastDay(read(march19)).orElseThrow());
    assertTrue(
        parser
            .parseFeastDay(read("{\"entities\":{\"Q1\":{\"labels\":{\"en\":{\"value\":\"x\"}}}}}"))
            .isEmpty());
  }

  @Test
  void testItemWithoutLabelOrEntitiesIsUnusable() {
    assertTrue(parser.parse(read("{\"entities\":{\"Q1\":{\"id\":\"Q1\"}}}")).isEmpty());
    assertTrue(parser.parse(read("{}")).isEmpty());
  }

  private JsonNode read(String text) {
    return json.readTree(text);
  }
}
