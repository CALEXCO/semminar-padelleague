package org.padelleague.match;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import java.util.List;

@Path("/api/matches")
public class MatchResource {

    private final MatchService service;

    public MatchResource(MatchService service) {
        this.service = service;
    }

    @GET
    public List<MatchResponse> list() {
        return service.list();
    }

    @GET
    @Path("/{id}")
    public MatchResponse get(long id) {
        return service.get(id);
    }

    @POST
    public Response create(@NotNull @Valid MatchRequest request, @Context UriInfo uriInfo) {
        MatchResponse created = service.create(request);
        var location = uriInfo.getAbsolutePathBuilder().path(created.id().toString()).build();
        return Response.created(location).entity(created).build();
    }

    @PUT
    @Path("/{id}")
    public MatchResponse update(long id, @NotNull @Valid MatchRequest request) {
        return service.update(id, request);
    }

    @DELETE
    @Path("/{id}")
    public void delete(long id) {
        service.delete(id);
    }
}
