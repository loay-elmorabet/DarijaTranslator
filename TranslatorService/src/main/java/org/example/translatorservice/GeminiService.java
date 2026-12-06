package org.example.translatorservice;

import jakarta.json.Json;
import jakarta.json.JsonArray;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;
import java.io.IOException;
import java.io.StringReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;

public class GeminiService {

    private static final String SYSTEM_PROMPT = """
        You are a translator specializing in natural, idiomatic Moroccan Darija.
        Detect the input language automatically and translate the user's text into Moroccan Darija written strictly in Arabic script (الحروف العربية).
        Do NOT use Latin letters or Arabizi.
        Return ONLY the translated text with no explanations, notes, or quotation marks.
        """;

    private final String model = System.getenv().getOrDefault("GEMINI_MODEL", "gemini-3.5-flash-lite");
    private final String endpoint = "https://generativelanguage.googleapis.com/v1beta/models/"
            + model + ":generateContent";
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public String translateToDarija(String text) throws IOException, InterruptedException {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Text must not be blank");
        }

        String apiKey = System.getenv("GEMINI_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("GEMINI_API_KEY environment variable is not set");
        }

        String userPrompt = "Text: " + text;

        JsonObject payload = Json.createObjectBuilder()
                .add("systemInstruction", Json.createObjectBuilder()
                        .add("parts", Json.createArrayBuilder()
                                .add(Json.createObjectBuilder().add("text", SYSTEM_PROMPT))))
                .add("contents", Json.createArrayBuilder()
                        .add(Json.createObjectBuilder()
                                .add("parts", Json.createArrayBuilder()
                                        .add(Json.createObjectBuilder().add("text", userPrompt)))))
                .build();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)
                .timeout(Duration.ofSeconds(20))
                .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() == 429) {
            throw new GeminiRateLimitException("Gemini API rate limit exceeded (HTTP 429)");
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Gemini API error: HTTP " + response.statusCode() + " - " + response.body());
        }

        return extractTranslation(response.body());
    }

    private String extractTranslation(String responseBody) {
        try (JsonReader reader = Json.createReader(new StringReader(responseBody))) {
            JsonObject root = reader.readObject();
            JsonArray candidates = root.getJsonArray("candidates");
            if (candidates == null || candidates.isEmpty()) {
                throw new IOException("No candidates returned by Gemini");
            }
            JsonObject firstCandidate = candidates.getJsonObject(0);
            JsonObject content = firstCandidate.getJsonObject("content");
            JsonArray parts = content != null ? content.getJsonArray("parts") : null;
            if (parts == null || parts.isEmpty()) {
                throw new IOException("No content parts returned by Gemini");
            }
            return parts.getJsonObject(0).getString("text", "").trim();
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse Gemini response: " + e.getMessage(), e);
        }
    }

    public static class GeminiRateLimitException extends RuntimeException {
        public GeminiRateLimitException(String message) {
            super(message);
        }
    }
}