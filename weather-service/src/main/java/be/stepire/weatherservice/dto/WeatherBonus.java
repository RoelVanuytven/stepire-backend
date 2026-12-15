package be.stepire.weatherservice.dto;

/** De weerbonus van een wandeling. Hoogstens één tegelijk; regen gaat voor. */
public enum WeatherBonus {

  /** Geen bonus (ook bij hitte: daar belonen we niemand voor). */
  NONE,

  /** Het regende op de plaats en het moment van de wandeling (radar). */
  RAIN,

  /** Het vroor: kouder dan 0 °C. */
  FROST
}
