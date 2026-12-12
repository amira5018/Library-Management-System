package com.library.members;

import com.library.members.controller.MemberController;
import com.library.members.dto.MemberResponse;
import com.library.members.dto.UpdateMemberRequest;
import com.library.members.dto.UpdateRoleRequest;
import com.library.members.dto.UpdateStatusRequest;
import com.library.members.entity.MemberStatus;
import com.library.members.entity.Role;
import com.library.members.service.MemberService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.Instant;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringJUnitConfig(MemberSecurityTest.Config.class)
class MemberSecurityTest {

    @Configuration
    @EnableMethodSecurity
    static class Config {
        @Bean
        MemberService memberService() {
            return mock(MemberService.class);
        }

        @Bean
        MemberController memberController(MemberService memberService) {
            return new MemberController(memberService);
        }
    }

    @Autowired
    private MemberController controller;

    @Autowired
    private MemberService service;

    @BeforeEach
    void resetMock() {
        Mockito.reset(service);
    }

    @AfterEach
    void logout() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void memberCannotListMembers() {
        loginAs("m1", "MEMBER");

        assertThatThrownBy(() -> controller.list(0, 20))
                .isInstanceOf(AccessDeniedException.class);

        verify(service, never()).list(0, 20);
    }

    @Test
    void memberCanGetOwnProfileButNotOthers() {
        loginAs("m1", "MEMBER");
        when(service.get("m1")).thenReturn(memberResponse());

        assertThatCode(() -> controller.get("m1")).doesNotThrowAnyException();
        assertThatThrownBy(() -> controller.get("m2"))
                .isInstanceOf(AccessDeniedException.class);

        verify(service).get("m1");
        verify(service, never()).get("m2");
    }

    @Test
    void memberCanUpdateOwnProfileButNotOthers() {
        loginAs("m1", "MEMBER");
        UpdateMemberRequest req = new UpdateMemberRequest("Sara", "+201001234567");
        when(service.update("m1", req)).thenReturn(memberResponse());

        assertThatCode(() -> controller.update("m1", req)).doesNotThrowAnyException();
        assertThatThrownBy(() -> controller.update("m2", req))
                .isInstanceOf(AccessDeniedException.class);

        verify(service).update("m1", req);
        verify(service, never()).update("m2", req);
    }

    @Test
    void memberCannotUpdateStatusOrRole() {
        loginAs("m1", "MEMBER");

        assertThatThrownBy(() -> controller.updateStatus("m1", new UpdateStatusRequest(MemberStatus.SUSPENDED)))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> controller.updateRole("m1", new UpdateRoleRequest(Role.ROLE_ADMIN)))
                .isInstanceOf(AccessDeniedException.class);

        verify(service, never()).updateStatus(any(), any());
        verify(service, never()).updateRole(any(), any());
    }

    @Test
    void librarianCanListGetAnyAndUpdateStatus() {
        loginAs("lib1", "LIBRARIAN");
        when(service.get("m1")).thenReturn(memberResponse());
        when(service.updateStatus("m1", MemberStatus.SUSPENDED)).thenReturn(memberResponse());

        assertThatCode(() -> controller.list(0, 20)).doesNotThrowAnyException();
        assertThatCode(() -> controller.get("m1")).doesNotThrowAnyException();
        assertThatCode(() -> controller.updateStatus("m1", new UpdateStatusRequest(MemberStatus.SUSPENDED)))
                .doesNotThrowAnyException();
    }

    @Test
    void librarianCannotUpdateOtherMemberOrUpdateRole() {
        loginAs("lib1", "LIBRARIAN");
        UpdateMemberRequest req = new UpdateMemberRequest("Lib", "+201001234567");
        when(service.update("lib1", req)).thenReturn(memberResponse());

        assertThatCode(() -> controller.update("lib1", req)).doesNotThrowAnyException();
        assertThatThrownBy(() -> controller.update("m1", req))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> controller.updateRole("m1", new UpdateRoleRequest(Role.ROLE_LIBRARIAN)))
                .isInstanceOf(AccessDeniedException.class);

        verify(service, never()).update("m1", req);
        verify(service, never()).updateRole(any(), any());
    }

    @Test
    void adminCanUpdateAnyMemberAndUpdateRole() {
        loginAs("admin1", "ADMIN");
        UpdateMemberRequest req = new UpdateMemberRequest("Sara", "+201001234567");
        when(service.update("m1", req)).thenReturn(memberResponse());
        when(service.updateRole("m1", Role.ROLE_LIBRARIAN)).thenReturn(memberResponse());

        assertThatCode(() -> controller.update("m1", req)).doesNotThrowAnyException();
        assertThatCode(() -> controller.updateRole("m1", new UpdateRoleRequest(Role.ROLE_LIBRARIAN)))
                .doesNotThrowAnyException();
    }

    private void loginAs(String memberId, String... roles) {
        var authorities = Arrays.stream(roles)
                .map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                .toList();
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(memberId, "n/a", authorities));
    }

    private MemberResponse memberResponse() {
        return new MemberResponse(
                "m1", "Sara Ali", "sara@mail.com", "+201001234567",
                Role.ROLE_MEMBER, MemberStatus.ACTIVE, Instant.parse("2026-01-01T00:00:00Z"));
    }
}
