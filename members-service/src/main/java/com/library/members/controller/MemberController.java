package com.library.members.controller;

import com.library.members.dto.MemberResponse;
import com.library.members.dto.UpdateMemberRequest;
import com.library.members.dto.UpdateRoleRequest;
import com.library.members.dto.UpdateStatusRequest;
import com.library.members.service.MemberService;
import com.library.shared.response.ApiResponse;
import com.library.shared.response.PageResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** authentication.name is the "sub" claim, which is the member ID. */
@RestController
@RequestMapping("/api/members")
public class MemberController {

    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    public ResponseEntity<ApiResponse<PageResponse<MemberResponse>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(200, memberService.list(page, size)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN') or #id == authentication.name")
    public ResponseEntity<ApiResponse<MemberResponse>> get(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(200, memberService.get(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or #id == authentication.name")
    public ResponseEntity<ApiResponse<MemberResponse>> update(@PathVariable String id,
                                                              @Valid @RequestBody UpdateMemberRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(200, "Member updated", memberService.update(id, request)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    public ResponseEntity<ApiResponse<MemberResponse>> updateStatus(@PathVariable String id,
                                                                    @Valid @RequestBody UpdateStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(200, "Status updated",
                memberService.updateStatus(id, request.status())));
    }

    @PatchMapping("/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<MemberResponse>> updateRole(@PathVariable String id,
                                                                  @Valid @RequestBody UpdateRoleRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(200, "Role updated",
                memberService.updateRole(id, request.role())));
    }
}
