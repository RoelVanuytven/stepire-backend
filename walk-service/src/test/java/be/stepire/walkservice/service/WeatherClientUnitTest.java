package be.stepire.walkservice.service;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import be.stepire.walkservice.TestWalks;
import be.stepire.walkservice.mapper.WalkMapper;
import be.stepire.walkservice.model.GpsPointValue;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Unit tests: de weerbonus vragen, en NONE als het niet lukt. */
class WeatherClientUnitTest {

  private final RestClient.Builder builder = RestClient.builder().baseUrl("http://weather");
  private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
  private final WeatherClient client = new WeatherClient(builder.build());
  private final List<GpsPointValue> points =
      new WalkMapper().toValues(TestWalks.walk(null, 5).points());

  private String ask() {
    return client.bonusFor(points, TestWalks.START, TestWalks.START.plusSeconds(600));
  }

  @Test
  void testBonusOfTheMiddlePointIsAsked() {
    server
        .expect(requestTo("http://weather/api/internal/weather/walk-bonus"))
        .andExpect(content().string(containsString("\"lat\":" + points.get(2).lat())))
        .andRespond(
            withSuccess(
                "{\"bonus\":\"FROST\",\"multiplier\":1.5,\"source\":\"MET Norway\"}",
                MediaType.APPLICATION_JSON));

    assertEquals("FROST", ask());
    server.verify();
  }

  @Test
  void testServiceDownMeansNoBonus() {
    server
        .expect(requestTo("http://weather/api/internal/weather/walk-bonus"))
        .andRespond(withServerError());

    assertEquals("NONE", ask());
  }

  @Test
  void testUnknownBonusMeansNoBonus() {
    server
        .expect(requestTo("http://weather/api/internal/weather/walk-bonus"))
        .andRespond(withSuccess("{\"bonus\":\"HEAT\"}", MediaType.APPLICATION_JSON));

    assertEquals("NONE", ask());
  }

  @Test
  void testNoPointsMeansNoBonusWithoutAsking() {
    assertEquals("NONE", client.bonusFor(List.of(), TestWalks.START, TestWalks.START));
    server.verify();
  }
}
