package com.livestock.registry.service;

import com.livestock.registry.dto.request.CreateFarmerRequest;
import com.livestock.registry.dto.request.UpdateFarmerRequest;
import com.livestock.registry.dto.request.UpdateFarmerStatusRequest;
import com.livestock.registry.dto.response.FarmerResponse;
import com.livestock.registry.entity.Animal;
import com.livestock.registry.entity.Farmer;
import com.livestock.registry.enums.AnimalStatus;
import com.livestock.registry.enums.FarmerStatus;
import com.livestock.registry.enums.Gender;
import com.livestock.registry.enums.Species;
import com.livestock.registry.exception.BusinessRuleException;
import com.livestock.registry.repository.AnimalRepository;
import com.livestock.registry.repository.FarmerRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
class FarmerServiceIntegrationTest {

    @Autowired
    private FarmerService farmerService;

    @Autowired
    private FarmerRepository farmerRepository;

    @Autowired
    private AnimalRepository animalRepository;

    @AfterEach
    void tearDown() {
        animalRepository.deleteAll();
        farmerRepository.deleteAll();
    }

    @Test
    void updateFarmer_updatesExistingRowWithoutDuplicateAndPreservesMetadata() {
        FarmerResponse created = farmerService.createFarmer(
                new CreateFarmerRequest("Rajan Nair", "9847123456", "Kottayam")
        );
        Long farmerId = created.getId();
        // Reload from H2 so originalCreatedAt matches the DB timestamp(6) precision across all OS/JVMs
        LocalDateTime originalCreatedAt = farmerRepository.findById(farmerId).orElseThrow().getCreatedAt();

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
        assertEquals(originalCreatedAt, reloaded.getCreatedAt());
    }

    @Test
    void updateFarmerStatus_withOnlyDeceasedAnimals_allowsDeactivation() {
        FarmerResponse created = farmerService.createFarmer(
                new CreateFarmerRequest("Meera Menon", "9895234567", "Thrissur")
        );
        Farmer farmer = farmerRepository.findById(created.getId()).orElseThrow();
        saveAnimal("000000000010", AnimalStatus.DECEASED, farmer);

        FarmerResponse updated = farmerService.updateFarmerStatus(
                created.getId(),
                new UpdateFarmerStatusRequest(FarmerStatus.INACTIVE)
        );

        assertEquals(FarmerStatus.INACTIVE, updated.getStatus());
        assertEquals(FarmerStatus.INACTIVE, farmerRepository.findById(created.getId()).orElseThrow().getStatus());
    }

    @Test
    void updateFarmerStatus_withAliveAnimal_rejectsDeactivationAndLeavesStatusUnchangedInDb() {
        FarmerResponse created = farmerService.createFarmer(
                new CreateFarmerRequest("Arjun Pillai", "9847999888", "Alappuzha")
        );
        Farmer farmer = farmerRepository.findById(created.getId()).orElseThrow();
        saveAnimal("000000000020", AnimalStatus.ALIVE, farmer);

        assertThrows(
                BusinessRuleException.class,
                () -> farmerService.updateFarmerStatus(
                        created.getId(),
                        new UpdateFarmerStatusRequest(FarmerStatus.INACTIVE)
                )
        );

        Farmer reloaded = farmerRepository.findById(created.getId()).orElseThrow();
        assertEquals(FarmerStatus.ACTIVE, reloaded.getStatus());
    }

    private void saveAnimal(String tagNumber, AnimalStatus status, Farmer farmer) {
        Animal animal = new Animal();
        animal.setTagNumber(tagNumber);
        animal.setSpecies(Species.COW);
        animal.setGender(Gender.FEMALE);
        animal.setDateOfBirth(LocalDate.of(2023, 3, 15));
        animal.setStatus(status);
        animal.setFarmer(farmer);
        animalRepository.save(animal);
    }
}
