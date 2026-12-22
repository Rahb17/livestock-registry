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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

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

    @Test
    void findByFilters_filtersPaginatesAndInitializesFarmersWithoutNPlusOne() {
        Farmer rajan = persistFarmer("Rajan Nair", "9847111111", "Kottayam");
        Farmer meera = persistFarmer("Meera Menon", "9847222222", "Thrissur");

        Animal a1 = persistAnimal("000000000101", Species.COW, AnimalStatus.ALIVE, rajan);
        Animal a2 = persistAnimal("000000000102", Species.GOAT, AnimalStatus.ALIVE, rajan);
        Animal a3 = persistAnimal("000000000103", Species.COW, AnimalStatus.DECEASED, rajan);
        Animal a4 = persistAnimal("000000000104", Species.COW, AnimalStatus.ALIVE, meera);
        Animal a5 = persistAnimal("000000000105", Species.BUFFALO, AnimalStatus.ALIVE, meera);
        entityManager.flush();
        entityManager.clear();

        Pageable page0Size2 = PageRequest.of(0, 2, Sort.by(Sort.Direction.ASC, "id"));

        // 1. No filters, paginated & sorted by ID ascending, farmer eagerly initialized via JOIN FETCH
        Page<Animal> allPage0 = animalRepository.findByFilters(null, null, null, page0Size2);
        assertEquals(2, allPage0.getContent().size());
        assertEquals(5, allPage0.getTotalElements());
        assertEquals(3, allPage0.getTotalPages());
        assertEquals(a1.getId(), allPage0.getContent().get(0).getId());
        assertEquals(a2.getId(), allPage0.getContent().get(1).getId());
        assertTrue(Persistence.getPersistenceUtil().isLoaded(allPage0.getContent().get(0).getFarmer()));
        assertTrue(Persistence.getPersistenceUtil().isLoaded(allPage0.getContent().get(1).getFarmer()));

        Pageable defaultPage = PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "id"));

        // 2. Filter by species
        Page<Animal> cows = animalRepository.findByFilters(Species.COW, null, null, defaultPage);
        assertEquals(3, cows.getTotalElements());
        assertEquals(a1.getId(), cows.getContent().get(0).getId());
        assertEquals(a3.getId(), cows.getContent().get(1).getId());
        assertEquals(a4.getId(), cows.getContent().get(2).getId());

        // 3. Filter by status
        Page<Animal> deceased = animalRepository.findByFilters(null, AnimalStatus.DECEASED, null, defaultPage);
        assertEquals(1, deceased.getTotalElements());
        assertEquals(a3.getId(), deceased.getContent().get(0).getId());

        // 4. Filter by farmerId
        Page<Animal> meeraAnimals = animalRepository.findByFilters(null, null, meera.getId(), defaultPage);
        assertEquals(2, meeraAnimals.getTotalElements());
        assertEquals(a4.getId(), meeraAnimals.getContent().get(0).getId());
        assertEquals(a5.getId(), meeraAnimals.getContent().get(1).getId());

        // 5. Combined filters (species + status + farmerId)
        Page<Animal> combined = animalRepository.findByFilters(
                Species.COW, AnimalStatus.ALIVE, rajan.getId(), defaultPage
        );
        assertEquals(1, combined.getTotalElements());
        assertEquals(a1.getId(), combined.getContent().get(0).getId());
        assertEquals("Rajan Nair", combined.getContent().get(0).getFarmer().getName());

        // 6. Nonexistent farmerId returns empty page
        Page<Animal> missingFarmer = animalRepository.findByFilters(null, null, 999L, defaultPage);
        assertTrue(missingFarmer.isEmpty());
        assertEquals(0, missingFarmer.getTotalElements());

        // 7. Unmatched filter combination returns empty page
        Page<Animal> noMatches = animalRepository.findByFilters(Species.PIG, null, null, defaultPage);
        assertTrue(noMatches.isEmpty());
        assertEquals(0, noMatches.getTotalElements());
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
