package com.example.karen.data.voice

import android.content.Context
import com.example.karen.domain.settings.SettingsRepository
import com.example.karen.domain.voice.SpeechModelOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

sealed interface ModelDownloadState {
    data object NotDownloaded : ModelDownloadState
    data class Downloading(val progress: Float) : ModelDownloadState
    data object Extracting : ModelDownloadState
    data object Ready : ModelDownloadState
    data class Error(val message: String) : ModelDownloadState
}

/**
 * Manages downloading, extracting, verifying, and deleting offline STT models
 * (Vosk US/IN .zip and sherpa-onnx Whisper .tar.bz2).
 */
class SpeechModelManager(
    private val context: Context,
    private val settingsRepository: SettingsRepository
) {
    private val modelsRoot: File
        get() = File(context.filesDir, "models")

    private val _states = MutableStateFlow(
        SpeechModelOption.entries.associateWith { option ->
            if (isModelReady(option)) ModelDownloadState.Ready else ModelDownloadState.NotDownloaded
        }
    )
    val states: StateFlow<Map<SpeechModelOption, ModelDownloadState>> = _states.asStateFlow()

    fun modelDir(option: SpeechModelOption): File = File(modelsRoot, option.extractedDirName)

    fun isModelReady(option: SpeechModelOption): Boolean {
        val dir = modelDir(option)
        if (!dir.exists() || !dir.isDirectory) return false
        return if (option.isWhisper) {
            findWhisperFiles(option) != null
        } else {
            File(dir, "am/final.mdl").exists()
        }
    }

    data class WhisperFiles(
        val encoder: String,
        val decoder: String,
        val tokens: String
    )

    fun findWhisperFiles(option: SpeechModelOption): WhisperFiles? {
        val dir = modelDir(option)
        if (!dir.exists()) return null
        val files = dir.listFiles().orEmpty()
        val encoder = files.firstOrNull { it.name.contains("encoder") && it.name.endsWith(".int8.onnx") }
            ?: files.firstOrNull { it.name.contains("encoder") && it.name.endsWith(".onnx") }
        val decoder = files.firstOrNull { it.name.contains("decoder") && it.name.endsWith(".int8.onnx") }
            ?: files.firstOrNull { it.name.contains("decoder") && it.name.endsWith(".onnx") }
        val tokens = files.firstOrNull { it.name.endsWith("tokens.txt") }
        return if (encoder != null && decoder != null && tokens != null) {
            WhisperFiles(encoder.absolutePath, decoder.absolutePath, tokens.absolutePath)
        } else {
            null
        }
    }

    fun refreshAll() {
        _states.value = SpeechModelOption.entries.associateWith { option ->
            if (isModelReady(option)) ModelDownloadState.Ready else ModelDownloadState.NotDownloaded
        }
    }

    suspend fun downloadAndInstall(option: SpeechModelOption): Boolean = withContext(Dispatchers.IO) {
        if (isModelReady(option)) {
            updateState(option, ModelDownloadState.Ready)
            return@withContext true
        }

        modelsRoot.mkdirs()
        val archiveFile = File(modelsRoot, option.archiveName)
        settingsRepository.setOnlineActive(true)
        try {
            updateState(option, ModelDownloadState.Downloading(0f))
            val connection = (URL(option.downloadUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
            }
            val totalBytes = connection.contentLengthLong
            BufferedInputStream(connection.inputStream).use { input ->
                FileOutputStream(archiveFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var downloaded = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val progress = if (totalBytes > 0L) {
                            (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0.5f
                        }
                        updateState(option, ModelDownloadState.Downloading(progress))
                    }
                }
            }

            updateState(option, ModelDownloadState.Extracting)
            if (option.archiveName.endsWith(".zip")) {
                unzipSafely(archiveFile, modelsRoot)
            } else if (option.archiveName.endsWith(".tar.bz2")) {
                untarBz2Safely(archiveFile, modelsRoot)
            }
            archiveFile.delete()

            val ok = isModelReady(option)
            updateState(
                option,
                if (ok) ModelDownloadState.Ready else ModelDownloadState.Error("Extracted files incomplete.")
            )
            ok
        } catch (e: Exception) {
            archiveFile.delete()
            updateState(option, ModelDownloadState.Error(e.message ?: "Download failed."))
            false
        } finally {
            settingsRepository.setOnlineActive(false)
        }
    }

    fun deleteModel(option: SpeechModelOption) {
        modelDir(option).deleteRecursively()
        updateState(option, ModelDownloadState.NotDownloaded)
    }

    private fun updateState(option: SpeechModelOption, state: ModelDownloadState) {
        _states.update { it + (option to state) }
    }

    private fun unzipSafely(zipFile: File, targetDir: File) {
        val canonicalTarget = targetDir.canonicalPath + File.separator
        ZipInputStream(BufferedInputStream(zipFile.inputStream())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val outFile = File(targetDir, entry.name)
                if (!outFile.canonicalPath.startsWith(canonicalTarget)) {
                    throw SecurityException("Blocked unsafe zip entry: ${entry.name}")
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { fos -> zis.copyTo(fos) }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }

    private fun untarBz2Safely(tarBz2File: File, targetDir: File) {
        val canonicalTarget = targetDir.canonicalPath + File.separator
        TarArchiveInputStream(
            BZip2CompressorInputStream(BufferedInputStream(FileInputStream(tarBz2File)))
        ).use { tis ->
            var entry = tis.nextEntry
            while (entry != null) {
                val outFile = File(targetDir, entry.name)
                if (!outFile.canonicalPath.startsWith(canonicalTarget)) {
                    throw SecurityException("Blocked unsafe tar entry: ${entry.name}")
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { fos -> tis.copyTo(fos) }
                }
                entry = tis.nextEntry
            }
        }
    }
}
