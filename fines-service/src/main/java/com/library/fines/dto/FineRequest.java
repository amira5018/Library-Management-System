package com.library.fines.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record FineRequest(

    @NotBlank(message = "Loan ID is required")
    String loanId,

    @NotBlank(message = "Member ID is required")
    String memberId,

    @Min(value = 1, message = "Days overdue must be at least 1")
    long daysOverdue

) {}
