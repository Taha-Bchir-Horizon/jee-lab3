package edu.campus.library.repository;

import edu.campus.library.persistence.BookEntity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class JpaBookRepository implements BookRepository {

    @PersistenceContext(unitName = "libraryPU")
    private EntityManager em;

    @Override
    public List<BookEntity> findAll() {
        return em.createQuery("SELECT b FROM BookEntity b ORDER BY b.id", BookEntity.class)
                .getResultList();
    }

    @Override
    public Optional<BookEntity> find(long id) {
        return Optional.ofNullable(em.find(BookEntity.class, id));
    }

    @Override
    public BookEntity save(BookEntity book) {
        if (book.getId() == null) {
            em.persist(book);
            em.flush();
            return book;
        }
        return em.merge(book);
    }

    @Override
    public boolean delete(long id) {
        BookEntity existing = em.find(BookEntity.class, id);
        if (existing == null) {
            return false;
        }
        em.remove(existing);
        return true;
    }
}
