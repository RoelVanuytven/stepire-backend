package be.stepire.walkservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

/**
 * Een nieuwe wandeling, zoals de app ze doorstuurt.
 *
 * @param name naam; leeg = "Wandeling van &lt;datum&gt;"
 * @param startedAt begin
 * @param endedAt einde (na het begin, hoogstens 12 uur later)
 * @param points de GPS-punten (2 tot 20 000)
 * @param groupWalkId groepswandeling waaraan de speler deelnam, of null
 */
public record WalkRequest(
    @Size(max = 60) String name,
    @NotNull Instant startedAt,
    @NotNull Instant endedAt,
    @NotNull @Size(min = 2, max = 20_000) List<@Valid @NotNull GpsPointRequest> points,
    @Size(max = 36) String groupWalkId) {

  /**
   * Een wandeling zonder groepswandeling.
   *
   * @param name naam
   * @param startedAt begin
   * @param endedAt einde
   * @param points de GPS-punten
   */
  public WalkRequest(
      String name, Instant startedAt, Instant endedAt, List<GpsPointRequest> points) {
    this(name, startedAt, endedAt, points, null);
  }
}
