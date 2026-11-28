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
