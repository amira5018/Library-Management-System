package com.library.books.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record BookRequest(
        @NotBlank @Pattern(regexp = "^[0-9Xx\\- ]{10,17}$", message = "ISBN must be 10-17 characters: digits, X, hyphen or space")
        String isbn,

        @NotBlank @Size(max = 200)
        String title,

        @NotBlank @Size(max = 100)
        String author,

        @Size(max = 50)
        String category,

        @NotNull @Min(1400) @Max(2100)
        Integer publishedYear,

        @NotNull @Min(1)
        Integer totalCopies
) {
}