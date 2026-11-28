package com.example.karen.ui.voice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.karen.data.voice.ModelDownloadState
import com.example.karen.domain.voice.SpeechModelOption
import org.koin.androidx.compose.koinViewModel

@Composable
fun VoiceScreen(
    modifier: Modifier = Modifier,
    viewModel: VoiceViewModel = koinViewModel()
) {
    val modelStates by viewModel.modelStates.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val voices by viewModel.availableVoices.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Voice & Speech", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Choose an offline speech model (loaded only while recording) and configure TTS.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(SpeechModelOption.entries, key = { it.id }) { option ->
            val dlState = modelStates[option] ?: ModelDownloadState.NotDownloaded
            val isSelected = settings.selectedSttModel == option
            SpeechModelCard(
                option = option,
                state = dlState,
                isSelected = isSelected,
                onSelect = { viewModel.selectModel(option) },
                onDownload = { viewModel.downloadModel(option) },
                onDelete = { viewModel.deleteModel(option) }
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Speak Replies (Offline TTS)", style = MaterialTheme.typography.titleMedium)
                        Switch(checked = settings.ttsEnabled, onCheckedChange = viewModel::setTtsEnabled)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Speed: ${"%.2f".format(settings.ttsSpeed)}x")
                    Slider(
                        value = settings.ttsSpeed,
                        onValueChange = viewModel::setTtsSpeed,
                        valueRange = 0.5f..2.0f
                    )
                    Text("Pitch: ${"%.2f".format(settings.ttsPitch)}x")
                    Slider(
                        value = settings.ttsPitch,
                        onValueChange = viewModel::setTtsPitch,
                        valueRange = 0.5f..2.0f
                    )
                    Button(onClick = viewModel::testSpeech) {
                        Text("Test Voice")
                    }
                }
            }
        }

        if (voices.isNotEmpty()) {
            item {
                Text("Offline System Voices (${voices.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(voices.take(15), key = { it.name }) { voice ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = settings.ttsVoiceName == voice.name,
                        onClick = { viewModel.selectVoice(voice.name) }
                    )
                    Column {
                        Text(voice.name, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            voice.locale,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeechModelCard(
    option: SpeechModelOption,
    state: ModelDownloadState,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDownload: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = isSelected, onClick = onSelect)
                Column(modifier = Modifier.weight(1f)) {
                    Text(option.displayName, style = MaterialTheme.typography.titleSmall)
                    Text(
                        "~${option.approxSizeMb} MB • ${option.license}" +
                            if (option.isWhisper) " • Push-to-talk only" else " • Streaming + Grammar",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            when (state) {
                ModelDownloadState.NotDownloaded -> {
                    Button(onClick = onDownload) {
                        Text("Download")
                    }
                }
                is ModelDownloadState.Downloading -> {
                    LinearProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Downloading... ${(state.progress * 100).toInt()}%")
                }
                ModelDownloadState.Extracting -> {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Extracting model files...")
                }
                ModelDownloadState.Ready -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ready (On-Device)", color = MaterialTheme.colorScheme.primary)
                        OutlinedButton(onClick = onDelete) {
                            Text("Delete")
                        }
                    }
                }
                is ModelDownloadState.Error -> {
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(onClick = onDownload) {
                        Text("Retry Download")
                    }
                }
            }
        }
    }
}
