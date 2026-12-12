package com.library.books;

import com.library.books.dto.BookRequest;
import com.library.books.dto.BookResponse;
import com.library.books.entity.Book;
import com.library.books.repository.BookRepository;
import com.library.books.service.BookService;
import com.library.shared.error.BusinessRuleException;
import com.library.shared.error.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookServiceTest {

    private BookRepository repo;
    private BookService service;

    @BeforeEach
    void setUp() {
        repo = mock(BookRepository.class);
        service = new BookService(repo);
        when(repo.save(any(Book.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void createNormalizesIsbnAndSetsAvailableEqualToTotal() {
        BookResponse res = service.create(request("978-0 13468599-1", 2));

        ArgumentCaptor<Book> saved = ArgumentCaptor.forClass(Book.class);
        verify(repo).save(saved.capture());
        assertThat(saved.getValue().getIsbn()).isEqualTo("9780134685991");
        assertThat(saved.getValue().getTotalCopies()).isEqualTo(2);
        assertThat(saved.getValue().getAvailableCopies()).isEqualTo(2);
        assertThat(res.isbn()).isEqualTo("9780134685991");
    }

    @Test
    void createWithDuplicateIsbnFails() {
        when(repo.existsByIsbn("9780134685991")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request("978-0134685991", 2)))
                .isInstanceOf(BusinessRuleException.class);
        verify(repo, never()).save(any());
    }

    @Test
    void updateBelowCopiesOnLoanFails() {
        // 5 total, 3 available -> 2 on loan
        when(repo.findById("b1")).thenReturn(Optional.of(book(5, 3)));

        assertThatThrownBy(() -> service.update("b1", request("9780134685991", 1)))
                .isInstanceOf(BusinessRuleException.class);
        verify(repo, never()).save(any());
    }

    @Test
    void updateRecalculatesAvailableCopies() {
        when(repo.findById("b1")).thenReturn(Optional.of(book(5, 3)));

        BookResponse res = service.update("b1", request("9780134685991", 10));

        assertThat(res.totalCopies()).isEqualTo(10);
        assertThat(res.availableCopies()).isEqualTo(8);
    }

    @Test
    void deleteWithCopyOnLoanFails() {
        Book book = book(2, 1);
        when(repo.findById("b1")).thenReturn(Optional.of(book));

        assertThatThrownBy(() -> service.delete("b1"))
                .isInstanceOf(BusinessRuleException.class);
        verify(repo, never()).delete(any());
    }

    @Test
    void deleteWhenAllCopiesInLibraryWorks() {
        Book book = book(2, 2);
        when(repo.findById("b1")).thenReturn(Optional.of(book));

        service.delete("b1");

        verify(repo).delete(book);
    }

    /** C3: available copies never go below 0. */
    @Test
    void checkoutWithNoCopyFails() {
        when(repo.findById("b1")).thenReturn(Optional.of(book(2, 0)));
        when(repo.decrementAvailable("b1")).thenReturn(0L);

        assertThatThrownBy(() -> service.checkout("b1"))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void checkoutReturnsUpdatedBook() {
        // The mock returns the same object each time, so we give it the state after the update.
        when(repo.findById("b1")).thenReturn(Optional.of(book(2, 1)));
        when(repo.decrementAvailable("b1")).thenReturn(1L);

        BookResponse res = service.checkout("b1");

        assertThat(res.availableCopies()).isEqualTo(1);
        verify(repo).decrementAvailable("b1");
    }

    /** C3: available copies never go above total copies. */
    @Test
    void returnWhenAllCopiesInLibraryFails() {
        when(repo.findById("b1")).thenReturn(Optional.of(book(2, 2)));
        when(repo.incrementAvailable("b1")).thenReturn(0L);

        assertThatThrownBy(() -> service.returnCopy("b1"))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void unknownBookIsNotFound() {
        when(repo.findById("nope")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById("nope"))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.checkout("nope"))
                .isInstanceOf(NotFoundException.class);
        verify(repo, never()).decrementAvailable(any());
    }

    private BookRequest request(String isbn, int totalCopies) {
        return new BookRequest(isbn, "Effective Java", "Joshua Bloch", "Programming", 2018, totalCopies);
    }

    private Book book(int total, int available) {
        Book b = new Book();
        b.setId("b1");
        b.setIsbn("9780134685991");
        b.setTitle("Effective Java");
        b.setAuthor("Joshua Bloch");
        b.setCategory("Programming");
        b.setPublishedYear(2018);
        b.setTotalCopies(total);
        b.setAvailableCopies(available);
        return b;
    }
}