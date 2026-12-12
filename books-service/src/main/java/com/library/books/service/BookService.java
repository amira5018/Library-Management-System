package com.library.books.service;

import com.library.books.dto.BookRequest;
import com.library.books.dto.BookResponse;
import com.library.books.entity.Book;
import com.library.books.repository.BookRepository;
import com.library.shared.error.BusinessRuleException;
import com.library.shared.error.NotFoundException;
import com.library.shared.response.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.ExampleMatcher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BookService {

    private static final int MAX_PAGE_SIZE = 100;

    private final BookRepository bookRepository;


    public PageResponse<BookResponse> search(String title, String author, String category,
                                             int page, int size) {
        Book probe = new Book();
        probe.setTitle(blankToNull(title));
        probe.setAuthor(blankToNull(author));
        probe.setCategory(blankToNull(category));

        ExampleMatcher matcher = ExampleMatcher.matching()
                .withIgnoreCase()
                .withStringMatcher(ExampleMatcher.StringMatcher.CONTAINING);

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by("title"));

        Page<Book> result = bookRepository.findAll(Example.of(probe, matcher), pageable);

        return new PageResponse<>(
                result.getContent().stream().map(BookResponse::from).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements());
    }

    public BookResponse getById(String id) {
        return BookResponse.from(findOrThrow(id));
    }


    public BookResponse create(BookRequest request) {
        String isbn = normalizeIsbn(request.isbn());
        if (bookRepository.existsByIsbn(isbn)) {
            throw new BusinessRuleException("A book with ISBN " + isbn + " already exists");
        }

        Book book = new Book();
        book.setIsbn(isbn);
        book.setTitle(request.title().trim());
        book.setAuthor(request.author().trim());
        book.setCategory(blankToNull(request.category()));
        book.setPublishedYear(request.publishedYear());
        book.setTotalCopies(request.totalCopies());
        book.setAvailableCopies(request.totalCopies());

        return BookResponse.from(bookRepository.save(book));
    }

    public BookResponse update(String id, BookRequest request) {
        Book book = findOrThrow(id);

        String isbn = normalizeIsbn(request.isbn());
        if (!isbn.equals(book.getIsbn()) && bookRepository.existsByIsbn(isbn)) {
            throw new BusinessRuleException("A book with ISBN " + isbn + " already exists");
        }

        int copiesOnLoan = book.getTotalCopies() - book.getAvailableCopies();
        if (request.totalCopies() < copiesOnLoan) {
            throw new BusinessRuleException("Total copies cannot be less than the "
                    + copiesOnLoan + " copies currently on loan");
        }

        book.setIsbn(isbn);
        book.setTitle(request.title().trim());
        book.setAuthor(request.author().trim());
        book.setCategory(blankToNull(request.category()));
        book.setPublishedYear(request.publishedYear());
        book.setTotalCopies(request.totalCopies());
        book.setAvailableCopies(request.totalCopies() - copiesOnLoan);

        return BookResponse.from(bookRepository.save(book));
    }
    
    
    public void delete(String id) {
        Book book = findOrThrow(id);
        if (book.getAvailableCopies() < book.getTotalCopies()) {
            throw new BusinessRuleException("Cannot delete a book while a copy is on loan");
        }
        bookRepository.delete(book);
    }
    

    public BookResponse checkout(String id) {
        findOrThrow(id);
        if (bookRepository.decrementAvailable(id) == 0) {
            throw new BusinessRuleException("No copy is available for checkout");
        }
        return BookResponse.from(findOrThrow(id));
    }

    public BookResponse returnCopy(String id) {
        findOrThrow(id);
        if (bookRepository.incrementAvailable(id) == 0) {
            throw new BusinessRuleException("All copies are already in the library");
        }
        return BookResponse.from(findOrThrow(id));
    }


    private Book findOrThrow(String id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Book not found: " + id));
    }

    private String normalizeIsbn(String isbn) {
        return isbn.replaceAll("[\\s-]", "").toUpperCase();
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}