package be.stepire.mapservice.repository;

import be.stepire.mapservice.model.StoryDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** De dagen waarop straten jarig zijn. */
public interface StoryDateRepository extends JpaRepository<StoryDate, Long> {

  /**
   * De dagen van een reeks straten.
   *
   * @param streetIds de straten
   * @return hun dagen
   */
  List<StoryDate> findByStreetIdIn(Collection<String> streetIds);

  /**
   * De dagen van één straat, in de volgorde van het jaar.
   *
   * @param streetId de straat
   * @return de dagen
   */
  List<StoryDate> findByStreetIdOrderByMonthAscDayAsc(String streetId);

  /**
   * Alle straten die op een dag van het jaar jarig zijn.
   *
   * @param month maand
   * @param day dag
   * @return de dagen
   */
  List<StoryDate> findByMonthAndDay(int month, int day);

  /**
   * Wist de dagen van een straat (voor ze opnieuw ingevuld worden).
   *
   * @param streetId de straat
   */
  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query("delete from StoryDate d where d.streetId = :streetId")
  void deleteByStreetId(@Param("streetId") String streetId);
}
