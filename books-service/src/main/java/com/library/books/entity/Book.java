package com.library.books.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("books")
@Getter
@Setter
@NoArgsConstructor
public class Book {

    @Id
    private String id;

    @Indexed(unique = true)
    private String isbn;

    private String title;
    private String author;
    private String category;
    private Integer publishedYear;
    private Integer totalCopies;
    private Integer availableCopies;
}