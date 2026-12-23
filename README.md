# Linda — Asistente Personal 3D para Android (V1)

Proyecto Android real en **Kotlin + Jetpack Compose** con la identidad visual 3D de **Linda**, Guía de Usuario interactiva, voz en español, memoria local cifrada y conexión directa con **Google AI Studio (Gemini API)**.

## Qué incluye esta V1
- **Guía de Usuario 3D (`OnboardingScreen`)** con Linda guiándote paso a paso.
- **Pantalla Principal (`MainScreen`)** con los 5 estados 3D animados (`idle`, `listening`, `thinking`, `speaking`, `happy`).
- **Voz en español** (`SpeechRecognizer` + `TextToSpeech` ajustado a `1.05x`).
- **8 acciones reales en Android (*Function Calling*):** abrir apps, alarmas, temporizadores, linterna, estado del dispositivo, guardar/recordar memoria y notas rápidas.
- **Personalidad final:** trata al usuario como *Señor Moreno* y nunca le da la razón si no la tiene.
- **Seguridad:** la API Key de Google AI Studio se guarda cifrada dentro del teléfono (nunca en el código).

## Cómo compilar el APK sin PC (3 pasos)
1. Sube esta carpeta a un repositorio privado en **GitHub** (`main`).
2. Ve a la pestaña **Actions** → selecciona **Compilar Linda APK** → pulsa **Run workflow**.
3. Al terminar, descarga **Linda-Android-v1-APK**, instálalo en tu teléfono y pega tu **API Key de Google AI Studio** en el ícono de ajustes dentro de la app.
