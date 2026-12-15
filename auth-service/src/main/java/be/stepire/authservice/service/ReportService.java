package be.stepire.authservice.service;

import be.stepire.authservice.dto.ReportRequest;
import be.stepire.authservice.exception.CannotReportSelfException;
import be.stepire.authservice.exception.ReportedPlayerNotFoundException;
import be.stepire.authservice.model.Player;
import be.stepire.authservice.model.PlayerReport;
import be.stepire.authservice.repository.PlayerReportRepository;
import be.stepire.authservice.repository.PlayerRepository;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Meldknop: een ongepaste spelersnaam melden. Een tweede melding van dezelfde speler over dezelfde
 * naam telt niet opnieuw (geen fout: de melding staat er al).
 */
@Service
@RequiredArgsConstructor
public class ReportService {

  private final PlayerRepository playerRepository;
  private final PlayerReportRepository reportRepository;
  private final Clock clock;

  /**
   * Meldt een spelersnaam.
   *
   * @param reporterId wie meldt
   * @param request de naam en de reden
   */
  @Transactional
  public void report(String reporterId, ReportRequest request) {
    Player reported =
        playerRepository
            .findByPlayerNameIgnoreCase(request.playerName().trim())
            .orElseThrow(ReportedPlayerNotFoundException::new);
    if (reported.getPlayerId().equals(reporterId)) {
      throw new CannotReportSelfException();
    }
    if (reportRepository.existsByReporterIdAndReportedId(reporterId, reported.getPlayerId())) {
      return;
    }
    reportRepository.save(
        PlayerReport.builder()
            .reporterId(reporterId)
            .reportedId(reported.getPlayerId())
            .playerName(reported.getPlayerName())
            .reason(request.reason() == null ? null : request.reason().trim())
            .createdAt(clock.instant())
            .build());
  }
}
