package com.livestock.registry.service;

import com.livestock.registry.dto.request.CreateFarmerRequest;
import com.livestock.registry.dto.response.FarmerResponse;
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

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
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
