package com.livestock.registry.service;

import com.livestock.registry.dto.request.CreateAnimalRequest;
import com.livestock.registry.dto.response.AnimalResponse;
import com.livestock.registry.dto.response.PageResponse;
import com.livestock.registry.entity.Animal;
import com.livestock.registry.entity.Farmer;
import com.livestock.registry.enums.AnimalStatus;
import com.livestock.registry.enums.FarmerStatus;
import com.livestock.registry.enums.Species;
import com.livestock.registry.exception.BusinessRuleException;
import com.livestock.registry.exception.DuplicateResourceException;
import com.livestock.registry.exception.ResourceNotFoundException;
import com.livestock.registry.mapper.AnimalMapper;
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
public class AnimalService {

    private static final Logger log = LoggerFactory.getLogger(AnimalService.class);

    private final AnimalRepository animalRepository;
    private final FarmerRepository farmerRepository;
    private final AnimalMapper animalMapper;

    @Transactional
    public AnimalResponse registerAnimal(CreateAnimalRequest request) {
        String tagNumber = request.getTagNumber();

        // BR-2: Animal tag number must be unique across all animals
        if (animalRepository.existsByTagNumber(tagNumber)) {
            log.warn("Attempted to register duplicate animal tagNumber: {}", tagNumber);
            throw new DuplicateResourceException("Animal with tagNumber '" + tagNumber + "' already exists");
        }

        Farmer farmer = farmerRepository.findById(request.getFarmerId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Farmer not found with id: " + request.getFarmerId()
                ));

        // BR-3: Animals can only be registered to ACTIVE farmers
        if (farmer.getStatus() != FarmerStatus.ACTIVE) {
            log.warn("Attempted to register animal tagNumber={} to inactive farmer id={}", tagNumber, farmer.getId());
            throw new BusinessRuleException(
                    "Cannot register animal to inactive farmer with id: " + farmer.getId()
            );
        }

        Animal animal = animalMapper.toEntity(request, farmer);
        Animal savedAnimal = animalRepository.save(animal);

        log.info("Registered animal id={} with tagNumber={} under farmer id={}",
                savedAnimal.getId(), savedAnimal.getTagNumber(), farmer.getId());
        return animalMapper.toResponse(savedAnimal);
    }

    @Transactional(readOnly = true)
    public AnimalResponse getAnimalById(Long id) {
        Animal animal = animalRepository.findByIdWithFarmer(id)
                .orElseThrow(() -> new ResourceNotFoundException("Animal not found with id: " + id));
        log.debug("Retrieved animal id={} with status={}", animal.getId(), animal.getStatus());
        return animalMapper.toResponse(animal);
    }

    @Transactional(readOnly = true)
    public PageResponse<AnimalResponse> listAnimals(
            Species species,
            AnimalStatus status,
            Long farmerId,
            int page,
            int size
    ) {
        PaginationValidator.validate(page, size);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
        Page<Animal> animalPage = animalRepository.findByFilters(species, status, farmerId, pageable);
        Page<AnimalResponse> responsePage = animalPage.map(animalMapper::toResponse);

        log.debug("Listed animals: species={}, status={}, farmerId={}, page={}, size={}, returned={}, total={}",
                species, status, farmerId, page, size,
                responsePage.getNumberOfElements(), responsePage.getTotalElements());
        return PageResponse.from(responsePage);
    }
}
