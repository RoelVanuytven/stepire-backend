package be.stepire.mapservice.mapper;

import be.stepire.mapservice.dto.DistrictResponse;
import be.stepire.mapservice.dto.MunicipalityResponse;
import be.stepire.mapservice.model.District;
import be.stepire.mapservice.model.Municipality;
import java.util.List;
import org.springframework.stereotype.Component;

/** Zet een gemeente met haar deelgemeenten om naar wat de app krijgt. */
@Component
public class MunicipalityMapper {

  /**
   * Zet een gemeente om.
   *
   * @param municipality de gemeente
   * @param districts haar deelgemeenten
   * @param totalLengthMeters totale stratenlengte
   * @return de gemeente voor de app
   */
  public MunicipalityResponse toResponse(
      Municipality municipality, List<District> districts, long totalLengthMeters) {
    return new MunicipalityResponse(
        municipality.getId(),
        municipality.getName(),
        List.of(municipality.getCenterLon(), municipality.getCenterLat()),
        districts.stream()
            .map(district -> new DistrictResponse(district.getId(), district.getName()))
            .toList(),
        totalLengthMeters);
  }
}
