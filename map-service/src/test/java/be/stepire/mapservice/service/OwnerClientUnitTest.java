package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import be.stepire.mapservice.dto.OwnerInfo;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Unit tests van de client naar de score-service, met een nagemaakte score-service. */
class OwnerClientUnitTest {

  private MockRestServiceServer score;
  private OwnerClient client;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder().baseUrl("http://score");
    score = MockRestServiceServer.bindTo(builder).build();
    client = new OwnerClient(builder.build());
  }

  @Test
  void testOwnersAreReturnedPerStreet() {
    score
        .expect(requestTo("http://score/api/internal/owners"))
        .andExpect(jsonPath("$.streetIds[1]").value("b"))
        .andRespond(
            withSuccess(
                "[{\"streetId\":\"a\",\"playerId\":\"p\",\"playerName\":\"StapGraaf42\","
                    + "\"color\":\"#C4552D\",\"points\":50}]",
                MediaType.APPLICATION_JSON));

    Map<String, OwnerInfo> owners = client.owners(List.of("a", "b"));

    assertEquals(1, owners.size());
    assertEquals("#C4552D", owners.get("a").color());
    score.verify();
  }

  @Test
  void testScoreServiceDownGivesNoOwners() {
    score.expect(requestTo("http://score/api/internal/owners")).andRespond(withServerError());

    assertTrue(client.owners(List.of("a")).isEmpty());
  }

  @Test
  void testNoStreetsAsksNothing() {
    assertTrue(client.owners(List.of()).isEmpty());
    score.verify();
  }
}
