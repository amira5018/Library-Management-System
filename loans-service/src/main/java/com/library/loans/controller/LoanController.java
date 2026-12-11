package com.library.loans.controller;

import com.library.loans.dto.LoanRequest;
import com.library.loans.dto.LoanResponse;
import com.library.loans.entity.LoanStatus;
import com.library.loans.service.LoanService;
import com.library.shared.response.PageResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/loans")
public class LoanController {
    private final LoanService loanService;

    public LoanController(LoanService loansService) { this.loanService = loansService; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public LoanResponse borrow(
            @Valid @RequestBody LoanRequest request
    ) {
        return loanService.borrow(request);
    }

    @PostMapping("/{id}/return")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public LoanResponse returnLoan(
            @PathVariable String id
    ) {
        return loanService.returnLoan(id);
    }

    @PostMapping("/{id}/renew")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN', 'MEMBER')")
    public LoanResponse renewLoan(
            @PathVariable String id,
            Authentication auth
    ) {
        return loanService.renewLoan(id, auth);
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN', 'MEMBER')")
    public LoanResponse get(
            @PathVariable String id,
            Authentication auth
    ) {
        return loanService.get(id, auth);
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN') or (hasRole('MEMBER') and (#memberId == null or #memberId.isBlank() or #memberId == authentication.name))")
    public PageResponse<LoanResponse> getAll(
            @RequestParam(required = false) String memberId,
            @RequestParam(required = false) LoanStatus status,
            @RequestParam(required = false) Boolean overdue,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication auth
    ) {
        return loanService.getAll(memberId, status, overdue, page, size, auth);
    }
}