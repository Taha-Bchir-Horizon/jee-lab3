package edu.campus.library.api;

import edu.campus.library.domain.Loan;
import edu.campus.library.domain.NewLoan;
import edu.campus.library.service.LoanService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import java.net.URI;

@Path("/loans")
@ApplicationScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class LoanResource {

    private LoanService service;

    protected LoanResource() {
    }

    @Inject
    public LoanResource(LoanService service) {
        this.service = service;
    }

    @POST
    public Response borrow(@Valid @NotNull NewLoan request, @Context UriInfo uri) {
        Loan created = service.borrow(request.bookId(), request.memberId());
        URI location = uri.getAbsolutePathBuilder()
                .path(String.valueOf(created.id()))
                .build();
        return Response.created(location).entity(created).build();
    }

    @POST
    @Path("{id}/return")
    @Consumes(MediaType.WILDCARD)
    public Loan returnLoan(@PathParam("id") long id) {
        return service.giveBack(id);
    }
}
