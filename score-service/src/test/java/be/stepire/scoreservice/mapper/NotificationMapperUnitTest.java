package be.stepire.scoreservice.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

import be.stepire.scoreservice.dto.NotificationResponse;
import be.stepire.scoreservice.model.GameEvent;
import be.stepire.scoreservice.model.GameEventType;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Unit tests: de teksten van de meldingen. */
class NotificationMapperUnitTest {

  private final NotificationMapper mapper = new NotificationMapper();

  private static GameEvent event(GameEventType type, String street, Integer points) {
    return GameEvent.builder()
        .id(1L)
        .playerId("a")
        .type(type)
        .streetName(street)
        .points(points)
        .createdAt(Instant.parse("2026-12-15T08:00:00Z"))
        .build();
  }

  @Test
  void testTexts() {
    assertEquals(
        "Fien heeft de Middenstraat veroverd. Pak ze terug!",
        mapper.toResponse(event(GameEventType.STREET_LOST, "Middenstraat", null), "Fien").text());
    assertEquals(
        "Iemand heeft De Wezelhof veroverd. Pak ze terug!",
        mapper.toResponse(event(GameEventType.STREET_LOST, "De Wezelhof", null), null).text());
    assertEquals(
        "Gisteren niet actief: je verloor 12 punten (1%-regel). Wandel vandaag 500 m om dat te"
            + " vermijden.",
        mapper.toResponse(event(GameEventType.STREETS_DECAYED, null, -12), null).text());
    NotificationResponse treasure =
        mapper.toResponse(event(GameEventType.TREASURE_FOUND, "Kapelstraat", 50), null);
    assertEquals("Schatkist gevonden in de Kapelstraat: +50 punten!", treasure.text());
    assertEquals("TREASURE_FOUND", treasure.type());
  }
}
