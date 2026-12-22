package com.livestock.registry.mapper;

import com.livestock.registry.dto.request.CreateVaccinationRequest;
import com.livestock.registry.dto.response.VaccinationResponse;
import com.livestock.registry.entity.Animal;
import com.livestock.registry.entity.Vaccination;
import org.springframework.stereotype.Component;

@Component
public class VaccinationMapper {

    public Vaccination toEntity(CreateVaccinationRequest request, Animal animal) {
        Vaccination vaccination = new Vaccination();
        vaccination.setAnimal(animal);
        vaccination.setVaccineName(request.getVaccineName().trim());
        vaccination.setVaccinationDate(request.getVaccinationDate());
        vaccination.setNextDueDate(request.getNextDueDate());
        vaccination.setAdministeredBy(request.getAdministeredBy().trim());
        return vaccination;
    }

    public VaccinationResponse toResponse(Vaccination vaccination) {
        return new VaccinationResponse(
                vaccination.getId(),
                vaccination.getAnimal().getId(),
                vaccination.getAnimal().getTagNumber(),
                vaccination.getVaccineName(),
                vaccination.getVaccinationDate(),
                vaccination.getNextDueDate(),
                vaccination.getAdministeredBy()
        );
    }
}
