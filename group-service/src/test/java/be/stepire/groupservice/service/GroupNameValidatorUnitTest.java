package be.stepire.groupservice.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import be.stepire.groupservice.exception.NameNotAllowedException;
import org.junit.jupiter.api.Test;

/** Unit tests: de scheldwoordfilter voor groepsnamen. */
class GroupNameValidatorUnitTest {

  private final GroupNameValidator validator = new GroupNameValidator();

  @Test
  void testNormalNameIsAllowed() {
    assertDoesNotThrow(() -> validator.validate("Chiro zondagwandeling"));
  }

  @Test
  void testBlockedWordAlsoWithDigitsIsRefused() {
    assertThrows(NameNotAllowedException.class, () -> validator.validate("De Kl00tzakken"));
  }
}
