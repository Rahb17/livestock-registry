package com.livestock.registry.dto.request;

import com.livestock.registry.validation.ValidVaccinationDates;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@ValidVaccinationDates
public class CreateVaccinationRequest {

    @Schema(description = "Name of the vaccine administered", example = "FMD")
    @NotBlank(message = "must not be blank")
    @Size(max = 100, message = "must not exceed 100 characters")
    private String vaccineName;

    @Schema(description = "Date the vaccine was administered (cannot be in the future)", example = "2026-11-15")
    @NotNull(message = "must not be null")
    @PastOrPresent(message = "must not be in the future")
    private LocalDate vaccinationDate;

    @Schema(description = "Optional next due date (must be after vaccinationDate)", example = "2027-05-15")
    private LocalDate nextDueDate;

    @Schema(description = "Name of the veterinarian who administered the vaccine", example = "Dr. Suresh Menon")
    @NotBlank(message = "must not be blank")
    private String administeredBy;

    public CreateVaccinationRequest(
            String vaccineName,
            LocalDate vaccinationDate,
            LocalDate nextDueDate,
            String administeredBy
    ) {
        setVaccineName(vaccineName);
        setVaccinationDate(vaccinationDate);
        setNextDueDate(nextDueDate);
        setAdministeredBy(administeredBy);
    }

    public void setVaccineName(String vaccineName) {
        this.vaccineName = vaccineName != null ? vaccineName.trim() : null;
    }

    public void setAdministeredBy(String administeredBy) {
        this.administeredBy = administeredBy != null ? administeredBy.trim() : null;
    }
}
