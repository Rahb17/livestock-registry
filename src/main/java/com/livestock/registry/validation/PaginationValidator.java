package com.livestock.registry.validation;

import com.livestock.registry.exception.InvalidPaginationException;

public final class PaginationValidator {

    public static final int MAX_PAGE = Integer.MAX_VALUE - 1;
    public static final int MAX_SIZE = 100;

    private PaginationValidator() {
    }

    public static void validate(int page, int size) {
        if (page < 0) {
            throw new InvalidPaginationException("Page index must be greater than or equal to 0");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new InvalidPaginationException("Page size must be between 1 and " + MAX_SIZE);
        }
        // Spring Data's PageImpl.hasNext() evaluates (number + 1 < totalPages) using int arithmetic;
        // rejecting Integer.MAX_VALUE prevents wrap-around that reports last=false for empty trailing pages.
        if (page > MAX_PAGE) {
            throw new InvalidPaginationException("Page index must not exceed " + MAX_PAGE);
        }
        // JPA Query.setFirstResult(int) accepts only a 32-bit int offset.
        long offset = (long) page * size;
        if (offset > Integer.MAX_VALUE) {
            throw new InvalidPaginationException(
                    "Page offset (" + offset + ") exceeds maximum supported value (" + Integer.MAX_VALUE + ")"
            );
        }
    }
}
