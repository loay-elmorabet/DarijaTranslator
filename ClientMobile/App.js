import React, { useState } from "react";
import {
  StyleSheet,
  Text,
  TextInput,
  Pressable,
  View,
  ScrollView,
  ActivityIndicator,
} from "react-native";

const API_URL = "http://192.168.1.7:8080/translator-service/restapi/translate";
const BASIC_USER = "admin";
const BASIC_PASS = "change-me";

function encodeBasicAuth(user, pass) {
  const bytes = new TextEncoder().encode(`${user}:${pass}`);
  let binary = "";
  for (let i = 0; i < bytes.length; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  return `Basic ${btoa(binary)}`;
}

export default function App() {
  const [text, setText] = useState("");
  const [translation, setTranslation] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  async function handleTranslate() {
    const cleaned = text.trim();
    if (!cleaned || loading) return;

    setLoading(true);
    setError("");
    setTranslation("");

    try {
      const response = await fetch(API_URL, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Accept: "application/json",
          Authorization: encodeBasicAuth(BASIC_USER, BASIC_PASS),
        },
        body: JSON.stringify({
          text: cleaned,
        }),
      });

      const data = await response.json();
      if (!response.ok) {
        throw new Error(data.translation || `HTTP ${response.status}`);
      }

      setTranslation(data.translation || "");
    } catch (err) {
      setError(err.message || "Network request failed");
    } finally {
      setLoading(false);
    }
  }

  return (
    <ScrollView
      contentContainerStyle={styles.container}
      keyboardShouldPersistTaps="handled"
    >
      <Text style={styles.title}>Moroccan Darija Translator</Text>

      <Text style={styles.label}>Text to Translate</Text>
      <TextInput
        style={styles.input}
        multiline
        numberOfLines={4}
        placeholder="Type text here..."
        value={text}
        onChangeText={setText}
      />

      <Pressable
        style={[styles.button, loading && styles.buttonDisabled]}
        onPress={handleTranslate}
        disabled={loading}
      >
        {loading ? (
          <ActivityIndicator color="#ffffff" />
        ) : (
          <Text style={styles.buttonText}>Translate to Darija</Text>
        )}
      </Pressable>

      {error ? (
        <View style={styles.errorBox}>
          <Text style={styles.errorText}>{error}</Text>
        </View>
      ) : null}

      {translation ? (
        <View style={styles.resultBox}>
          <Text style={styles.resultText}>{translation}</Text>
        </View>
      ) : null}
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: {
    flexGrow: 1,
    padding: 20,
    paddingTop: 60,
    backgroundColor: "#ffffff",
  },
  title: {
    fontSize: 22,
    fontWeight: "700",
    marginBottom: 16,
    color: "#111827",
  },
  label: {
    fontSize: 14,
    fontWeight: "600",
    marginTop: 12,
    marginBottom: 6,
    color: "#374151",
  },
  input: {
    borderWidth: 1,
    borderColor: "#d1d5db",
    borderRadius: 8,
    padding: 12,
    fontSize: 16,
    minHeight: 110,
    textAlignVertical: "top",
    color: "#111827",
  },
  button: {
    marginTop: 16,
    backgroundColor: "#111827",
    paddingVertical: 14,
    borderRadius: 8,
    alignItems: "center",
  },
  buttonDisabled: {
    opacity: 0.6,
  },
  buttonText: {
    color: "#ffffff",
    fontSize: 16,
    fontWeight: "600",
  },
  resultBox: {
    marginTop: 20,
    padding: 16,
    backgroundColor: "#f3f4f6",
    borderRadius: 8,
  },
  resultText: {
    fontSize: 18,
    lineHeight: 28,
    writingDirection: "rtl",
    textAlign: "right",
    color: "#111827",
  },
  errorBox: {
    marginTop: 16,
    padding: 12,
    backgroundColor: "#fee2e2",
    borderRadius: 8,
  },
  errorText: {
    color: "#991b1b",
    fontSize: 14,
  },
});
