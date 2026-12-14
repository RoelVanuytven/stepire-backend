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
 */
public record WalkRequest(
    @Size(max = 60) String name,
    @NotNull Instant startedAt,
    @NotNull Instant endedAt,
    @NotNull @Size(min = 2, max = 20_000) List<@Valid @NotNull GpsPointRequest> points) {}
