package com.livestock.registry.dto.request;

import com.livestock.registry.enums.Gender;
import com.livestock.registry.enums.Species;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class CreateAnimalRequest {

    @Schema(description = "Unique 12-digit animal ear tag number", example = "001234567890")
    @NotBlank(message = "must not be blank")
    @Pattern(regexp = "^\\d{12}$", message = "must be exactly 12 digits")
    private String tagNumber;

    @Schema(description = "Animal species", example = "COW")
    @NotNull(message = "must not be null")
    private Species species;

    @Schema(description = "Optional breed name (max 50 characters)", example = "Vechur")
    @Size(max = 50, message = "must not exceed 50 characters")
    private String breed;

    @Schema(description = "Animal gender", example = "FEMALE")
    @NotNull(message = "must not be null")
    private Gender gender;

    @Schema(description = "Date of birth (cannot be in the future)", example = "2024-03-15")
    @NotNull(message = "must not be null")
    @PastOrPresent(message = "must not be in the future")
    private LocalDate dateOfBirth;

    @Schema(description = "ID of the ACTIVE farmer owning this animal", example = "1")
    @NotNull(message = "must not be null")
    private Long farmerId;

    public CreateAnimalRequest(
            String tagNumber,
            Species species,
            String breed,
            Gender gender,
            LocalDate dateOfBirth,
            Long farmerId
    ) {
        setTagNumber(tagNumber);
        setSpecies(species);
        setBreed(breed);
        setGender(gender);
        setDateOfBirth(dateOfBirth);
        setFarmerId(farmerId);
    }

    public void setBreed(String breed) {
        if (breed == null) {
            this.breed = null;
            return;
        }
        String trimmed = breed.trim();
        this.breed = trimmed.isEmpty() ? null : trimmed;
    }
}
