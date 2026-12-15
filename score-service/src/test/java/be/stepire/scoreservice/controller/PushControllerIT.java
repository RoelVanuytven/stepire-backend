package be.stepire.scoreservice.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import be.stepire.scoreservice.AbstractIT;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** Integratietest: gsm's aan- en afmelden voor pushmeldingen, met een echte MySQL. */
class PushControllerIT extends AbstractIT {

  private static final String A = "aaaaaaaa-0000-0000-0000-000000000001";
  private static final String B = "bbbbbbbb-0000-0000-0000-000000000002";

  private void register(String player, String token) throws Exception {
    mockMvc
        .perform(
            post("/api/notifications/devices")
                .header("X-Player-Id", player)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + token + "\",\"platform\":\"android\"}"))
        .andExpect(status().isNoContent());
  }

  @Test
  void testRegisterMovesTokenToTheLastPlayerAndUnregisterRemovesIt() throws Exception {
    register(A, "gsm-1");
    register(A, "gsm-1");
    assertEquals(1, deviceRepository.count());

    register(B, "gsm-1");
    assertEquals(B, deviceRepository.findByToken("gsm-1").orElseThrow().getPlayerId());

    mockMvc
        .perform(delete("/api/notifications/devices/gsm-1").header("X-Player-Id", A))
        .andExpect(status().isNoContent());
    assertEquals(1, deviceRepository.count());
    mockMvc
        .perform(delete("/api/notifications/devices/gsm-1").header("X-Player-Id", B))
        .andExpect(status().isNoContent());
    assertEquals(0, deviceRepository.count());
  }

  @Test
  void testEmptyTokenIs400AndDeletedAccountLosesItsPhones() throws Exception {
    mockMvc
        .perform(
            post("/api/notifications/devices")
                .header("X-Player-Id", A)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

    register(A, "gsm-2");
    mockMvc
        .perform(delete("/api/internal/players/" + A + "/scores"))
        .andExpect(status().isNoContent());
    assertTrue(deviceRepository.findByPlayerId(A).isEmpty());
  }
}
