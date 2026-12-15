package be.stepire.groupservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Een groep aanmaken of aanpassen.
 *
 * @param name naam van de groep (3 tot 40 tekens, uniek)
 * @param description korte uitleg (hoogstens 300 tekens), of leeg
 */
public record GroupRequest(
    @NotBlank(message = "mag niet leeg zijn")
        @Size(min = 3, max = 40, message = "moet 3 tot 40 tekens lang zijn")
        String name,
    @Size(max = 300, message = "mag hoogstens 300 tekens lang zijn") String description) {}
