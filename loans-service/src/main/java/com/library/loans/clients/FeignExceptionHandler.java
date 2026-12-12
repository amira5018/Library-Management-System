package com.library.loans.clients;

import com.library.shared.response.ApiResponse;
import feign.FeignException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class FeignExceptionHandler {
    
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<ApiResponse<Object>> handle(FeignException ex) {
        return switch (ex.status()) {
            case 404 -> ResponseEntity.status(404).body(ApiResponse.fail(404, "Not Found"));
            case 409 -> ResponseEntity.status(409).body(ApiResponse.fail(409, "Conflict"));
            default -> ResponseEntity.status(503).body(ApiResponse.fail(503, "Service Unavailable"));
        };
    }
}