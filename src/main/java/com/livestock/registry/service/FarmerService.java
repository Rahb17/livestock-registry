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
import com.livestock.registry.exception.ResourceNotFoundException;
import com.livestock.registry.mapper.FarmerMapper;
import com.livestock.registry.repository.AnimalRepository;
import com.livestock.registry.repository.FarmerRepository;
import com.livestock.registry.validation.PaginationValidator;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FarmerService {

    private static final Logger log = LoggerFactory.getLogger(FarmerService.class);

    private final FarmerRepository farmerRepository;
    private final AnimalRepository animalRepository;
    private final FarmerMapper farmerMapper;

    @Transactional
    public FarmerResponse createFarmer(CreateFarmerRequest request) {
        String mobile = request.getMobile();

        // BR-1: Farmer mobile must be unique across all farmers
        if (farmerRepository.existsByMobile(mobile)) {
            log.warn("Attempted to register duplicate farmer mobile: {}", mobile);
            throw new DuplicateResourceException("Farmer with mobile '" + mobile + "' already exists");
        }

        Farmer farmer = farmerMapper.toEntity(request);
        Farmer savedFarmer = farmerRepository.save(farmer);

        log.info("Created farmer with id={} and status={}", savedFarmer.getId(), savedFarmer.getStatus());
        return farmerMapper.toResponse(savedFarmer);
    }

    @Transactional(readOnly = true)
    public FarmerResponse getFarmerById(Long id) {
        Farmer farmer = farmerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer not found with id: " + id));
        log.debug("Retrieved farmer with id={} and status={}", farmer.getId(), farmer.getStatus());
        return farmerMapper.toResponse(farmer);
    }

    @Transactional(readOnly = true)
    public PageResponse<FarmerResponse> listFarmers(int page, int size, FarmerStatus status) {
        PaginationValidator.validate(page, size);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));

        Page<Farmer> farmerPage = (status == null)
                ? farmerRepository.findAll(pageable)
                : farmerRepository.findByStatus(status, pageable);

        Page<FarmerResponse> responsePage = farmerPage.map(farmerMapper::toResponse);

        log.debug("Listed farmers: page={}, size={}, status={}, returned={}, total={}",
                page, size, status, responsePage.getNumberOfElements(), responsePage.getTotalElements());
        return PageResponse.from(responsePage);
    }

    @Transactional
    public FarmerResponse updateFarmer(Long id, UpdateFarmerRequest request) {
        Farmer farmer = farmerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer not found with id: " + id));

        String newMobile = request.getMobile();
        // BR-1: Mobile must remain unique across all other farmers (keeping own mobile is allowed)
        if (farmerRepository.existsByMobileAndIdNot(newMobile, id)) {
            log.warn("Attempted to update farmer id={} with duplicate mobile: {}", id, newMobile);
            throw new DuplicateResourceException("Farmer with mobile '" + newMobile + "' already exists");
        }

        // Rely on Hibernate dirty checking to flush the UPDATE on transaction commit
        farmer.setName(request.getName());
        farmer.setMobile(newMobile);
        farmer.setVillage(request.getVillage());

        log.info("Updated farmer with id={}", farmer.getId());
        return farmerMapper.toResponse(farmer);
    }

    @Transactional
    public FarmerResponse updateFarmerStatus(Long id, UpdateFarmerStatusRequest request) {
        Farmer farmer = farmerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer not found with id: " + id));

        FarmerStatus targetStatus = request.getStatus();

        // BR-7: A farmer cannot be set to INACTIVE while owning any ALIVE animal
        if (targetStatus == FarmerStatus.INACTIVE
                && animalRepository.existsByFarmerIdAndStatus(id, AnimalStatus.ALIVE)) {
            log.warn("Rejected deactivation for farmer id={} because they own alive animals", id);
            throw new BusinessRuleException(
                    "Cannot deactivate farmer with id " + id + " because they own alive animals"
            );
        }

        // Rely on Hibernate dirty checking to flush the UPDATE on transaction commit
        farmer.setStatus(targetStatus);

        log.info("Updated status for farmer id={} to {}", farmer.getId(), farmer.getStatus());
        return farmerMapper.toResponse(farmer);
    }
}
