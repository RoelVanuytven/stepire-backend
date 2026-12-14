package be.stepire.authservice.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import be.stepire.authservice.exception.InvalidPlayerNameException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Unit test van het scheldwoordfilter op spelersnamen. */
class PlayerNameValidatorUnitTest {

  private final PlayerNameValidator validator = new PlayerNameValidator();

  @ParameterizedTest
  @ValueSource(strings = {"StapGraaf42", "Wandelaar", "Roel_VU", "Baron-van-Balen"})
  void testNormalNamesAreAllowed(String playerName) {
    assertDoesNotThrow(() -> validator.validate(playerName));
  }

  @ParameterizedTest
  @ValueSource(strings = {"klootzak", "KLOOTZAK", "xXklootzakXx", "Kl00tzak", "k_l-o_o-tzak"})
  void testBlockedWordsAreRefusedAlsoWhenDisguised(String playerName) {
    assertThrows(InvalidPlayerNameException.class, () -> validator.validate(playerName));
  }

  @Test
  void testRefusalHasClearMessage() {
    InvalidPlayerNameException ex =
        assertThrows(InvalidPlayerNameException.class, () -> validator.validate("sh1tHead"));

    assertEquals("INVALID_PLAYER_NAME", ex.getCode());
  }
}
