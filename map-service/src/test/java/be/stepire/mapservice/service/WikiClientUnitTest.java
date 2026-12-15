package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import be.stepire.mapservice.dto.Anniversary;
import be.stepire.mapservice.dto.NamesakeInfo;
import be.stepire.mapservice.dto.WikipediaSummary;
import be.stepire.mapservice.model.StoryDateKind;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Unit tests van de client naar Wikidata en Wikipedia, met nagemaakte servers. */
class WikiClientUnitTest {

  private MockRestServiceServer server;
  private WikiClient client;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder();
    server = MockRestServiceServer.bindTo(builder).build();
    client = new WikiClient(builder.build(), new WikidataParser());
  }

  @Test
  void testNamesakeLooksUpFeastDays() {
    server
        .expect(requestTo("https://www.wikidata.org/wiki/Special:EntityData/Q2183476.json"))
        .andRespond(withSuccess(WikidataParserUnitTest.PERSON, MediaType.APPLICATION_JSON));
    server
        .expect(requestTo("https://www.wikidata.org/wiki/Special:EntityData/Q2297.json"))
        .andRespond(
            withSuccess(
                "{\"entities\":{\"Q2297\":{\"labels\":{\"en\":{\"value\":\"March 19\"}}}}}",
                MediaType.APPLICATION_JSON));

    NamesakeInfo info = client.namesake("Q2183476").orElseThrow();

    assertEquals(2, info.dates().size());
    assertEquals(new Anniversary(StoryDateKind.FEESTDAG, 3, 19, null), info.dates().get(1));
    assertTrue(info.feastDayItems().isEmpty());
    server.verify();
  }

  @Test
  void testSummaryEncodesTheTitle() {
    server
        .expect(requestTo("https://nl.wikipedia.org/api/rest_v1/page/summary/Pieter_Coutereel"))
        .andRespond(
            withSuccess(
                "{\"extract\":\"Pieter was ...\",\"content_urls\":{\"desktop\":"
                    + "{\"page\":\"https://nl.wikipedia.org/wiki/Pieter_Coutereel\"}}}",
                MediaType.APPLICATION_JSON));

    WikipediaSummary summary = client.summary("nl", "Pieter Coutereel").orElseThrow();

    assertEquals("Pieter was ...", summary.text());
    assertEquals("https://nl.wikipedia.org/wiki/Pieter_Coutereel", summary.url());
  }

  @Test
  void testErrorsGiveEmptyAnswers() {
    server
        .expect(requestTo("https://www.wikidata.org/wiki/Special:EntityData/Q1.json"))
        .andRespond(withServerError());

    assertTrue(client.namesake("Q1").isEmpty());
    assertTrue(client.summary(null, "x").isEmpty());
  }
}
