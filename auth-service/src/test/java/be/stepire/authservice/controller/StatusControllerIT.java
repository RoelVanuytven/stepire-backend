package be.stepire.authservice.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import be.stepire.authservice.AbstractIT;
import org.junit.jupiter.api.Test;

/** Integratietest van het status-endpoint. */
class StatusControllerIT extends AbstractIT {

  @Test
  void testGetStatusReturnsServiceName() throws Exception {
    mockMvc
        .perform(get("/api/auth/status"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.service").value("auth-service"));
  }
}
