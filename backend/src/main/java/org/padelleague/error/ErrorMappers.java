package org.padelleague.error;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import jakarta.ws.rs.NotSupportedException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;
import java.util.List;
import org.jboss.logging.Logger;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

public class ErrorMappers {

    private static final Logger LOG = Logger.getLogger(ErrorMappers.class);
    private static final String FOREIGN_KEY_VIOLATION = "23503";

    @ServerExceptionMapper
    public Response invalid(ConstraintViolationException e) {
        List<String> details = e.getConstraintViolations().stream().map(ErrorMappers::describe).sorted().toList();
        return error(Status.BAD_REQUEST, "Invalid request", details);
    }

    @ServerExceptionMapper
    public Response mismatched(MismatchedInputException e) {
        return error(Status.BAD_REQUEST, "Malformed or invalid JSON body", null);
    }

    /** Without a Content-Type there is no usable body, which is a bad request rather than a wrong type. */
    @ServerExceptionMapper
    public Response unsupported(NotSupportedException e, HttpHeaders headers) {
        if (headers.getHeaderString(HttpHeaders.CONTENT_TYPE) == null) {
            return error(Status.BAD_REQUEST, "A JSON body with Content-Type application/json is required", null);
        }
        return http(e);
    }

    @ServerExceptionMapper
    public Response http(WebApplicationException e) {
        String message = e.getCause() instanceof JsonProcessingException
                ? "Malformed or invalid JSON body"
                : e.getMessage();
        return Response.fromResponse(e.getResponse())
                .type(MediaType.APPLICATION_JSON_TYPE)
                .entity(new ErrorResponse(message, null))
                .build();
    }

    @ServerExceptionMapper
    public Response database(org.hibernate.exception.ConstraintViolationException e) {
        if (FOREIGN_KEY_VIOLATION.equals(e.getSQLState())) {
            return error(Status.CONFLICT, "The request conflicts with related data", null);
        }
        return unexpected(e);
    }

    @ServerExceptionMapper
    public Response unexpected(Throwable e) {
        LOG.error("Unexpected error", e);
        return error(Status.INTERNAL_SERVER_ERROR, "Unexpected error", null);
    }

    private static Response error(Status status, String message, List<String> details) {
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON_TYPE)
                .entity(new ErrorResponse(message, details))
                .build();
    }

    /** Drops the method and parameter names from the path, leaving only the JSON field. */
    private static String describe(ConstraintViolation<?> violation) {
        String field = "";
        int depth = 0;
        for (Path.Node node : violation.getPropertyPath()) {
            if (depth++ >= 2) {
                field += (field.isEmpty() ? "" : ".") + node;
            }
        }
        return (field.isEmpty() ? "body" : field) + " " + violation.getMessage();
    }
}
