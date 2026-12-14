package be.stepire.authservice.dto;

/**
 * Antwoord na registreren of inloggen.
 *
 * @param token JWT dat de app meestuurt in de header {@code Authorization: Bearer <token>}
 * @param player het profiel van de ingelogde speler
 */
public record AuthResponse(String token, PlayerResponse player) {}
