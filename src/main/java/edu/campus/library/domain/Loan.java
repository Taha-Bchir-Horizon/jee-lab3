package edu.campus.library.domain;

import java.time.Instant;

public record Loan(Long id, Long bookId, Long memberId, Instant loanedAt, Instant returnedAt) {
}
