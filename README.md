# Darija Translation System

Full-stack translation system built with a **Jakarta EE / JAX-RS** backend deployed on **WildFly**, powered by the **Google Gemini API** with automatic source-language detection, and consumed by four client applications plus **Postman**.

## Repository Structure

- `TranslatorService/` — Jakarta EE / JAX-RS backend deployed on WildFly (`RestAPI`, `TranslatorResource`, `TranslateRequest`, `TranslateResponse`, `GeminiService`, `BasicAuthentication` / `BasicAuthFilter`, and `CorsFilter`).
- `ChromeExtension/` — Manifest V3 browser extension for translating selected page text.
- `ClientMobile/` — React Native mobile application (tested with Expo Go).
- `ClientPHP/` — Web form client using PHP cURL.
- `ClientPython/` — CLI / script client using Python `requests`.

## System Architecture & Network Flow

1. **Client → Backend (`HTTP / 8080`):** Clients send a `POST` request to `http://<HOST_IP>:8080/translator-service/restapi/translate` with `Content-Type: application/json` and `Authorization: Basic <base64(user:pass)>`.
2. **Security & CORS Layer (WildFly / JAX-RS):** `CorsFilter` handles cross-origin headers and `OPTIONS` preflight requests, while `BasicAuthentication` verifies HTTP Basic credentials before allowing access to `TranslatorResource`.
3. **Backend → Gemini API (`HTTPS / 443`):** `TranslatorResource` passes the input text to `GeminiService`, which sends a `POST` request to the Google Gemini `generateContent` endpoint using the configured API key, model, and system prompt, extracts the translated Darija text, and returns a `TranslateResponse`.

## Backend Classes & Adding Security/CORS Filters

### Core Service & DTO Classes

- `RestAPI` — Extends `jakarta.ws.rs.core.Application` to bootstrap JAX-RS and set the base REST path (`/restapi` or as configured).
- `TranslatorResource` — `@Path("/translate")` resource handling `@POST` requests with `@Consumes(MediaType.APPLICATION_JSON)` and `@Produces(MediaType.APPLICATION_JSON)`, calling `GeminiService` and returning `Response`.
- `TranslateRequest` — Request DTO holding `text` (`String`), constructors, and getter/setter.
- `TranslateResponse` — Response DTO holding `translation` (`String`), constructors, and getter/setter.
- `GeminiService` — Calls Google Gemini (`generateContent`) over `HTTPS` with the system prompt, model, and API key, then parses and returns the translated string.

### Security & CORS Filters (`BasicAuthentication` & `CorsFilter`)

Both classes implement JAX-RS filter interfaces (`jakarta.ws.rs.container.ContainerRequestFilter` and, for `CorsFilter`, `ContainerResponseFilter`) and are annotated with `@Provider` so WildFly/RESTEasy automatically registers them during deployment:

- **`BasicAuthentication` (`@Provider`, implements `ContainerRequestFilter`):**
  1. Reads the `Authorization` header from `ContainerRequestContext`.
  2. Rejects missing or non-`Basic` headers with `401 Unauthorized` (`requestContext.abortWith(...)`).
  3. Base64-decodes `username:password` and compares against expected credentials (from environment variables / system properties). If invalid, aborts with `401 Unauthorized`.
- **`CorsFilter` (`@Provider`, implements `ContainerRequestFilter, ContainerResponseFilter`):**
  1. In `filter(ContainerRequestContext)`: if `requestContext.getMethod().equalsIgnoreCase("OPTIONS")`, aborts immediately with a `200 OK` response so browser/extension preflight checks succeed.
  2. In `filter(ContainerRequestContext, ContainerResponseContext)`: adds `Access-Control-Allow-Origin`, `Access-Control-Allow-Methods` (`GET, POST, PUT, DELETE, OPTIONS`), `Access-Control-Allow-Headers` (`Content-Type, Authorization`), and `Access-Control-Allow-Credentials` to outgoing responses.

#### How to Add `BasicAuthentication` and `CorsFilter` to `TranslatorService`

1. Create `BasicAuthentication.java` and `CorsFilter.java` inside your backend package (for example, `com.darija.translator.security` or alongside `TranslatorResource`).
2. Annotate both classes with `@Provider` (and `@Priority(Priorities.AUTHENTICATION)` on `BasicAuthentication` if you want authentication to run before other filters).
3. Rebuild the `.war` archive and redeploy to WildFly so the `@Provider` classes are scanned and active.

## Configuration & Environment Variables

Configure the backend environment (via OS environment variables, WildFly `standalone.conf` / `standalone.conf.bat`, or system properties) before starting WildFly:

| Variable / Setting | Purpose | Example |
| :--- | :--- | :--- |
| `GEMINI_API_KEY` | Google Gemini API key used by `GeminiService` | `AIza...` (never commit real keys) |
| `GEMINI_MODEL` | Gemini model identifier (if configurable) | `gemini-2.5-flash` |
| `API_BASIC_USER` | Expected HTTP Basic Auth username | `admin` |
| `API_BASIC_PASS` | Expected HTTP Basic Auth password | `secret123` |

## API Contract

- **Endpoint:** `POST http://<HOST_IP>:8080/translator-service/restapi/translate`
- **Headers:**
  - `Content-Type: application/json`
  - `Authorization: Basic <Base64(username:password)>`

### Request Payload

```json
{
  "text": "Hello World?"
}
