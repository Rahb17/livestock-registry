package com.livestock.registry.validation;

import com.livestock.registry.dto.request.CreateVaccinationRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class VaccinationDatesValidator implements ConstraintValidator<ValidVaccinationDates, CreateVaccinationRequest> {

    @Override
    public boolean isValid(CreateVaccinationRequest request, ConstraintValidatorContext context) {
        if (request == null || request.getVaccinationDate() == null || request.getNextDueDate() == null) {
            return true;
        }

        if (request.getNextDueDate().isAfter(request.getVaccinationDate())) {
            return true;
        }

        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate("must be after vaccinationDate")
                .addPropertyNode("nextDueDate")
                .addConstraintViolation();
        return false;
    }
}
