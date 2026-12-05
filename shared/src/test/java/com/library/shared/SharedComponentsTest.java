package com.library.shared;

import com.library.shared.error.BusinessRuleException;
import com.library.shared.error.GlobalExceptionHandler;
import com.library.shared.error.NotFoundException;
import com.library.shared.response.ApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SharedComponentsTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void okWithoutDataGivesEmptyObjects() {
        ApiResponse<Object> r = ApiResponse.ok(200, "Book deleted");
        assertThat(r.data()).isEqualTo(Map.of());
        assertThat(r.error()).isEqualTo(Map.of());
    }

    @Test
    void createdHasDefaultMessage() {
        assertThat(ApiResponse.ok(201, "x").message()).isEqualTo("x");
        assertThat(ApiResponse.ok(201, (Object) Map.of("id", "1")).message()).isEqualTo("Created");
    }

    @Test
    void notFoundGives404() {
        var res = handler.notFound(new NotFoundException("Member not found"));
        assertThat(res.getStatusCode().value()).isEqualTo(404);
        assertThat(res.getBody().message()).isEqualTo("Member not found");
    }

    @Test
    void businessRuleGives409() {
        var res = handler.businessRule(new BusinessRuleException("Email already registered"));
        assertThat(res.getStatusCode().value()).isEqualTo(409);
        assertThat(res.getBody().statusCode()).isEqualTo(409);
    }

    @Test
    void accessDeniedGives403() {
        var res = handler.forbidden(new AccessDeniedException("no"));
        assertThat(res.getStatusCode().value()).isEqualTo(403);
        assertThat(res.getBody().message()).isEqualTo("Access denied");
    }

    @Test
    void unexpectedGives500WithoutDetails() {
        var res = handler.unexpected(new IllegalStateException("secret detail"));
        assertThat(res.getStatusCode().value()).isEqualTo(500);
        assertThat(res.getBody().message()).isEqualTo("Internal error");
    }
}
