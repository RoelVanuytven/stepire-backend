package be.stepire.mapservice.repository;

import be.stepire.mapservice.model.StreetStory;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** De straatverhalen. */
public interface StreetStoryRepository extends JpaRepository<StreetStory, Long> {

  /**
   * Het verhaal van een straat.
   *
   * @param streetId de straat
   * @return het verhaal, als er een is
   */
  Optional<StreetStory> findByStreetId(String streetId);

  /**
   * De verhalen van een reeks straten.
   *
   * @param streetIds de straten
   * @return hun verhalen (straten zonder verhaal ontbreken)
   */
  List<StreetStory> findByStreetIdIn(Collection<String> streetIds);
}
