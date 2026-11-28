# Dependencies

All dependencies are open-source and verified against official documentation or Maven Central. No Google Gemini, paid APIs, analytics, or tracking SDKs are included.

| Library / Artifact | Version | License | Source |
|---|---|---|---|
| Android Gradle Plugin (`com.android.application`) | `9.5.3` | Apache-2.0 | https://developer.android.com/build/releases/gradle-plugin |
| Kotlin (`org.jetbrains.kotlin.plugin.compose`) | `2.2.10` | Apache-2.0 | https://kotlinlang.org/docs/releases.html |
| `androidx.core:core-ktx` | `1.19.1` | Apache-2.0 | https://developer.android.com/jetpack/androidx/releases/core |
| `androidx.lifecycle:lifecycle-runtime-ktx` / `viewmodel-compose` | `2.11.0` | Apache-2.0 | https://developer.android.com/jetpack/androidx/releases/lifecycle |
| `androidx.activity:activity-compose` | `1.13.0` | Apache-2.0 | https://developer.android.com/jetpack/androidx/releases/activity |
| `androidx.compose:compose-bom` (+ UI, Material 3, Material Icons Extended) | `2026.02.01` | Apache-2.0 | https://developer.android.com/jetpack/compose/bom |
| `androidx.navigation:navigation-compose` | `2.10.2` | Apache-2.0 | https://developer.android.com/jetpack/androidx/releases/navigation |
| `io.insert-koin:koin-bom` (+ `koin-androidx-compose`, `koin-test-junit4`) | `4.2.2` | Apache-2.0 | https://insert-koin.io/ |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` / `test` | `1.10.2` | Apache-2.0 | https://github.com/Kotlin/kotlinx.coroutines |
| `junit:junit` | `4.13.2` | EPL-1.0 | https://junit.org/junit4/ |
| `androidx.test.ext:junit` | `1.3.0` | Apache-2.0 | https://developer.android.com/jetpack/androidx/releases/test |
| `androidx.test.espresso:espresso-core` | `3.7.0` | Apache-2.0 | https://developer.android.com/jetpack/androidx/releases/test |
| `com.alphacephei:vosk-android` | `0.3.75` | Apache-2.0 | https://central.sonatype.com/artifact/com.alphacephei/vosk-android |
| `com.k2fsa.sherpa:onnx` (`sherpa-onnx-2.0.3.aar`) | `2.0.3` | Apache-2.0 | https://github.com/k2-fsa/sherpa-onnx/releases/tag/v2.0.3 |
| `org.apache.commons:commons-compress` | `1.28.0` | Apache-2.0 | https://commons.apache.org/proper/commons-compress/ |

## Models (Phase 3 & 3b)

| Model | Version | License | Source |
|---|---|---|---|
| `vosk-model-small-en-us` | `0.15` | Apache-2.0 | https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip |
| `vosk-model-small-en-in` (Indian English) | `0.4` | Apache-2.0 | https://alphacephei.com/vosk/models/vosk-model-small-en-in-0.4.zip |
| `sherpa-onnx-whisper-tiny.en` (int8, optional Accurate Mode) | `asr-models` | MIT (Whisper) | https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-whisper-tiny.en.tar.bz2 |
| `sherpa-onnx-whisper-base.en` (int8, optional Accurate Mode) | `asr-models` | MIT (Whisper) | https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-whisper-base.en.tar.bz2 |
