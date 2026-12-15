package be.stepire.authservice.dto;

import java.util.List;
import lombok.Builder;

/**
 * Het profiel van een speler zoals de app het ziet. Het wachtwoord zit hier nooit in.
 *
 * @param playerId publieke sleutel van de speler (UUID)
 * @param playerName spelersnaam
 * @param email e-mailadres (enkel zichtbaar voor de speler zelf)
 * @param color kleur op de kaart, als #RRGGBB
 * @param empireMeters lengte van alle straten in de kleur van de speler (vanaf fase 4)
 * @param points totaal aantal punten (vanaf fase 4)
 * @param empireByMunicipality rijk per gemeente, grootste eerst (sinds 0.7.0)
 */
@Builder
public record PlayerResponse(
    String playerId,
    String playerName,
    String email,
    String color,
    int empireMeters,
    int points,
    List<MunicipalityEmpire> empireByMunicipality) {}
