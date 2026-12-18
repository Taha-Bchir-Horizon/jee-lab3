package edu.campus.library.service;

import edu.campus.library.domain.Book;
import edu.campus.library.domain.NewBook;
import edu.campus.library.interceptor.Logged;
import edu.campus.library.persistence.BookEntity;
import edu.campus.library.repository.BookRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.NotFoundException;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
@Logged
public class BookService {

    private BookRepository repository;

    protected BookService() {
    }

    @Inject
    public BookService(BookRepository repository) {
        this.repository = repository;
    }

    public List<Book> findAll() {
        return repository.findAll().stream()
                .map(BookEntity::toDto)
                .toList();
    }

    public Optional<Book> find(long id) {
        return repository.find(id).map(BookEntity::toDto);
    }

    @Transactional
    public Book create(NewBook request) {
        BookEntity saved = repository.save(new BookEntity(request.title(), request.author(), request.isbn()));
        return saved.toDto();
    }

    @Transactional
    public Book update(long id, NewBook request) {
        BookEntity existing = repository.find(id)
                .orElseThrow(() -> new NotFoundException("Book not found: " + id));
        existing.setTitle(request.title());
        existing.setAuthor(request.author());
        existing.setIsbn(request.isbn());
        return existing.toDto();
    }

    @Transactional
    public void delete(long id) {
        if (!repository.delete(id)) {
            throw new NotFoundException("Book not found: " + id);
        }
    }
}
