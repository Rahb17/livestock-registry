package com.livestock.registry.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.livestock.registry.enums.AnimalStatus;
import com.livestock.registry.enums.Gender;
import com.livestock.registry.enums.Species;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class AnimalResponse {

    @Schema(example = "1")
    private final Long id;

    @Schema(example = "001234567890")
    private final String tagNumber;

    @Schema(example = "COW")
    private final Species species;

    @Schema(example = "Vechur")
    private final String breed;

    @Schema(example = "FEMALE")
    private final Gender gender;

    @Schema(example = "2024-03-15")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private final LocalDate dateOfBirth;

    @Schema(example = "ALIVE")
    private final AnimalStatus status;

    @Schema(example = "1")
    private final Long farmerId;

    @Schema(example = "Rajan Nair")
    private final String farmerName;

    @Schema(example = "2026-12-22T12:10:00")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private final LocalDateTime createdAt;
}
