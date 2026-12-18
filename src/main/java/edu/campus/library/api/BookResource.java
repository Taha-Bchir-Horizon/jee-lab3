package edu.campus.library.api;

import edu.campus.library.domain.Book;
import edu.campus.library.domain.NewBook;
import edu.campus.library.service.BookService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import java.net.URI;
import java.util.List;

@Path("/books")
@ApplicationScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class BookResource {

    private BookService service;

    protected BookResource() {
    }

    @Inject
    public BookResource(BookService service) {
        this.service = service;
    }

    @GET
    public List<Book> list() {
        return service.findAll();
    }

    @GET
    @Path("{id}")
    public Book get(@PathParam("id") long id) {
        return service.find(id)
                .orElseThrow(() -> new NotFoundException("Book not found: " + id));
    }

    @POST
    public Response create(@Valid @NotNull NewBook request, @Context UriInfo uri) {
        Book created = service.create(request);
        URI location = uri.getAbsolutePathBuilder()
                .path(String.valueOf(created.id()))
                .build();
        return Response.created(location).entity(created).build();
    }

    @PUT
    @Path("{id}")
    public Book update(@PathParam("id") long id, @Valid @NotNull NewBook request) {
        return service.update(id, request);
    }

    @DELETE
    @Path("{id}")
    public Response delete(@PathParam("id") long id) {
        service.delete(id);
        return Response.noContent().build();
    }
}
