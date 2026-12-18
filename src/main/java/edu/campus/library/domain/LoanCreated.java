package edu.campus.library.domain;

public record LoanCreated(long loanId, long bookId, long memberId) {
}
