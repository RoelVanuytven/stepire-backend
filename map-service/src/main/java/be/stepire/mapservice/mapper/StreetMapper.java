package be.stepire.mapservice.mapper;

import be.stepire.mapservice.dto.StreetResponse;
import be.stepire.mapservice.model.Street;
import org.springframework.stereotype.Component;

/** Zet een straat om naar wat de app krijgt. */
@Component
public class StreetMapper {

  /**
   * Zet een straat om. De eigenaar is nog leeg: punten en eigenaars komen in fase 4 van de
   * score-service.
   *
   * @param street de straat
   * @return de straat voor de app
   */
  public StreetResponse toResponse(Street street) {
    return new StreetResponse(
        street.getStreetId(),
        street.getName(),
        street.getDistrictId(),
        street.getLengthMeters(),
        street.getGeometry(),
        null,
        null);
  }
}
