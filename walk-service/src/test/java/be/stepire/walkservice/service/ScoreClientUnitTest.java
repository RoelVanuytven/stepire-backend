package be.stepire.walkservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import be.stepire.walkservice.TestWalks;
import be.stepire.walkservice.dto.ScoreWalkRequest;
import be.stepire.walkservice.dto.ScoreWalkResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Unit tests van de client naar de score-service, met een nagemaakte score-service. */
class ScoreClientUnitTest {

  private MockRestServiceServer server;
  private ScoreClient client;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder().baseUrl("http://score");
    server = MockRestServiceServer.bindTo(builder).build();
    client = new ScoreClient(builder.build());
  }

  @Test
  void testPostsWalkToInternalEndpointAndReadsResult() {
    server
        .expect(requestTo("http://score/api/internal/scores/walks"))
        .andExpect(method(HttpMethod.POST))
        .andExpect(jsonPath("$.walkId").value("w1"))
        .andExpect(jsonPath("$.points.length()").value(3))
        .andRespond(
            withSuccess(
                "{\"distanceMeters\":480,\"points\":96,\"streets\":[{\"streetId\":\"s\","
                    + "\"name\":\"Kerkstraat\",\"points\":96,\"conquered\":true}],\"extra\":1}",
                MediaType.APPLICATION_JSON));

    ScoreWalkResponse result = client.score(request());

    assertEquals(96, result.points());
    assertEquals("Kerkstraat", result.streets().getFirst().name());
    server.verify();
  }

  @Test
  void testServerErrorBecomesRestClientException() {
    server
        .expect(requestTo("http://score/api/internal/scores/walks"))
        .andRespond(withServerError());

    assertThrows(RestClientException.class, () -> client.score(request()));
  }

  private ScoreWalkRequest request() {
    return new ScoreWalkRequest(
        "w1",
        "p1",
        TestWalks.START,
        TestWalks.START.plusSeconds(30),
        TestWalks.walk(null, 3).points(),
        "NONE",
        null);
  }
}
