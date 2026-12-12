package com.library.loans;

import com.library.loans.clients.FeignExceptionHandler;
import com.library.loans.controller.LoanController;
import com.library.loans.dto.LoanRequest;
import com.library.loans.dto.LoanResponse;
import com.library.loans.entity.LoanStatus;
import com.library.loans.service.LoanService;
import com.library.shared.error.GlobalExceptionHandler;
import com.library.shared.response.ApiResponseAdvice;
import com.library.shared.response.PageResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LoanControllerTest {

    private final LoanService loanService = mock(LoanService.class);

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new LoanController(loanService))
            .setControllerAdvice(new ApiResponseAdvice(), new FeignExceptionHandler(), new GlobalExceptionHandler())
            .build();

    @Test
    void borrowWithValidBodyReturns201() throws Exception {
        when(loanService.borrow(any(LoanRequest.class))).thenReturn(loanResponse(LoanStatus.ACTIVE, 0));

        mvc.perform(post("/api/loans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\":\"b1\",\"memberId\":\"m1\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statusCode").value(201))
                .andExpect(jsonPath("$.message").value("Created"))
                .andExpect(jsonPath("$.data.id").value("l1"))
                .andExpect(jsonPath("$.error").isMap())
                .andExpect(jsonPath("$.error").isEmpty());
    }

    @Test
    void borrowWithInvalidBodyReturns400AndDoesNotCallService() throws Exception {
        mvc.perform(post("/api/loans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\":\"\",\"memberId\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.statusCode").value(400));

        verify(loanService, never()).borrow(any(LoanRequest.class));
    }

    @Test
    void returnLoanReturns200InsideApiResponse() throws Exception {
        when(loanService.returnLoan("l1")).thenReturn(loanResponse(LoanStatus.RETURNED, 0));

        mvc.perform(post("/api/loans/l1/return"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.message").value("OK"))
                .andExpect(jsonPath("$.data.status").value("RETURNED"));
    }

    @Test
    void renewLoanReturns200InsideApiResponse() throws Exception {
        when(loanService.renewLoan(eq("l1"), any())).thenReturn(loanResponse(LoanStatus.ACTIVE, 1));

        mvc.perform(post("/api/loans/l1/renew"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.message").value("OK"))
                .andExpect(jsonPath("$.data.renewalCount").value(1));
    }

    @Test
    void getLoanReturns200InsideApiResponse() throws Exception {
        when(loanService.get(eq("l1"), any())).thenReturn(loanResponse(LoanStatus.ACTIVE, 0));

        mvc.perform(get("/api/loans/l1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.message").value("OK"))
                .andExpect(jsonPath("$.data.id").value("l1"));
    }

    @Test
    void getAllUsesDefaultPageAndSize20() throws Exception {
        when(loanService.getAll(isNull(), isNull(), isNull(), eq(0), eq(20), any()))
                .thenReturn(new PageResponse<>(List.of(loanResponse(LoanStatus.ACTIVE, 0)), 0, 20, 1));

        mvc.perform(get("/api/loans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.message").value("OK"))
                .andExpect(jsonPath("$.data.size").value(20))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value("l1"));
    }

    private LoanResponse loanResponse(LoanStatus status, int renewalCount) {
        LocalDate loanDate = LocalDate.of(2026, 12, 1);
        LocalDate dueDate = loanDate.plusDays(14);
        LocalDate returnDate = status == LoanStatus.RETURNED ? LocalDate.of(2026, 12, 10) : null;
        return new LoanResponse("l1", "m1", "b1", loanDate, dueDate, returnDate, status, renewalCount, false);
    }
}
