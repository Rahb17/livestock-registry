package com.livestock.registry.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;

@Getter
@AllArgsConstructor
public class VaccinationResponse {

    @Schema(example = "1")
    private final Long id;

    @Schema(example = "1")
    private final Long animalId;

    @Schema(example = "001234567890")
    private final String animalTagNumber;

    @Schema(example = "FMD")
    private final String vaccineName;

    @Schema(example = "2026-11-15")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private final LocalDate vaccinationDate;

    @Schema(example = "2027-05-15")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private final LocalDate nextDueDate;

    @Schema(example = "Dr. Suresh Menon")
    private final String administeredBy;
}
