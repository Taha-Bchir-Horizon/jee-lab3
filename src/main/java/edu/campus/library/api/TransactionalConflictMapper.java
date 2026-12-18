package edu.campus.library.api;

import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PersistenceException;
import jakarta.transaction.TransactionalException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/**
 * Unwraps JTA commit-time OptimisticLockException or DB constraint conflicts into HTTP 409.
 */
@Provider
public class TransactionalConflictMapper implements ExceptionMapper<TransactionalException> {

    @Override
    public Response toResponse(TransactionalException e) {
        for (Throwable cause = e; cause != null; cause = cause.getCause()) {
            if (cause instanceof OptimisticLockException) {
                return ProblemDetails.response(409, "Conflict", "Concurrent modification detected; please retry");
            }
            if (cause instanceof PersistenceException && cause.getMessage() != null
                    && cause.getMessage().toLowerCase().contains("constraint")) {
                return ProblemDetails.response(409, "Conflict", "Database constraint violation");
            }
        }
        return ProblemDetails.response(500, "Transaction failed", e.getMessage());
    }
}
