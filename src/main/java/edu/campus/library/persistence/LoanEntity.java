package edu.campus.library.persistence;

import edu.campus.library.domain.Loan;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "loan")
public class LoanEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "book_id", nullable = false)
    private BookEntity book;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private MemberEntity member;

    @Column(nullable = false)
    private Instant loanedAt;

    private Instant returnedAt;

    protected LoanEntity() {
    }

    public LoanEntity(BookEntity book, MemberEntity member, Instant loanedAt) {
        this.book = book;
        this.member = member;
        this.loanedAt = loanedAt;
    }

    public Long getId() {
        return id;
    }

    public BookEntity getBook() {
        return book;
    }

    public MemberEntity getMember() {
        return member;
    }

    public Instant getLoanedAt() {
        return loanedAt;
    }

    public Instant getReturnedAt() {
        return returnedAt;
    }

    public void setReturnedAt(Instant returnedAt) {
        this.returnedAt = returnedAt;
    }

    public Loan toDto() {
        return new Loan(id, book.getId(), member.getId(), loanedAt, returnedAt);
    }
}
