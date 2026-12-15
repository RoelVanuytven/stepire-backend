package be.stepire.scoreservice.service;

import be.stepire.scoreservice.dto.PlayerTotal;
import be.stepire.scoreservice.dto.RankingArea;
import be.stepire.scoreservice.repository.StreetOwnerRepository;
import be.stepire.scoreservice.repository.StreetScoreRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Rekent de totalen van een gebied uit in MySQL (de bron): rijk uit {@code street_owner}, punten
 * uit {@code street_score}. Loopt in een eigen, nieuwe transactie, omdat de {@link RankingIndexer}
 * pas werkt nadat de transactie van een wandeling bewaard is.
 */
@Service
@RequiredArgsConstructor
public class RankingCalculator {

  private final StreetScoreRepository scoreRepository;
  private final StreetOwnerRepository ownerRepository;

  /**
   * Rijk per speler in het gebied.
   *
   * @param area het gebied
   * @return per speler de lengte van zijn straten daar (enkel spelers met een rijk)
   */
  @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
  public Map<String, Long> empire(RankingArea area) {
    List<PlayerTotal> totals =
        switch (area.level()) {
          case STREET -> ownerRepository.sumLengthPerPlayerInStreet(area.areaId());
          case DISTRICT -> ownerRepository.sumLengthPerPlayerInDistrict(area.areaId());
          case MUNICIPALITY -> ownerRepository.sumLengthPerPlayerInMunicipality(area.areaId());
          case PROVINCE -> ownerRepository.sumLengthPerPlayerInProvince(area.areaId());
          case COUNTRY -> ownerRepository.sumLengthPerPlayerInCountry();
        };
    return toMap(totals);
  }

  /**
   * Punten per speler in het gebied.
   *
   * @param area het gebied
   * @return per speler zijn punten daar (enkel spelers met punten)
   */
  @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
  public Map<String, Long> points(RankingArea area) {
    List<PlayerTotal> totals =
        switch (area.level()) {
          case STREET -> scoreRepository.sumPointsPerPlayerInStreet(area.areaId());
          case DISTRICT -> scoreRepository.sumPointsPerPlayerInDistrict(area.areaId());
          case MUNICIPALITY -> scoreRepository.sumPointsPerPlayerInMunicipality(area.areaId());
          case PROVINCE -> scoreRepository.sumPointsPerPlayerInProvince(area.areaId());
          case COUNTRY -> scoreRepository.sumPointsPerPlayerInCountry();
        };
    return toMap(totals);
  }

  private Map<String, Long> toMap(List<PlayerTotal> totals) {
    Map<String, Long> result = new LinkedHashMap<>();
    totals.stream()
        .filter(total -> total.total() != null && total.total() > 0)
        .forEach(total -> result.put(total.playerId(), total.total()));
    return result;
  }
}
