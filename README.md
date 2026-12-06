\# Darija Translation System



Full-stack translation system built with a \*\*Jakarta EE / JAX-RS\*\* backend deployed on \*\*WildFly\*\*, powered by the \*\*Google Gemini API\*\* with automatic source-language detection, and consumed by four client applications.



\## Repository Structure



\- `TranslatorService/` — Jakarta REST API (`RestAPI`, `TranslatorResource`), DTOs (`TranslateRequest`, `TranslateResponse`), `GeminiService`, `BasicAuthFilter`, and `CorsFilter`.

\- `ChromeExtension/` — Manifest V3 browser extension for translating selected page text.

\- `ClientMobile/` — React Native mobile application.

\- `ClientPHP/` — Web form client using PHP cURL.

\- `ClientPython/` — CLI/script client using Python `requests`.



\## System Architecture \& Network Flow



\- \*\*Client → Server:\*\* `HTTP / 8080` (`POST /translator-service/restapi/translate`) with HTTP Basic Authentication.

\- \*\*Server → LLM:\*\* `HTTPS / 443` from `GeminiService` to the Google Gemini API.



\## API Contract



\- \*\*Endpoint:\*\* `POST /translator-service/restapi/translate`

\- \*\*Headers:\*\* `Content-Type: application/json`, `Authorization: Basic <credentials>`

\- \*\*Request Payload:\*\*

&#x20; ```json

&#x20; {

&#x20;   "text": "Hello, how are you?"

&#x20; }

