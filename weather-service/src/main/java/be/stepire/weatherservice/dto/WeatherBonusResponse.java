package be.stepire.weatherservice.dto;

/**
 * De weerbonus, zoals de app en de walk-service ze krijgen.
 *
 * @param bonus NONE, RAIN of FROST
 * @param multiplier vermenigvuldiger van de punten (1 zonder bonus)
 * @param raining regende het; null als geen enkele radar antwoordde
 * @param temperatureCelsius temperatuur; null als geen enkele bron antwoordde
 * @param source welke bronnen antwoordden, bv. "LibreWXR + MET Norway"
 */
public record WeatherBonusResponse(
    WeatherBonus bonus,
    double multiplier,
    Boolean raining,
    Double temperatureCelsius,
    String source) {}
