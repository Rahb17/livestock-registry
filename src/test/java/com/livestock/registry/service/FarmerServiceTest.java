package com.livestock.registry.service;

import com.livestock.registry.dto.request.CreateFarmerRequest;
import com.livestock.registry.dto.request.UpdateFarmerRequest;
import com.livestock.registry.dto.request.UpdateFarmerStatusRequest;
import com.livestock.registry.dto.response.FarmerResponse;
import com.livestock.registry.dto.response.PageResponse;
import com.livestock.registry.entity.Farmer;
import com.livestock.registry.enums.AnimalStatus;
import com.livestock.registry.enums.FarmerStatus;
import com.livestock.registry.exception.BusinessRuleException;
import com.livestock.registry.exception.DuplicateResourceException;
import com.livestock.registry.exception.InvalidPaginationException;
import com.livestock.registry.exception.ResourceNotFoundException;
import com.livestock.registry.mapper.FarmerMapper;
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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FarmerServiceTest {

    @Mock
    private FarmerRepository farmerRepository;

    @Mock
    private AnimalRepository animalRepository;

    private FarmerService farmerService;

    @BeforeEach
    void setUp() {
        farmerService = new FarmerService(farmerRepository, animalRepository, new FarmerMapper());
    }

    @Test
    void createFarmer_withValidRequest_savesActiveFarmerAndReturnsResponse() {
        CreateFarmerRequest request = new CreateFarmerRequest("  Rajan Nair  ", "9847123456", "  Kottayam  ");
        LocalDateTime createdAt = LocalDateTime.of(2026, 12, 22, 9, 40, 15);

        when(farmerRepository.existsByMobile("9847123456")).thenReturn(false);
        when(farmerRepository.save(any(Farmer.class))).thenAnswer(invocation -> {
            Farmer farmer = invocation.getArgument(0);
            farmer.setId(1L);
            farmer.setCreatedAt(createdAt);
            return farmer;
        });

        FarmerResponse response = farmerService.createFarmer(request);

        ArgumentCaptor<Farmer> captor = ArgumentCaptor.forClass(Farmer.class);
        verify(farmerRepository).save(captor.capture());

        Farmer savedEntity = captor.getValue();
        assertEquals("Rajan Nair", savedEntity.getName());
        assertEquals("9847123456", savedEntity.getMobile());
        assertEquals("Kottayam", savedEntity.getVillage());
        assertEquals(FarmerStatus.ACTIVE, savedEntity.getStatus());

        assertEquals(1L, response.getId());
        assertEquals("Rajan Nair", response.getName());
        assertEquals("9847123456", response.getMobile());
        assertEquals("Kottayam", response.getVillage());
        assertEquals(FarmerStatus.ACTIVE, response.getStatus());
        assertEquals(createdAt, response.getCreatedAt());
    }

    @Test
    void createFarmer_withDuplicateMobile_throwsDuplicateResourceException() {
        CreateFarmerRequest request = new CreateFarmerRequest("Rajan Nair", "9847123456", "Kottayam");
        when(farmerRepository.existsByMobile("9847123456")).thenReturn(true);

        DuplicateResourceException ex = assertThrows(
                DuplicateResourceException.class,
                () -> farmerService.createFarmer(request)
        );

        assertEquals("Farmer with mobile '9847123456' already exists", ex.getMessage());
        verify(farmerRepository, never()).save(any(Farmer.class));
    }

    @Test
    void getFarmerById_whenFarmerExists_returnsFarmerResponse() {
        Farmer farmer = buildFarmer(1L, "Rajan Nair", "9847123456", "Kottayam", FarmerStatus.ACTIVE);
        when(farmerRepository.findById(1L)).thenReturn(Optional.of(farmer));

        FarmerResponse response = farmerService.getFarmerById(1L);

        assertEquals(1L, response.getId());
        assertEquals("Rajan Nair", response.getName());
        assertEquals("9847123456", response.getMobile());
        assertEquals("Kottayam", response.getVillage());
        assertEquals(FarmerStatus.ACTIVE, response.getStatus());
        assertEquals(farmer.getCreatedAt(), response.getCreatedAt());
    }

    @Test
    void getFarmerById_whenFarmerIsInactive_returnsFarmerResponse() {
        Farmer farmer = buildFarmer(2L, "Meera Menon", "9895234567", "Thrissur", FarmerStatus.INACTIVE);
        when(farmerRepository.findById(2L)).thenReturn(Optional.of(farmer));

        FarmerResponse response = farmerService.getFarmerById(2L);

        assertEquals(2L, response.getId());
        assertEquals(FarmerStatus.INACTIVE, response.getStatus());
    }

    @Test
    void getFarmerById_whenFarmerNotFound_throwsResourceNotFoundException() {
        when(farmerRepository.findById(999L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(
                ResourceNotFoundException.class,
                () -> farmerService.getFarmerById(999L)
        );

        assertEquals("Farmer not found with id: 999", ex.getMessage());
    }

    @Test
    void listFarmers_withoutStatus_callsFindAllSortedByIdAsc() {
        Farmer f1 = buildFarmer(1L, "Rajan Nair", "9847123456", "Kottayam", FarmerStatus.ACTIVE);
        Farmer f2 = buildFarmer(2L, "Meera Menon", "9895234567", "Thrissur", FarmerStatus.INACTIVE);
        Pageable expectedPageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "id"));
        Page<Farmer> page = new PageImpl<>(List.of(f1, f2), expectedPageable, 2);

        when(farmerRepository.findAll(expectedPageable)).thenReturn(page);

        PageResponse<FarmerResponse> response = farmerService.listFarmers(0, 20, null);

        verify(farmerRepository).findAll(expectedPageable);
        verify(farmerRepository, never()).findByStatus(any(), any());
        assertEquals(2, response.getContent().size());
        assertEquals(2, response.getTotalElements());
        assertEquals(1, response.getTotalPages());
        assertEquals(0, response.getNumber());
        assertEquals(20, response.getSize());
        assertTrue(response.isFirst());
        assertTrue(response.isLast());
    }

    @Test
    void listFarmers_withStatusFilter_callsFindByStatusSortedByIdAsc() {
        Farmer f1 = buildFarmer(1L, "Rajan Nair", "9847123456", "Kottayam", FarmerStatus.ACTIVE);
        Pageable expectedPageable = PageRequest.of(1, 5, Sort.by(Sort.Direction.ASC, "id"));
        Page<Farmer> page = new PageImpl<>(List.of(f1), expectedPageable, 6);

        when(farmerRepository.findByStatus(eq(FarmerStatus.ACTIVE), eq(expectedPageable))).thenReturn(page);

        PageResponse<FarmerResponse> response = farmerService.listFarmers(1, 5, FarmerStatus.ACTIVE);

        verify(farmerRepository).findByStatus(FarmerStatus.ACTIVE, expectedPageable);
        verify(farmerRepository, never()).findAll(any(Pageable.class));
        assertEquals(1, response.getContent().size());
        assertEquals(FarmerStatus.ACTIVE, response.getContent().get(0).getStatus());
        assertEquals(6, response.getTotalElements());
        assertEquals(2, response.getTotalPages());
        assertEquals(1, response.getNumber());
        assertEquals(5, response.getSize());
    }

    @Test
    void listFarmers_withNoMatches_returnsEmptyPageResponse() {
        Pageable expectedPageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "id"));
        Page<Farmer> emptyPage = new PageImpl<>(List.of(), expectedPageable, 0);

        when(farmerRepository.findByStatus(FarmerStatus.INACTIVE, expectedPageable)).thenReturn(emptyPage);

        PageResponse<FarmerResponse> response = farmerService.listFarmers(0, 20, FarmerStatus.INACTIVE);

        assertTrue(response.getContent().isEmpty());
        assertTrue(response.isEmpty());
        assertEquals(0, response.getTotalElements());
        assertEquals(0, response.getTotalPages());
    }

    @Test
    void listFarmers_withMaxSupportedOffset_queriesRepository() {
        Pageable expectedPageable = PageRequest.of(107374182, 20, Sort.by(Sort.Direction.ASC, "id"));
        when(farmerRepository.findAll(expectedPageable))
                .thenReturn(new PageImpl<>(List.of(), expectedPageable, 2));

        PageResponse<FarmerResponse> response = farmerService.listFarmers(107374182, 20, null);

        verify(farmerRepository).findAll(expectedPageable);
        assertTrue(response.isEmpty());
        assertTrue(response.isLast());
    }

    @Test
    void listFarmers_withOffsetOverflow_throwsInvalidPaginationExceptionWithoutQueryingRepo() {
        assertThrows(
                InvalidPaginationException.class,
                () -> farmerService.listFarmers(107374183, 20, null)
        );
        verify(farmerRepository, never()).findAll(any(Pageable.class));
        verify(farmerRepository, never()).findByStatus(any(), any());
    }

    @Test
    void listFarmers_withIntegerMaxValuePage_throwsInvalidPaginationExceptionWithoutQueryingRepo() {
        assertThrows(
                InvalidPaginationException.class,
                () -> farmerService.listFarmers(Integer.MAX_VALUE, 1, null)
        );
        verify(farmerRepository, never()).findAll(any(Pageable.class));
    }

    @Test
    void updateFarmer_withValidRequest_updatesFieldsViaDirtyCheckingAndPreservesMetadata() {
        Farmer existing = buildFarmer(1L, "Rajan Nair", "9847123456", "Kottayam", FarmerStatus.INACTIVE);
        LocalDateTime originalCreatedAt = existing.getCreatedAt();
        UpdateFarmerRequest request = new UpdateFarmerRequest("  Rajan K. Nair  ", "9895001122", "  Pala  ");

        when(farmerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(farmerRepository.existsByMobileAndIdNot("9895001122", 1L)).thenReturn(false);

        FarmerResponse response = farmerService.updateFarmer(1L, request);

        verify(farmerRepository, never()).save(any(Farmer.class));
        assertEquals(1L, response.getId());
        assertEquals("Rajan K. Nair", response.getName());
        assertEquals("9895001122", response.getMobile());
        assertEquals("Pala", response.getVillage());
        assertEquals(FarmerStatus.INACTIVE, response.getStatus());
        assertEquals(originalCreatedAt, response.getCreatedAt());
    }

    @Test
    void updateFarmer_retainingExistingMobile_succeeds() {
        Farmer existing = buildFarmer(1L, "Rajan Nair", "9847123456", "Kottayam", FarmerStatus.ACTIVE);
        UpdateFarmerRequest request = new UpdateFarmerRequest("Rajan Nair", "9847123456", "Erattupetta");

        when(farmerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(farmerRepository.existsByMobileAndIdNot("9847123456", 1L)).thenReturn(false);

        FarmerResponse response = farmerService.updateFarmer(1L, request);

        verify(farmerRepository, never()).save(any(Farmer.class));
        assertEquals("9847123456", response.getMobile());
        assertEquals("Erattupetta", response.getVillage());
    }

    @Test
    void updateFarmer_withMobileBelongingToAnotherFarmer_throwsDuplicateResourceException() {
        Farmer existing = buildFarmer(1L, "Rajan Nair", "9847123456", "Kottayam", FarmerStatus.ACTIVE);
        UpdateFarmerRequest request = new UpdateFarmerRequest("Rajan Nair", "9895234567", "Kottayam");

        when(farmerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(farmerRepository.existsByMobileAndIdNot("9895234567", 1L)).thenReturn(true);

        DuplicateResourceException ex = assertThrows(
                DuplicateResourceException.class,
                () -> farmerService.updateFarmer(1L, request)
        );

        assertEquals("Farmer with mobile '9895234567' already exists", ex.getMessage());
        assertEquals("9847123456", existing.getMobile());
        verify(farmerRepository, never()).save(any(Farmer.class));
    }

    @Test
    void updateFarmer_whenFarmerNotFound_throwsResourceNotFoundException() {
        UpdateFarmerRequest request = new UpdateFarmerRequest("Rajan Nair", "9847123456", "Kottayam");
        when(farmerRepository.findById(999L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(
                ResourceNotFoundException.class,
                () -> farmerService.updateFarmer(999L, request)
        );

        assertEquals("Farmer not found with id: 999", ex.getMessage());
        verify(farmerRepository, never()).existsByMobileAndIdNot(any(), any());
    }

    @Test
    void updateFarmerStatus_toInactiveWithNoAliveAnimals_updatesStatusAndPreservesFields() {
        Farmer farmer = buildFarmer(1L, "Rajan Nair", "9847123456", "Kottayam", FarmerStatus.ACTIVE);
        LocalDateTime originalCreatedAt = farmer.getCreatedAt();
        when(farmerRepository.findById(1L)).thenReturn(Optional.of(farmer));
        when(animalRepository.existsByFarmerIdAndStatus(1L, AnimalStatus.ALIVE)).thenReturn(false);

        FarmerResponse response = farmerService.updateFarmerStatus(1L, new UpdateFarmerStatusRequest(FarmerStatus.INACTIVE));

        verify(farmerRepository, never()).save(any(Farmer.class));
        assertEquals(1L, response.getId());
        assertEquals("Rajan Nair", response.getName());
        assertEquals("9847123456", response.getMobile());
        assertEquals("Kottayam", response.getVillage());
        assertEquals(FarmerStatus.INACTIVE, response.getStatus());
        assertEquals(originalCreatedAt, response.getCreatedAt());
    }

    @Test
    void updateFarmerStatus_toInactiveWithAliveAnimal_throwsBusinessRuleExceptionAndLeavesStatusUnchanged() {
        Farmer farmer = buildFarmer(1L, "Rajan Nair", "9847123456", "Kottayam", FarmerStatus.ACTIVE);
        when(farmerRepository.findById(1L)).thenReturn(Optional.of(farmer));
        when(animalRepository.existsByFarmerIdAndStatus(1L, AnimalStatus.ALIVE)).thenReturn(true);

        BusinessRuleException ex = assertThrows(
                BusinessRuleException.class,
                () -> farmerService.updateFarmerStatus(1L, new UpdateFarmerStatusRequest(FarmerStatus.INACTIVE))
        );

        assertEquals("Cannot deactivate farmer with id 1 because they own alive animals", ex.getMessage());
        assertEquals(FarmerStatus.ACTIVE, farmer.getStatus());
        verify(farmerRepository, never()).save(any(Farmer.class));
    }

    @Test
    void updateFarmerStatus_toActive_reactivatesWithoutAnimalCheck() {
        Farmer farmer = buildFarmer(2L, "Meera Menon", "9895234567", "Thrissur", FarmerStatus.INACTIVE);
        when(farmerRepository.findById(2L)).thenReturn(Optional.of(farmer));

        FarmerResponse response = farmerService.updateFarmerStatus(2L, new UpdateFarmerStatusRequest(FarmerStatus.ACTIVE));

        assertEquals(FarmerStatus.ACTIVE, response.getStatus());
        verify(animalRepository, never()).existsByFarmerIdAndStatus(any(), any());
        verify(farmerRepository, never()).save(any(Farmer.class));
    }

    @Test
    void updateFarmerStatus_repeatedStatusUpdate_isIdempotent() {
        Farmer activeFarmer = buildFarmer(1L, "Rajan Nair", "9847123456", "Kottayam", FarmerStatus.ACTIVE);
        when(farmerRepository.findById(1L)).thenReturn(Optional.of(activeFarmer));

        FarmerResponse response = farmerService.updateFarmerStatus(1L, new UpdateFarmerStatusRequest(FarmerStatus.ACTIVE));
        assertEquals(FarmerStatus.ACTIVE, response.getStatus());
    }

    @Test
    void updateFarmerStatus_whenFarmerNotFound_throwsResourceNotFoundException() {
        when(farmerRepository.findById(999L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(
                ResourceNotFoundException.class,
                () -> farmerService.updateFarmerStatus(999L, new UpdateFarmerStatusRequest(FarmerStatus.INACTIVE))
        );

        assertEquals("Farmer not found with id: 999", ex.getMessage());
        verify(animalRepository, never()).existsByFarmerIdAndStatus(any(), any());
    }

    private Farmer buildFarmer(Long id, String name, String mobile, String village, FarmerStatus status) {
        Farmer farmer = new Farmer();
        farmer.setId(id);
        farmer.setName(name);
        farmer.setMobile(mobile);
        farmer.setVillage(village);
        farmer.setStatus(status);
        farmer.setCreatedAt(LocalDateTime.of(2026, 12, 22, 9, 40, 15));
        return farmer;
    }
}
