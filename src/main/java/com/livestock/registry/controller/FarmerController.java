package com.livestock.registry.controller;

import com.livestock.registry.dto.request.CreateFarmerRequest;
import com.livestock.registry.dto.request.UpdateFarmerRequest;
import com.livestock.registry.dto.request.UpdateFarmerStatusRequest;
import com.livestock.registry.dto.response.ApiErrorResponse;
import com.livestock.registry.dto.response.FarmerResponse;
import com.livestock.registry.dto.response.PageResponse;
import com.livestock.registry.enums.FarmerStatus;
import com.livestock.registry.service.FarmerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/farmers")
@RequiredArgsConstructor
@Tag(name = "Farmers", description = "Operations for managing farmers")
public class FarmerController {

    private final FarmerService farmerService;

    @Operation(
            summary = "Create a new farmer",
            description = "Registers a new farmer with default status ACTIVE. Mobile number must be unique (BR-1)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Farmer created successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = FarmerResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid input or malformed JSON",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "timestamp": "2026-12-22T09:40:15",
                                              "status": 400,
                                              "error": "Bad Request",
                                              "message": "Validation failed",
                                              "path": "/api/v1/farmers",
                                              "fieldErrors": [
                                                {
                                                  "field": "mobile",
                                                  "message": "must be a 10-digit number starting with 6-9"
                                                }
                                              ]
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Farmer mobile already exists (BR-1)",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "timestamp": "2026-12-22T09:40:15",
                                              "status": 409,
                                              "error": "Conflict",
                                              "message": "Farmer with mobile '9847123456' already exists",
                                              "path": "/api/v1/farmers"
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
    public ResponseEntity<FarmerResponse> createFarmer(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Farmer details to register",
                    required = true,
                    content = @Content(
                            schema = @Schema(implementation = CreateFarmerRequest.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "name": "Rajan Nair",
                                              "mobile": "9847123456",
                                              "village": "Kottayam"
                                            }
                                            """
                            )
                    )
            )
            @Valid @RequestBody CreateFarmerRequest request
    ) {
        FarmerResponse response = farmerService.createFarmer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
            summary = "Get a farmer by ID",
            description = "Retrieves a farmer record by unique identifier, regardless of status (ACTIVE or INACTIVE)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Farmer retrieved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = FarmerResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid (non-numeric) farmer ID",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "timestamp": "2026-12-22T09:45:00",
                                              "status": 400,
                                              "error": "Bad Request",
                                              "message": "Invalid value 'abc' for parameter 'id'",
                                              "path": "/api/v1/farmers/abc"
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
                                              "timestamp": "2026-12-22T09:45:00",
                                              "status": 404,
                                              "error": "Not Found",
                                              "message": "Farmer not found with id: 999",
                                              "path": "/api/v1/farmers/999"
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
    @GetMapping("/{id}")
    public ResponseEntity<FarmerResponse> getFarmerById(
            @Parameter(description = "Unique farmer identifier", example = "1")
            @PathVariable Long id
    ) {
        FarmerResponse response = farmerService.getFarmerById(id);
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "List farmers",
            description = "Retrieves a paginated list of farmers ordered by ID ascending, with optional status filter."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Paginated list of farmers returned (content may be empty)"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid pagination or status query parameter",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "timestamp": "2026-12-22T10:15:00",
                                              "status": 400,
                                              "error": "Bad Request",
                                              "message": "Invalid value 'UNKNOWN' for parameter 'status'. Allowed values: ACTIVE, INACTIVE",
                                              "path": "/api/v1/farmers"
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
    @GetMapping
    public ResponseEntity<PageResponse<FarmerResponse>> listFarmers(
            @Parameter(description = "Zero-based page index", example = "0")
            @RequestParam(defaultValue = "0") @Min(0) int page,

            @Parameter(description = "Number of records per page (1-100)", example = "20")
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,

            @Parameter(description = "Optional farmer status filter", example = "ACTIVE")
            @RequestParam(required = false) FarmerStatus status
    ) {
        PageResponse<FarmerResponse> response = farmerService.listFarmers(page, size, status);
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Update a farmer",
            description = "Updates name, mobile, and village for an existing farmer. Preserves id, status, and createdAt. Mobile must remain unique across all other farmers (BR-1)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Farmer updated successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = FarmerResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid input, invalid farmer ID, or malformed JSON",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "timestamp": "2026-12-22T10:35:00",
                                              "status": 400,
                                              "error": "Bad Request",
                                              "message": "Validation failed",
                                              "path": "/api/v1/farmers/1",
                                              "fieldErrors": [
                                                {
                                                  "field": "mobile",
                                                  "message": "must be a 10-digit number starting with 6-9"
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
                                              "timestamp": "2026-12-22T10:35:00",
                                              "status": 404,
                                              "error": "Not Found",
                                              "message": "Farmer not found with id: 999",
                                              "path": "/api/v1/farmers/999"
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Mobile number already belongs to another farmer (BR-1)",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "timestamp": "2026-12-22T10:35:00",
                                              "status": 409,
                                              "error": "Conflict",
                                              "message": "Farmer with mobile '9895234567' already exists",
                                              "path": "/api/v1/farmers/1"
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
    @PutMapping("/{id}")
    public ResponseEntity<FarmerResponse> updateFarmer(
            @Parameter(description = "Unique farmer identifier", example = "1")
            @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Updated farmer details",
                    required = true,
                    content = @Content(
                            schema = @Schema(implementation = UpdateFarmerRequest.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "name": "Rajan K. Nair",
                                              "mobile": "9847123456",
                                              "village": "Pala"
                                            }
                                            """
                            )
                    )
            )
            @Valid @RequestBody UpdateFarmerRequest request
    ) {
        FarmerResponse response = farmerService.updateFarmer(id, request);
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Update farmer status",
            description = "Updates a farmer's status between ACTIVE and INACTIVE. Farmers owning any ALIVE animal cannot be deactivated (BR-7)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Farmer status updated successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = FarmerResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Missing/invalid status, invalid farmer ID, or malformed JSON",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "timestamp": "2026-12-22T11:00:00",
                                              "status": 400,
                                              "error": "Bad Request",
                                              "message": "Invalid value 'BLOCKED' for field 'status'. Allowed values: ACTIVE, INACTIVE",
                                              "path": "/api/v1/farmers/1/status"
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
                                              "timestamp": "2026-12-22T11:00:00",
                                              "status": 404,
                                              "error": "Not Found",
                                              "message": "Farmer not found with id: 999",
                                              "path": "/api/v1/farmers/999/status"
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "422",
                    description = "Farmer owns one or more ALIVE animals (BR-7)",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "timestamp": "2026-12-22T11:00:00",
                                              "status": 422,
                                              "error": "Unprocessable Entity",
                                              "message": "Cannot deactivate farmer with id 1 because they own alive animals",
                                              "path": "/api/v1/farmers/1/status"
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
    @PatchMapping("/{id}/status")
    public ResponseEntity<FarmerResponse> updateFarmerStatus(
            @Parameter(description = "Unique farmer identifier", example = "1")
            @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "New farmer status",
                    required = true,
                    content = @Content(
                            schema = @Schema(implementation = UpdateFarmerStatusRequest.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "status": "INACTIVE"
                                            }
                                            """
                            )
                    )
            )
            @Valid @RequestBody UpdateFarmerStatusRequest request
    ) {
        FarmerResponse response = farmerService.updateFarmerStatus(id, request);
        return ResponseEntity.ok(response);
    }
}
