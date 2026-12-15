package be.stepire.mapservice.mapper;

import be.stepire.mapservice.dto.OwnerInfo;
import be.stepire.mapservice.dto.StreetBirthday;
import be.stepire.mapservice.dto.StreetDates;
import be.stepire.mapservice.dto.StreetResponse;
import be.stepire.mapservice.model.Street;
import org.springframework.stereotype.Component;

/** Zet een straat om naar wat de app krijgt. */
@Component
public class StreetMapper {

  /**
   * Zet een straat om, met haar eigenaar (uit de score-service). De deelgemeente moet mee opgehaald
   * zijn (zie {@code StreetRepository#findInBounds}) voor de sleutel van de gemeente.
   *
   * @param street de straat
   * @param owner de eigenaar, of null als de straat vrij is
   * @param provinceId provincie van de straat, of null
   * @param golden de straat is vandaag goud
   * @param birthday vandaag jarig, of null
   * @param dates de dagen waarop de straat jarig is, of null
   * @return de straat voor de app
   */
  public StreetResponse toResponse(
      Street street,
      OwnerInfo owner,
      String provinceId,
      boolean golden,
      StreetBirthday birthday,
      StreetDates dates) {
    return new StreetResponse(
        street.getStreetId(),
        street.getName(),
        street.getDistrictId(),
        street.getDistrict() == null ? null : street.getDistrict().getMunicipalityId(),
        street.getLengthMeters(),
        street.getGeometry(),
        owner == null ? null : owner.playerName(),
        owner == null ? null : owner.color(),
        provinceId,
        golden,
        birthday,
        dates == null ? null : dates.anniversaries());
  }
}
