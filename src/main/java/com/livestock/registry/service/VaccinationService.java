package com.livestock.registry.service;

import com.livestock.registry.dto.request.CreateVaccinationRequest;
import com.livestock.registry.dto.response.VaccinationResponse;
import com.livestock.registry.entity.Animal;
import com.livestock.registry.entity.Vaccination;
import com.livestock.registry.enums.AnimalStatus;
import com.livestock.registry.exception.BusinessRuleException;
import com.livestock.registry.exception.ResourceNotFoundException;
import com.livestock.registry.mapper.VaccinationMapper;
import com.livestock.registry.repository.AnimalRepository;
import com.livestock.registry.repository.VaccinationRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class VaccinationService {

    private static final Logger log = LoggerFactory.getLogger(VaccinationService.class);
    private static final int MIN_DAYS_BETWEEN_SAME_VACCINE = 30;

    private final VaccinationRepository vaccinationRepository;
    private final AnimalRepository animalRepository;
    private final VaccinationMapper vaccinationMapper;

    @Transactional
    public VaccinationResponse recordVaccination(Long animalId, CreateVaccinationRequest request) {
        Animal animal = animalRepository.findById(animalId)
                .orElseThrow(() -> new ResourceNotFoundException("Animal not found with id: " + animalId));

        // BR-5: DECEASED animals cannot be vaccinated
        if (animal.getStatus() == AnimalStatus.DECEASED) {
            log.warn("Rejected vaccination for deceased animal id={}", animalId);
            throw new BusinessRuleException("Cannot vaccinate deceased animal with id: " + animalId);
        }

        LocalDate vaccinationDate = request.getVaccinationDate();

        // BR-4: Vaccination date cannot be before animal's date of birth
        if (vaccinationDate.isBefore(animal.getDateOfBirth())) {
            log.warn("Rejected vaccination for animal id={} because date {} is before dateOfBirth {}",
                    animalId, vaccinationDate, animal.getDateOfBirth());
            throw new BusinessRuleException(
                    "Vaccination date cannot be before animal date of birth (" + animal.getDateOfBirth() + ")"
            );
        }

        String vaccineName = request.getVaccineName().trim();
        // BR-6: Forbidden window is [D - 29, D + 29] so exactly 30 days apart is allowed (handles backdates)
        LocalDate windowStart = vaccinationDate.minusDays(MIN_DAYS_BETWEEN_SAME_VACCINE - 1L);
        LocalDate windowEnd = vaccinationDate.plusDays(MIN_DAYS_BETWEEN_SAME_VACCINE - 1L);

        if (vaccinationRepository.existsDuplicateWithinWindow(animalId, vaccineName, windowStart, windowEnd)) {
            log.warn("Rejected duplicate vaccine '{}' for animal id={} within 30 days of {}",
                    vaccineName, animalId, vaccinationDate);
            throw new BusinessRuleException(
                    "Vaccine '" + vaccineName + "' was already administered to animal " + animalId + " within 30 days"
            );
        }

        Vaccination vaccination = vaccinationMapper.toEntity(request, animal);
        Vaccination saved = vaccinationRepository.save(vaccination);

        log.info("Recorded vaccination id={} for animal id={} with vaccine='{}' on {}",
                saved.getId(), animalId, saved.getVaccineName(), saved.getVaccinationDate());
        return vaccinationMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<VaccinationResponse> getVaccinationHistory(Long animalId) {
        if (!animalRepository.existsById(animalId)) {
            throw new ResourceNotFoundException("Animal not found with id: " + animalId);
        }

        List<Vaccination> vaccinations = vaccinationRepository.findByAnimalIdWithAnimalOrdered(animalId);
        log.debug("Retrieved {} vaccination record(s) for animal id={}", vaccinations.size(), animalId);

        return vaccinations.stream()
                .map(vaccinationMapper::toResponse)
                .toList();
    }
}
