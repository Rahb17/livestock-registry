package com.livestock.registry.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.data.domain.Page;

import java.util.List;

@Getter
@AllArgsConstructor
public class PageResponse<T> {

    private final List<T> content;

    @Schema(example = "2")
    private final long totalElements;

    @Schema(example = "1")
    private final int totalPages;

    @Schema(example = "20")
    private final int size;

    @Schema(example = "0")
    private final int number;

    @Schema(example = "2")
    private final int numberOfElements;

    @Schema(example = "true")
    private final boolean first;

    @Schema(example = "true")
    private final boolean last;

    @Schema(example = "false")
    private final boolean empty;

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.getSize(),
                page.getNumber(),
                page.getNumberOfElements(),
                page.isFirst(),
                page.isLast(),
                page.isEmpty()
        );
    }
}
