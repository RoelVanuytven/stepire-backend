package be.stepire.scoreservice.service;

import be.stepire.scoreservice.dto.StreetArea;
import be.stepire.scoreservice.model.StreetOwner;
import be.stepire.scoreservice.model.StreetScore;
import be.stepire.scoreservice.repository.StreetOwnerRepository;
import be.stepire.scoreservice.repository.StreetScoreRepository;
import java.time.Instant;
import java.util.Comparator;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Beslist wie de eigenaar van een straat is: de speler met de meeste punten. Bij een gelijke stand
 * blijft wie die stand eerst bereikte.
 */
@Service
@RequiredArgsConstructor
public class OwnershipService {

  /** Meeste punten eerst; bij gelijke punten wie ze het vroegst had. */
  static final Comparator<StreetScore> RANKING =
      Comparator.comparingInt(StreetScore::getPoints)
          .reversed()
          .thenComparing(StreetScore::getReachedAt);

  private final StreetScoreRepository scoreRepository;
  private final StreetOwnerRepository ownerRepository;

  /**
   * De huidige eigenaar van een straat.
   *
   * @param streetId de straat
   * @return de speler, of leeg als de straat vrij is
   */
  public Optional<String> ownerOf(String streetId) {
    return ownerRepository.findById(streetId).map(StreetOwner::getPlayerId);
  }

  /**
   * Berekent de eigenaar opnieuw uit de punten en bewaart hem. Moet binnen een transactie lopen.
   *
   * @param street de straat met haar lengte (telt mee in het rijk) en gebieden (voor de rankings)
   * @param now tijdstip, voor "eigenaar sinds"
   * @return de nieuwe eigenaar, of leeg als niemand nog punten heeft
   */
  public Optional<String> recompute(StreetArea street, Instant now) {
    String streetId = street.streetId();
    Optional<StreetScore> best =
        scoreRepository.findByStreetId(streetId).stream()
            .filter(score -> score.getPoints() > 0)
            .min(RANKING);
    if (best.isEmpty()) {
      ownerRepository.deleteById(streetId);
      return Optional.empty();
    }
    StreetScore winner = best.get();
    StreetOwner owner = ownerRepository.findById(streetId).orElse(null);
    if (owner == null || !owner.getPlayerId().equals(winner.getPlayerId())) {
      owner =
          StreetOwner.builder()
              .streetId(streetId)
              .playerId(winner.getPlayerId())
              .since(now)
              .build();
    }
    owner.setPoints(winner.getPoints());
    owner.setLengthMeters(street.lengthMeters());
    owner.setDistrictId(street.districtId());
    owner.setMunicipalityId(street.municipalityId());
    if (street.provinceId() != null) {
      owner.setProvinceId(street.provinceId());
    }
    ownerRepository.save(owner);
    return Optional.of(winner.getPlayerId());
  }
}
