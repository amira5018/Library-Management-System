package com.library.books;

import com.library.books.controller.BookController;
import com.library.books.dto.BookRequest;
import com.library.books.dto.BookResponse;
import com.library.books.entity.Book;
import com.library.books.service.BookService;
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
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringJUnitConfig(BookSecurityTest.Config.class)
class BookSecurityTest {

    @Configuration
    @EnableMethodSecurity
    static class Config {
        @Bean
        BookService bookService() {
            return mock(BookService.class);
        }

        @Bean
        BookController bookController(BookService bookService) {
            return new BookController(bookService);
        }
    }

    @Autowired
    private BookController controller;

    @Autowired
    private BookService service;

    @BeforeEach
    void resetMock() {
        Mockito.reset(service);
    }

    @AfterEach
    void logout() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void memberCannotCreate() {
        loginAs("MEMBER");

        assertThatThrownBy(() -> controller.create(request()))
                .isInstanceOf(AccessDeniedException.class);

        verify(service, never()).create(any(BookRequest.class));
    }

    @Test
    void memberCannotUpdate() {
        loginAs("MEMBER");

        assertThatThrownBy(() -> controller.update("b1", request()))
                .isInstanceOf(AccessDeniedException.class);

        verify(service, never()).update(any(), any(BookRequest.class));
    }

    @Test
    void memberCannotCheckoutOrReturn() {
        loginAs("MEMBER");

        assertThatThrownBy(() -> controller.checkout("b1"))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> controller.returnCopy("b1"))
                .isInstanceOf(AccessDeniedException.class);

        verify(service, never()).checkout(any());
        verify(service, never()).returnCopy(any());
    }

    @Test
    void librarianCannotDelete() {
        loginAs("LIBRARIAN");

        assertThatThrownBy(() -> controller.delete("b1"))
                .isInstanceOf(AccessDeniedException.class);

        verify(service, never()).delete(any());
    }

    @Test
    void adminCanDelete() {
        loginAs("ADMIN");

        assertThatCode(() -> controller.delete("b1")).doesNotThrowAnyException();

        verify(service).delete("b1");
    }

    @Test
    void librarianCanCheckout() {
        loginAs("LIBRARIAN");
        when(service.checkout("b1")).thenReturn(response());

        assertThatCode(() -> controller.checkout("b1")).doesNotThrowAnyException();

        verify(service).checkout("b1");
    }

    @Test
    void memberCanReadBooks() {
        loginAs("MEMBER");
        when(service.getById("b1")).thenReturn(response());

        assertThatCode(() -> controller.getById("b1")).doesNotThrowAnyException();
    }

    @Test
    void notLoggedInIsRejected() {
        assertThatThrownBy(() -> controller.getById("b1"))
                .isInstanceOfAny(AccessDeniedException.class, AuthenticationException.class);

        verify(service, never()).getById(any());
    }

    private void loginAs(String... roles) {
        var authorities = Arrays.stream(roles)
                .map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                .toList();
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated("user", "n/a", authorities));
    }

    private BookRequest request() {
        return new BookRequest("9780134685991", "Effective Java", "Joshua Bloch",
                "Programming", 2018, 2);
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