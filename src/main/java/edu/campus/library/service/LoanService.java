package edu.campus.library.service;

import edu.campus.library.domain.Loan;
import edu.campus.library.domain.LoanCreated;
import edu.campus.library.interceptor.Logged;
import edu.campus.library.persistence.BookEntity;
import edu.campus.library.persistence.LoanEntity;
import edu.campus.library.persistence.MemberEntity;
import edu.campus.library.repository.BookRepository;
import edu.campus.library.repository.LoanRepository;
import edu.campus.library.repository.MemberRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.security.enterprise.SecurityContext;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;

import java.time.Clock;

@ApplicationScoped
@Logged
public class LoanService {

    private static final int MAX_ACTIVE_LOANS = 3;

    private BookRepository books;
    private MemberRepository members;
    private LoanRepository loans;
    private Clock clock;
    private Event<LoanCreated> loanCreatedEvents;
    private SecurityContext security;

    protected LoanService() {
    }

    @Inject
    public LoanService(BookRepository books,
                       MemberRepository members,
                       LoanRepository loans,
                       Clock clock,
                       Event<LoanCreated> loanCreatedEvents,
                       SecurityContext security) {
        this.books = books;
        this.members = members;
        this.loans = loans;
        this.clock = clock;
        this.loanCreatedEvents = loanCreatedEvents;
        this.security = security;
    }

    @Transactional
    public Loan borrow(long bookId, long memberId) {
        BookEntity book = books.find(bookId)
                .orElseThrow(() -> new NotFoundException("Book not found: " + bookId));
        MemberEntity member = members.find(memberId)
                .orElseThrow(() -> new NotFoundException("Member not found: " + memberId));

        if (!book.isAvailable() || loans.findActiveByBook(bookId).isPresent()) {
            throw new ConflictException("Book " + bookId + " already has an active loan");
        }
        if (loans.countActiveByMember(memberId) >= MAX_ACTIVE_LOANS) {
            throw new ConflictException("Member " + memberId + " already has " + MAX_ACTIVE_LOANS + " active loans");
        }

        // Dirty-checked managed entity with @Version protects against concurrent borrows
        book.setAvailable(false);
        LoanEntity saved = loans.save(new LoanEntity(book, member, clock.instant()));
        loanCreatedEvents.fire(new LoanCreated(saved.getId(), bookId, memberId));
        return saved.toDto();
    }

    @Transactional
    public Loan giveBack(long loanId) {
        LoanEntity existing = loans.find(loanId)
                .orElseThrow(() -> new NotFoundException("Loan not found: " + loanId));

        String caller = security.getCallerPrincipal() != null
                ? security.getCallerPrincipal().getName()
                : "";
        if (!security.isCallerInRole("STAFF")
                && !existing.getMember().getName().equalsIgnoreCase(caller)) {
            throw new ForbiddenException("Members may only return their own loans");
        }

        if (existing.getReturnedAt() != null) {
            throw new ConflictException("Loan " + loanId + " has already been returned");
        }

        existing.setReturnedAt(clock.instant());
        existing.getBook().setAvailable(true);
        return existing.toDto();
    }
}
