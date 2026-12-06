package org.example.translatorservice;

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Provider
@Priority(Priorities.AUTHENTICATION)
public class BasicAuthFilter implements ContainerRequestFilter {

    private static final String EXPECTED_USER =
            System.getenv().getOrDefault("API_BASIC_USER", "admin");
    private static final String EXPECTED_PASS =
            System.getenv().getOrDefault("API_BASIC_PASS", "change-me");

    @Override
    public void filter(ContainerRequestContext requestContext) {
        if ("OPTIONS".equalsIgnoreCase(requestContext.getMethod())) {
            return;
        }

        String authHeader = requestContext.getHeaderString(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.regionMatches(true, 0, "Basic ", 0, 6)) {
            abortUnauthorized(requestContext);
            return;
        }

        String base64Credentials = authHeader.substring(6).trim();
        String decoded;
        try {
            byte[] decodedBytes = Base64.getDecoder().decode(base64Credentials);
            decoded = new String(decodedBytes, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            abortUnauthorized(requestContext);
            return;
        }

        int colonIndex = decoded.indexOf(':');
        if (colonIndex < 0) {
            abortUnauthorized(requestContext);
            return;
        }

        String username = decoded.substring(0, colonIndex);
        String password = decoded.substring(colonIndex + 1);

        if (!EXPECTED_USER.equals(username) || !EXPECTED_PASS.equals(password)) {
            abortUnauthorized(requestContext);
        }
    }

    private void abortUnauthorized(ContainerRequestContext requestContext) {
        requestContext.abortWith(
                Response.status(Response.Status.UNAUTHORIZED)
                        .header(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"TranslatorService\"")
                        .type(MediaType.APPLICATION_JSON)
                        .entity(new TranslateResponse("Error: unauthorized"))
                        .build()
        );
    }
}
