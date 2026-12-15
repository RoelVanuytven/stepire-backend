package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.CatalogEntry;
import be.stepire.mapservice.dto.OverpassElement;
import be.stepire.mapservice.dto.OverpassResponse;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Zet de lijst van Overpass om naar Belgische gemeenten (NIS-code, naam, provincie, kader).
 *
 * <p>De naam is de Nederlandse naam als OpenStreetMap die heeft ({@code name:nl}, bv. Luik of
 * Brussel), anders de gewone naam. De provincie volgt uit de NIS-code: het eerste cijfer (en voor
 * Brabant en Brussel de eerste twee) is de provincie.
 */
@Component
public class CatalogParser {

  private static final Pattern NIS_CODE = Pattern.compile("^[1-9][0-9]{4}$");

  /**
   * Leest de gemeenten uit het antwoord; elementen zonder geldige NIS-code, naam of kader vallen
   * weg.
   *
   * @param response antwoord van {@link OverpassClient#fetchCatalog()}
   * @return de gemeenten, elke NIS-code één keer
   */
  public List<CatalogEntry> parse(OverpassResponse response) {
    List<CatalogEntry> entries = new ArrayList<>();
    Set<String> seen = new HashSet<>();
    for (OverpassElement element : response.elements()) {
      String nisCode = element.tag("ref:INS");
      String name = nameOf(element);
      if (!"relation".equals(element.type())
          || nisCode == null
          || !NIS_CODE.matcher(nisCode.trim()).matches()
          || name == null
          || element.bounds() == null
          || !seen.add(nisCode.trim())) {
        continue;
      }
      String code = nisCode.trim();
      entries.add(new CatalogEntry(code, name, province(code), element.bounds().toGeoBounds()));
    }
    return entries;
  }

  /**
   * De provincie bij een NIS-code (Brussel is geen provincie maar telt hier als eigen gebied).
   *
   * @param nisCode de NIS-code (5 cijfers)
   * @return de naam van de provincie, of null als de code onbekend is
   */
  public static String province(String nisCode) {
    if (nisCode.startsWith("21")) {
      return "Brussel";
    }
    if (nisCode.startsWith("23") || nisCode.startsWith("24")) {
      return "Vlaams-Brabant";
    }
    if (nisCode.startsWith("25")) {
      return "Waals-Brabant";
    }
    return switch (nisCode.charAt(0)) {
      case '1' -> "Antwerpen";
      case '3' -> "West-Vlaanderen";
      case '4' -> "Oost-Vlaanderen";
      case '5' -> "Henegouwen";
      case '6' -> "Luik";
      case '7' -> "Limburg";
      case '8' -> "Luxemburg";
      case '9' -> "Namen";
      default -> null;
    };
  }

  private String nameOf(OverpassElement element) {
    for (String key : List.of("name:nl", "name")) {
      String value = element.tag(key);
      if (value != null && !value.isBlank()) {
        return value.trim();
      }
    }
    return null;
  }
}
