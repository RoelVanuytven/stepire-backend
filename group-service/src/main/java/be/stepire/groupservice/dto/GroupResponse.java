package be.stepire.groupservice.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.List;

/**
 * Een groep, zoals de app ze krijgt.
 *
 * @param groupId publieke sleutel
 * @param name naam
 * @param description uitleg, of null
 * @param ownerName naam van de eigenaar
 * @param memberCount aantal leden (de eigenaar telt mee)
 * @param isMember true als de vrager lid is
 * @param isOwner true als de vrager de eigenaar is
 * @param createdAt wanneer de groep aangemaakt werd
 * @param members de leden, eigenaar eerst; enkel bij één groep, niet in een lijst
 */
public record GroupResponse(
    String groupId,
    String name,
    String description,
    String ownerName,
    long memberCount,
    @JsonProperty("isMember") boolean isMember,
    @JsonProperty("isOwner") boolean isOwner,
    Instant createdAt,
    @JsonInclude(JsonInclude.Include.NON_NULL) List<GroupMemberResponse> members) {}
