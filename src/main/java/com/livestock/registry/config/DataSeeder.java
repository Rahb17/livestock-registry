package com.livestock.registry.config;

import com.livestock.registry.entity.Animal;
import com.livestock.registry.entity.Farmer;
import com.livestock.registry.entity.Vaccination;
import com.livestock.registry.enums.AnimalStatus;
import com.livestock.registry.enums.FarmerStatus;
import com.livestock.registry.enums.Gender;
import com.livestock.registry.enums.Species;
import com.livestock.registry.repository.AnimalRepository;
import com.livestock.registry.repository.FarmerRepository;
import com.livestock.registry.repository.VaccinationRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Component
@Profile("!test")
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final FarmerRepository farmerRepository;
    private final AnimalRepository animalRepository;
    private final VaccinationRepository vaccinationRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (farmerRepository.count() > 0) {
            log.info("Database already contains farmer records; skipping seed data");
            return;
        }

        LocalDate today = LocalDate.now();

        Farmer rajan = saveFarmer("Rajan Nair", "9847100001", "Kottayam", FarmerStatus.ACTIVE);
        Farmer meera = saveFarmer("Meera Menon", "9895200002", "Thrissur", FarmerStatus.ACTIVE);

        Animal cow1 = saveAnimal("001000000001", Species.COW, "Vechur", Gender.FEMALE,
                today.minusYears(2), AnimalStatus.ALIVE, rajan);
        Animal goat1 = saveAnimal("001000000002", Species.GOAT, "Malabari", Gender.FEMALE,
                today.minusMonths(18), AnimalStatus.ALIVE, rajan);
        Animal buffalo1 = saveAnimal("001000000003", Species.BUFFALO, "Murrah", Gender.FEMALE,
                today.minusYears(3), AnimalStatus.ALIVE, meera);
        // DECEASED animal (must not be vaccinated)
        saveAnimal("001000000004", Species.COW, "Kasargod Dwarf", Gender.MALE,
                today.minusYears(4), AnimalStatus.DECEASED, meera);

        // Relative dates ensure upcoming due dates stay valid for GET /api/v1/vaccinations/due
        saveVaccination(cow1, "FMD", today.minusDays(180), today.plusDays(3), "Dr. Suresh Menon");
        saveVaccination(cow1, "HS", today.minusDays(90), today.plusDays(90), "Dr. Anita Nair");
        saveVaccination(goat1, "PPR", today.minusDays(120), today.plusDays(5), "Dr. Suresh Menon");
        saveVaccination(buffalo1, "FMD", today.minusDays(45), today.plusDays(7), "Dr. Priya Varma");

        log.info("Seeded 2 farmers, 4 animals (3 ALIVE, 1 DECEASED), and 4 vaccination records");
    }

    private Farmer saveFarmer(String name, String mobile, String village, FarmerStatus status) {
        Farmer farmer = new Farmer();
        farmer.setName(name);
        farmer.setMobile(mobile);
        farmer.setVillage(village);
        farmer.setStatus(status);
        return farmerRepository.save(farmer);
    }

    private Animal saveAnimal(
            String tagNumber,
            Species species,
            String breed,
            Gender gender,
            LocalDate dateOfBirth,
            AnimalStatus status,
            Farmer farmer
    ) {
        Animal animal = new Animal();
        animal.setTagNumber(tagNumber);
        animal.setSpecies(species);
        animal.setBreed(breed);
        animal.setGender(gender);
        animal.setDateOfBirth(dateOfBirth);
        animal.setStatus(status);
        animal.setFarmer(farmer);
        return animalRepository.save(animal);
    }

    private void saveVaccination(
            Animal animal,
            String vaccineName,
            LocalDate vaccinationDate,
            LocalDate nextDueDate,
            String administeredBy
    ) {
        Vaccination vaccination = new Vaccination();
        vaccination.setAnimal(animal);
        vaccination.setVaccineName(vaccineName);
        vaccination.setVaccinationDate(vaccinationDate);
        vaccination.setNextDueDate(nextDueDate);
        vaccination.setAdministeredBy(administeredBy);
        vaccinationRepository.save(vaccination);
    }
}
