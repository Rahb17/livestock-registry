package com.livestock.registry.controller;

import com.livestock.registry.dto.request.CreateVaccinationRequest;
import com.livestock.registry.dto.response.ApiErrorResponse;
import com.livestock.registry.dto.response.VaccinationResponse;
import com.livestock.registry.service.VaccinationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Vaccinations", description = "Operations for recording and viewing animal vaccinations")
public class VaccinationController {

    private final VaccinationService vaccinationService;

    @Operation(
            summary = "Record a vaccination",
            description = "Records a vaccination for an ALIVE animal. Enforces BR-4 (date >= DOB), BR-5 (animal ALIVE), and BR-6 (same vaccine not within 30 days)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Vaccination recorded successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = VaccinationResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid input, invalid nextDueDate, invalid ID, or malformed JSON",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "timestamp": "2026-12-22T12:45:00",
                                              "status": 400,
                                              "error": "Bad Request",
                                              "message": "Validation failed",
                                              "path": "/api/v1/animals/1/vaccinations",
                                              "fieldErrors": [
                                                {
                                                  "field": "nextDueDate",
                                                  "message": "must be after vaccinationDate"
                                                }
                                              ]
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Animal not found",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "timestamp": "2026-12-22T12:45:00",
                                              "status": 404,
                                              "error": "Not Found",
                                              "message": "Animal not found with id: 999",
                                              "path": "/api/v1/animals/999/vaccinations"
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "422",
                    description = "Business rule violation (BR-4, BR-5, or BR-6)",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "timestamp": "2026-12-22T12:45:00",
                                              "status": 422,
                                              "error": "Unprocessable Entity",
                                              "message": "Vaccine 'FMD' was already administered to animal 1 within 30 days",
                                              "path": "/api/v1/animals/1/vaccinations"
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected internal server error",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class)
                    )
            )
    })
    @PostMapping("/animals/{id}/vaccinations")
    public ResponseEntity<VaccinationResponse> recordVaccination(
            @Parameter(description = "Unique animal identifier", example = "1")
            @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Vaccination details to record",
                    required = true,
                    content = @Content(
                            schema = @Schema(implementation = CreateVaccinationRequest.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "vaccineName": "FMD",
                                              "vaccinationDate": "2026-11-15",
                                              "nextDueDate": "2027-05-15",
                                              "administeredBy": "Dr. Suresh Menon"
                                            }
                                            """
                            )
                    )
            )
            @Valid @RequestBody CreateVaccinationRequest request
    ) {
        VaccinationResponse response = vaccinationService.recordVaccination(id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
            summary = "Get vaccination history for an animal",
            description = "Returns all vaccinations for the specified animal (ALIVE or DECEASED), ordered newest first (vaccinationDate DESC, id DESC)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Vaccination history retrieved successfully (empty array if none)"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid (non-numeric) animal ID",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "timestamp": "2026-12-22T12:55:00",
                                              "status": 400,
                                              "error": "Bad Request",
                                              "message": "Invalid value 'abc' for parameter 'id'",
                                              "path": "/api/v1/animals/abc/vaccinations"
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Animal not found",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "timestamp": "2026-12-22T12:55:00",
                                              "status": 404,
                                              "error": "Not Found",
                                              "message": "Animal not found with id: 999",
                                              "path": "/api/v1/animals/999/vaccinations"
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected internal server error",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class)
                    )
            )
    })
    @GetMapping("/animals/{id}/vaccinations")
    public ResponseEntity<List<VaccinationResponse>> getVaccinationHistory(
            @Parameter(description = "Unique animal identifier", example = "1")
            @PathVariable Long id
    ) {
        List<VaccinationResponse> response = vaccinationService.getVaccinationHistory(id);
        return ResponseEntity.ok(response);
    }
}
