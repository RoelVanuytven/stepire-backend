package be.stepire.authservice.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import be.stepire.authservice.AbstractIT;
import be.stepire.authservice.model.Player;
import be.stepire.authservice.repository.PlayerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** Integratietests voor registreren en inloggen, met een echte MySQL. */
class AuthControllerIT extends AbstractIT {

  private static final String VALID_REGISTRATION =
      """
      {"playerName":"StapGraaf42","email":"Stap@Example.com","password":"wandelen123",
       "isThirteenOrOlder":true}
      """;

  @Autowired private PlayerRepository playerRepository;

  @BeforeEach
  void cleanDatabase() {
    playerRepository.deleteAll();
  }

  @Test
  void testRegisterCreatesAccountAndReturnsToken() throws Exception {
    register(VALID_REGISTRATION)
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.token").isNotEmpty())
        .andExpect(jsonPath("$.player.playerName").value("StapGraaf42"))
        .andExpect(jsonPath("$.player.email").value("stap@example.com"))
        .andExpect(jsonPath("$.player.color").value("#C4552D"))
        .andExpect(jsonPath("$.player.points").value(0))
        .andExpect(jsonPath("$.player.passwordHash").doesNotExist());
  }

  @Test
  void testRegisterStoresPasswordAsBcryptHash() throws Exception {
    register(VALID_REGISTRATION).andExpect(status().isCreated());

    Player saved = playerRepository.findByEmail("stap@example.com").orElseThrow();

    assertNotEquals("wandelen123", saved.getPasswordHash());
    assertTrue(saved.getPasswordHash().startsWith("$2"));
  }

  @Test
  void testRegisterWithShortPasswordReturns400() throws Exception {
    register(
            """
            {"playerName":"StapGraaf42","email":"stap@example.com","password":"kort",
             "isThirteenOrOlder":true}
            """)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  void testRegisterWithInvalidEmailReturns400() throws Exception {
    register(
            """
            {"playerName":"StapGraaf42","email":"geen-adres","password":"wandelen123",
             "isThirteenOrOlder":true}
            """)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  void testRegisterUnderThirteenWithoutParentEmailReturns400() throws Exception {
    register(
            """
            {"playerName":"JongeStapper","email":"jong@example.com","password":"wandelen123",
             "isThirteenOrOlder":false}
            """)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("PARENT_EMAIL_REQUIRED"));
  }

  @Test
  void testRegisterUnderThirteenWithParentEmailSucceeds() throws Exception {
    register(
            """
            {"playerName":"JongeStapper","email":"jong@example.com","password":"wandelen123",
             "isThirteenOrOlder":false,"parentEmail":"ouder@example.com"}
            """)
        .andExpect(status().isCreated());

    Player saved = playerRepository.findByEmail("jong@example.com").orElseThrow();
    assertEquals("ouder@example.com", saved.getParentEmail());
  }

  @Test
  void testRegisterWithBlockedNameReturns400() throws Exception {
    register(
            """
            {"playerName":"Kl00tzak","email":"stap@example.com","password":"wandelen123",
             "isThirteenOrOlder":true}
            """)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PLAYER_NAME"));
  }

  @Test
  void testRegisterWithExistingNameReturns409() throws Exception {
    register(VALID_REGISTRATION).andExpect(status().isCreated());

    register(
            """
            {"playerName":"stapgraaf42","email":"ander@example.com","password":"wandelen123",
             "isThirteenOrOlder":true}
            """)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("PLAYER_ALREADY_EXISTS"));
  }

  @Test
  void testRegisterWithExistingEmailReturns409() throws Exception {
    register(VALID_REGISTRATION).andExpect(status().isCreated());

    register(
            """
            {"playerName":"AndereNaam","email":"stap@example.com","password":"wandelen123",
             "isThirteenOrOlder":true}
            """)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("PLAYER_ALREADY_EXISTS"));
  }

  @Test
  void testLoginWithCorrectPasswordReturnsToken() throws Exception {
    register(VALID_REGISTRATION).andExpect(status().isCreated());

    login("{\"email\":\"STAP@example.com\",\"password\":\"wandelen123\"}")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.token").isNotEmpty())
        .andExpect(jsonPath("$.player.playerName").value("StapGraaf42"));
  }

  @Test
  void testLoginWithWrongPasswordReturns401() throws Exception {
    register(VALID_REGISTRATION).andExpect(status().isCreated());

    login("{\"email\":\"stap@example.com\",\"password\":\"fout-wachtwoord\"}")
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
  }

  @Test
  void testLoginWithUnknownEmailReturns401() throws Exception {
    login("{\"email\":\"niemand@example.com\",\"password\":\"wandelen123\"}")
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
  }

  @Test
  void testLoginWithUnreadableBodyReturns400() throws Exception {
    login("dit is geen json").andExpect(status().isBadRequest());
  }

  private ResultActions register(String json) throws Exception {
    return mockMvc.perform(
        post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(json));
  }

  private ResultActions login(String json) throws Exception {
    return mockMvc.perform(
        post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(json));
  }
}
