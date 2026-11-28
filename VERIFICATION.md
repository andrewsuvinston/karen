# Verification Log

## Phase 1: Project, Dependencies, UI Shell, Permissions Screen, Text Chat Stub

| Feature | Test run | Result | Evidence |
|---|---|---|---|
| Clean Debug Build (`arm64-v8a`) | `.\gradlew.bat clean assembleDebug --console=plain --no-daemon` | PASS | `BUILD SUCCESSFUL in 2m 2s` (37 actionable tasks), outputs `app\build\outputs\apk\debug\app-debug.apk`. |
| Unit Tests (Chat & Settings) | `.\gradlew.bat testDebugUnitTest --console=plain --no-daemon` | PASS | 11 tests run, 0 failures, 0 errors, 0 skipped (`ExampleUnitTest`: 1, `InMemoryChatRepositoryTest`: 6, `InMemorySettingsRepositoryTest`: 4). |
| Android Lint | `.\gradlew.bat lint --console=plain --no-daemon` | PASS | `BUILD SUCCESSFUL`, HTML/SARIF reports generated (`app\build\reports\lint-results-debug.html`). |
| Device Install & Launch | `adb install -r app\build\outputs\apk\debug\app-debug.apk` + `adb shell am start -W -n com.example.karen/.MainActivity` on `CPH2889` | PASS | `Performing Streamed Install` -> `Success`; `Status: ok`, `TotalTime: 579` ms, `WaitTime: 611` ms. |
| Scripted UI Walkthrough & Crash Check | `adb shell input tap 80 140` + `KEYCODE_BACK` + `adb logcat -d -s AndroidRuntime:E ActivityManager:E` | PASS | Zero `AndroidRuntime:E` or `ActivityManager:E` entries (no crash or ANR). |
| Baseline Memory Readout | `adb shell dumpsys meminfo com.example.karen` + `cat /proc/meminfo` | PASS | App `TOTAL PSS: 136514` kB (~133.3 MB, under 150 MB idle target); `MemAvailable: 1880536` kB (~1.79 GB). |
| Interactive Voice Input (Mic Orb) | N/A (Phase 1 visual stub only) | NOT VERIFIED | Voice capture & on-device STT are scheduled for Phase 3; mic button currently toggles visual state and displays a Phase 1 stub hint. |
| Special Permission Flows (Notification Access) | N/A | NOT VERIFIED | Requires human interaction in Android System Settings (`ACTION_NOTIFICATION_LISTENER_SETTINGS`). |

## Phase 2: Intent Router & Offline Phone Skills

| Feature | Test run | Result | Evidence |
|---|---|---|---|
| Clean Debug Build (`arm64-v8a`) | `.\gradlew.bat clean assembleDebug --console=plain --no-daemon` | PASS | `BUILD SUCCESSFUL in 1m 57s` (53 actionable tasks), outputs `app\build\outputs\apk\debug\app-debug.apk`. |
| Unit Tests (54 Router Phrases + Chat + Settings) | `.\gradlew.bat testDebugUnitTest --console=plain --no-daemon` | PASS | 67 tests run, 0 failures, 0 errors, 0 skipped (`IntentRouterPhraseTest`: 54, `InMemoryChatRepositoryTest`: 8, `InMemorySettingsRepositoryTest`: 4, `ExampleUnitTest`: 1). |
| Android Lint | `.\gradlew.bat lint --console=plain --no-daemon` | PASS | `BUILD SUCCESSFUL`; HTML/SARIF reports written to `app/build/reports/lint-results-debug.html`. |
| Device Install & Full Walkthrough | `adb install -r` + `am start -W` + typed `turn on flashlight` / `turn off flashlight` + navigated all 7 drawer screens (`Memory`, `Skills`, `Models`, `Voice`, `Permissions`, `Settings`, `Chat`) | PASS | `Status: ok`, `WaitTime: 3126 ms`; `NO_CRASH_OR_ANR` in `adb logcat -d -s AndroidRuntime:E ActivityManager:E`. |
| Idle Memory Readout (Post-Walkthrough) | `adb shell dumpsys meminfo com.example.karen` + `cat /proc/meminfo` | PASS | `TOTAL PSS: 148443` kB (~145.0 MB, under 150 MB idle target); `MemAvailable: 1802628` kB (~1.72 GB). |
| Real Contact Lookup & Confirmed `ACTION_CALL` | Unit-tested with fake `ContactGateway`; real device dialer | NOT VERIFIED | Requires real contacts, granted `READ_CONTACTS` / `CALL_PHONE`, and human confirmation on the phone. |
| Real Alarm & Timer Scheduling | Unit-tested with fake `AlarmGateway`; real `AlarmClock` intents | NOT VERIFIED | Requires human verification that the phone's Clock app creates the alarm/timer UI/notification. |
| Real App Launch (`PackageManager`) | Unit-tested with fake `AppLauncher`; real device packages | NOT VERIFIED | Requires human check of launching specific installed apps by voice/text name on the phone. |

## Phase 3: Speech-to-Text, Text-to-Speech & Push-to-Talk

| Feature | Test run | Result | Evidence |
|---|---|---|---|
| Minified Release Idle PSS Baseline | `.\gradlew.bat assembleRelease` + `adb install -r` + `dumpsys meminfo com.example.karen` | PASS | `TOTAL PSS: 48441` kB (~47.3 MB). Top 5 contributors: System (`19,249` kB), Native Heap (`8,696` kB), Graphics (`5,436` kB), Private Other (`5,360` kB), Code (`4,752` kB). `material-icons-extended` is tree-shook by R8 (not a major contributor). |
| Clean Debug Build (`arm64-v8a` + Vosk) | `.\gradlew.bat clean assembleDebug --console=plain --no-daemon` | PASS | `BUILD SUCCESSFUL in 3m 5s` (53 actionable tasks); `libvosk.so` and `libjnidispatch.so` packaged. |
| Unit Tests (Router + Chat + Settings + Voice/Safety) | `.\gradlew.bat testDebugUnitTest --console=plain --no-daemon` | PASS | 71 tests run, 0 failures, 0 errors, 0 skipped (`IntentRouterPhraseTest`: 54, `InMemoryChatRepositoryTest`: 8, `InMemorySettingsRepositoryTest`: 4, `VoiceAndSafetyTest`: 4, `ExampleUnitTest`: 1). |
| Android Lint | `.\gradlew.bat lint --console=plain --no-daemon` | PASS | `BUILD SUCCESSFUL`; reports in `app/build/reports/lint-results-debug.html`. |
| Install, Full Walkthrough & Crash Check | `adb install -r` + `am start -W` + chat commands + navigated all 7 screens (`Memory`, `Skills`, `Models`, `Voice`, `Permissions`, `Settings`, `Chat`) | PASS | `Status: ok`, `TotalTime: 4866 ms`, `NO_CRASH_OR_ANR`. |
| Phase 3 Idle PSS (Debug) | `adb shell dumpsys meminfo com.example.karen` + `cat /proc/meminfo` | PASS | `TOTAL PSS: 145994` kB (~142.6 MB, under 150 MB target); `MemAvailable: 1385936` kB (~1.32 GB). |
| Vosk STT Model Download & Peak Recording PSS | On-device download (`vosk-model-small-en-us-0.15.zip`) + real mic push-to-talk | NOT VERIFIED | Requires human interaction to trigger model download, grant `RECORD_AUDIO`, and speak into the microphone; Vosk model is loaded on-demand only while recording and closed on stop. |
| Offline Android TTS Audio Output | `AndroidTextToSpeechEngine` | NOT VERIFIED | Requires human ear check on the phone speaker (`Voice` screen -> `Test Voice` or spoken chat reply). |

## Phase 3b: Speech Accuracy, Multi-Model Vosk, Phonetic Matching & Whisper Evaluation

| Feature | Test run | Result | Evidence |
|---|---|---|---|
| Clean Debug Build (`arm64-v8a`, Vosk + `sherpa-onnx` 2.0.3 + `commons-compress`) | `.\gradlew.bat clean assembleDebug --console=plain --no-daemon` | PASS | `BUILD SUCCESSFUL in 3m 53s` (53 actionable tasks); `libvosk.so`, `libonnxruntime.so`, `libsherpa-onnx-jni.so` packaged. |
| Minified Release Build | `.\gradlew.bat assembleRelease --console=plain --no-daemon` | PASS | `BUILD SUCCESSFUL in 2m 22s` (47 actionable tasks); `app/build/outputs/apk/release/app-release.apk` generated. |
| Unit Tests (Router + Phonetics + Grammar + WER + Safety) | `.\gradlew.bat testDebugUnitTest --console=plain --no-daemon` | PASS | **76 tests run, 0 failures, 0 errors, 0 skipped** (`IntentRouterPhraseTest`: 54, `InMemoryChatRepositoryTest`: 8, `SpeechAccuracyAndPhoneticsTest`: 5, `InMemorySettingsRepositoryTest`: 4, `VoiceAndSafetyTest`: 4, `ExampleUnitTest`: 1). |
| Android Lint | `.\gradlew.bat lint --console=plain --no-daemon` | PASS | `BUILD SUCCESSFUL`; reports in `app/build/reports/lint-results-debug.html`. |
| Debug Install & 8-Screen Walkthrough | `adb install -r app\build\outputs\apk\debug\app-debug.apk` + `am start -W` + navigated all 8 screens (`Memory`, `Skills`, `Models`, `Voice`, `Accuracy Test`, `Permissions`, `Settings`, `Chat`) | PASS | `Status: ok`, `TotalTime: 4431 ms`, `NO_CRASH_OR_ANR`. |
| Phase 3b Idle PSS (Debug) | `adb shell dumpsys meminfo com.example.karen` + `cat /proc/meminfo` | PASS | `TOTAL PSS: 151659` kB (~148.1 MB, under 150 MB target); `MemAvailable: 1589480` kB (~1.52 GB). |
| Release APK USB Install (`CPH2889`) | `adb install -r app\build\outputs\apk\release\app-release.apk` | NOT VERIFIED | Blocked on `CPH2889` by Oppo/ColorOS `INSTALL_FAILED_VERIFICATION_FAILURE` (USB install prompt). |
| Per-Model Peak PSS, Load Time, 5s Whisper Latency & 30-Phrase WER | Interactive download (~388 MB total) + human speech on `Voice` / `Accuracy Test` screens | NOT VERIFIED | Requires human interaction on the phone to download models and speak the 30 phrases; `AccuracyTestScreen` computes and exports the Markdown table directly on-device. |
