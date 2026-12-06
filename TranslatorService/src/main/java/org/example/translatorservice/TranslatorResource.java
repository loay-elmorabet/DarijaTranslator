package org.example.translatorservice;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;
import java.net.http.HttpTimeoutException;

@Path("/translate")
public class TranslatorResource {

    private final GeminiService geminiService = new GeminiService();

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response translate(TranslateRequest request) {
        if (request != null && request.getText() != null && !request.getText().isBlank()) {
            try {
                String translated = geminiService.translateToDarija(request.getText());
                return Response.ok(new TranslateResponse(translated)).build();
            } catch (IllegalArgumentException e) {
                return Response.status(Status.BAD_REQUEST)
                        .entity(new TranslateResponse("Error: " + e.getMessage()))
                        .build();
            } catch (GeminiService.GeminiRateLimitException e) {
                return Response.status(429)
                        .entity(new TranslateResponse("Error: rate limit exceeded"))
                        .build();
            } catch (HttpTimeoutException e) {
                return Response.status(Status.GATEWAY_TIMEOUT)
                        .entity(new TranslateResponse("Error: Gemini request timed out"))
                        .build();
            } catch (Exception e) {
                e.printStackTrace();
                return Response.status(Status.BAD_GATEWAY)
                        .entity(new TranslateResponse("Error: " + e.getClass().getSimpleName() + " - " + e.getMessage()))
                        .build();
            }
        } else {
            return Response.status(Status.BAD_REQUEST)
                    .entity(new TranslateResponse("Error: text must not be blank"))
                    .build();
        }
    }
}