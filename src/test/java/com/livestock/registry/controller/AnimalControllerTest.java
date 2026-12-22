package com.livestock.registry.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.livestock.registry.dto.request.CreateAnimalRequest;
import com.livestock.registry.dto.response.AnimalResponse;
import com.livestock.registry.dto.response.PageResponse;
import com.livestock.registry.enums.AnimalStatus;
import com.livestock.registry.enums.Gender;
import com.livestock.registry.enums.Species;
import com.livestock.registry.exception.BusinessRuleException;
import com.livestock.registry.exception.DuplicateResourceException;
import com.livestock.registry.exception.InvalidPaginationException;
import com.livestock.registry.exception.ResourceNotFoundException;
import com.livestock.registry.service.AnimalService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AnimalController.class)
class AnimalControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AnimalService animalService;

    @Test
    void registerAnimal_withValidRequest_returns201AndPreservesLeadingZeros() throws Exception {
        CreateAnimalRequest request = new CreateAnimalRequest(
                "001234567890", Species.COW, "Vechur", Gender.FEMALE, LocalDate.of(2024, 3, 15), 1L
        );
        AnimalResponse response = new AnimalResponse(
                1L, "001234567890", Species.COW, "Vechur", Gender.FEMALE,
                LocalDate.of(2024, 3, 15), AnimalStatus.ALIVE, 1L, "Rajan Nair",
                LocalDateTime.of(2026, 12, 22, 12, 10, 0)
        );
        when(animalService.registerAnimal(any(CreateAnimalRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/animals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.tagNumber").value("001234567890"))
                .andExpect(jsonPath("$.species").value("COW"))
                .andExpect(jsonPath("$.breed").value("Vechur"))
                .andExpect(jsonPath("$.gender").value("FEMALE"))
                .andExpect(jsonPath("$.dateOfBirth").value("2024-03-15"))
                .andExpect(jsonPath("$.status").value("ALIVE"))
                .andExpect(jsonPath("$.farmerId").value(1))
                .andExpect(jsonPath("$.farmerName").value("Rajan Nair"))
                .andExpect(jsonPath("$.createdAt").value("2026-12-22T12:10:00"));
    }

    @Test
    void registerAnimal_withBreedOmitted_returns201Created() throws Exception {
        String rawJson = """
                {
                  "tagNumber": "000000000001",
                  "species": "GOAT",
                  "gender": "MALE",
                  "dateOfBirth": "2025-01-10",
                  "farmerId": 1
                }
                """;
        AnimalResponse response = new AnimalResponse(
                2L, "000000000001", Species.GOAT, null, Gender.MALE,
                LocalDate.of(2025, 1, 10), AnimalStatus.ALIVE, 1L, "Rajan Nair",
                LocalDateTime.of(2026, 12, 22, 12, 12, 0)
        );
        when(animalService.registerAnimal(any(CreateAnimalRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/animals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rawJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tagNumber").value("000000000001"))
                .andExpect(jsonPath("$.breed").value(nullValue()))
                .andExpect(jsonPath("$.status").value("ALIVE"));
    }

    @Test
    void registerAnimal_withInvalidTagNumber_returns400WithFieldError() throws Exception {
        CreateAnimalRequest request = new CreateAnimalRequest(
                "12345", Species.COW, "Vechur", Gender.FEMALE, LocalDate.of(2024, 3, 15), 1L
        );

        mockMvc.perform(post("/api/v1/animals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("tagNumber"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("must be exactly 12 digits"));
    }

    @Test
    void registerAnimal_withBreedExceeding50Chars_returns400WithFieldError() throws Exception {
        String longBreed = "B".repeat(51);
        CreateAnimalRequest request = new CreateAnimalRequest(
                "001234567890", Species.COW, longBreed, Gender.FEMALE, LocalDate.of(2024, 3, 15), 1L
        );

        mockMvc.perform(post("/api/v1/animals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("breed"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("must not exceed 50 characters"));
    }

    @Test
    void registerAnimal_withFutureDateOfBirth_returns400WithFieldError() throws Exception {
        CreateAnimalRequest request = new CreateAnimalRequest(
                "001234567890", Species.COW, "Vechur", Gender.FEMALE, LocalDate.now().plusDays(1), 1L
        );

        mockMvc.perform(post("/api/v1/animals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("dateOfBirth"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("must not be in the future"));
    }

    @Test
    void registerAnimal_withInvalidSpecies_returns400WithoutFieldErrors() throws Exception {
        String rawJson = """
                {
                  "tagNumber": "001234567890",
                  "species": "DOG",
                  "gender": "FEMALE",
                  "dateOfBirth": "2024-03-15",
                  "farmerId": 1
                }
                """;

        mockMvc.perform(post("/api/v1/animals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rawJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid value 'DOG' for field 'species'. Allowed values: COW, BUFFALO, GOAT, SHEEP, PIG"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void registerAnimal_withInvalidGender_returns400WithoutFieldErrors() throws Exception {
        String rawJson = """
                {
                  "tagNumber": "001234567890",
                  "species": "COW",
                  "gender": "UNKNOWN",
                  "dateOfBirth": "2024-03-15",
                  "farmerId": 1
                }
                """;

        mockMvc.perform(post("/api/v1/animals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rawJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid value 'UNKNOWN' for field 'gender'. Allowed values: MALE, FEMALE"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void registerAnimal_withMissingRequiredFields_returns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/animals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("tagNumber")))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("species")))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("gender")))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("dateOfBirth")))
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("farmerId")));
    }

    @Test
    void registerAnimal_whenFarmerNotFound_returns404WithoutFieldErrors() throws Exception {
        CreateAnimalRequest request = new CreateAnimalRequest(
                "001234567890", Species.COW, "Vechur", Gender.FEMALE, LocalDate.of(2024, 3, 15), 999L
        );
        when(animalService.registerAnimal(any(CreateAnimalRequest.class)))
                .thenThrow(new ResourceNotFoundException("Farmer not found with id: 999"));

        mockMvc.perform(post("/api/v1/animals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Farmer not found with id: 999"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void registerAnimal_withDuplicateTagNumber_returns409WithoutFieldErrors() throws Exception {
        CreateAnimalRequest request = new CreateAnimalRequest(
                "001234567890", Species.COW, "Vechur", Gender.FEMALE, LocalDate.of(2024, 3, 15), 1L
        );
        when(animalService.registerAnimal(any(CreateAnimalRequest.class)))
                .thenThrow(new DuplicateResourceException("Animal with tagNumber '001234567890' already exists"));

        mockMvc.perform(post("/api/v1/animals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Animal with tagNumber '001234567890' already exists"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void registerAnimal_whenFarmerIsInactive_returns422WithoutFieldErrors() throws Exception {
        CreateAnimalRequest request = new CreateAnimalRequest(
                "001234567890", Species.COW, "Vechur", Gender.FEMALE, LocalDate.of(2024, 3, 15), 2L
        );
        when(animalService.registerAnimal(any(CreateAnimalRequest.class)))
                .thenThrow(new BusinessRuleException("Cannot register animal to inactive farmer with id: 2"));

        mockMvc.perform(post("/api/v1/animals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.message").value("Cannot register animal to inactive farmer with id: 2"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void getAnimalById_whenAlive_returns200WithFarmerDetails() throws Exception {
        AnimalResponse response = new AnimalResponse(
                1L, "001234567890", Species.COW, "Vechur", Gender.FEMALE,
                LocalDate.of(2024, 3, 15), AnimalStatus.ALIVE, 1L, "Rajan Nair",
                LocalDateTime.of(2026, 12, 22, 12, 10, 0)
        );
        when(animalService.getAnimalById(1L)).thenReturn(response);

        mockMvc.perform(get("/api/v1/animals/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.tagNumber").value("001234567890"))
                .andExpect(jsonPath("$.status").value("ALIVE"))
                .andExpect(jsonPath("$.farmerId").value(1))
                .andExpect(jsonPath("$.farmerName").value("Rajan Nair"));
    }

    @Test
    void getAnimalById_whenDeceased_returns200Ok() throws Exception {
        AnimalResponse response = new AnimalResponse(
                2L, "009999999999", Species.GOAT, null, Gender.MALE,
                LocalDate.of(2022, 6, 1), AnimalStatus.DECEASED, 2L, "Meera Menon",
                LocalDateTime.of(2026, 12, 22, 12, 10, 0)
        );
        when(animalService.getAnimalById(2L)).thenReturn(response);

        mockMvc.perform(get("/api/v1/animals/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.status").value("DECEASED"))
                .andExpect(jsonPath("$.farmerId").value(2))
                .andExpect(jsonPath("$.farmerName").value("Meera Menon"));
    }

    @Test
    void getAnimalById_whenAnimalNotFound_returns404WithoutFieldErrors() throws Exception {
        when(animalService.getAnimalById(999L))
                .thenThrow(new ResourceNotFoundException("Animal not found with id: 999"));

        mockMvc.perform(get("/api/v1/animals/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Animal not found with id: 999"))
                .andExpect(jsonPath("$.path").value("/api/v1/animals/999"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void getAnimalById_withNonNumericId_returns400WithoutFieldErrors() throws Exception {
        mockMvc.perform(get("/api/v1/animals/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Invalid value 'abc' for parameter 'id'"))
                .andExpect(jsonPath("$.path").value("/api/v1/animals/abc"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void listAnimals_withoutFilters_returns200WithDefaultsAndMetadata() throws Exception {
        AnimalResponse a1 = new AnimalResponse(
                1L, "001234567890", Species.COW, "Vechur", Gender.FEMALE,
                LocalDate.of(2024, 3, 15), AnimalStatus.ALIVE, 1L, "Rajan Nair",
                LocalDateTime.of(2026, 12, 22, 12, 10, 0)
        );
        PageResponse<AnimalResponse> pageResponse = new PageResponse<>(
                List.of(a1), 1, 1, 20, 0, 1, true, true, false
        );
        when(animalService.listAnimals(null, null, null, 0, 20)).thenReturn(pageResponse);

        mockMvc.perform(get("/api/v1/animals"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].farmerId").value(1))
                .andExpect(jsonPath("$.content[0].farmerName").value("Rajan Nair"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.number").value(0));
    }

    @Test
    void listAnimals_withCombinedFilters_returns200Ok() throws Exception {
        AnimalResponse a1 = new AnimalResponse(
                1L, "001234567890", Species.COW, "Vechur", Gender.FEMALE,
                LocalDate.of(2024, 3, 15), AnimalStatus.ALIVE, 1L, "Rajan Nair",
                LocalDateTime.of(2026, 12, 22, 12, 10, 0)
        );
        PageResponse<AnimalResponse> pageResponse = new PageResponse<>(
                List.of(a1), 3, 2, 2, 0, 1, true, false, false
        );
        when(animalService.listAnimals(Species.COW, AnimalStatus.ALIVE, 1L, 0, 2)).thenReturn(pageResponse);

        mockMvc.perform(get("/api/v1/animals")
                        .param("species", "COW")
                        .param("status", "ALIVE")
                        .param("farmerId", "1")
                        .param("page", "0")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].species").value("COW"))
                .andExpect(jsonPath("$.content[0].status").value("ALIVE"))
                .andExpect(jsonPath("$.content[0].farmerId").value(1))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void listAnimals_withNonexistentFarmerId_returns200EmptyPage() throws Exception {
        PageResponse<AnimalResponse> empty = new PageResponse<>(
                List.of(), 0, 0, 20, 0, 0, true, true, true
        );
        when(animalService.listAnimals(null, null, 999L, 0, 20)).thenReturn(empty);

        mockMvc.perform(get("/api/v1/animals").param("farmerId", "999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.empty").value(true));
    }

    @Test
    void listAnimals_withInvalidSpecies_returns400WithoutFieldErrors() throws Exception {
        mockMvc.perform(get("/api/v1/animals").param("species", "DOG"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid value 'DOG' for parameter 'species'. Allowed values: COW, BUFFALO, GOAT, SHEEP, PIG"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void listAnimals_withInvalidStatus_returns400WithoutFieldErrors() throws Exception {
        mockMvc.perform(get("/api/v1/animals").param("status", "SOLD"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid value 'SOLD' for parameter 'status'. Allowed values: ALIVE, DECEASED"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void listAnimals_withInvalidFarmerId_returns400WithoutFieldErrors() throws Exception {
        mockMvc.perform(get("/api/v1/animals").param("farmerId", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid value 'abc' for parameter 'farmerId'"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void listAnimals_withInvalidPagination_returns400WithFieldError() throws Exception {
        mockMvc.perform(get("/api/v1/animals").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("page"));

        mockMvc.perform(get("/api/v1/animals").param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("size"));

        mockMvc.perform(get("/api/v1/animals").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("size"));
    }

    @Test
    void listAnimals_withOffsetOverflow_returns400WithoutFieldErrors() throws Exception {
        when(animalService.listAnimals(null, null, null, 107374183, 20))
                .thenThrow(new InvalidPaginationException("Page offset (2147483660) exceeds maximum supported value (2147483647)"));

        mockMvc.perform(get("/api/v1/animals")
                        .param("page", "107374183")
                        .param("size", "20"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Page offset (2147483660) exceeds maximum supported value (2147483647)"))
                .andExpect(jsonPath("$.path").value("/api/v1/animals"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void listAnimals_withIntegerMaxValuePage_returns400WithoutFieldErrors() throws Exception {
        when(animalService.listAnimals(null, null, null, Integer.MAX_VALUE, 1))
                .thenThrow(new InvalidPaginationException("Page index must not exceed 2147483646"));

        mockMvc.perform(get("/api/v1/animals")
                        .param("page", "2147483647")
                        .param("size", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Page index must not exceed 2147483646"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }
}
