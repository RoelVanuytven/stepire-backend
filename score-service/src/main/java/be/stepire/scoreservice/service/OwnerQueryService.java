package be.stepire.scoreservice.service;

import be.stepire.scoreservice.dto.MunicipalityTotal;
import be.stepire.scoreservice.dto.OwnerResponse;
import be.stepire.scoreservice.dto.PlayerSummary;
import be.stepire.scoreservice.dto.PlayerTotalsResponse;
import be.stepire.scoreservice.model.StreetOwner;
import be.stepire.scoreservice.repository.StreetOwnerRepository;
import be.stepire.scoreservice.repository.StreetScoreRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Wat andere services opvragen: de eigenaars van straten en de totalen van een speler. */
@Service
@RequiredArgsConstructor
public class OwnerQueryService {

  private final StreetOwnerRepository ownerRepository;
  private final StreetScoreRepository scoreRepository;
  private final PlayerClient playerClient;
  private final DailyRulesService dailyRulesService;

  /**
   * De eigenaars van straten, met naam en kleur. Vrije straten ontbreken.
   *
   * @param streetIds de straten
   * @return de eigenaars
   */
  @Transactional(readOnly = true)
  public List<OwnerResponse> owners(List<String> streetIds) {
    List<StreetOwner> owners = ownerRepository.findAllById(streetIds);
    Map<String, PlayerSummary> players =
        playerClient.lookup(owners.stream().map(StreetOwner::getPlayerId).toList());
    return owners.stream()
        .map(owner -> {
          PlayerSummary player = players.get(owner.getPlayerId());
          return new OwnerResponse(
              owner.getStreetId(),
              owner.getPlayerId(),
              player == null ? null : player.playerName(),
              player == null ? null : player.color(),
              owner.getPoints());
        })
        .toList();
  }

  /**
   * Rijk en punten van een speler.
   *
   * @param playerId de speler
   * @return zijn totalen (0 als hij nog niet gewandeld heeft)
   */
  @Transactional(readOnly = true)
  public PlayerTotalsResponse totals(String playerId) {
    List<MunicipalityTotal> municipalities =
        ownerRepository.sumLengthPerMunicipalityByPlayerId(playerId).stream()
            .sorted(Comparator.comparingLong(MunicipalityTotal::empireMeters).reversed())
            .toList();
    return new PlayerTotalsResponse(
        ownerRepository.sumLengthByPlayerId(playerId),
        scoreRepository.sumPointsByPlayerId(playerId),
        municipalities,
        dailyRulesService.status(playerId));
  }

  /**
   * Welke van deze straten de speler al eens wandelde (voor de lusplanner: nieuwe straten x2).
   *
   * @param playerId de speler
   * @param streetIds de straten
   * @return de straten waar hij al punten haalde
   */
  @Transactional(readOnly = true)
  public List<String> knownStreets(String playerId, List<String> streetIds) {
    return streetIds.isEmpty()
        ? List.of()
        : scoreRepository.findKnownStreetIds(playerId, streetIds);
  }
}
