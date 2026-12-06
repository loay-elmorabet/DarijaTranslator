import os
import requests


URL = os.getenv("TRANSLATOR_URL", "http://localhost:8080/translator-service/restapi/translate")
USER = os.getenv("API_BASIC_USER", "admin")
PASS = os.getenv("API_BASIC_PASS", "change-me")

payload = {
    "text": "I am happy to live in Fes",
}

try:
    response = requests.post(
        URL,
        json=payload,
        auth=(USER, PASS),
        timeout=20,
    )
    print("Status:", response.status_code)
    print("Response body:", response.text)
    response.raise_for_status()
    data = response.json()
    print("Translation:", data.get("translation", data))
except requests.RequestException as exc:
    print("Request failed:", exc)