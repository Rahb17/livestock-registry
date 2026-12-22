package com.livestock.registry.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.livestock.registry.enums.FarmerStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class FarmerResponse {

    @Schema(example = "1")
    private final Long id;

    @Schema(example = "Rajan Nair")
    private final String name;

    @Schema(example = "9847123456")
    private final String mobile;

    @Schema(example = "Kottayam")
    private final String village;

    @Schema(example = "ACTIVE")
    private final FarmerStatus status;

    @Schema(example = "2026-12-22T09:40:15")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private final LocalDateTime createdAt;
}
