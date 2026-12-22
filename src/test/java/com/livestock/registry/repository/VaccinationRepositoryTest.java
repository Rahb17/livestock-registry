package com.livestock.registry.repository;

import com.livestock.registry.entity.Animal;
import com.livestock.registry.entity.Farmer;
import com.livestock.registry.entity.Vaccination;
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
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
class VaccinationRepositoryTest {

    @Autowired
    private VaccinationRepository vaccinationRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void existsDuplicateWithinWindow_handles30DayBoundaryBackdatesCaseAndScope() {
        Farmer farmer = persistFarmer("Rajan Nair", "9847123456", "Kottayam");
        Animal animal1 = persistAnimal("000000000001", farmer);
        Animal animal2 = persistAnimal("000000000002", farmer);

        LocalDate baseDate = LocalDate.of(2026, 10, 15);
        persistVaccination(animal1, "FMD", baseDate, "Dr. Suresh Menon");
        entityManager.flush();
        entityManager.clear();

        // Same date (0 days apart) -> duplicate
        assertTrue(isDuplicate(animal1.getId(), "FMD", baseDate));

        // 29 days after -> duplicate
        assertTrue(isDuplicate(animal1.getId(), "FMD", baseDate.plusDays(29)));

        // Exactly 30 days after -> allowed
        assertFalse(isDuplicate(animal1.getId(), "FMD", baseDate.plusDays(30)));

        // Backdated 29 days before -> duplicate
        assertTrue(isDuplicate(animal1.getId(), "FMD", baseDate.minusDays(29)));

        // Backdated exactly 30 days before -> allowed
        assertFalse(isDuplicate(animal1.getId(), "FMD", baseDate.minusDays(30)));

        // Case-insensitive match
        assertTrue(isDuplicate(animal1.getId(), "fmd", baseDate.plusDays(10)));

        // Different vaccine on the same date -> allowed
        assertFalse(isDuplicate(animal1.getId(), "HS", baseDate));

        // Same vaccine on a different animal on the same date -> allowed
        assertFalse(isDuplicate(animal2.getId(), "FMD", baseDate));
    }

    @Test
    void saveVaccination_withLongAdministeredBy_persistsWithoutTruncation() {
        Farmer farmer = persistFarmer("Meera Menon", "9895234567", "Thrissur");
        Animal animal = persistAnimal("000000000003", farmer);
        String longVetName = "Dr. Suresh Menon, Senior Veterinary Officer - ".repeat(8);

        Vaccination vaccination = new Vaccination();
        vaccination.setAnimal(animal);
        vaccination.setVaccineName("BQ");
        vaccination.setVaccinationDate(LocalDate.of(2026, 11, 10));
        vaccination.setAdministeredBy(longVetName);

        Vaccination saved = vaccinationRepository.saveAndFlush(vaccination);
        entityManager.clear();

        Vaccination reloaded = vaccinationRepository.findById(saved.getId()).orElseThrow();
        assertEquals(longVetName, reloaded.getAdministeredBy());
    }

    @Test
    void findByAnimalIdWithAnimalOrdered_sortsDateDescThenIdDescAndFetchesAnimal() {
        Farmer farmer = persistFarmer("Rajan Nair", "9847123456", "Kottayam");
        Animal animal1 = persistAnimal("000000000010", farmer);
        Animal animal2 = persistAnimal("000000000020", farmer);
        Animal noVaxAnimal = persistAnimal("000000000030", farmer);

        Vaccination oldest = persistVaccinationReturning(animal1, "FMD", LocalDate.of(2026, 9, 1), "Dr. A");
        Vaccination sameDayFirst = persistVaccinationReturning(animal1, "HS", LocalDate.of(2026, 11, 15), "Dr. A");
        Vaccination sameDaySecond = persistVaccinationReturning(animal1, "BQ", LocalDate.of(2026, 11, 15), "Dr. B");
        persistVaccinationReturning(animal2, "FMD", LocalDate.of(2026, 12, 1), "Dr. C");
        entityManager.flush();
        entityManager.clear();

        List<Vaccination> history = vaccinationRepository.findByAnimalIdWithAnimalOrdered(animal1.getId());

        assertEquals(3, history.size());
        assertEquals(sameDaySecond.getId(), history.get(0).getId());
        assertEquals(sameDayFirst.getId(), history.get(1).getId());
        assertEquals(oldest.getId(), history.get(2).getId());
        assertTrue(Persistence.getPersistenceUtil().isLoaded(history.get(0).getAnimal()));
        assertEquals("000000000010", history.get(0).getAnimal().getTagNumber());

        assertTrue(vaccinationRepository.findByAnimalIdWithAnimalOrdered(noVaxAnimal.getId()).isEmpty());
    }

    private Vaccination persistVaccinationReturning(Animal animal, String vaccineName, LocalDate date, String vet) {
        Vaccination v = new Vaccination();
        v.setAnimal(animal);
        v.setVaccineName(vaccineName);
        v.setVaccinationDate(date);
        v.setAdministeredBy(vet);
        return entityManager.persist(v);
    }

    private boolean isDuplicate(Long animalId, String vaccineName, LocalDate candidateDate) {
        return vaccinationRepository.existsDuplicateWithinWindow(
                animalId,
                vaccineName.trim(),
                candidateDate.minusDays(29),
                candidateDate.plusDays(29)
        );
    }

    private Farmer persistFarmer(String name, String mobile, String village) {
        Farmer farmer = new Farmer();
        farmer.setName(name);
        farmer.setMobile(mobile);
        farmer.setVillage(village);
        farmer.setStatus(FarmerStatus.ACTIVE);
        return entityManager.persist(farmer);
    }

    private Animal persistAnimal(String tagNumber, Farmer farmer) {
        Animal animal = new Animal();
        animal.setTagNumber(tagNumber);
        animal.setSpecies(Species.COW);
        animal.setGender(Gender.FEMALE);
        animal.setDateOfBirth(LocalDate.of(2024, 1, 1));
        animal.setStatus(AnimalStatus.ALIVE);
        animal.setFarmer(farmer);
        return entityManager.persist(animal);
    }

    private void persistVaccination(Animal animal, String vaccineName, LocalDate date, String vet) {
        Vaccination v = new Vaccination();
        v.setAnimal(animal);
        v.setVaccineName(vaccineName);
        v.setVaccinationDate(date);
        v.setAdministeredBy(vet);
        entityManager.persist(v);
    }
}
