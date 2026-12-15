package be.stepire.mapservice.service;

import be.stepire.mapservice.config.MunicipalitySeed;
import be.stepire.mapservice.dto.EtymologyTag;
import be.stepire.mapservice.dto.NamesakeInfo;
import be.stepire.mapservice.dto.OverpassElement;
import be.stepire.mapservice.dto.WikipediaSummary;
import be.stepire.mapservice.model.StorySource;
import be.stepire.mapservice.model.Street;
import be.stepire.mapservice.model.StreetStory;
import be.stepire.mapservice.repository.StreetRepository;
import be.stepire.mapservice.repository.StreetStoryRepository;
import java.time.Clock;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Vult de straatverhalen van een gemeente: welke wegen in OpenStreetMap een etymologie hebben, wie
 * die naamgever is volgens Wikidata en wat Wikipedia over hem vertelt.
 *
 * <ul>
 *   <li>Een verhaal uit een goedgekeurd voorstel blijft staan; OpenStreetMap overschrijft het niet.
 *   <li>Een verhaal dat jonger is dan 30 dagen en dezelfde naamgever heeft, lezen we niet opnieuw.
 *   <li>Enkel {@code name:etymology} (tekst, geen Wikidata) geeft een verhaal met alleen een titel.
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StoryImporter {

  static final Duration MAX_AGE = Duration.ofDays(30);
  private static final Pattern WIKIDATA_ID = Pattern.compile("^Q[1-9][0-9]{0,10}$");

  private final OverpassClient overpassClient;
  private final StreetRepository streetRepository;
  private final StreetStoryRepository storyRepository;
  private final StoryWriter storyWriter;
  private final WikiClient wikiClient;
  private final Clock clock;

  /**
   * Leest de etymologie van één gemeente in.
   *
   * @param seed de gemeente
   * @return het aantal nieuwe of bijgewerkte verhalen
   */
  public int importMunicipality(MunicipalitySeed seed) {
    List<OverpassElement> ways = overpassClient.fetchEtymology(seed.nisCode()).elements();
    Map<String, EtymologyTag> tags =
        tagsPerStreet(streetRepository.findByMunicipality(seed.id()), ways);
    Map<String, Optional<NamesakeInfo>> cache = new HashMap<>();
    int saved = 0;
    for (Map.Entry<String, EtymologyTag> entry : tags.entrySet()) {
      if (store(entry.getKey(), entry.getValue(), cache)) {
        saved++;
      }
    }
    log.info(
        "Straatverhalen {}: {} straten met etymologie, {} bijgewerkt",
        seed.name(),
        tags.size(),
        saved);
    return saved;
  }

  /**
   * Maakt (of vervangt) het verhaal van een straat vanuit Wikidata.
   *
   * @param streetId de straat
   * @param wikidataId de naamgever
   * @param source herkomst
   * @return true als Wikidata antwoordde
   */
  public boolean storeFromWikidata(String streetId, String wikidataId, StorySource source) {
    Optional<NamesakeInfo> info = wikiClient.namesake(wikidataId);
    info.ifPresent(found -> save(streetId, found, source));
    return info.isPresent();
  }

  private boolean store(
      String streetId, EtymologyTag tag, Map<String, Optional<NamesakeInfo>> cache) {
    Optional<StreetStory> current = storyRepository.findByStreetId(streetId);
    if (current.isPresent() && current.get().getSource() == StorySource.VOORSTEL) {
      return false;
    }
    if (tag.wikidataId() == null) {
      if (current.isPresent() && tag.text().equals(current.get().getTitle())) {
        return false;
      }
      storyWriter.writeText(streetId, tag.text(), null, StorySource.OPENSTREETMAP);
      return true;
    }
    if (current.isPresent()
        && tag.wikidataId().equals(current.get().getWikidataId())
        && current.get().getFetchedAt().isAfter(clock.instant().minus(MAX_AGE))) {
      return false;
    }
    Optional<NamesakeInfo> info = cache.computeIfAbsent(tag.wikidataId(), wikiClient::namesake);
    info.ifPresent(found -> save(streetId, found, StorySource.OPENSTREETMAP));
    return info.isPresent();
  }

  private void save(String streetId, NamesakeInfo info, StorySource source) {
    WikipediaSummary summary =
        wikiClient.summary(info.wikipediaLang(), info.wikipediaTitle()).orElse(null);
    storyWriter.write(streetId, info, summary, source);
  }

  /**
   * Koppelt de wegen uit OpenStreetMap aan onze straten via hun id. Heeft één weg van een straat
   * een Wikidata-id, dan wint dat van een tekst op een andere weg.
   */
  static Map<String, EtymologyTag> tagsPerStreet(List<Street> streets, List<OverpassElement> ways) {
    Map<Long, String> streetOfWay = new HashMap<>();
    for (Street street : streets) {
      for (String id : street.getOsmIds().split(",")) {
        if (!id.isBlank()) {
          streetOfWay.put(Long.parseLong(id.trim()), street.getStreetId());
        }
      }
    }
    Map<String, EtymologyTag> result = new LinkedHashMap<>();
    for (OverpassElement way : ways) {
      String streetId = streetOfWay.get(way.id());
      if (streetId == null) {
        continue;
      }
      String wikidata = firstWikidataId(way.tag("name:etymology:wikidata"));
      String text = way.tag("name:etymology");
      if (wikidata == null && (text == null || text.isBlank())) {
        continue;
      }
      EtymologyTag known = result.get(streetId);
      if (known == null || (known.wikidataId() == null && wikidata != null)) {
        result.put(streetId, new EtymologyTag(wikidata, text == null ? null : text.strip()));
      }
    }
    return result;
  }

  /** "Q1;Q2" wordt Q1; ongeldige waarden worden null. */
  static String firstWikidataId(String value) {
    if (value == null) {
      return null;
    }
    String first = value.split(";")[0].strip();
    return WIKIDATA_ID.matcher(first).matches() ? first : null;
  }
}
