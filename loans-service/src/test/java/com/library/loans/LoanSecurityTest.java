package com.library.loans;

import com.library.loans.controller.LoanController;
import com.library.loans.dto.LoanRequest;
import com.library.loans.dto.LoanResponse;
import com.library.loans.entity.LoanStatus;
import com.library.loans.service.LoanService;
import com.library.shared.response.PageResponse;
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
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringJUnitConfig(LoanSecurityTest.Config.class)
class LoanSecurityTest {

    @Configuration
    @EnableMethodSecurity
    static class Config {
        @Bean
        LoanService loanService() {
            return mock(LoanService.class);
        }

        @Bean
        LoanController loanController(LoanService loanService) {
            return new LoanController(loanService);
        }
    }

    @Autowired
    private LoanController controller;

    @Autowired
    private LoanService service;

    @BeforeEach
    void resetMock() {
        Mockito.reset(service);
    }

    @AfterEach
    void logout() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void memberCannotBorrowOrReturn() {
        loginAs("m1", "MEMBER");

        assertThatThrownBy(() -> controller.borrow(new LoanRequest("b1", "m1")))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> controller.returnLoan("l1"))
                .isInstanceOf(AccessDeniedException.class);

        verify(service, never()).borrow(any());
        verify(service, never()).returnLoan(any());
    }

    @Test
    void memberCanGetAllForSelfOrUnfilteredButNotForOtherMember() {
        Authentication auth = loginAs("m1", "MEMBER");
        when(service.getAll(any(), any(), any(), any(Integer.class), any(Integer.class), any()))
                .thenReturn(new PageResponse<>(List.of(), 0, 20, 0));

        assertThatCode(() -> controller.getAll(null, null, null, 0, 20, auth))
                .doesNotThrowAnyException();
        assertThatCode(() -> controller.getAll("   ", null, null, 0, 20, auth))
                .doesNotThrowAnyException();
        assertThatCode(() -> controller.getAll("m1", null, null, 0, 20, auth))
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> controller.getAll("m2", null, null, 0, 20, auth))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void memberCanCallGetAndRenew() {
        Authentication auth = loginAs("m1", "MEMBER");
        when(service.get("l1", auth)).thenReturn(loanResponse());
        when(service.renewLoan("l1", auth)).thenReturn(loanResponse());

        assertThatCode(() -> controller.get("l1", auth)).doesNotThrowAnyException();
        assertThatCode(() -> controller.renewLoan("l1", auth)).doesNotThrowAnyException();
    }

    @Test
    void librarianAndAdminCanAccessAllEndpoints() {
        for (String role : List.of("LIBRARIAN", "ADMIN")) {
            Authentication auth = loginAs("staff1", role);
            when(service.borrow(any())).thenReturn(loanResponse());
            when(service.returnLoan("l1")).thenReturn(loanResponse());
            when(service.renewLoan("l1", auth)).thenReturn(loanResponse());
            when(service.get("l1", auth)).thenReturn(loanResponse());
            when(service.getAll("m1", null, null, 0, 20, auth))
                    .thenReturn(new PageResponse<>(List.of(loanResponse()), 0, 20, 1));

            assertThatCode(() -> controller.borrow(new LoanRequest("b1", "m1"))).doesNotThrowAnyException();
            assertThatCode(() -> controller.returnLoan("l1")).doesNotThrowAnyException();
            assertThatCode(() -> controller.renewLoan("l1", auth)).doesNotThrowAnyException();
            assertThatCode(() -> controller.get("l1", auth)).doesNotThrowAnyException();
            assertThatCode(() -> controller.getAll("m1", null, null, 0, 20, auth)).doesNotThrowAnyException();
        }
    }

    private Authentication loginAs(String memberId, String... roles) {
        var authorities = Arrays.stream(roles)
                .map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                .toList();
        Authentication auth = UsernamePasswordAuthenticationToken.authenticated(memberId, "n/a", authorities);
        SecurityContextHolder.getContext().setAuthentication(auth);
        return auth;
    }

    private LoanResponse loanResponse() {
        LocalDate loanDate = LocalDate.of(2026, 12, 1);
        return new LoanResponse("l1", "m1", "b1", loanDate, loanDate.plusDays(14), null, LoanStatus.ACTIVE, 0, false);
    }
}
