package be.stepire.mapservice.config;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.filter.ShallowEtagHeaderFilter;

/** ETag en 304 op de kaartgegevens (sinds 0.18.0). */
class EtagConfigUnitTest {

  private static final String BODY = "[{\"streetId\":\"balen-olmen-kerkstraat\"}]";

  private final FilterRegistrationBean<ShallowEtagHeaderFilter> registration =
      new EtagConfig().etagFilter();

  private MockHttpServletResponse get(String ifNoneMatch) throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/map/streets");
    if (ifNoneMatch != null) {
      request.addHeader("If-None-Match", ifNoneMatch);
    }
    MockHttpServletResponse response = new MockHttpServletResponse();
    Filter filter = registration.getFilter();
    FilterChain controller =
        (req, res) -> {
          HttpServletResponse http = (HttpServletResponse) res;
          http.setHeader("X-Map-Complete", "true");
          http.setContentType("application/json");
          http.getOutputStream().write(BODY.getBytes(StandardCharsets.UTF_8));
        };
    filter.doFilter(request, response, controller);
    return response;
  }

  @Test
  void enkelDeKaartpadenKrijgenEenEtag() {
    assertThat(registration.getUrlPatterns())
        .containsExactlyInAnyOrder(
            "/api/map/streets", "/api/map/municipalities", "/api/map/municipalities/*/streets");
  }

  @Test
  void eersteVraagGeeftDeStratenMetEenEtag() throws Exception {
    MockHttpServletResponse response = get(null);

    assertThat(response.getStatus()).isEqualTo(200);
    assertThat(response.getHeader("ETag")).startsWith("\"").endsWith("\"");
    assertThat(response.getContentAsString()).isEqualTo(BODY);
  }

  @Test
  void zelfdeEtagGeeft304ZonderInhoudMaarMetDeKaartheader() throws Exception {
    String etag = get(null).getHeader("ETag");

    MockHttpServletResponse response = get(etag);

    assertThat(response.getStatus()).isEqualTo(304);
    assertThat(response.getContentAsByteArray()).isEmpty();
    assertThat(response.getHeader("X-Map-Complete")).isEqualTo("true");
  }

  @Test
  void andereEtagGeeftDeVolledigeStraten() throws Exception {
    MockHttpServletResponse response = get("\"verouderd\"");

    assertThat(response.getStatus()).isEqualTo(200);
    assertThat(response.getContentAsString()).isEqualTo(BODY);
  }
}
