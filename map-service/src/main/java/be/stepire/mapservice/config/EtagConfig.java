package be.stepire.mapservice.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.ShallowEtagHeaderFilter;

/**
 * ETag op de kaartgegevens (sinds 0.18.0): de straten en de lijst gemeenten krijgen een
 * vingerafdruk van hun inhoud in de header {@code ETag}. Stuurt de app die terug in {@code
 * If-None-Match} en is er niets veranderd (zelfde straten, zelfde eigenaars), dan antwoordt de
 * service {@code 304 Not Modified} zonder inhoud. Met traag internet scheelt dat veel: de app toont
 * dan wat ze al bewaard had.
 *
 * <p>De vingerafdruk wordt berekend na het opbouwen van het antwoord (de databank wordt dus nog
 * gevraagd); enkel het versturen valt weg. Caddy plakt bij gzip "-gzip" achter de ETag en haalt dat
 * er bij {@code If-None-Match} zelf weer af.
 */
@Configuration
public class EtagConfig {

  /** De paden met een ETag (zoals de map-service ze ziet, achter de gateway). */
  static final String[] PATHS = {
    "/api/map/streets", "/api/map/municipalities", "/api/map/municipalities/*/streets"
  };

  /**
   * Filter die de ETag zet en 304 geeft als de app al de juiste versie heeft.
   *
   * @return de filter, enkel voor {@link #PATHS}
   */
  @Bean
  public FilterRegistrationBean<ShallowEtagHeaderFilter> etagFilter() {
    FilterRegistrationBean<ShallowEtagHeaderFilter> registration =
        new FilterRegistrationBean<>(new ShallowEtagHeaderFilter());
    registration.addUrlPatterns(PATHS);
    registration.setName("etagFilter");
    return registration;
  }
}
