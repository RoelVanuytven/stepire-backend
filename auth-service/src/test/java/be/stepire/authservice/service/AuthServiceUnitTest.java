package be.stepire.authservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import be.stepire.authservice.dto.AuthResponse;
import be.stepire.authservice.dto.LoginRequest;
import be.stepire.authservice.dto.MunicipalityEmpire;
import be.stepire.authservice.dto.PlayerTotals;
import be.stepire.authservice.dto.RegisterRequest;
import be.stepire.authservice.exception.InvalidCredentialsException;
import be.stepire.authservice.exception.ParentEmailRequiredException;
import be.stepire.authservice.exception.PlayerAlreadyExistsException;
import be.stepire.authservice.mapper.PlayerMapper;
import be.stepire.authservice.model.Player;
import be.stepire.authservice.repository.PlayerRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Unit test van de registratie- en inlogregels, zonder Spring of databank (Mockito). */
@ExtendWith(MockitoExtension.class)
class AuthServiceUnitTest {

  private static final Instant FIXED_TIME = Instant.parse("2027-01-29T12:00:00Z");

  @Mock private PlayerRepository playerRepository;
  @Mock private PasswordEncoder passwordEncoder;
  @Mock private TokenService tokenService;
  @Mock private GameDataClient gameDataClient;

  private AuthService authService;

  @BeforeEach
  void setUp() {
    authService =
        new AuthService(
            playerRepository,
            new PlayerMapper(),
            new PlayerNameValidator(),
            passwordEncoder,
            tokenService,
            Clock.fixed(FIXED_TIME, ZoneOffset.UTC),
            gameDataClient);
  }

  @Test
  void testRegisterSavesHashedPasswordAndLowercaseEmail() {
    // Arrange
    RegisterRequest request =
        new RegisterRequest("StapGraaf42", " Stap@Example.COM ", "wandelen123", true, null);
    when(passwordEncoder.encode("wandelen123")).thenReturn("gehasht");
    when(playerRepository.save(any(Player.class))).thenAnswer(call -> call.getArgument(0));
    when(tokenService.createToken(any(Player.class))).thenReturn("het-token");

    // Act
    AuthResponse response = authService.register(request);

    // Assert
    ArgumentCaptor<Player> saved = ArgumentCaptor.forClass(Player.class);
    verify(playerRepository).save(saved.capture());
    assertEquals("stap@example.com", saved.getValue().getEmail());
    assertEquals("gehasht", saved.getValue().getPasswordHash());
    assertEquals(FIXED_TIME, saved.getValue().getCreatedAt());
    assertEquals(AuthService.DEFAULT_COLOR, saved.getValue().getColor());
    assertEquals("het-token", response.token());
    assertEquals("StapGraaf42", response.player().playerName());
  }

  @Test
  void testRegisterUnderThirteenWithoutParentEmailIsRefused() {
    // Arrange
    RegisterRequest request =
        new RegisterRequest("JongeStapper", "jong@example.com", "wandelen123", false, " ");

    // Act + Assert
    assertThrows(ParentEmailRequiredException.class, () -> authService.register(request));
    verify(playerRepository, never()).save(any());
  }

  @Test
  void testRegisterThirteenOrOlderIgnoresParentEmail() {
    // Arrange
    RegisterRequest request =
        new RegisterRequest(
            "StapGraaf42", "stap@example.com", "wandelen123", true, "ouder@example.com");
    when(playerRepository.save(any(Player.class))).thenAnswer(call -> call.getArgument(0));

    // Act
    authService.register(request);

    // Assert
    ArgumentCaptor<Player> saved = ArgumentCaptor.forClass(Player.class);
    verify(playerRepository).save(saved.capture());
    assertNull(saved.getValue().getParentEmail());
  }

  @Test
  void testRegisterWithExistingNameIsRefused() {
    // Arrange
    RegisterRequest request =
        new RegisterRequest("StapGraaf42", "stap@example.com", "wandelen123", true, null);
    when(playerRepository.existsByPlayerNameIgnoreCase("StapGraaf42")).thenReturn(true);

    // Act + Assert
    assertThrows(PlayerAlreadyExistsException.class, () -> authService.register(request));
    verify(playerRepository, never()).save(any());
  }

  @Test
  void testRegisterWithExistingEmailIsRefused() {
    // Arrange
    RegisterRequest request =
        new RegisterRequest("StapGraaf42", "stap@example.com", "wandelen123", true, null);
    when(playerRepository.existsByEmail("stap@example.com")).thenReturn(true);

    // Act + Assert
    assertThrows(PlayerAlreadyExistsException.class, () -> authService.register(request));
  }

  @Test
  void testLoginWithCorrectPasswordReturnsTokenAndTotals() {
    // Arrange
    Player player =
        Player.builder().playerId("p1").playerName("Stap").passwordHash("gehasht").build();
    when(playerRepository.findByEmail("stap@example.com")).thenReturn(Optional.of(player));
    when(passwordEncoder.matches("wandelen123", "gehasht")).thenReturn(true);
    when(tokenService.createToken(player)).thenReturn("het-token");
    when(gameDataClient.totalsOf("p1"))
        .thenReturn(new PlayerTotals(6100, 1293, List.of(new MunicipalityEmpire("balen", 5200))));

    // Act
    AuthResponse response = authService.login(new LoginRequest("Stap@example.com", "wandelen123"));

    // Assert
    assertEquals("het-token", response.token());
    assertEquals(6100, response.player().empireMeters());
    assertEquals(1293, response.player().points());
    assertEquals("balen", response.player().empireByMunicipality().getFirst().municipalityId());
  }

  @Test
  void testLoginWithWrongPasswordIsRefused() {
    // Arrange
    Player player = Player.builder().passwordHash("gehasht").build();
    when(playerRepository.findByEmail("stap@example.com")).thenReturn(Optional.of(player));
    when(passwordEncoder.matches("fout", "gehasht")).thenReturn(false);

    // Act + Assert
    LoginRequest request = new LoginRequest("stap@example.com", "fout");
    assertThrows(InvalidCredentialsException.class, () -> authService.login(request));
  }

  @Test
  void testLoginWithUnknownEmailIsRefused() {
    // Arrange
    when(playerRepository.findByEmail("niemand@example.com")).thenReturn(Optional.empty());

    // Act + Assert
    LoginRequest request = new LoginRequest("niemand@example.com", "wandelen123");
    assertThrows(InvalidCredentialsException.class, () -> authService.login(request));
  }
}
