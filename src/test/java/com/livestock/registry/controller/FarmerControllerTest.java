package com.livestock.registry.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.livestock.registry.dto.request.CreateFarmerRequest;
import com.livestock.registry.dto.request.UpdateFarmerRequest;
import com.livestock.registry.dto.request.UpdateFarmerStatusRequest;
import com.livestock.registry.dto.response.FarmerResponse;
import com.livestock.registry.dto.response.PageResponse;
import com.livestock.registry.enums.FarmerStatus;
import com.livestock.registry.exception.BusinessRuleException;
import com.livestock.registry.exception.DuplicateResourceException;
import com.livestock.registry.exception.InvalidPaginationException;
import com.livestock.registry.exception.ResourceNotFoundException;
import com.livestock.registry.service.FarmerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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

    @Test
    void getFarmerById_whenFarmerExists_returns200Ok() throws Exception {
        FarmerResponse response = new FarmerResponse(
                1L,
                "Rajan Nair",
                "9847123456",
                "Kottayam",
                FarmerStatus.ACTIVE,
                LocalDateTime.of(2026, 12, 22, 9, 40, 15)
        );
        when(farmerService.getFarmerById(1L)).thenReturn(response);

        mockMvc.perform(get("/api/v1/farmers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Rajan Nair"))
                .andExpect(jsonPath("$.mobile").value("9847123456"))
                .andExpect(jsonPath("$.village").value("Kottayam"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.createdAt").value("2026-12-22T09:40:15"));
    }

    @Test
    void getFarmerById_whenFarmerIsInactive_returns200Ok() throws Exception {
        FarmerResponse response = new FarmerResponse(
                2L,
                "Meera Menon",
                "9895234567",
                "Thrissur",
                FarmerStatus.INACTIVE,
                LocalDateTime.of(2026, 12, 22, 9, 40, 15)
        );
        when(farmerService.getFarmerById(2L)).thenReturn(response);

        mockMvc.perform(get("/api/v1/farmers/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.status").value("INACTIVE"));
    }

    @Test
    void getFarmerById_whenFarmerNotFound_returns404WithoutFieldErrors() throws Exception {
        when(farmerService.getFarmerById(999L))
                .thenThrow(new ResourceNotFoundException("Farmer not found with id: 999"));

        mockMvc.perform(get("/api/v1/farmers/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Farmer not found with id: 999"))
                .andExpect(jsonPath("$.path").value("/api/v1/farmers/999"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void getFarmerById_withNonNumericId_returns400WithoutFieldErrors() throws Exception {
        mockMvc.perform(get("/api/v1/farmers/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Invalid value 'abc' for parameter 'id'"))
                .andExpect(jsonPath("$.path").value("/api/v1/farmers/abc"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void listFarmers_withDefaultParams_returns200AndMetadata() throws Exception {
        FarmerResponse f1 = new FarmerResponse(1L, "Rajan Nair", "9847123456", "Kottayam",
                FarmerStatus.ACTIVE, LocalDateTime.of(2026, 12, 22, 9, 40, 15));
        FarmerResponse f2 = new FarmerResponse(2L, "Meera Menon", "9895234567", "Thrissur",
                FarmerStatus.INACTIVE, LocalDateTime.of(2026, 12, 22, 9, 41, 0));
        PageResponse<FarmerResponse> pageResponse = new PageResponse<>(
                List.of(f1, f2), 2, 1, 20, 0, 2, true, true, false
        );
        when(farmerService.listFarmers(0, 20, null)).thenReturn(pageResponse);

        mockMvc.perform(get("/api/v1/farmers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[1].status").value("INACTIVE"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.numberOfElements").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true))
                .andExpect(jsonPath("$.empty").value(false));
    }

    @Test
    void listFarmers_withCustomPageSizeAndActiveFilter_returns200() throws Exception {
        FarmerResponse f1 = new FarmerResponse(1L, "Rajan Nair", "9847123456", "Kottayam",
                FarmerStatus.ACTIVE, LocalDateTime.of(2026, 12, 22, 9, 40, 15));
        PageResponse<FarmerResponse> pageResponse = new PageResponse<>(
                List.of(f1), 5, 3, 2, 1, 1, false, false, false
        );
        when(farmerService.listFarmers(1, 2, FarmerStatus.ACTIVE)).thenReturn(pageResponse);

        mockMvc.perform(get("/api/v1/farmers")
                        .param("page", "1")
                        .param("size", "2")
                        .param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.number").value(1))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3));
    }

    @Test
    void listFarmers_withEmptyResult_returns200WithEmptyContent() throws Exception {
        PageResponse<FarmerResponse> emptyResponse = new PageResponse<>(
                List.of(), 0, 0, 20, 0, 0, true, true, true
        );
        when(farmerService.listFarmers(0, 20, FarmerStatus.INACTIVE)).thenReturn(emptyResponse);

        mockMvc.perform(get("/api/v1/farmers").param("status", "INACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.empty").value(true));
    }

    @Test
    void listFarmers_withNegativePage_returns400WithFieldError() throws Exception {
        mockMvc.perform(get("/api/v1/farmers").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("page"));
    }

    @Test
    void listFarmers_withSizeZero_returns400WithFieldError() throws Exception {
        mockMvc.perform(get("/api/v1/farmers").param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("size"));
    }

    @Test
    void listFarmers_withSizeAboveMax_returns400WithFieldError() throws Exception {
        mockMvc.perform(get("/api/v1/farmers").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("size"));
    }

    @Test
    void listFarmers_withInvalidStatus_returns400WithoutFieldErrors() throws Exception {
        mockMvc.perform(get("/api/v1/farmers").param("status", "UNKNOWN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid value 'UNKNOWN' for parameter 'status'. Allowed values: ACTIVE, INACTIVE"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void updateFarmer_withValidRequest_returns200Ok() throws Exception {
        UpdateFarmerRequest request = new UpdateFarmerRequest("Rajan K. Nair", "9847123456", "Pala");
        FarmerResponse response = new FarmerResponse(
                1L,
                "Rajan K. Nair",
                "9847123456",
                "Pala",
                FarmerStatus.ACTIVE,
                LocalDateTime.of(2026, 12, 22, 9, 40, 15)
        );
        when(farmerService.updateFarmer(eq(1L), any(UpdateFarmerRequest.class))).thenReturn(response);

        mockMvc.perform(put("/api/v1/farmers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Rajan K. Nair"))
                .andExpect(jsonPath("$.mobile").value("9847123456"))
                .andExpect(jsonPath("$.village").value("Pala"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.createdAt").value("2026-12-22T09:40:15"));
    }

    @Test
    void updateFarmer_withInvalidDataAndPaddedShortName_returns400WithFieldErrors() throws Exception {
        String rawJson = """
                {
                  "name": " A ",
                  "mobile": "5123456789",
                  "village": "  "
                }
                """;

        mockMvc.perform(put("/api/v1/farmers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rawJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("name")))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("mobile")))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("village")));
    }

    @Test
    void updateFarmer_withDuplicateMobile_returns409WithoutFieldErrors() throws Exception {
        UpdateFarmerRequest request = new UpdateFarmerRequest("Rajan Nair", "9895234567", "Kottayam");
        when(farmerService.updateFarmer(eq(1L), any(UpdateFarmerRequest.class)))
                .thenThrow(new DuplicateResourceException("Farmer with mobile '9895234567' already exists"));

        mockMvc.perform(put("/api/v1/farmers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Farmer with mobile '9895234567' already exists"))
                .andExpect(jsonPath("$.path").value("/api/v1/farmers/1"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void updateFarmer_whenFarmerNotFound_returns404WithoutFieldErrors() throws Exception {
        UpdateFarmerRequest request = new UpdateFarmerRequest("Rajan Nair", "9847123456", "Kottayam");
        when(farmerService.updateFarmer(eq(999L), any(UpdateFarmerRequest.class)))
                .thenThrow(new ResourceNotFoundException("Farmer not found with id: 999"));

        mockMvc.perform(put("/api/v1/farmers/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Farmer not found with id: 999"))
                .andExpect(jsonPath("$.path").value("/api/v1/farmers/999"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void updateFarmer_withNonNumericId_returns400WithoutFieldErrors() throws Exception {
        UpdateFarmerRequest request = new UpdateFarmerRequest("Rajan Nair", "9847123456", "Kottayam");

        mockMvc.perform(put("/api/v1/farmers/abc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid value 'abc' for parameter 'id'"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void updateFarmerStatus_toInactive_returns200Ok() throws Exception {
        UpdateFarmerStatusRequest request = new UpdateFarmerStatusRequest(FarmerStatus.INACTIVE);
        FarmerResponse response = new FarmerResponse(
                1L, "Rajan Nair", "9847123456", "Kottayam",
                FarmerStatus.INACTIVE, LocalDateTime.of(2026, 12, 22, 9, 40, 15)
        );
        when(farmerService.updateFarmerStatus(eq(1L), any(UpdateFarmerStatusRequest.class))).thenReturn(response);

        mockMvc.perform(patch("/api/v1/farmers/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("INACTIVE"));
    }

    @Test
    void updateFarmerStatus_withAliveAnimals_returns422WithoutFieldErrors() throws Exception {
        UpdateFarmerStatusRequest request = new UpdateFarmerStatusRequest(FarmerStatus.INACTIVE);
        when(farmerService.updateFarmerStatus(eq(1L), any(UpdateFarmerStatusRequest.class)))
                .thenThrow(new BusinessRuleException("Cannot deactivate farmer with id 1 because they own alive animals"));

        mockMvc.perform(patch("/api/v1/farmers/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.error").value("Unprocessable Entity"))
                .andExpect(jsonPath("$.message").value("Cannot deactivate farmer with id 1 because they own alive animals"))
                .andExpect(jsonPath("$.path").value("/api/v1/farmers/1/status"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void updateFarmerStatus_withMissingStatus_returns400WithFieldError() throws Exception {
        mockMvc.perform(patch("/api/v1/farmers/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("status"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("must not be null"));
    }

    @Test
    void updateFarmerStatus_withInvalidEnum_returns400WithoutFieldErrors() throws Exception {
        mockMvc.perform(patch("/api/v1/farmers/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"BLOCKED\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid value 'BLOCKED' for field 'status'. Allowed values: ACTIVE, INACTIVE"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void updateFarmerStatus_whenFarmerNotFound_returns404WithoutFieldErrors() throws Exception {
        UpdateFarmerStatusRequest request = new UpdateFarmerStatusRequest(FarmerStatus.INACTIVE);
        when(farmerService.updateFarmerStatus(eq(999L), any(UpdateFarmerStatusRequest.class)))
                .thenThrow(new ResourceNotFoundException("Farmer not found with id: 999"));

        mockMvc.perform(patch("/api/v1/farmers/999/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Farmer not found with id: 999"))
                .andExpect(jsonPath("$.path").value("/api/v1/farmers/999/status"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void deleteFarmer_returns405MethodNotAllowedWithAllowHeader() throws Exception {
        mockMvc.perform(delete("/api/v1/farmers/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", containsString("GET")))
                .andExpect(header().string("Allow", containsString("PUT")))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.error").value("Method Not Allowed"))
                .andExpect(jsonPath("$.message").value("HTTP method 'DELETE' is not supported for this endpoint"))
                .andExpect(jsonPath("$.path").value("/api/v1/farmers/1"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void createFarmer_withUnsupportedMediaType_returns415WithoutFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/farmers")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("plain text payload"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(header().exists("Accept"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(415))
                .andExpect(jsonPath("$.error").value("Unsupported Media Type"))
                .andExpect(jsonPath("$.message", containsString("text/plain")))
                .andExpect(jsonPath("$.message", containsString("not supported")))
                .andExpect(jsonPath("$.path").value("/api/v1/farmers"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void listFarmers_withOffsetOverflow_returns400WithoutFieldErrors() throws Exception {
        when(farmerService.listFarmers(107374183, 20, null))
                .thenThrow(new InvalidPaginationException("Page offset (2147483660) exceeds maximum supported value (2147483647)"));

        mockMvc.perform(get("/api/v1/farmers")
                        .param("page", "107374183")
                        .param("size", "20"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Page offset (2147483660) exceeds maximum supported value (2147483647)"))
                .andExpect(jsonPath("$.path").value("/api/v1/farmers"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void listFarmers_withIntegerMaxValuePage_returns400WithoutFieldErrors() throws Exception {
        when(farmerService.listFarmers(Integer.MAX_VALUE, 1, null))
                .thenThrow(new InvalidPaginationException("Page index must not exceed 2147483646"));

        mockMvc.perform(get("/api/v1/farmers")
                        .param("page", "2147483647")
                        .param("size", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Page index must not exceed 2147483646"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }
}
