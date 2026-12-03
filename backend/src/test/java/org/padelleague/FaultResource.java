package org.padelleague;

import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;

/** Test-only endpoints that reach error paths the API normally prevents. */
@Path("/test-faults")
public class FaultResource {

    @Inject
    EntityManager entityManager;

    @GET
    public String fail() {
        throw new IllegalStateException("secret-detail");
    }

    @DELETE
    @Path("/users/{id}")
    @Transactional
    public void deleteWithoutCheck(long id) {
        entityManager.createNativeQuery("delete from users where id = ?1").setParameter(1, id).executeUpdate();
    }
}
