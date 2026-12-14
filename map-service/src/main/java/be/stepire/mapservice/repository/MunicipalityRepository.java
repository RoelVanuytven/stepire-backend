package be.stepire.mapservice.repository;

import be.stepire.mapservice.model.Municipality;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Leest en schrijft gemeenten. */
public interface MunicipalityRepository extends JpaRepository<Municipality, String> {

  /**
   * Alle gemeenten waarvan de straten ingeladen zijn, op naam.
   *
   * @return de ingeladen gemeenten
   */
  List<Municipality> findByLoadedAtIsNotNullOrderByNameAsc();

  /**
   * Zijn de straten van deze gemeente al ingeladen?
   *
   * @param id sleutel van de gemeente
   * @return true als de gemeente bestaat en ingeladen is
   */
  boolean existsByIdAndLoadedAtIsNotNull(String id);
}
