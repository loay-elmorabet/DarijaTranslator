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

### Class Diagram

![Class Diagram](TranslatorServiceCD.png)

### Deployment Diagram

![Deployment Diagram](TranslatorServiceDeploy.png)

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

Configure the backend environment (via OS environment variables, WildFly `standalone.conf.bat`, or system properties) before starting WildFly:

| Variable / Setting | Purpose | Example |
| :--- | :--- | :--- |
| `GEMINI_API_KEY` | Google Gemini API key used by `GeminiService` | `AIza...` (never commit real keys) |
| `GEMINI_MODEL` | Gemini model identifier (if configurable) | `gemini-2.5-flash` |
| `API_BASIC_USER` | Expected HTTP Basic Auth username | `admin` |
| `API_BASIC_PASS` | Expected HTTP Basic Auth password | `change-me` |

## API Contract

- **Endpoint:** `POST http://<HOST_IP>:8080/translator-service/restapi/translate`
- **Headers:**
  - `Content-Type: application/json`
  - `Authorization: Basic <Base64(username:password)>`

### Basic Authentication Credentials

The endpoint is protected with HTTP Basic Auth. Use these credentials in every client:

| Field | Value |
| :--- | :--- |
| Username | `admin` |
| Password | `change-me` |

These values come from `API_BASIC_USER` and `API_BASIC_PASS`. Change the password before any real deployment.

### Request Payload

```json
{
  "text": "Hello World?"
}
```

### Response Payload (Example)

```json
{
  "translation": " أهلا بالعالم"
}
```

## Running the Backend (WildFly)

1. Set `GEMINI_API_KEY` and your Basic Auth credentials in your environment or WildFly startup config.
2. Package `TranslatorService` into a `.war` file (e.g., `translator-service.war`).
3. Start WildFly bound to all interfaces (`-b 0.0.0.0`) so other devices on your network (like the mobile phone) can reach port `8080`:

```
standalone.bat -b 0.0.0.0
```

4. Deploy the `.war` to WildFly (`deployments/` folder or WildFly CLI/console) and verify it is deployed without errors.

## Testing & Running Every Client

> **LAN IP Note:** When testing from another device or Expo Go, replace `localhost` with your host machine's current local IPv4 address (check it with `ipconfig`), such as `http://192.168.1.4:8080/translator-service/restapi/translate`. Because DHCP can assign a new IPv4 address over time, update the client `API_URL` whenever your IP changes.

### 1. Postman

1. Create a new **POST** request to `http://localhost:8080/translator-service/restapi/translate` (or `http://<HOST_IP>:8080/translator-service/restapi/translate`).
2. Go to the **Authorization** tab → select **Basic Auth** → enter the username `admin` and the password `change-me`.
3. Go to the **Headers** tab → make sure `Content-Type` is set to `application/json`.
4. Go to the **Body** tab → select **raw** and **JSON**, then enter:

```json
{
  "text": "Hello World?"
}
```

5. Click **Send** and verify a `200 OK` response containing the Darija `translation` field (or `401 Unauthorized` if credentials are wrong or missing).

**Screenshots**

Authorization tab (Basic Auth: `admin` / `change-me`):

![Postman - Basic Auth](postman1.png)

Request body and response (`200 OK`):

![Postman - Request and Response](postman2.png)

### 2. Chrome Extension (`ChromeExtension/`)

1. Open Chrome and go to `chrome://extensions/`.
2. Enable **Developer mode** (top-right toggle).
3. Click **Load unpacked** and select the `ChromeExtension/` folder.
4. Make sure the extension points to `http://localhost:8080/translator-service/restapi/translate` (or `http://<HOST_IP>:8080/...`) with matching Basic Auth credentials.
5. Select text on any webpage (or open the extension popup), trigger the translation, and check the Darija output.

### 3. Mobile Client (`ClientMobile/` — React Native / Expo Go)

1. Check your computer's local IPv4 address with `ipconfig` and set `API_URL` in `ClientMobile`:

```javascript
const API_URL = "http://<YOUR_PC_IP>:8080/translator-service/restapi/translate";
```

2. Make sure your phone and PC are on the **same Wi-Fi network** and that port `8080` is allowed through your firewall.
3. Start the Expo server inside `ClientMobile/`:

```
cd ClientMobile
npm install
npx expo start
```

4. Scan the QR code with **Expo Go** on your phone, enter text, and test translating to Darija.

### 4. PHP Client (`ClientPHP/`)

**Option A — WampServer**

1. Copy your `ClientPHP` project into `C:\wamp64\www\DarijaTranslator` (or your WampServer `www` folder).
2. Start WampServer and wait until the tray icon turns green (Apache active).
3. Open `http://localhost/DarijaTranslator/` (or your PHP entry file path) in your browser and submit text to translate.

**Option B — PHP built-in server (quick local test)**

1. Open a terminal in `ClientPHP` and run:

```
cd ClientPHP
php -S localhost:8000
```

2. Open `http://localhost:8000` in your browser, submit the translation form, and verify the returned Darija translation.

### 5. Python Client (`ClientPython/`)

1. Make sure Python 3 and `requests` are installed:

```
pip install requests
```

2. Check that the target endpoint (`http://localhost:8080/translator-service/restapi/translate` or `http://<HOST_IP>:8080/...`) and the Basic Auth credentials in the script are correct.
3. Run the Python client from the terminal:

```
cd ClientPython
python main.py
```

(Replace `main.py` with the actual filename in `ClientPython/`, such as `client.py` or `translate.py`.)
