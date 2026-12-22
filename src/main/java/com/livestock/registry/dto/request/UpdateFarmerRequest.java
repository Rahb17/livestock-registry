package com.livestock.registry.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateFarmerRequest {

    @Schema(description = "Farmer's updated full name", example = "Rajan K. Nair")
    @NotBlank(message = "must not be blank")
    @Size(min = 2, max = 100, message = "must be between 2 and 100 characters")
    private String name;

    @Schema(description = "10-digit mobile number starting with 6-9", example = "9847123456")
    @NotBlank(message = "must not be blank")
    @Pattern(regexp = "^[6-9]\\d{9}$", message = "must be a 10-digit number starting with 6-9")
    private String mobile;

    @Schema(description = "Farmer's updated village name", example = "Pala")
    @NotBlank(message = "must not be blank")
    private String village;

    public UpdateFarmerRequest(String name, String mobile, String village) {
        setName(name);
        setMobile(mobile);
        setVillage(village);
    }

    public void setName(String name) {
        this.name = name != null ? name.trim() : null;
    }

    public void setVillage(String village) {
        this.village = village != null ? village.trim() : null;
    }
}
