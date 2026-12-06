const API_URL = "http://localhost:8080/translator-service/restapi/translate";
const BASIC_USER = "admin";
const BASIC_PASS = "change-me";

const inputEl = document.getElementById("inputText");
const btnEl = document.getElementById("translateBtn");
const listenBtn = document.getElementById("listenBtn");
const statusEl = document.getElementById("status");
const resultEl = document.getElementById("result");

function findArabicVoice() {
  const voices = speechSynthesis.getVoices();
  return (
    voices.find((v) => v.lang.toLowerCase() === "ar-sa") ||
    voices.find((v) => v.lang.toLowerCase().startsWith("ar")) ||
    null
  );
}

function speakDarija(text) {
  if (!("speechSynthesis" in window)) return;
  const cleanText = (text || "").trim();
  if (!cleanText) return;

  speechSynthesis.cancel();
  const utterance = new SpeechSynthesisUtterance(cleanText);
  utterance.lang = "ar-SA";
  const voice = findArabicVoice();
  if (voice) utterance.voice = voice;
  speechSynthesis.speak(utterance);
}

if ("speechSynthesis" in window) {
  speechSynthesis.onvoiceschanged = () => {
    findArabicVoice();
  };
}

async function translateText(text) {
  const cleaned = text.trim();
  if (!cleaned) return;

  btnEl.disabled = true;
  btnEl.textContent = "Translating...";
  statusEl.innerHTML = "";
  resultEl.style.display = "none";

  try {
    const authHeader = "Basic " + btoa(`${BASIC_USER}:${BASIC_PASS}`);
    const response = await fetch(API_URL, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Accept: "application/json",
        Authorization: authHeader,
      },
      body: JSON.stringify({
        text: cleaned,
      }),
    });

    const data = await response.json();
    if (!response.ok) {
      throw new Error(data.translation || `HTTP ${response.status}`);
    }

    resultEl.textContent = data.translation;
    resultEl.style.display = "block";
  } catch (err) {
    statusEl.innerHTML = `<div class="error">${err.message}</div>`;
  } finally {
    btnEl.disabled = false;
    btnEl.textContent = "Translate to Darija";
  }
}

chrome.storage.session.get(["selectedText"], ({ selectedText }) => {
  if (selectedText) {
    inputEl.value = selectedText;
    translateText(selectedText);
  }
});

chrome.storage.onChanged.addListener((changes, area) => {
  if (area === "session" && changes.selectedText?.newValue) {
    inputEl.value = changes.selectedText.newValue;
    translateText(changes.selectedText.newValue);
  }
});

btnEl.addEventListener("click", () => translateText(inputEl.value));

listenBtn?.addEventListener("click", () => {
  speakDarija(resultEl.textContent);
});
