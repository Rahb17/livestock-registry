package com.livestock.registry.repository;

import com.livestock.registry.entity.Animal;
import com.livestock.registry.entity.Farmer;
import com.livestock.registry.enums.AnimalStatus;
import com.livestock.registry.enums.FarmerStatus;
import com.livestock.registry.enums.Gender;
import com.livestock.registry.enums.Species;
import jakarta.persistence.Persistence;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
class AnimalRepositoryTest {

    @Autowired
    private AnimalRepository animalRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void existsByFarmerIdAndStatus_accuratelyChecksAliveAndDeceasedAnimals() {
        Farmer farmerNoAnimals = persistFarmer("Anil Kumar", "9847100001", "Kottayam");
        Farmer farmerDeceasedOnly = persistFarmer("Meera Menon", "9847100002", "Thrissur");
        Farmer farmerMixed = persistFarmer("Rajan Nair", "9847100003", "Pala");

        persistAnimal("000000000001", Species.COW, AnimalStatus.DECEASED, farmerDeceasedOnly);
        persistAnimal("000000000002", Species.GOAT, AnimalStatus.DECEASED, farmerMixed);
        persistAnimal("000000000003", Species.COW, AnimalStatus.ALIVE, farmerMixed);
        entityManager.flush();
        entityManager.clear();

        assertFalse(animalRepository.existsByFarmerIdAndStatus(farmerNoAnimals.getId(), AnimalStatus.ALIVE));
        assertFalse(animalRepository.existsByFarmerIdAndStatus(farmerDeceasedOnly.getId(), AnimalStatus.ALIVE));
        assertTrue(animalRepository.existsByFarmerIdAndStatus(farmerDeceasedOnly.getId(), AnimalStatus.DECEASED));
        assertTrue(animalRepository.existsByFarmerIdAndStatus(farmerMixed.getId(), AnimalStatus.ALIVE));
    }

    @Test
    void saveAnimal_persistsLeadingZerosDefaultAliveStatusAndFarmerForeignKey() {
        Farmer farmer = persistFarmer("Rajan Nair", "9847123456", "Kottayam");

        Animal animal = new Animal();
        animal.setTagNumber("001234567890");
        animal.setSpecies(Species.COW);
        animal.setBreed("Vechur");
        animal.setGender(Gender.FEMALE);
        animal.setDateOfBirth(LocalDate.of(2024, 3, 15));
        animal.setFarmer(farmer);

        Animal saved = animalRepository.saveAndFlush(animal);
        entityManager.clear();

        Animal reloaded = animalRepository.findById(saved.getId()).orElseThrow();
        assertEquals("001234567890", reloaded.getTagNumber());
        assertEquals(AnimalStatus.ALIVE, reloaded.getStatus());
        assertNotNull(reloaded.getCreatedAt());
        assertEquals(farmer.getId(), reloaded.getFarmer().getId());
        assertTrue(animalRepository.existsByTagNumber("001234567890"));
        assertFalse(animalRepository.existsByTagNumber("999999999999"));
    }

    @Test
    void findByIdWithFarmer_loadsAnimalAndFarmerEagerlyInSingleQuery() {
        Farmer farmer = persistFarmer("Rajan Nair", "9847123456", "Kottayam");
        Animal saved = persistAnimal("001234567890", Species.COW, AnimalStatus.ALIVE, farmer);
        entityManager.flush();
        entityManager.clear();

        Optional<Animal> found = animalRepository.findByIdWithFarmer(saved.getId());
        assertTrue(found.isPresent());
        assertTrue(Persistence.getPersistenceUtil().isLoaded(found.get().getFarmer()));
        assertEquals("Rajan Nair", found.get().getFarmer().getName());
        assertEquals(farmer.getId(), found.get().getFarmer().getId());

        assertTrue(animalRepository.findByIdWithFarmer(999L).isEmpty());
    }

    private Farmer persistFarmer(String name, String mobile, String village) {
        Farmer farmer = new Farmer();
        farmer.setName(name);
        farmer.setMobile(mobile);
        farmer.setVillage(village);
        farmer.setStatus(FarmerStatus.ACTIVE);
        return entityManager.persist(farmer);
    }

    private Animal persistAnimal(String tagNumber, Species species, AnimalStatus status, Farmer farmer) {
        Animal animal = new Animal();
        animal.setTagNumber(tagNumber);
        animal.setSpecies(species);
        animal.setGender(Gender.FEMALE);
        animal.setDateOfBirth(LocalDate.of(2023, 5, 10));
        animal.setStatus(status);
        animal.setFarmer(farmer);
        return entityManager.persist(animal);
    }
}
