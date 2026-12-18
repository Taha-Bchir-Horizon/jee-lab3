package edu.campus.library.notification;

import edu.campus.library.domain.LoanCreated;
import jakarta.annotation.Resource;
import jakarta.enterprise.concurrent.ManagedExecutorService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.TransactionPhase;

import java.util.logging.Logger;

@ApplicationScoped
public class LoanEventObserver {

    private static final Logger LOG = Logger.getLogger(LoanEventObserver.class.getName());

    @Resource(lookup = "java:app/concurrent/virtual")
    private ManagedExecutorService virtualExecutor;

    void onLoanCommitted(@Observes(during = TransactionPhase.AFTER_SUCCESS) LoanCreated event) {
        virtualExecutor.submit(() -> LOG.info(() ->
                "[Async virtual=" + Thread.currentThread().isVirtual()
                        + "] Loan reminder queued for loan=" + event.loanId()
                        + ", book=" + event.bookId()
                        + ", member=" + event.memberId()));
    }
}
