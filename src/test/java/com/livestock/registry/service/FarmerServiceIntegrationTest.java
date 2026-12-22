package com.livestock.registry.service;

import com.livestock.registry.dto.request.CreateFarmerRequest;
import com.livestock.registry.dto.request.UpdateFarmerRequest;
import com.livestock.registry.dto.response.FarmerResponse;
import com.livestock.registry.entity.Farmer;
import com.livestock.registry.enums.FarmerStatus;
import com.livestock.registry.repository.FarmerRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class FarmerServiceIntegrationTest {

    @Autowired
    private FarmerService farmerService;

    @Autowired
    private FarmerRepository farmerRepository;

    @AfterEach
    void tearDown() {
        farmerRepository.deleteAll();
    }

    @Test
    void updateFarmer_updatesExistingRowWithoutDuplicateAndPreservesMetadata() {
        FarmerResponse created = farmerService.createFarmer(
                new CreateFarmerRequest("Rajan Nair", "9847123456", "Kottayam")
        );
        Long farmerId = created.getId();
        LocalDateTime originalCreatedAt = created.getCreatedAt();

        FarmerResponse updated = farmerService.updateFarmer(
                farmerId,
                new UpdateFarmerRequest("Rajan K. Nair", "9847123456", "Pala")
        );

        assertEquals(1L, farmerRepository.count());
        assertEquals(farmerId, updated.getId());
        assertEquals(FarmerStatus.ACTIVE, updated.getStatus());
        assertEquals(originalCreatedAt, updated.getCreatedAt());

        Farmer reloaded = farmerRepository.findById(farmerId).orElseThrow();
        assertEquals("Rajan K. Nair", reloaded.getName());
        assertEquals("9847123456", reloaded.getMobile());
        assertEquals("Pala", reloaded.getVillage());
        assertEquals(FarmerStatus.ACTIVE, reloaded.getStatus());
        assertEquals(
                originalCreatedAt.truncatedTo(ChronoUnit.MICROS),
                reloaded.getCreatedAt().truncatedTo(ChronoUnit.MICROS)
        );
    }
}
