package com.livestock.registry.service;

import com.livestock.registry.dto.request.CreateFarmerRequest;
import com.livestock.registry.dto.response.FarmerResponse;
import com.livestock.registry.dto.response.PageResponse;
import com.livestock.registry.entity.Farmer;
import com.livestock.registry.enums.FarmerStatus;
import com.livestock.registry.exception.DuplicateResourceException;
import com.livestock.registry.exception.ResourceNotFoundException;
import com.livestock.registry.mapper.FarmerMapper;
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

    private FarmerService farmerService;

    @BeforeEach
    void setUp() {
        farmerService = new FarmerService(farmerRepository, new FarmerMapper());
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
