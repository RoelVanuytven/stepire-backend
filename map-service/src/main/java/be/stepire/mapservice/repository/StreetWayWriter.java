package be.stepire.mapservice.repository;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Schrijft veel rijen in {@code street_way} in één keer.
 *
 * <p>Een grote stad heeft tienduizenden wegen. Via JPA zou elke rij een aparte vraag (en een extra
 * SELECT) kosten; met een batch van JDBC (en {@code rewriteBatchedStatements} in het adres van de
 * databank) gaan ze in enkele grote INSERTs.
 */
@Repository
@RequiredArgsConstructor
public class StreetWayWriter {

  private static final int BATCH_SIZE = 1000;

  private final JdbcTemplate jdbcTemplate;

  /**
   * Bewaart dat deze wegen bij de gemeente horen.
   *
   * @param municipalityId de gemeente
   * @param osmIds de OSM-id's van haar wegen (nog niet in de tabel)
   */
  public void insert(String municipalityId, List<Long> osmIds) {
    jdbcTemplate.batchUpdate(
        "insert into street_way (osm_id, municipality_id) values (?, ?)",
        osmIds,
        BATCH_SIZE,
        (statement, osmId) -> {
          statement.setLong(1, osmId);
          statement.setString(2, municipalityId);
        });
  }
}
