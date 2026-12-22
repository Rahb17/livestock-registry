package com.livestock.registry.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.livestock.registry.dto.request.CreateFarmerRequest;
import com.livestock.registry.dto.response.FarmerResponse;
import com.livestock.registry.enums.FarmerStatus;
import com.livestock.registry.exception.DuplicateResourceException;
import com.livestock.registry.service.FarmerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FarmerController.class)
class FarmerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private FarmerService farmerService;

    @Test
    void createFarmer_withValidRequest_returns201Created() throws Exception {
        CreateFarmerRequest request = new CreateFarmerRequest("Rajan Nair", "9847123456", "Kottayam");
        FarmerResponse response = new FarmerResponse(
                1L,
                "Rajan Nair",
                "9847123456",
                "Kottayam",
                FarmerStatus.ACTIVE,
                LocalDateTime.of(2026, 12, 22, 9, 40, 15)
        );
        when(farmerService.createFarmer(any(CreateFarmerRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/farmers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Rajan Nair"))
                .andExpect(jsonPath("$.mobile").value("9847123456"))
                .andExpect(jsonPath("$.village").value("Kottayam"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.createdAt").value("2026-12-22T09:40:15"));
    }

    @Test
    void createFarmer_withInvalidMobile_returns400WithFieldError() throws Exception {
        CreateFarmerRequest request = new CreateFarmerRequest("Rajan Nair", "5123456789", "Kottayam");

        mockMvc.perform(post("/api/v1/farmers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.path").value("/api/v1/farmers"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("mobile"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("must be a 10-digit number starting with 6-9"));
    }

    @Test
    void createFarmer_withBlankNameAndVillage_returns400WithFieldErrors() throws Exception {
        CreateFarmerRequest request = new CreateFarmerRequest("  ", "9847123456", "  ");

        mockMvc.perform(post("/api/v1/farmers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("name")))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("village")));
    }

    @Test
    void createFarmer_withWhitespacePaddedSingleCharName_returns400WithFieldError() throws Exception {
        String rawJson = """
                {
                  "name": " A ",
                  "mobile": "9847123456",
                  "village": " Kottayam "
                }
                """;

        mockMvc.perform(post("/api/v1/farmers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rawJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.path").value("/api/v1/farmers"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("name"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("must be between 2 and 100 characters"));
    }

    @Test
    void createFarmer_withLongVillageName_returns201Created() throws Exception {
        String longVillage = "V".repeat(120);
        CreateFarmerRequest request = new CreateFarmerRequest("Rajan Nair", "9847123456", longVillage);
        FarmerResponse response = new FarmerResponse(
                2L,
                "Rajan Nair",
                "9847123456",
                longVillage,
                FarmerStatus.ACTIVE,
                LocalDateTime.of(2026, 12, 22, 9, 45, 0)
        );
        when(farmerService.createFarmer(any(CreateFarmerRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/farmers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.village").value(longVillage));
    }

    @Test
    void createFarmer_withMalformedJson_returns400WithoutFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/farmers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Malformed JSON request body"))
                .andExpect(jsonPath("$.path").value("/api/v1/farmers"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void createFarmer_withDuplicateMobile_returns409WithoutFieldErrors() throws Exception {
        CreateFarmerRequest request = new CreateFarmerRequest("Rajan Nair", "9847123456", "Kottayam");
        when(farmerService.createFarmer(any(CreateFarmerRequest.class)))
                .thenThrow(new DuplicateResourceException("Farmer with mobile '9847123456' already exists"));

        mockMvc.perform(post("/api/v1/farmers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Farmer with mobile '9847123456' already exists"))
                .andExpect(jsonPath("$.path").value("/api/v1/farmers"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }
}
