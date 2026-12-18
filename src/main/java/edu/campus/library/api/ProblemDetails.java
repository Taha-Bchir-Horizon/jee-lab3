package edu.campus.library.api;

import jakarta.ws.rs.core.Response;

import java.util.LinkedHashMap;
import java.util.Map;

final class ProblemDetails {

    static final String MEDIA_TYPE = "application/problem+json";

    private ProblemDetails() {
    }

    static Response response(int status, String title, String detail) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", "about:blank");
        body.put("title", title);
        body.put("status", status);
        if (detail != null && !detail.isBlank()) {
            body.put("detail", detail);
        }
        return Response.status(status).type(MEDIA_TYPE).entity(body).build();
    }

    static Response validation(Map<String, String> errors) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", "about:blank");
        body.put("title", "Validation failed");
        body.put("status", 400);
        body.put("errors", errors);
        return Response.status(400).type(MEDIA_TYPE).entity(body).build();
    }
}
