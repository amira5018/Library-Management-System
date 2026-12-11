package com.library.loans.clients;

import com.library.shared.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.math.BigDecimal;

@FeignClient(name = "fines-service")
public interface FinesClient {

    @GetMapping("/api/fines/members/{memberId}/unpaid-total")
    ApiResponse<UnpaidTotal> getUnpaidTotal(@PathVariable("memberId") String memberId);

    @PostMapping("/api/fines")
    void createFine(@RequestBody FineRequest request);

    record UnpaidTotal(String memberId, BigDecimal unpaidTotal) {}

    record FineRequest(String loanId, String memberId, long daysOverdue) {}
}
