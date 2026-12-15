package be.stepire.mapservice.mapper;

import be.stepire.mapservice.dto.DistrictResponse;
import be.stepire.mapservice.dto.MunicipalityResponse;
import be.stepire.mapservice.model.District;
import be.stepire.mapservice.model.Municipality;
import java.util.List;
import java.util.Locale;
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
        totalLengthMeters,
        provinceId(municipality.getProvince()),
        municipality.getLoadedAt() != null,
        municipality.hasBounds()
            ? List.of(
                municipality.getMinLon(),
                municipality.getMinLat(),
                municipality.getMaxLon(),
                municipality.getMaxLat())
            : null);
  }

  /**
   * De provincie als sleutel: kleine letters, spaties worden streepjes ("Vlaams-Brabant" wordt
   * "vlaams-brabant").
   *
   * @param province naam van de provincie, of null
   * @return de sleutel, of null
   */
  public static String provinceId(String province) {
    if (province == null || province.isBlank()) {
      return null;
    }
    return province.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "-");
  }
}
