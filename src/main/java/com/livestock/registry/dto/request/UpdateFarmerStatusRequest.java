package com.livestock.registry.dto.request;

import com.livestock.registry.enums.FarmerStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UpdateFarmerStatusRequest {

    @Schema(description = "Target farmer status (ACTIVE or INACTIVE)", example = "INACTIVE")
    @NotNull(message = "must not be null")
    private FarmerStatus status;
}
