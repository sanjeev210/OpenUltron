# Ultron for Android

Native Kotlin Android voice assistant.

## Requirements
- Android SDK platform 35
- JDK 17
- Android Gradle Plugin 8.7.3
- Gradle 8.9 (checked-in Gradle Wrapper)
- Minimum Android version: API 26 (Android 8.0)

## Build and test
From this directory:
```sh
./gradlew assembleDebug
./gradlew testDebugUnitTest
```
The GitHub Actions workflow runs both tasks for every pull request targeting `main`.

## Implemented in P2
- Android SpeechRecognizer adapter with partial/final results and on-device preference where supported.
- OpenAI-compatible Server-Sent Events chat streaming through a reused OkHttp client.
- Sentence-chunked Android TextToSpeech playback.
- Provider API key encryption using Android Keystore AES-GCM.
- Sentence chunker unit tests.

## Provider configuration
Default provider metadata targets NVIDIA NIM. Configure the key with `ProviderConfigStore.save(endpoint, model, apiKey)`; the API key is encrypted in app-private preferences with an Android Keystore AES-GCM key. An in-app provider settings screen is scheduled for the UI/settings phase. OpenRouter can be selected using its HTTPS chat-completions endpoint and model through the same store.

## Recognition and latency
Android SpeechRecognizer owns its microphone input. It prefers on-device recognition when the device supports it; otherwise the installed recognition service may use a network. This is not guaranteed offline on every device. LLM output is consumed incrementally and complete sentences are sent to Android TTS. End-to-first-audio latency depends on device, recognition provider, network and model; measure on target hardware before treating the sub-second goal as achieved.

Wake-word detection, VAD, instant commands, voice identification and Orb UI remain in their assigned phases.

## Secrets
Never commit API keys, signing keys or credentials. Do not put secrets in Gradle files, BuildConfig, logs or repository documentation.
