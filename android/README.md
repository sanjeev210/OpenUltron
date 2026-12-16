# Ultron for Android

Native Kotlin Android application foundation for the Ultron voice assistant.

## Requirements

- Android SDK platform 35
- JDK 17
- Android Gradle Plugin 8.7.3
- Gradle 8.9 (provided by the checked-in Gradle Wrapper)
- Minimum Android version: API 26 (Android 8.0)

## Build and test

From this directory:

```sh
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

The GitHub Actions workflow at `.github/workflows/android.yml` runs both tasks for every pull request targeting `main`.

## Phase 1 scope

- Native Android application skeleton.
- Runtime microphone permission flow.
- Foreground microphone service with a persistent notification.
- Mono 16 kHz PCM16 microphone capture in 20 ms frames.
- Swappable contracts for WakeWord, Vad, Stt, Llm and Tts.
- Unit tests for PCM frame and buffer configuration.

Wake-word detection, VAD, speech recognition, network LLM streaming, speech synthesis, instant commands, voice identification and Orb UI are deferred to their assigned phases.

## Local configuration and secrets

Do not commit API keys, signing keys or credentials. Android SDK paths belong in the ignored `local.properties` file. Later phases will use encrypted on-device storage for provider credentials; no secrets are needed for Phase 1.
