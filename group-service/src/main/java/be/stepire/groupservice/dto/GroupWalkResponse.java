package be.stepire.groupservice.dto;

import java.time.Instant;
import java.util.List;

/**
 * Een groepswandeling voor de app.
 *
 * @param groupWalkId publieke sleutel
 * @param groupId de groep
 * @param groupName naam van de groep
 * @param code code van 6 tekens om mee te wandelen
 * @param joinLink inhoud van de QR-code
 * @param startedAt begin
 * @param endedAt einde, of null zolang ze loopt
 * @param isHost jij startte ze
 * @param participants wie meedoet
 */
public record GroupWalkResponse(
    String groupWalkId,
    String groupId,
    String groupName,
    String code,
    String joinLink,
    Instant startedAt,
    Instant endedAt,
    boolean isHost,
    List<GroupWalkParticipantResponse> participants) {}
