package com.livestock.registry.validation;

import com.livestock.registry.exception.InvalidPaginationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaginationValidatorTest {

    @Test
    void validate_allowsValidAndMaximumSupportedBoundaries() {
        assertDoesNotThrow(() -> PaginationValidator.validate(0, 20));
        assertDoesNotThrow(() -> PaginationValidator.validate(1, 10));
        assertDoesNotThrow(() -> PaginationValidator.validate(9999, 20));
        assertDoesNotThrow(() -> PaginationValidator.validate(107374182, 20));
        assertDoesNotThrow(() -> PaginationValidator.validate(Integer.MAX_VALUE - 1, 1));
    }

    @Test
    void validate_rejectsOffsetExceedingIntegerMaxValue() {
        InvalidPaginationException ex = assertThrows(
                InvalidPaginationException.class,
                () -> PaginationValidator.validate(107374183, 20)
        );
        assertTrue(ex.getMessage().contains("exceeds maximum supported value"));
    }

    @Test
    void validate_rejectsIntegerMaxValuePageToPreventLastFlagOverflow() {
        InvalidPaginationException ex = assertThrows(
                InvalidPaginationException.class,
                () -> PaginationValidator.validate(Integer.MAX_VALUE, 1)
        );
        assertTrue(ex.getMessage().contains("must not exceed"));
    }

    @Test
    void validate_rejectsNegativePageAndOutOfRangeSize() {
        assertThrows(InvalidPaginationException.class, () -> PaginationValidator.validate(-1, 20));
        assertThrows(InvalidPaginationException.class, () -> PaginationValidator.validate(0, 0));
        assertThrows(InvalidPaginationException.class, () -> PaginationValidator.validate(0, 101));
    }
}
