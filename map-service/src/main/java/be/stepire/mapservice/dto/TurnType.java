package be.stepire.mapservice.dto;

/**
 * Soort instructie in een lus, voor de gesproken route in de app. Rechts = met de klok mee.
 *
 * <ul>
 *   <li>{@code START}: vertrek (de eerste straat)
 *   <li>{@code STRAIGHT}: rechtdoor een andere straat in (minder dan 25°)
 *   <li>{@code SLIGHT_LEFT}/{@code SLIGHT_RIGHT}: flauwe bocht (25° tot 60°)
 *   <li>{@code LEFT}/{@code RIGHT}: afslaan (60° tot 150°)
 *   <li>{@code U_TURN}: omkeren (150° of meer)
 *   <li>{@code FINISH}: terug aan het vertrekpunt
 * </ul>
 */
public enum TurnType {
  START,
  STRAIGHT,
  SLIGHT_LEFT,
  SLIGHT_RIGHT,
  LEFT,
  RIGHT,
  U_TURN,
  FINISH
}
