package edu.campus.library.repository;

import edu.campus.library.persistence.LoanEntity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class JpaLoanRepository implements LoanRepository {

    @PersistenceContext(unitName = "libraryPU")
    private EntityManager em;

    @Override
    public List<LoanEntity> findAll() {
        return em.createQuery(
                        "SELECT l FROM LoanEntity l JOIN FETCH l.book JOIN FETCH l.member ORDER BY l.id",
                        LoanEntity.class)
                .getResultList();
    }

    @Override
    public Optional<LoanEntity> find(long id) {
        return em.createQuery(
                        "SELECT l FROM LoanEntity l JOIN FETCH l.book JOIN FETCH l.member WHERE l.id = :id",
                        LoanEntity.class)
                .setParameter("id", id)
                .getResultStream()
                .findFirst();
    }

    @Override
    public LoanEntity save(LoanEntity loan) {
        if (loan.getId() == null) {
            em.persist(loan);
            em.flush();
            return loan;
        }
        return em.merge(loan);
    }

    @Override
    public long countActiveByMember(long memberId) {
        return em.createQuery(
                        "SELECT COUNT(l) FROM LoanEntity l WHERE l.member.id = :m AND l.returnedAt IS NULL",
                        Long.class)
                .setParameter("m", memberId)
                .getSingleResult();
    }

    @Override
    public Optional<LoanEntity> findActiveByBook(long bookId) {
        return em.createQuery(
                        "SELECT l FROM LoanEntity l JOIN FETCH l.book JOIN FETCH l.member "
                                + "WHERE l.book.id = :b AND l.returnedAt IS NULL",
                        LoanEntity.class)
                .setParameter("b", bookId)
                .getResultStream()
                .findFirst();
    }
}
