package com.livestock.registry.controller;

import com.livestock.registry.dto.request.CreateAnimalRequest;
import com.livestock.registry.dto.response.AnimalResponse;
import com.livestock.registry.dto.response.ApiErrorResponse;
import com.livestock.registry.service.AnimalService;
import io.swagger.v3.oas.annotations.Operation;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/animals")
@RequiredArgsConstructor
@Tag(name = "Animals", description = "Operations for managing animals")
public class AnimalController {

    private final AnimalService animalService;

    @Operation(
            summary = "Register a new animal",
            description = "Registers a new animal with default status ALIVE under an ACTIVE farmer. Tag number must be unique (BR-2) and farmer must be ACTIVE (BR-3)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Animal registered successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = AnimalResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid input, invalid enum/date, or malformed JSON",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "timestamp": "2026-12-22T12:10:00",
                                              "status": 400,
                                              "error": "Bad Request",
                                              "message": "Validation failed",
                                              "path": "/api/v1/animals",
                                              "fieldErrors": [
                                                {
                                                  "field": "tagNumber",
                                                  "message": "must be exactly 12 digits"
                                                }
                                              ]
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Farmer not found",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "timestamp": "2026-12-22T12:10:00",
                                              "status": 404,
                                              "error": "Not Found",
                                              "message": "Farmer not found with id: 999",
                                              "path": "/api/v1/animals"
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Duplicate animal tag number (BR-2)",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "timestamp": "2026-12-22T12:10:00",
                                              "status": 409,
                                              "error": "Conflict",
                                              "message": "Animal with tagNumber '001234567890' already exists",
                                              "path": "/api/v1/animals"
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "422",
                    description = "Farmer is INACTIVE (BR-3)",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "timestamp": "2026-12-22T12:10:00",
                                              "status": 422,
                                              "error": "Unprocessable Entity",
                                              "message": "Cannot register animal to inactive farmer with id: 2",
                                              "path": "/api/v1/animals"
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
    @PostMapping
    public ResponseEntity<AnimalResponse> registerAnimal(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Animal details to register",
                    required = true,
                    content = @Content(
                            schema = @Schema(implementation = CreateAnimalRequest.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "tagNumber": "001234567890",
                                              "species": "COW",
                                              "breed": "Vechur",
                                              "gender": "FEMALE",
                                              "dateOfBirth": "2024-03-15",
                                              "farmerId": 1
                                            }
                                            """
                            )
                    )
            )
            @Valid @RequestBody CreateAnimalRequest request
    ) {
        AnimalResponse response = animalService.registerAnimal(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
