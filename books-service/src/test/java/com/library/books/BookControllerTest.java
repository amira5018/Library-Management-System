package com.library.books;

import com.library.books.controller.BookController;
import com.library.books.dto.BookRequest;
import com.library.books.dto.BookResponse;
import com.library.books.entity.Book;
import com.library.books.service.BookService;
import com.library.shared.error.BusinessRuleException;
import com.library.shared.error.GlobalExceptionHandler;
import com.library.shared.error.NotFoundException;
import com.library.shared.response.ApiResponseAdvice;
import com.library.shared.response.PageResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BookControllerTest {

    private static final String VALID_JSON = """
            {"isbn":"978-0134685991","title":"Effective Java","author":"Joshua Bloch",
             "category":"Programming","publishedYear":2018,"totalCopies":2}
            """;

    private final BookService service = mock(BookService.class);

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new BookController(service))
            .setControllerAdvice(new ApiResponseAdvice(), new GlobalExceptionHandler())
            .build();

    @Test
    void createWithValidBodyReturns201() throws Exception {
        when(service.create(any(BookRequest.class))).thenReturn(response());

        mvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statusCode").value(201))
                .andExpect(jsonPath("$.message").value("Created"))
                .andExpect(jsonPath("$.data.title").value("Effective Java"))
                .andExpect(jsonPath("$.error").isMap())
                .andExpect(jsonPath("$.error").isEmpty());
    }

    @Test
    void createWithInvalidBodyReturns400AndDoesNotCallService() throws Exception {
        String bad = """
                {"isbn":"","title":"","author":"","publishedYear":2018,"totalCopies":0}
                """;

        mvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bad))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.statusCode").value(400));

        verify(service, never()).create(any(BookRequest.class));
    }

    @Test
    void unknownBookReturns404() throws Exception {
        when(service.getById("x")).thenThrow(new NotFoundException("Book not found: x"));

        mvc.perform(get("/api/books/x"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.statusCode").value(404));
    }

    @Test
    void duplicateIsbnReturns409() throws Exception {
        when(service.create(any(BookRequest.class)))
                .thenThrow(new BusinessRuleException("ISBN already exists"));

        mvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.statusCode").value(409));
    }

    @Test
    void deleteReturns200WithMessage() throws Exception {
        mvc.perform(delete("/api/books/b1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.message").value("Book deleted"))
                .andExpect(jsonPath("$.data").isMap())
                .andExpect(jsonPath("$.data").isEmpty())
                .andExpect(jsonPath("$.data.statusCode").doesNotExist());

        verify(service).delete("b1");
    }

    @Test
    void searchReturnsPageInsideApiResponse() throws Exception {
        when(service.search(null, null, null, 0, 20))
                .thenReturn(new PageResponse<>(List.of(response()), 0, 20, 1));

        mvc.perform(get("/api/books"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.message").value("OK"))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].title").value("Effective Java"))
                .andExpect(jsonPath("$.error").isMap())
                .andExpect(jsonPath("$.error").isEmpty());
    }

    @Test
    void getByIdReturns200InsideApiResponse() throws Exception {
        when(service.getById("b1")).thenReturn(response());

        mvc.perform(get("/api/books/b1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.message").value("OK"))
                .andExpect(jsonPath("$.data.id").value("b1"))
                .andExpect(jsonPath("$.data.title").value("Effective Java"));
    }

    @Test
    void updateReturns200InsideApiResponse() throws Exception {
        when(service.update(any(), any(BookRequest.class))).thenReturn(response());

        mvc.perform(put("/api/books/b1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.message").value("OK"))
                .andExpect(jsonPath("$.data.id").value("b1"));
    }

    @Test
    void checkoutReturns200InsideApiResponse() throws Exception {
        when(service.checkout("b1")).thenReturn(response());

        mvc.perform(post("/api/books/b1/checkout"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.message").value("OK"))
                .andExpect(jsonPath("$.data.id").value("b1"));
    }

    @Test
    void returnCopyReturns200InsideApiResponse() throws Exception {
        when(service.returnCopy("b1")).thenReturn(response());

        mvc.perform(post("/api/books/b1/return"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.message").value("OK"))
                .andExpect(jsonPath("$.data.id").value("b1"));
    }

    private BookResponse response() {
        Book b = new Book();
        b.setId("b1");
        b.setIsbn("9780134685991");
        b.setTitle("Effective Java");
        b.setAuthor("Joshua Bloch");
        b.setCategory("Programming");
        b.setPublishedYear(2018);
        b.setTotalCopies(2);
        b.setAvailableCopies(2);
        return BookResponse.from(b);
    }
}