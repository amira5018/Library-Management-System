package com.library.fines.controller;

import com.library.fines.dto.FineRequest;
import com.library.fines.dto.FineResponse;
import com.library.fines.dto.UnpaidTotalResponse;
import com.library.fines.entity.FineStatus;
import com.library.fines.service.FineService;
import com.library.shared.response.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/fines")
@RequiredArgsConstructor
public class FineController {

    private final FineService fineService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public FineResponse createFine(@Valid @RequestBody FineRequest request) {
        return fineService.createFine(request);
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("isAuthenticated()")
    public PageResponse<FineResponse> getFines(
            @RequestParam(required = false) String memberId,
            @RequestParam(required = false) FineStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication) {

        if (isStaff(authentication)) {
            return fineService.getFines(memberId, status, page, size);
        }

        return fineService.getFines(authentication.getName(), status, page, size);
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("isAuthenticated()")
    public FineResponse getFine(
            @PathVariable String id,
            Authentication authentication) {

        FineResponse fine = fineService.getFine(id);
        checkOwnership(fine.memberId(), authentication);

        return fine;
    }

    @GetMapping("/members/{memberId}/unpaid-total")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("isAuthenticated()")
    public UnpaidTotalResponse getUnpaidTotal(
            @PathVariable String memberId,
            Authentication authentication) {

        checkOwnership(memberId, authentication);

        return fineService.getUnpaidTotal(memberId);
    }

    @PostMapping("/{id}/pay")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public FineResponse payFine(@PathVariable String id) {
        return fineService.payFine(id);
    }

    @PostMapping("/{id}/waive")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("hasRole('ADMIN')")
    public FineResponse waiveFine(@PathVariable String id) {
        return fineService.waiveFine(id);
    }

    private boolean isStaff(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN")
                        || authority.getAuthority().equals("ROLE_LIBRARIAN"));
    }

    private void checkOwnership(String memberId, Authentication authentication) {
        if (!isStaff(authentication) && !authentication.getName().equals(memberId)) {
            throw new AccessDeniedException("You can only access your own fines");
        }
    }
}
