package be.stepire.scoreservice.mapper;

import be.stepire.scoreservice.dto.NotificationResponse;
import be.stepire.scoreservice.model.GameEvent;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** Zet een {@link GameEvent} om naar een melding met een tekst die de app zo kan tonen. */
@Component
public class NotificationMapper {

  /**
   * Maakt de melding.
   *
   * @param event de gebeurtenis
   * @param otherPlayerName naam van de andere speler, of null
   * @return de melding
   */
  public NotificationResponse toResponse(GameEvent event, String otherPlayerName) {
    return new NotificationResponse(
        event.getId(),
        event.getType().name(),
        text(event, otherPlayerName),
        event.getStreetId(),
        event.getStreetName(),
        otherPlayerName,
        event.getPoints(),
        event.getCreatedAt(),
        event.isRead());
  }

  private String text(GameEvent event, String otherPlayerName) {
    String street = withArticle(event.getStreetName());
    int points = event.getPoints() == null ? 0 : Math.abs(event.getPoints());
    return switch (event.getType()) {
      case STREET_LOST ->
          (otherPlayerName == null ? "Iemand" : otherPlayerName)
              + " heeft "
              + street
              + " veroverd. Pak ze terug!";
      case STREETS_DECAYED ->
          "Gisteren niet actief: je verloor "
              + points
              + " punten (1%-regel). Wandel vandaag 500 m om dat te vermijden.";
      case SHIELD_EARNED ->
          "7 actieve dagen op rij: je hebt een schild! Het beschermt je één dag tegen de"
              + " 1%-regel.";
      case SHIELD_USED -> "Je schild beschermde je gisteren tegen de 1%-regel.";
      case TREASURE_FOUND -> "Schatkist gevonden in " + street + ": +" + points + " punten!";
      case JUBILEE_TOMORROW ->
          "Morgen "
              + (event.getDetail() == null ? "is " + street + " jarig" : event.getDetail())
              + ". Wandel dan door "
              + street
              + " voor x"
              + (points == 0 ? 5 : points)
              + " punten!";
      case STORY_APPROVED ->
          "Je straatverhaal voor " + street + " is goedgekeurd. Bedankt, geschiedschrijver!";
      case STORY_REJECTED -> "Je voorstel voor " + street + " werd niet goedgekeurd.";
    };
  }

  /** "de Middenstraat"; "De Wezelhof" en "'t Hofke" blijven zoals ze zijn. */
  static String withArticle(String streetName) {
    if (streetName == null || streetName.isBlank()) {
      return "een straat";
    }
    String lower = streetName.toLowerCase(Locale.ROOT);
    if (lower.startsWith("de ") || lower.startsWith("het ") || lower.startsWith("'t ")) {
      return streetName;
    }
    return "de " + streetName;
  }
}
