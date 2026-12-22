package com.livestock.registry.controller;

import com.livestock.registry.dto.request.CreateFarmerRequest;
import com.livestock.registry.dto.response.ApiErrorResponse;
import com.livestock.registry.dto.response.FarmerResponse;
import com.livestock.registry.service.FarmerService;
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
}
