package com.livestock.registry.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = VaccinationDatesValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidVaccinationDates {

    String message() default "nextDueDate must be after vaccinationDate";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
