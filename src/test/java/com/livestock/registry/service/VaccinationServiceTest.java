package com.livestock.registry.service;

import com.livestock.registry.dto.request.CreateVaccinationRequest;
import com.livestock.registry.dto.response.VaccinationResponse;
import com.livestock.registry.entity.Animal;
import com.livestock.registry.entity.Vaccination;
import com.livestock.registry.enums.AnimalStatus;
import com.livestock.registry.enums.Gender;
import com.livestock.registry.enums.Species;
import com.livestock.registry.exception.BusinessRuleException;
import com.livestock.registry.exception.ResourceNotFoundException;
import com.livestock.registry.mapper.VaccinationMapper;
import com.livestock.registry.repository.AnimalRepository;
import com.livestock.registry.repository.VaccinationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VaccinationServiceTest {

    @Mock
    private VaccinationRepository vaccinationRepository;

    @Mock
    private AnimalRepository animalRepository;

    private VaccinationService vaccinationService;

    @BeforeEach
    void setUp() {
        vaccinationService = new VaccinationService(vaccinationRepository, animalRepository, new VaccinationMapper());
    }

    @Test
    void recordVaccination_withValidRequest_savesVaccinationAndReturnsResponse() {
        Animal animal = buildAnimal(1L, LocalDate.of(2024, 3, 15), AnimalStatus.ALIVE);
        LocalDate vDate = LocalDate.of(2026, 11, 15);
        LocalDate dueDate = LocalDate.of(2027, 5, 15);
        CreateVaccinationRequest request = new CreateVaccinationRequest("  FMD  ", vDate, dueDate, "  Dr. Suresh Menon  ");

        when(animalRepository.findById(1L)).thenReturn(Optional.of(animal));
        when(vaccinationRepository.existsDuplicateWithinWindow(
                1L, "FMD", vDate.minusDays(29), vDate.plusDays(29)
        )).thenReturn(false);
        when(vaccinationRepository.save(any(Vaccination.class))).thenAnswer(invocation -> {
            Vaccination v = invocation.getArgument(0);
            v.setId(5L);
            return v;
        });

        VaccinationResponse response = vaccinationService.recordVaccination(1L, request);

        ArgumentCaptor<Vaccination> captor = ArgumentCaptor.forClass(Vaccination.class);
        verify(vaccinationRepository).save(captor.capture());

        Vaccination saved = captor.getValue();
        assertEquals(animal, saved.getAnimal());
        assertEquals("FMD", saved.getVaccineName());
        assertEquals("Dr. Suresh Menon", saved.getAdministeredBy());

        assertEquals(5L, response.getId());
        assertEquals(1L, response.getAnimalId());
        assertEquals("001234567890", response.getAnimalTagNumber());
        assertEquals("FMD", response.getVaccineName());
        assertEquals(vDate, response.getVaccinationDate());
        assertEquals(dueDate, response.getNextDueDate());
        assertEquals("Dr. Suresh Menon", response.getAdministeredBy());
    }

    @Test
    void recordVaccination_onAnimalDateOfBirthWithNoNextDueDate_succeeds() {
        LocalDate dob = LocalDate.of(2026, 11, 1);
        Animal animal = buildAnimal(1L, dob, AnimalStatus.ALIVE);
        CreateVaccinationRequest request = new CreateVaccinationRequest("HS", dob, null, "Dr. Anita Nair");

        when(animalRepository.findById(1L)).thenReturn(Optional.of(animal));
        when(vaccinationRepository.existsDuplicateWithinWindow(
                1L, "HS", dob.minusDays(29), dob.plusDays(29)
        )).thenReturn(false);
        when(vaccinationRepository.save(any(Vaccination.class))).thenAnswer(invocation -> {
            Vaccination v = invocation.getArgument(0);
            v.setId(6L);
            return v;
        });

        VaccinationResponse response = vaccinationService.recordVaccination(1L, request);

        assertEquals(dob, response.getVaccinationDate());
        assertNull(response.getNextDueDate());
    }

    @Test
    void recordVaccination_whenAnimalNotFound_throwsResourceNotFoundException() {
        CreateVaccinationRequest request = new CreateVaccinationRequest(
                "FMD", LocalDate.of(2026, 11, 15), null, "Dr. Suresh Menon"
        );
        when(animalRepository.findById(999L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(
                ResourceNotFoundException.class,
                () -> vaccinationService.recordVaccination(999L, request)
        );

        assertEquals("Animal not found with id: 999", ex.getMessage());
        verify(vaccinationRepository, never()).save(any(Vaccination.class));
    }

    @Test
    void recordVaccination_whenAnimalIsDeceased_throwsBusinessRuleException() {
        Animal deceased = buildAnimal(2L, LocalDate.of(2024, 3, 15), AnimalStatus.DECEASED);
        CreateVaccinationRequest request = new CreateVaccinationRequest(
                "FMD", LocalDate.of(2026, 11, 15), null, "Dr. Suresh Menon"
        );
        when(animalRepository.findById(2L)).thenReturn(Optional.of(deceased));

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> vaccinationService.recordVaccination(2L, request)
        );

        assertEquals("Cannot vaccinate deceased animal with id: 2", ex.getMessage());
        verify(vaccinationRepository, never()).existsDuplicateWithinWindow(any(), any(), any(), any());
        verify(vaccinationRepository, never()).save(any(Vaccination.class));
    }

    @Test
    void recordVaccination_beforeDateOfBirth_throwsBusinessRuleException() {
        Animal animal = buildAnimal(1L, LocalDate.of(2024, 3, 15), AnimalStatus.ALIVE);
        CreateVaccinationRequest request = new CreateVaccinationRequest(
                "FMD", LocalDate.of(2024, 3, 14), null, "Dr. Suresh Menon"
        );
        when(animalRepository.findById(1L)).thenReturn(Optional.of(animal));

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> vaccinationService.recordVaccination(1L, request)
        );

        assertEquals("Vaccination date cannot be before animal date of birth (2024-03-15)", ex.getMessage());
        verify(vaccinationRepository, never()).existsDuplicateWithinWindow(any(), any(), any(), any());
        verify(vaccinationRepository, never()).save(any(Vaccination.class));
    }

    @Test
    void recordVaccination_within30DaysDuplicate_throwsBusinessRuleException() {
        Animal animal = buildAnimal(1L, LocalDate.of(2024, 3, 15), AnimalStatus.ALIVE);
        LocalDate vDate = LocalDate.of(2026, 11, 15);
        CreateVaccinationRequest request = new CreateVaccinationRequest("fmd", vDate, null, "Dr. Suresh Menon");

        when(animalRepository.findById(1L)).thenReturn(Optional.of(animal));
        when(vaccinationRepository.existsDuplicateWithinWindow(
                eq(1L), eq("fmd"), eq(vDate.minusDays(29)), eq(vDate.plusDays(29))
        )).thenReturn(true);

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> vaccinationService.recordVaccination(1L, request)
        );

        assertEquals("Vaccine 'fmd' was already administered to animal 1 within 30 days", ex.getMessage());
        verify(vaccinationRepository, never()).save(any(Vaccination.class));
    }

    @Test
    void getVaccinationHistory_whenAnimalExists_returnsMappedList() {
        Animal animal = buildAnimal(1L, LocalDate.of(2024, 3, 15), AnimalStatus.ALIVE);
        Vaccination newer = buildVaccination(2L, animal, "HS", LocalDate.of(2026, 11, 15));
        Vaccination older = buildVaccination(1L, animal, "FMD", LocalDate.of(2026, 10, 1));

        when(animalRepository.existsById(1L)).thenReturn(true);
        when(vaccinationRepository.findByAnimalIdWithAnimalOrdered(1L)).thenReturn(List.of(newer, older));

        List<VaccinationResponse> result = vaccinationService.getVaccinationHistory(1L);

        assertEquals(2, result.size());
        assertEquals(2L, result.get(0).getId());
        assertEquals("HS", result.get(0).getVaccineName());
        assertEquals("001234567890", result.get(0).getAnimalTagNumber());
        assertEquals(1L, result.get(1).getId());
        assertEquals("FMD", result.get(1).getVaccineName());
    }

    @Test
    void getVaccinationHistory_whenAnimalIsDeceased_stillReturnsHistory() {
        Animal deceased = buildAnimal(2L, LocalDate.of(2023, 1, 1), AnimalStatus.DECEASED);
        Vaccination record = buildVaccination(3L, deceased, "BQ", LocalDate.of(2025, 5, 10));

        when(animalRepository.existsById(2L)).thenReturn(true);
        when(vaccinationRepository.findByAnimalIdWithAnimalOrdered(2L)).thenReturn(List.of(record));

        List<VaccinationResponse> result = vaccinationService.getVaccinationHistory(2L);

        assertEquals(1, result.size());
        assertEquals(3L, result.get(0).getId());
    }

    @Test
    void getVaccinationHistory_whenAnimalHasNoVaccinations_returnsEmptyList() {
        when(animalRepository.existsById(1L)).thenReturn(true);
        when(vaccinationRepository.findByAnimalIdWithAnimalOrdered(1L)).thenReturn(List.of());

        List<VaccinationResponse> result = vaccinationService.getVaccinationHistory(1L);

        assertTrue(result.isEmpty());
    }

    @Test
    void getVaccinationHistory_whenAnimalNotFound_throwsResourceNotFoundException() {
        when(animalRepository.existsById(999L)).thenReturn(false);

        ResourceNotFoundException ex = assertThrows(
                ResourceNotFoundException.class,
                () -> vaccinationService.getVaccinationHistory(999L)
        );

        assertEquals("Animal not found with id: 999", ex.getMessage());
        verify(vaccinationRepository, never()).findByAnimalIdWithAnimalOrdered(any());
    }

    private Vaccination buildVaccination(Long id, Animal animal, String name, LocalDate date) {
        Vaccination v = new Vaccination();
        v.setId(id);
        v.setAnimal(animal);
        v.setVaccineName(name);
        v.setVaccinationDate(date);
        v.setAdministeredBy("Dr. Suresh Menon");
        return v;
    }

    private Animal buildAnimal(Long id, LocalDate dob, AnimalStatus status) {
        Animal animal = new Animal();
        animal.setId(id);
        animal.setTagNumber("001234567890");
        animal.setSpecies(Species.COW);
        animal.setGender(Gender.FEMALE);
        animal.setDateOfBirth(dob);
        animal.setStatus(status);
        return animal;
    }
}
