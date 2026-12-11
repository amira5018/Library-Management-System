package com.library.members.controller;

import com.library.members.dto.MemberResponse;
import com.library.members.dto.UpdateMemberRequest;
import com.library.members.dto.UpdateRoleRequest;
import com.library.members.dto.UpdateStatusRequest;
import com.library.members.service.MemberService;
import com.library.shared.response.PageResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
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
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    public PageResponse<MemberResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return memberService.list(page, size);
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN') or #id == authentication.name")
    public MemberResponse get(@PathVariable String id) {
        return memberService.get(id);
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("hasRole('ADMIN') or #id == authentication.name")
    public MemberResponse update(@PathVariable String id,
                                 @Valid @RequestBody UpdateMemberRequest request) {
        return memberService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    public MemberResponse updateStatus(@PathVariable String id,
                                       @Valid @RequestBody UpdateStatusRequest request) {
        return memberService.updateStatus(id, request.status());
    }

    @PatchMapping("/{id}/role")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("hasRole('ADMIN')")
    public MemberResponse updateRole(@PathVariable String id,
                                     @Valid @RequestBody UpdateRoleRequest request) {
        return memberService.updateRole(id, request.role());
    }
}
