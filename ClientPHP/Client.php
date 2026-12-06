<?php
$url = getenv('TRANSLATOR_URL') ?: 'http://localhost:8080/translator-service/restapi/translate';
$user = getenv('API_BASIC_USER') ?: 'admin';
$pass = getenv('API_BASIC_PASS') ?: 'change-me';

$text = '';
$translation = null;
$error = null;

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $text = trim($_POST['text'] ?? '');

    if ($text === '') {
        $error = 'Text to translate is required.';
    } else {
        $payload = json_encode([
            'text' => $text,
        ]);

        $ch = curl_init($url);
        curl_setopt_array($ch, [
            CURLOPT_POST => true,
            CURLOPT_POSTFIELDS => $payload,
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_HTTPHEADER => [
                'Content-Type: application/json',
                'Accept: application/json',
            ],
            CURLOPT_USERPWD => $user . ':' . $pass,
            CURLOPT_TIMEOUT => 20,
        ]);

        $response = curl_exec($ch);
        $curlError = curl_error($ch);
        $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);

        if ($response === false) {
            $error = 'cURL error: ' . $curlError;
        } else {
            $data = json_decode($response, true);
            if ($httpCode === 200 && isset($data['translation'])) {
                $translation = $data['translation'];
            } else {
                $error = "HTTP {$httpCode}: " . ($data['translation'] ?? $response);
            }
        }
    }
}
?>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Darija Translator (PHP Client)</title>
    <style>
        body { font-family: system-ui, sans-serif; max-width: 600px; margin: 40px auto; padding: 0 16px; }
        label { display: block; margin-top: 12px; font-weight: 600; }
        textarea, button { width: 100%; margin-top: 6px; padding: 10px; font-size: 1rem; }
        .result { margin-top: 20px; padding: 14px; background: #f3f4f6; border-radius: 6px; direction: rtl; font-size: 1.2rem; }
        .error { margin-top: 20px; padding: 14px; background: #fee2e2; color: #991b1b; border-radius: 6px; }
    </style>
</head>
<body>
    <h2>Moroccan Darija Translator</h2>
    <form method="POST">
        <label for="text">Text to Translate</label>
        <textarea id="text" name="text" rows="4" required><?= htmlspecialchars($text) ?></textarea>

        <button type="submit">Translate to Darija</button>
    </form>

    <?php if ($translation !== null): ?>
        <div class="result"><?= htmlspecialchars($translation) ?></div>
    <?php endif; ?>

    <?php if ($error !== null): ?>
        <div class="error"><?= htmlspecialchars($error) ?></div>
    <?php endif; ?>
</body>
</html>