package be.stepire.authservice.service;

import be.stepire.authservice.dto.AuthResponse;
import be.stepire.authservice.dto.LoginRequest;
import be.stepire.authservice.dto.RegisterRequest;
import be.stepire.authservice.exception.InvalidCredentialsException;
import be.stepire.authservice.exception.ParentEmailRequiredException;
import be.stepire.authservice.exception.PlayerAlreadyExistsException;
import be.stepire.authservice.mapper.PlayerMapper;
import be.stepire.authservice.model.Player;
import be.stepire.authservice.repository.PlayerRepository;
import java.time.Clock;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registreren en inloggen: alle regels rond een account aanmaken en een token krijgen. */
@Service
@RequiredArgsConstructor
public class AuthService {

  /** Kleur die een nieuwe speler krijgt (terracotta uit de huisstijl). */
  public static final String DEFAULT_COLOR = "#C4552D";

  private final PlayerRepository playerRepository;
  private final PlayerMapper playerMapper;
  private final PlayerNameValidator playerNameValidator;
  private final PasswordEncoder passwordEncoder;
  private final TokenService tokenService;
  private final Clock clock;
  private final GameDataClient gameDataClient;

  /**
   * Maakt een account aan en logt de speler meteen in.
   *
   * @param request de gegevens uit het registratieformulier
   * @return token en profiel
   * @throws ParentEmailRequiredException jonger dan 13 zonder e-mailadres van een ouder
   * @throws PlayerAlreadyExistsException spelersnaam of e-mailadres bestaat al
   */
  @Transactional
  public AuthResponse register(RegisterRequest request) {
    String playerName = request.playerName().trim();
    String email = normalizeEmail(request.email());
    boolean isThirteenOrOlder = Boolean.TRUE.equals(request.isThirteenOrOlder());
    String parentEmail = isThirteenOrOlder ? null : normalizeEmail(request.parentEmail());

    if (!isThirteenOrOlder && parentEmail == null) {
      throw new ParentEmailRequiredException(
          "Ben je jonger dan 13? Geef dan het e-mailadres van een ouder op");
    }
    playerNameValidator.validate(playerName);
    if (playerRepository.existsByPlayerNameIgnoreCase(playerName)) {
      throw new PlayerAlreadyExistsException("Deze spelersnaam is al in gebruik");
    }
    if (playerRepository.existsByEmail(email)) {
      throw new PlayerAlreadyExistsException("Er bestaat al een account met dit e-mailadres");
    }

    Player player =
        Player.builder()
            .playerId(UUID.randomUUID().toString())
            .playerName(playerName)
            .email(email)
            .passwordHash(passwordEncoder.encode(request.password()))
            .color(DEFAULT_COLOR)
            .thirteenOrOlder(isThirteenOrOlder)
            .parentEmail(parentEmail)
            .createdAt(clock.instant())
            .build();
    Player saved = playerRepository.save(player);
    return playerMapper.toAuthResponse(tokenService.createToken(saved), saved);
  }

  /**
   * Controleert e-mailadres en wachtwoord en geeft een token terug.
   *
   * @param request e-mailadres en wachtwoord
   * @return token en profiel
   * @throws InvalidCredentialsException als het adres niet bestaat of het wachtwoord fout is
   */
  @Transactional(readOnly = true)
  public AuthResponse login(LoginRequest request) {
    Player player =
        playerRepository
            .findByEmail(normalizeEmail(request.email()))
            .orElseThrow(InvalidCredentialsException::new);
    if (!passwordEncoder.matches(request.password(), player.getPasswordHash())) {
      throw new InvalidCredentialsException();
    }
    return playerMapper.toAuthResponse(
        tokenService.createToken(player), player, gameDataClient.totalsOf(player.getPlayerId()));
  }

  /** E-mailadressen bewaren en vergelijken we altijd in kleine letters, zonder spaties. */
  private static String normalizeEmail(String email) {
    if (email == null || email.isBlank()) {
      return null;
    }
    return email.trim().toLowerCase(Locale.ROOT);
  }
}
