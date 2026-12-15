package be.stepire.scoreservice.config;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;

/** Unit tests voor {@link SchemaMigration}. */
class SchemaMigrationTest {

  private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
  private final SchemaMigration migration = new SchemaMigration(jdbc);

  @Test
  void enumColumnBecomesVarchar() {
    when(jdbc.queryForList(SchemaMigration.COLUMN_TYPE, String.class)).thenReturn(List.of("enum"));
    migration.run(null);
    verify(jdbc).execute(SchemaMigration.TO_VARCHAR);
  }

  @Test
  void varcharColumnStaysAsItIs() {
    when(jdbc.queryForList(SchemaMigration.COLUMN_TYPE, String.class))
        .thenReturn(List.of("varchar"));
    migration.run(null);
    verify(jdbc, never()).execute(anyString());
  }

  @Test
  void missingTableDoesNothing() {
    when(jdbc.queryForList(SchemaMigration.COLUMN_TYPE, String.class)).thenReturn(List.of());
    migration.run(null);
    verify(jdbc, never()).execute(anyString());
  }

  @Test
  void databaseErrorDoesNotStopTheService() {
    when(jdbc.queryForList(SchemaMigration.COLUMN_TYPE, String.class))
        .thenThrow(new DataAccessResourceFailureException("weg"));
    migration.run(null);
    verify(jdbc, never()).execute(anyString());
  }
}
