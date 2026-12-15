package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.Anniversary;
import be.stepire.mapservice.dto.NamesakeInfo;
import be.stepire.mapservice.model.StoryDateKind;
import java.time.Month;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Leest een item van Wikidata ({@code Special:EntityData/Q….json}): naam, omschrijving, het
 * Wikipedia-artikel en de dagen waarop de straat jarig kan zijn.
 *
 * <p>Enkel datums tot op de dag (precisie 11) tellen: "ergens in 1850" geeft geen verjaardag.
 */
@Component
public class WikidataParser {

  private static final Pattern TIME = Pattern.compile("^\\+(\\d{1,4})-(\\d{2})-(\\d{2})T");
  private static final Pattern ENGLISH_DAY =
      Pattern.compile(
          "^(January|February|March|April|May|June|July|August|September|October"
              + "|November|December) (\\d{1,2})$");
  private static final int DAY_PRECISION = 11;

  /**
   * Leest het item.
   *
   * @param root het antwoord van Wikidata
   * @return de gegevens, of leeg als er geen bruikbaar item in staat
   */
  public Optional<NamesakeInfo> parse(JsonNode root) {
    JsonNode entities = root.path("entities");
    if (!entities.isObject() || entities.isEmpty()) {
      return Optional.empty();
    }
    JsonNode entity = entities.values().iterator().next();
    String id = entity.path("id").asString(null);
    String title = text(entity.path("labels"));
    if (id == null || title == null) {
      return Optional.empty();
    }
    JsonNode claims = entity.path("claims");
    List<Anniversary> dates = new ArrayList<>();
    addDate(dates, claims.path("P569"), StoryDateKind.GEBOORTE);
    addDate(dates, claims.path("P570"), StoryDateKind.STERFDAG);
    if (!addDate(dates, claims.path("P585"), StoryDateKind.GEBEURTENIS)) {
      addDate(dates, claims.path("P580"), StoryDateKind.GEBEURTENIS);
    }
    List<String> feastDays = new ArrayList<>();
    for (JsonNode claim : claims.path("P841")) {
      String item =
          claim.path("mainsnak").path("datavalue").path("value").path("id").asString(null);
      if (item != null && !"deprecated".equals(claim.path("rank").asString(""))) {
        feastDays.add(item);
      }
    }
    String lang = null;
    String article = entity.path("sitelinks").path("nlwiki").path("title").asString(null);
    if (article != null) {
      lang = "nl";
    } else {
      article = entity.path("sitelinks").path("enwiki").path("title").asString(null);
      lang = article == null ? null : "en";
    }
    return Optional.of(
        new NamesakeInfo(
            id, title, text(entity.path("descriptions")), lang, article, dates, feastDays));
  }

  /**
   * Leest een feestdag-item ("March 19") als dag zonder jaar.
   *
   * @param root het antwoord van Wikidata voor dat item
   * @return de dag, of leeg
   */
  public Optional<Anniversary> parseFeastDay(JsonNode root) {
    JsonNode entities = root.path("entities");
    if (!entities.isObject() || entities.isEmpty()) {
      return Optional.empty();
    }
    String label =
        entities.values().iterator().next().path("labels").path("en").path("value").asString("");
    Matcher matcher = ENGLISH_DAY.matcher(label);
    if (!matcher.matches()) {
      return Optional.empty();
    }
    int month = Month.valueOf(matcher.group(1).toUpperCase(Locale.ROOT)).getValue();
    int day = Integer.parseInt(matcher.group(2));
    return Optional.of(new Anniversary(StoryDateKind.FEESTDAG, month, day, null));
  }

  /** Voegt de eerste bruikbare datum toe (de voorkeur eerst); geeft terug of het lukte. */
  private boolean addDate(List<Anniversary> dates, JsonNode claims, StoryDateKind kind) {
    JsonNode chosen = null;
    for (JsonNode claim : claims) {
      String rank = claim.path("rank").asString("normal");
      if ("preferred".equals(rank)) {
        chosen = claim;
        break;
      }
      if (chosen == null && !"deprecated".equals(rank)) {
        chosen = claim;
      }
    }
    if (chosen == null) {
      return false;
    }
    JsonNode value = chosen.path("mainsnak").path("datavalue").path("value");
    if (value.path("precision").asInt(0) < DAY_PRECISION) {
      return false;
    }
    Matcher matcher = TIME.matcher(value.path("time").asString(""));
    if (!matcher.find()) {
      return false;
    }
    int month = Integer.parseInt(matcher.group(2));
    int day = Integer.parseInt(matcher.group(3));
    if (month < 1 || month > 12 || day < 1 || day > 31) {
      return false;
    }
    dates.add(new Anniversary(kind, month, day, Integer.parseInt(matcher.group(1))));
    return true;
  }

  /** De Nederlandse waarde, anders de Engelse, anders null. */
  private static String text(JsonNode byLanguage) {
    for (String lang : List.of("nl", "en")) {
      String value = byLanguage.path(lang).path("value").asString(null);
      if (value != null && !value.isBlank()) {
        return value;
      }
    }
    return null;
  }
}
