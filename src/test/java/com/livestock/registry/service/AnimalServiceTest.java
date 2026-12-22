package com.livestock.registry.service;

import com.livestock.registry.dto.request.CreateAnimalRequest;
import com.livestock.registry.dto.response.AnimalResponse;
import com.livestock.registry.dto.response.PageResponse;
import com.livestock.registry.entity.Animal;
import com.livestock.registry.entity.Farmer;
import com.livestock.registry.enums.AnimalStatus;
import com.livestock.registry.enums.FarmerStatus;
import com.livestock.registry.enums.Gender;
import com.livestock.registry.enums.Species;
import com.livestock.registry.exception.BusinessRuleException;
import com.livestock.registry.exception.DuplicateResourceException;
import com.livestock.registry.exception.InvalidPaginationException;
import com.livestock.registry.exception.ResourceNotFoundException;
import com.livestock.registry.mapper.AnimalMapper;
import com.livestock.registry.repository.AnimalRepository;
import com.livestock.registry.repository.FarmerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnimalServiceTest {

    @Mock
    private AnimalRepository animalRepository;

    @Mock
    private FarmerRepository farmerRepository;

    private AnimalService animalService;

    @BeforeEach
    void setUp() {
        animalService = new AnimalService(animalRepository, farmerRepository, new AnimalMapper());
    }

    @Test
    void registerAnimal_withValidRequest_preservesLeadingZerosSetsAliveAndAttachesFarmer() {
        Farmer farmer = buildFarmer(1L, "Rajan Nair", FarmerStatus.ACTIVE);
        CreateAnimalRequest request = new CreateAnimalRequest(
                "001234567890", Species.COW, "  Vechur  ", Gender.FEMALE, LocalDate.of(2024, 3, 15), 1L
        );
        LocalDateTime createdAt = LocalDateTime.of(2026, 12, 22, 12, 10, 0);

        when(animalRepository.existsByTagNumber("001234567890")).thenReturn(false);
        when(farmerRepository.findById(1L)).thenReturn(Optional.of(farmer));
        when(animalRepository.save(any(Animal.class))).thenAnswer(invocation -> {
            Animal animal = invocation.getArgument(0);
            animal.setId(10L);
            animal.setCreatedAt(createdAt);
            return animal;
        });

        AnimalResponse response = animalService.registerAnimal(request);

        ArgumentCaptor<Animal> captor = ArgumentCaptor.forClass(Animal.class);
        verify(animalRepository).save(captor.capture());

        Animal saved = captor.getValue();
        assertEquals("001234567890", saved.getTagNumber());
        assertEquals("Vechur", saved.getBreed());
        assertEquals(AnimalStatus.ALIVE, saved.getStatus());
        assertEquals(farmer, saved.getFarmer());

        assertEquals(10L, response.getId());
        assertEquals("001234567890", response.getTagNumber());
        assertEquals(Species.COW, response.getSpecies());
        assertEquals("Vechur", response.getBreed());
        assertEquals(Gender.FEMALE, response.getGender());
        assertEquals(AnimalStatus.ALIVE, response.getStatus());
        assertEquals(1L, response.getFarmerId());
        assertEquals("Rajan Nair", response.getFarmerName());
        assertEquals(createdAt, response.getCreatedAt());
    }

    @Test
    void registerAnimal_withBreedOmitted_savesNullBreed() {
        Farmer farmer = buildFarmer(1L, "Rajan Nair", FarmerStatus.ACTIVE);
        CreateAnimalRequest request = new CreateAnimalRequest(
                "000000000042", Species.GOAT, null, Gender.MALE, LocalDate.of(2025, 1, 10), 1L
        );

        when(animalRepository.existsByTagNumber("000000000042")).thenReturn(false);
        when(farmerRepository.findById(1L)).thenReturn(Optional.of(farmer));
        when(animalRepository.save(any(Animal.class))).thenAnswer(invocation -> {
            Animal animal = invocation.getArgument(0);
            animal.setId(11L);
            return animal;
        });

        AnimalResponse response = animalService.registerAnimal(request);

        assertNull(response.getBreed());
        assertEquals(AnimalStatus.ALIVE, response.getStatus());
    }

    @Test
    void registerAnimal_withDuplicateTagNumber_throwsDuplicateResourceException() {
        CreateAnimalRequest request = new CreateAnimalRequest(
                "001234567890", Species.COW, "Vechur", Gender.FEMALE, LocalDate.of(2024, 3, 15), 1L
        );
        when(animalRepository.existsByTagNumber("001234567890")).thenReturn(true);

        DuplicateResourceException ex = assertThrows(
                DuplicateResourceException.class,
                () -> animalService.registerAnimal(request)
        );

        assertEquals("Animal with tagNumber '001234567890' already exists", ex.getMessage());
        verify(farmerRepository, never()).findById(any());
        verify(animalRepository, never()).save(any(Animal.class));
    }

    @Test
    void registerAnimal_whenFarmerNotFound_throwsResourceNotFoundException() {
        CreateAnimalRequest request = new CreateAnimalRequest(
                "001234567890", Species.COW, "Vechur", Gender.FEMALE, LocalDate.of(2024, 3, 15), 999L
        );
        when(animalRepository.existsByTagNumber("001234567890")).thenReturn(false);
        when(farmerRepository.findById(999L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(
                ResourceNotFoundException.class,
                () -> animalService.registerAnimal(request)
        );

        assertEquals("Farmer not found with id: 999", ex.getMessage());
        verify(animalRepository, never()).save(any(Animal.class));
    }

    @Test
    void registerAnimal_whenFarmerIsInactive_throwsBusinessRuleException() {
        Farmer inactiveFarmer = buildFarmer(2L, "Meera Menon", FarmerStatus.INACTIVE);
        CreateAnimalRequest request = new CreateAnimalRequest(
                "001234567890", Species.COW, "Vechur", Gender.FEMALE, LocalDate.of(2024, 3, 15), 2L
        );
        when(animalRepository.existsByTagNumber("001234567890")).thenReturn(false);
        when(farmerRepository.findById(2L)).thenReturn(Optional.of(inactiveFarmer));

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> animalService.registerAnimal(request)
        );

        assertEquals("Cannot register animal to inactive farmer with id: 2", ex.getMessage());
        verify(animalRepository, never()).save(any(Animal.class));
    }

    @Test
    void getAnimalById_whenAnimalIsAlive_returnsAnimalResponseWithFarmerDetails() {
        Farmer farmer = buildFarmer(1L, "Rajan Nair", FarmerStatus.ACTIVE);
        Animal animal = buildAnimal(10L, "001234567890", AnimalStatus.ALIVE, farmer);
        when(animalRepository.findByIdWithFarmer(10L)).thenReturn(Optional.of(animal));

        AnimalResponse response = animalService.getAnimalById(10L);

        assertEquals(10L, response.getId());
        assertEquals("001234567890", response.getTagNumber());
        assertEquals(AnimalStatus.ALIVE, response.getStatus());
        assertEquals(1L, response.getFarmerId());
        assertEquals("Rajan Nair", response.getFarmerName());
    }

    @Test
    void getAnimalById_whenAnimalIsDeceased_returnsAnimalResponse() {
        Farmer farmer = buildFarmer(2L, "Meera Menon", FarmerStatus.INACTIVE);
        Animal animal = buildAnimal(20L, "009999999999", AnimalStatus.DECEASED, farmer);
        when(animalRepository.findByIdWithFarmer(20L)).thenReturn(Optional.of(animal));

        AnimalResponse response = animalService.getAnimalById(20L);

        assertEquals(20L, response.getId());
        assertEquals(AnimalStatus.DECEASED, response.getStatus());
        assertEquals(2L, response.getFarmerId());
        assertEquals("Meera Menon", response.getFarmerName());
    }

    @Test
    void getAnimalById_whenAnimalNotFound_throwsResourceNotFoundException() {
        when(animalRepository.findByIdWithFarmer(999L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(
                ResourceNotFoundException.class,
                () -> animalService.getAnimalById(999L)
        );

        assertEquals("Animal not found with id: 999", ex.getMessage());
    }

    @Test
    void listAnimals_withFilters_callsFindByFiltersSortedByIdAsc() {
        Farmer farmer = buildFarmer(1L, "Rajan Nair", FarmerStatus.ACTIVE);
        Animal animal = buildAnimal(10L, "001234567890", AnimalStatus.ALIVE, farmer);
        Pageable expectedPageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "id"));
        Page<Animal> page = new PageImpl<>(List.of(animal), expectedPageable, 1);

        when(animalRepository.findByFilters(Species.COW, AnimalStatus.ALIVE, 1L, expectedPageable))
                .thenReturn(page);

        PageResponse<AnimalResponse> response = animalService.listAnimals(
                Species.COW, AnimalStatus.ALIVE, 1L, 0, 10
        );

        verify(animalRepository).findByFilters(Species.COW, AnimalStatus.ALIVE, 1L, expectedPageable);
        assertEquals(1, response.getContent().size());
        assertEquals(1L, response.getContent().get(0).getFarmerId());
        assertEquals("Rajan Nair", response.getContent().get(0).getFarmerName());
        assertEquals(1, response.getTotalElements());
        assertEquals(1, response.getTotalPages());
    }

    @Test
    void listAnimals_withNoMatches_returnsEmptyPageResponse() {
        Pageable expectedPageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "id"));
        when(animalRepository.findByFilters(null, null, 999L, expectedPageable))
                .thenReturn(new PageImpl<>(List.of(), expectedPageable, 0));

        PageResponse<AnimalResponse> response = animalService.listAnimals(null, null, 999L, 0, 20);

        assertTrue(response.isEmpty());
        assertEquals(0, response.getTotalElements());
        assertEquals(0, response.getTotalPages());
    }

    @Test
    void listAnimals_withMaxSupportedOffset_queriesRepository() {
        Pageable expectedPageable = PageRequest.of(107374182, 20, Sort.by(Sort.Direction.ASC, "id"));
        when(animalRepository.findByFilters(null, null, null, expectedPageable))
                .thenReturn(new PageImpl<>(List.of(), expectedPageable, 4));

        PageResponse<AnimalResponse> response = animalService.listAnimals(null, null, null, 107374182, 20);

        verify(animalRepository).findByFilters(null, null, null, expectedPageable);
        assertTrue(response.isEmpty());
        assertTrue(response.isLast());
    }

    @Test
    void listAnimals_withOffsetOverflow_throwsInvalidPaginationExceptionWithoutQueryingRepo() {
        assertThrows(
                InvalidPaginationException.class,
                () -> animalService.listAnimals(null, null, null, 107374183, 20)
        );
        verify(animalRepository, never()).findByFilters(any(), any(), any(), any());
    }

    @Test
    void listAnimals_withIntegerMaxValuePage_throwsInvalidPaginationExceptionWithoutQueryingRepo() {
        assertThrows(
                InvalidPaginationException.class,
                () -> animalService.listAnimals(null, null, null, Integer.MAX_VALUE, 1)
        );
        verify(animalRepository, never()).findByFilters(any(), any(), any(), any());
    }

    private Animal buildAnimal(Long id, String tagNumber, AnimalStatus status, Farmer farmer) {
        Animal animal = new Animal();
        animal.setId(id);
        animal.setTagNumber(tagNumber);
        animal.setSpecies(Species.COW);
        animal.setBreed("Vechur");
        animal.setGender(Gender.FEMALE);
        animal.setDateOfBirth(LocalDate.of(2024, 3, 15));
        animal.setStatus(status);
        animal.setFarmer(farmer);
        animal.setCreatedAt(LocalDateTime.of(2026, 12, 22, 12, 10, 0));
        return animal;
    }

    private Farmer buildFarmer(Long id, String name, FarmerStatus status) {
        Farmer farmer = new Farmer();
        farmer.setId(id);
        farmer.setName(name);
        farmer.setMobile("9847123456");
        farmer.setVillage("Kottayam");
        farmer.setStatus(status);
        return farmer;
    }
}
