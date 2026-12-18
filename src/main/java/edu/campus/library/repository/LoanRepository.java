package edu.campus.library.repository;

import edu.campus.library.persistence.LoanEntity;

import java.util.List;
import java.util.Optional;

public interface LoanRepository {
    List<LoanEntity> findAll();

    Optional<LoanEntity> find(long id);

    LoanEntity save(LoanEntity loan);

    long countActiveByMember(long memberId);

    Optional<LoanEntity> findActiveByBook(long bookId);
}
