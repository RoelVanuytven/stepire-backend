package be.stepire.scoreservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Een gsm meldt zich aan voor pushmeldingen.
 *
 * @param token token van Firebase Cloud Messaging
 * @param platform android of ios, mag leeg zijn
 */
public record DeviceRequest(
    @NotBlank @Size(max = 512) String token, @Size(max = 20) String platform) {}
