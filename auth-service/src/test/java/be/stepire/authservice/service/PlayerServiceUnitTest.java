package be.stepire.authservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import be.stepire.authservice.dto.MunicipalityEmpire;
import be.stepire.authservice.dto.PlayerResponse;
import be.stepire.authservice.dto.PlayerSummaryResponse;
import be.stepire.authservice.dto.PlayerTotals;
import be.stepire.authservice.dto.PlayerUpdateRequest;
import be.stepire.authservice.exception.InvalidPlayerNameException;
import be.stepire.authservice.exception.PlayerAlreadyExistsException;
import be.stepire.authservice.exception.PlayerNotFoundException;
import be.stepire.authservice.mapper.PlayerMapper;
import be.stepire.authservice.model.Player;
import be.stepire.authservice.repository.PlayerReportRepository;
import be.stepire.authservice.repository.PlayerRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Unit test van de profielregels, zonder Spring of databank (Mockito). */
@ExtendWith(MockitoExtension.class)
class PlayerServiceUnitTest {

  private static final String PLAYER_ID = "11111111-2222-3333-4444-555555555555";

  @Mock private PlayerRepository playerRepository;
  @Mock private GameDataClient gameDataClient;
  @Mock private PlayerReportRepository reportRepository;

  private PlayerService playerService;
  private Player player;

  @BeforeEach
  void setUp() {
    playerService =
        new PlayerService(
            playerRepository,
            new PlayerMapper(),
            new PlayerNameValidator(),
            gameDataClient,
            reportRepository);
    player =
        Player.builder()
            .playerId(PLAYER_ID)
            .playerName("StapGraaf42")
            .email("stap@example.com")
            .color("#C4552D")
            .build();
  }

  @Test
  void testGetProfileReturnsPlayer() {
    // Arrange
    when(playerRepository.findByPlayerId(PLAYER_ID)).thenReturn(Optional.of(player));
    when(gameDataClient.totalsOf(PLAYER_ID))
        .thenReturn(new PlayerTotals(12400, 3210, List.of(new MunicipalityEmpire("balen", 12400))));

    // Act
    PlayerResponse response = playerService.getProfile(PLAYER_ID);

    // Assert
    assertEquals("StapGraaf42", response.playerName());
    assertEquals("stap@example.com", response.email());
    assertEquals(12400, response.empireMeters());
    assertEquals(3210, response.points());
  }

  @Test
  void testGetProfileOfDeletedAccountIsRefused() {
    // Arrange
    when(playerRepository.findByPlayerId(PLAYER_ID)).thenReturn(Optional.empty());

    // Act + Assert
    assertThrows(PlayerNotFoundException.class, () -> playerService.getProfile(PLAYER_ID));
  }

  @Test
  void testUpdateChangesNameAndColor() {
    // Arrange
    when(playerRepository.findByPlayerId(PLAYER_ID)).thenReturn(Optional.of(player));
    when(playerRepository.save(any(Player.class))).thenAnswer(call -> call.getArgument(0));

    // Act
    PlayerResponse response =
        playerService.updateProfile(PLAYER_ID, new PlayerUpdateRequest("NieuweNaam", "#8a6a88"));

    // Assert
    assertEquals("NieuweNaam", response.playerName());
    assertEquals("#8A6A88", response.color());
  }

  @Test
  void testUpdateWithOnlyColorKeepsName() {
    // Arrange
    when(playerRepository.findByPlayerId(PLAYER_ID)).thenReturn(Optional.of(player));
    when(playerRepository.save(any(Player.class))).thenAnswer(call -> call.getArgument(0));

    // Act
    PlayerResponse response =
        playerService.updateProfile(PLAYER_ID, new PlayerUpdateRequest(null, "#8FA58C"));

    // Assert
    assertEquals("StapGraaf42", response.playerName());
    assertEquals("#8FA58C", response.color());
  }

  @Test
  void testUpdateToNameOfSomeoneElseIsRefused() {
    // Arrange
    when(playerRepository.findByPlayerId(PLAYER_ID)).thenReturn(Optional.of(player));
    when(playerRepository.existsByPlayerNameIgnoreCase("Bezet")).thenReturn(true);

    // Act + Assert
    PlayerUpdateRequest request = new PlayerUpdateRequest("Bezet", null);
    assertThrows(
        PlayerAlreadyExistsException.class, () -> playerService.updateProfile(PLAYER_ID, request));
    verify(playerRepository, never()).save(any());
  }

  @Test
  void testUpdateOnlyChangingCapitalsOfOwnNameIsAllowed() {
    // Arrange
    when(playerRepository.findByPlayerId(PLAYER_ID)).thenReturn(Optional.of(player));
    when(playerRepository.save(any(Player.class))).thenAnswer(call -> call.getArgument(0));

    // Act
    PlayerResponse response =
        playerService.updateProfile(PLAYER_ID, new PlayerUpdateRequest("stapgraaf42", null));

    // Assert
    assertEquals("stapgraaf42", response.playerName());
  }

  @Test
  void testUpdateToBlockedNameIsRefused() {
    // Arrange
    when(playerRepository.findByPlayerId(PLAYER_ID)).thenReturn(Optional.of(player));

    // Act + Assert
    PlayerUpdateRequest request = new PlayerUpdateRequest("klootzak", null);
    assertThrows(
        InvalidPlayerNameException.class, () -> playerService.updateProfile(PLAYER_ID, request));
  }

  @Test
  void testDeleteRemovesPlayer() {
    // Arrange
    when(playerRepository.findByPlayerId(PLAYER_ID)).thenReturn(Optional.of(player));

    // Act
    playerService.deleteAccount(PLAYER_ID);

    // Assert
    verify(playerRepository).delete(player);
  }

  @Test
  void testDeleteAccountAlsoDeletesWalksAndScores() {
    when(playerRepository.findByPlayerId(PLAYER_ID)).thenReturn(Optional.of(player));

    playerService.deleteAccount(PLAYER_ID);

    verify(playerRepository).delete(player);
    verify(gameDataClient).deleteAllOf(PLAYER_ID);
  }

  @Test
  void testLookupGivesOnlyNameAndColor() {
    when(playerRepository.findByPlayerIdIn(List.of(PLAYER_ID, "onbekend")))
        .thenReturn(List.of(player));

    List<PlayerSummaryResponse> result = playerService.lookup(List.of(PLAYER_ID, "onbekend"));

    assertEquals(List.of(new PlayerSummaryResponse(PLAYER_ID, "StapGraaf42", "#C4552D")), result);
  }
}
