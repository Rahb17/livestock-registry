package com.livestock.registry.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.livestock.registry.dto.request.CreateVaccinationRequest;
import com.livestock.registry.dto.response.VaccinationResponse;
import com.livestock.registry.exception.BusinessRuleException;
import com.livestock.registry.exception.ResourceNotFoundException;
import com.livestock.registry.service.VaccinationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VaccinationController.class)
class VaccinationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private VaccinationService vaccinationService;

    @Test
    void recordVaccination_withValidRequest_returns201Created() throws Exception {
        CreateVaccinationRequest request = new CreateVaccinationRequest(
                "FMD", LocalDate.of(2026, 11, 15), LocalDate.of(2027, 5, 15), "Dr. Suresh Menon"
        );
        VaccinationResponse response = new VaccinationResponse(
                1L, 1L, "001234567890", "FMD",
                LocalDate.of(2026, 11, 15), LocalDate.of(2027, 5, 15), "Dr. Suresh Menon"
        );
        when(vaccinationService.recordVaccination(eq(1L), any(CreateVaccinationRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/animals/1/vaccinations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.animalId").value(1))
                .andExpect(jsonPath("$.animalTagNumber").value("001234567890"))
                .andExpect(jsonPath("$.vaccineName").value("FMD"))
                .andExpect(jsonPath("$.vaccinationDate").value("2026-11-15"))
                .andExpect(jsonPath("$.nextDueDate").value("2027-05-15"))
                .andExpect(jsonPath("$.administeredBy").value("Dr. Suresh Menon"));
    }

    @Test
    void recordVaccination_withNextDueDateOmitted_returns201Created() throws Exception {
        String rawJson = """
                {
                  "vaccineName": "HS",
                  "vaccinationDate": "2026-11-15",
                  "administeredBy": "Dr. Anita Nair"
                }
                """;
        VaccinationResponse response = new VaccinationResponse(
                2L, 1L, "001234567890", "HS",
                LocalDate.of(2026, 11, 15), null, "Dr. Anita Nair"
        );
        when(vaccinationService.recordVaccination(eq(1L), any(CreateVaccinationRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/animals/1/vaccinations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rawJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nextDueDate").value(nullValue()));
    }

    @Test
    void recordVaccination_withFutureVaccinationDate_returns400WithFieldError() throws Exception {
        CreateVaccinationRequest request = new CreateVaccinationRequest(
                "FMD", LocalDate.now().plusDays(1), null, "Dr. Suresh Menon"
        );

        mockMvc.perform(post("/api/v1/animals/1/vaccinations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("vaccinationDate"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("must not be in the future"));
    }

    @Test
    void recordVaccination_withMissingRequiredFields_returns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/animals/1/vaccinations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("vaccineName")))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("vaccinationDate")))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("administeredBy")));
    }

    @Test
    void recordVaccination_withNextDueDateEqualToVaccinationDate_returns400OnNextDueDate() throws Exception {
        LocalDate sameDate = LocalDate.of(2026, 11, 15);
        CreateVaccinationRequest request = new CreateVaccinationRequest(
                "FMD", sameDate, sameDate, "Dr. Suresh Menon"
        );

        mockMvc.perform(post("/api/v1/animals/1/vaccinations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("nextDueDate"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("must be after vaccinationDate"));
    }

    @Test
    void recordVaccination_withNextDueDateBeforeVaccinationDate_returns400OnNextDueDate() throws Exception {
        CreateVaccinationRequest request = new CreateVaccinationRequest(
                "FMD", LocalDate.of(2026, 11, 15), LocalDate.of(2026, 11, 10), "Dr. Suresh Menon"
        );

        mockMvc.perform(post("/api/v1/animals/1/vaccinations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("nextDueDate"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("must be after vaccinationDate"));
    }

    @Test
    void recordVaccination_whenAnimalNotFound_returns404WithoutFieldErrors() throws Exception {
        CreateVaccinationRequest request = new CreateVaccinationRequest(
                "FMD", LocalDate.of(2026, 11, 15), null, "Dr. Suresh Menon"
        );
        when(vaccinationService.recordVaccination(eq(999L), any(CreateVaccinationRequest.class)))
                .thenThrow(new ResourceNotFoundException("Animal not found with id: 999"));

        mockMvc.perform(post("/api/v1/animals/999/vaccinations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Animal not found with id: 999"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void recordVaccination_onBusinessRuleViolation_returns422WithoutFieldErrors() throws Exception {
        CreateVaccinationRequest request = new CreateVaccinationRequest(
                "FMD", LocalDate.of(2026, 11, 15), null, "Dr. Suresh Menon"
        );
        when(vaccinationService.recordVaccination(eq(1L), any(CreateVaccinationRequest.class)))
                .thenThrow(new BusinessRuleException("Vaccine 'FMD' was already administered to animal 1 within 30 days"));

        mockMvc.perform(post("/api/v1/animals/1/vaccinations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.message").value("Vaccine 'FMD' was already administered to animal 1 within 30 days"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void getVaccinationHistory_whenRecordsExist_returns200OrderedList() throws Exception {
        VaccinationResponse newer = new VaccinationResponse(
                2L, 1L, "001234567890", "HS",
                LocalDate.of(2026, 11, 15), LocalDate.of(2027, 5, 15), "Dr. Anita Nair"
        );
        VaccinationResponse older = new VaccinationResponse(
                1L, 1L, "001234567890", "FMD",
                LocalDate.of(2026, 10, 1), LocalDate.of(2027, 4, 1), "Dr. Suresh Menon"
        );
        when(vaccinationService.getVaccinationHistory(1L)).thenReturn(List.of(newer, older));

        mockMvc.perform(get("/api/v1/animals/1/vaccinations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[0].vaccineName").value("HS"))
                .andExpect(jsonPath("$[1].id").value(1))
                .andExpect(jsonPath("$[1].vaccineName").value("FMD"));
    }

    @Test
    void getVaccinationHistory_whenNoRecordsExist_returns200EmptyArray() throws Exception {
        when(vaccinationService.getVaccinationHistory(1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/animals/1/vaccinations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void getVaccinationHistory_whenAnimalNotFound_returns404WithoutFieldErrors() throws Exception {
        when(vaccinationService.getVaccinationHistory(999L))
                .thenThrow(new ResourceNotFoundException("Animal not found with id: 999"));

        mockMvc.perform(get("/api/v1/animals/999/vaccinations"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Animal not found with id: 999"))
                .andExpect(jsonPath("$.path").value("/api/v1/animals/999/vaccinations"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void getVaccinationHistory_withNonNumericId_returns400WithoutFieldErrors() throws Exception {
        mockMvc.perform(get("/api/v1/animals/abc/vaccinations"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Invalid value 'abc' for parameter 'id'"))
                .andExpect(jsonPath("$.path").value("/api/v1/animals/abc/vaccinations"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }
}
