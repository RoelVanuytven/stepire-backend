package be.stepire.scoreservice.config;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Past bij het starten kolommen aan die Hibernate ({@code ddl-auto: update}) zelf niet wijzigt.
 *
 * <p>{@code game_event.type} werd in MySQL een ENUM met enkel de soorten van toen. Nieuwe soorten
 * (JUBILEE_TOMORROW, STORY_APPROVED, STORY_REJECTED) gaven daardoor "Data truncated for column
 * 'type'" en de melding ging verloren. De kolom wordt een VARCHAR(30), zoals in {@code GameEvent}.
 * Doet niets als de kolom al een VARCHAR is (nieuwe databank, of al aangepast).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SchemaMigration implements ApplicationRunner {

  static final String COLUMN_TYPE =
      "SELECT DATA_TYPE FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE()"
          + " AND TABLE_NAME = 'game_event' AND COLUMN_NAME = 'type'";

  static final String TO_VARCHAR = "ALTER TABLE game_event MODIFY type VARCHAR(30) NOT NULL";

  private final JdbcTemplate jdbc;

  @Override
  public void run(ApplicationArguments args) {
    try {
      List<String> types = jdbc.queryForList(COLUMN_TYPE, String.class);
      if (types.size() == 1 && "enum".equalsIgnoreCase(types.get(0))) {
        jdbc.execute(TO_VARCHAR);
        log.info("Schema: game_event.type is nu VARCHAR(30)");
      }
    } catch (DataAccessException ex) {
      log.warn("Schema: game_event.type niet aangepast: {}", ex.getMessage());
    }
  }
}
