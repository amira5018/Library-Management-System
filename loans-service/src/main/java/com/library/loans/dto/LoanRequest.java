package com.library.loans.dto;

import jakarta.validation.constraints.NotBlank;

public record LoanRequest(
        @NotBlank String bookId,
        @NotBlank String memberId
) {
}