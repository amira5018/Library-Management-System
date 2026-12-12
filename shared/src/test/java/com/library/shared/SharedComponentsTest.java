package com.library.shared;

import com.library.shared.error.BusinessRuleException;
import com.library.shared.error.GlobalExceptionHandler;
import com.library.shared.error.NotFoundException;
import com.library.shared.response.ApiResponse;
import com.library.shared.response.ApiResponseAdvice;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SharedComponentsTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new DummyController())
            .setControllerAdvice(new ApiResponseAdvice(), new GlobalExceptionHandler())
            .build();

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

    @Test
    void adviceWrapsOkDto() throws Exception {
        mvc.perform(get("/test/item"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.message").value("OK"))
                .andExpect(jsonPath("$.data.id").value("1"))
                .andExpect(jsonPath("$.error").isMap())
                .andExpect(jsonPath("$.error").isEmpty());
    }

    @Test
    void adviceWrapsCreatedDtoWith201() throws Exception {
        mvc.perform(post("/test/item"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statusCode").value(201))
                .andExpect(jsonPath("$.message").value("Created"))
                .andExpect(jsonPath("$.data.id").value("2"))
                .andExpect(jsonPath("$.error").isMap())
                .andExpect(jsonPath("$.error").isEmpty());
    }

    @Test
    void adviceDoesNotDoubleWrapExplicitApiResponse() throws Exception {
        mvc.perform(delete("/test/item"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.message").value("Book deleted"))
                .andExpect(jsonPath("$.data").isMap())
                .andExpect(jsonPath("$.data").isEmpty())
                .andExpect(jsonPath("$.data.statusCode").doesNotExist())
                .andExpect(jsonPath("$.error").isMap())
                .andExpect(jsonPath("$.error").isEmpty());
    }

    @Test
    void adviceDoesNotDoubleWrapExceptionResponse() throws Exception {
        mvc.perform(get("/test/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.statusCode").value(404))
                .andExpect(jsonPath("$.message").value("Item not found"))
                .andExpect(jsonPath("$.data").isMap())
                .andExpect(jsonPath("$.data").isEmpty())
                .andExpect(jsonPath("$.data.statusCode").doesNotExist())
                .andExpect(jsonPath("$.error").isMap())
                .andExpect(jsonPath("$.error").isEmpty());
    }

    record Item(String id) {}

    @RestController
    static class DummyController {

        @GetMapping("/test/item")
        Item getItem() {
            return new Item("1");
        }

        @PostMapping("/test/item")
        @ResponseStatus(HttpStatus.CREATED)
        Item createItem() {
            return new Item("2");
        }

        @DeleteMapping("/test/item")
        ApiResponse<Object> deleteItem() {
            return ApiResponse.ok("Book deleted");
        }

        @GetMapping("/test/missing")
        Item missing() {
            throw new NotFoundException("Item not found");
        }
    }
}
