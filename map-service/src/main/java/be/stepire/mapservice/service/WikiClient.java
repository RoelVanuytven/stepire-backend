package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.Anniversary;
import be.stepire.mapservice.dto.NamesakeInfo;
import be.stepire.mapservice.dto.WikipediaSummary;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

/**
 * Leest de naamgever van een straat bij Wikidata en de inleiding bij Wikipedia. Een fout geeft een
 * leeg antwoord: dan proberen we het bij de volgende ronde opnieuw.
 */
@Slf4j
@Component
public class WikiClient {

  static final String WIKIDATA = "https://www.wikidata.org/wiki/Special:EntityData/%s.json";
  static final String SUMMARY = "https://%s.wikipedia.org/api/rest_v1/page/summary/%s";

  private final RestClient wikiRestClient;
  private final WikidataParser parser;

  /**
   * Maakt de client.
   *
   * @param wikiRestClient HTTP-client met User-Agent
   * @param parser leest het antwoord van Wikidata
   */
  public WikiClient(@Qualifier("wikiRestClient") RestClient wikiRestClient, WikidataParser parser) {
    this.wikiRestClient = wikiRestClient;
    this.parser = parser;
  }

  /**
   * De naamgever, met zijn feestdagen al opgezocht.
   *
   * @param wikidataId bv. Q2183476
   * @return de gegevens, of leeg bij een fout of een onbruikbaar item
   */
  public Optional<NamesakeInfo> namesake(String wikidataId) {
    Optional<NamesakeInfo> info = entity(wikidataId).flatMap(parser::parse);
    if (info.isEmpty() || info.get().feastDayItems().isEmpty()) {
      return info;
    }
    List<Anniversary> dates = new ArrayList<>(info.get().dates());
    for (String item : info.get().feastDayItems()) {
      entity(item).flatMap(parser::parseFeastDay).ifPresent(dates::add);
    }
    NamesakeInfo found = info.get();
    return Optional.of(
        new NamesakeInfo(
            found.wikidataId(),
            found.title(),
            found.description(),
            found.wikipediaLang(),
            found.wikipediaTitle(),
            dates,
            List.of()));
  }

  /**
   * De inleiding van een Wikipedia-artikel.
   *
   * @param lang taal (nl of en)
   * @param title titel van het artikel
   * @return de inleiding, of leeg
   */
  public Optional<WikipediaSummary> summary(String lang, String title) {
    if (lang == null || title == null) {
      return Optional.empty();
    }
    String path = URLEncoder.encode(title.replace(' ', '_'), StandardCharsets.UTF_8);
    try {
      JsonNode node =
          wikiRestClient
              .get()
              .uri(URI.create(SUMMARY.formatted(lang, path)))
              .retrieve()
              .body(JsonNode.class);
      if (node == null) {
        return Optional.empty();
      }
      String text = node.path("extract").asString(null);
      String url = node.path("content_urls").path("desktop").path("page").asString(null);
      return text == null || text.isBlank()
          ? Optional.empty()
          : Optional.of(new WikipediaSummary(text, url));
    } catch (RestClientException ex) {
      log.warn("Wikipedia {}:{} niet gelezen: {}", lang, title, ex.getMessage());
      return Optional.empty();
    }
  }

  private Optional<JsonNode> entity(String wikidataId) {
    try {
      return Optional.ofNullable(
          wikiRestClient
              .get()
              .uri(URI.create(WIKIDATA.formatted(wikidataId)))
              .retrieve()
              .body(JsonNode.class));
    } catch (RestClientException ex) {
      log.warn("Wikidata {} niet gelezen: {}", wikidataId, ex.getMessage());
      return Optional.empty();
    }
  }
}
