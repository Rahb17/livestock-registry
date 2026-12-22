package com.livestock.registry.mapper;

import com.livestock.registry.dto.request.CreateAnimalRequest;
import com.livestock.registry.dto.response.AnimalResponse;
import com.livestock.registry.entity.Animal;
import com.livestock.registry.entity.Farmer;
import com.livestock.registry.enums.AnimalStatus;
import org.springframework.stereotype.Component;

@Component
public class AnimalMapper {

    public Animal toEntity(CreateAnimalRequest request, Farmer farmer) {
        Animal animal = new Animal();
        animal.setTagNumber(request.getTagNumber());
        animal.setSpecies(request.getSpecies());
        animal.setBreed(request.getBreed());
        animal.setGender(request.getGender());
        animal.setDateOfBirth(request.getDateOfBirth());
        animal.setStatus(AnimalStatus.ALIVE);
        animal.setFarmer(farmer);
        return animal;
    }

    public AnimalResponse toResponse(Animal animal) {
        return new AnimalResponse(
                animal.getId(),
                animal.getTagNumber(),
                animal.getSpecies(),
                animal.getBreed(),
                animal.getGender(),
                animal.getDateOfBirth(),
                animal.getStatus(),
                animal.getFarmer().getId(),
                animal.getFarmer().getName(),
                animal.getCreatedAt()
        );
    }
}
