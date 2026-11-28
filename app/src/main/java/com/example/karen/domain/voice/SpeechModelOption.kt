package com.example.karen.domain.voice

enum class SpeechModelOption(
    val id: String,
    val displayName: String,
    val archiveName: String,
    val extractedDirName: String,
    val downloadUrl: String,
    val approxSizeMb: Int,
    val license: String,
    val isWhisper: Boolean
) {
    VOSK_EN_US(
        id = "vosk_en_us",
        displayName = "Vosk Small US English (0.15)",
        archiveName = "vosk-model-small-en-us-0.15.zip",
        extractedDirName = "vosk-model-small-en-us-0.15",
        downloadUrl = "https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip",
        approxSizeMb = 40,
        license = "Apache-2.0",
        isWhisper = false
    ),
    VOSK_EN_IN(
        id = "vosk_en_in",
        displayName = "Vosk Small Indian English (0.4)",
        archiveName = "vosk-model-small-en-in-0.4.zip",
        extractedDirName = "vosk-model-small-en-in-0.4",
        downloadUrl = "https://alphacephei.com/vosk/models/vosk-model-small-en-in-0.4.zip",
        approxSizeMb = 36,
        license = "Apache-2.0",
        isWhisper = false
    ),
    WHISPER_TINY_EN(
        id = "whisper_tiny_en",
        displayName = "Whisper Tiny EN (int8 Accurate Mode)",
        archiveName = "sherpa-onnx-whisper-tiny.en.tar.bz2",
        extractedDirName = "sherpa-onnx-whisper-tiny.en",
        downloadUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-whisper-tiny.en.tar.bz2",
        approxSizeMb = 113,
        license = "MIT",
        isWhisper = true
    ),
    WHISPER_BASE_EN(
        id = "whisper_base_en",
        displayName = "Whisper Base EN (int8 Accurate Mode)",
        archiveName = "sherpa-onnx-whisper-base.en.tar.bz2",
        extractedDirName = "sherpa-onnx-whisper-base.en",
        downloadUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-whisper-base.en.tar.bz2",
        approxSizeMb = 199,
        license = "MIT",
        isWhisper = true
    )
}
