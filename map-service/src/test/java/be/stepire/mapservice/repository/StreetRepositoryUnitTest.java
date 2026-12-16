package be.stepire.mapservice.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.withSettings;

import be.stepire.mapservice.model.Street;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Straten in een gebied: eerst de sleutels via de index, dan de straten zelf. */
class StreetRepositoryUnitTest {

  private final StreetRepository repository =
      mock(StreetRepository.class, withSettings().defaultAnswer(CALLS_REAL_METHODS));

  @Test
  void zoektDeSleutelsInEenStrookVanEenHalveGraadBreed() {
    Street street = new Street();
    doReturn(List.of(7L, 3L))
        .when(repository)
        .findIdsInBounds(5.168 - 0.5, 5.168, 51.17, 5.184, 51.18);
    doReturn(List.of(street)).when(repository).findWithDistrict(List.of(7L, 3L));

    assertThat(repository.findInBounds(5.168, 51.17, 5.184, 51.18)).containsExactly(street);
  }

  @Test
  void zonderSleutelsGeenTweedeVraag() {
    doReturn(List.of()).when(repository).findIdsInBounds(4.0 - 0.5, 4.0, 50.0, 4.05, 50.05);

    assertThat(repository.findInBounds(4.0, 50.0, 4.05, 50.05)).isEmpty();
    verify(repository, never()).findWithDistrict(anyCollection());
  }
}
