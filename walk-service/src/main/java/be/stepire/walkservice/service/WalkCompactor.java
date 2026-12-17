package be.stepire.walkservice.service;

import be.stepire.walkservice.model.GpsPointValue;
import be.stepire.walkservice.model.Walk;
import be.stepire.walkservice.model.WalkStatus;
import java.time.Clock;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Maakt een gescoorde wandeling zuinig (sinds 0.17.0).
 *
 * <p>De ruwe GPS-punten (plaats, tijd en nauwkeurigheid, elke 5 m een punt) zijn enkel nodig om de
 * punten te berekenen. Daarna bewaren we nog alleen het spoor voor de kaart, ingekort met {@link
 * TrackSimplifier}: een rechte straat wordt begin en einde, een bocht een paar punten. Het
 * resultaat (straten, punten, afstand) staat al in de wandeling en verandert niet.
 *
 * <p>Punten met een slechte nauwkeurigheid (dezelfde grens als bij het scoren) laten we eerst weg,
 * zodat een GPS-sprong niet als uitschieter in het spoor blijft staan.
 */
@Component
public class WalkCompactor {

  private final TrackSimplifier simplifier;
  private final TrackBuilder trackBuilder;
  private final Clock clock;
  private final double toleranceMeters;
  private final double maxAccuracyMeters;

  /**
   * Maakt de compactor.
   *
   * @param simplifier kort het spoor in
   * @param trackBuilder maakt de GeoJSON-lijn
   * @param clock klok
   * @param toleranceMeters hoeveel het spoor hoogstens mag afwijken (standaard 3 m)
   * @param maxAccuracyMeters punten minder nauwkeurig dan dit vallen weg (standaard 25 m)
   */
  public WalkCompactor(
      TrackSimplifier simplifier,
      TrackBuilder trackBuilder,
      Clock clock,
      @Value("${stepire.walk.compact.tolerance-meters:3}") double toleranceMeters,
      @Value("${stepire.walk.compact.max-accuracy-meters:25}") double maxAccuracyMeters) {
    this.simplifier = simplifier;
    this.trackBuilder = trackBuilder;
    this.clock = clock;
    this.toleranceMeters = toleranceMeters;
    this.maxAccuracyMeters = maxAccuracyMeters;
  }

  /**
   * Gooit de ruwe punten weg en kort het spoor in, als de wandeling gescoord is.
   *
   * @param walk de wandeling (wordt aangepast, niet bewaard)
   * @return true als er iets ingekort is
   */
  public boolean compact(Walk walk) {
    if (walk.getStatus() != WalkStatus.SCORED || walk.getPoints() == null) {
      return false;
    }
    List<GpsPointValue> raw = walk.getPoints();
    // Punten in de privacyzone telden mee voor de punten, maar komen niet in het spoor.
    List<GpsPointValue> visible = raw.stream().filter(point -> !point.hidden()).toList();
    List<GpsPointValue> accurate =
        visible.stream().filter(point -> point.accuracyMeters() <= maxAccuracyMeters).toList();
    List<GpsPointValue> kept =
        simplifier.simplify(accurate.size() >= 2 ? accurate : visible, toleranceMeters);
    walk.setTrack(trackBuilder.build(kept));
    walk.setRawPointCount(raw.size());
    walk.setPoints(null);
    walk.setCompactedAt(clock.instant());
    return true;
  }
}
