package edu.campus.library.repository;

import edu.campus.library.persistence.BookEntity;

import java.util.List;
import java.util.Optional;

public interface BookRepository {
    List<BookEntity> findAll();

    Optional<BookEntity> find(long id);

    BookEntity save(BookEntity book);

    boolean delete(long id);
}
