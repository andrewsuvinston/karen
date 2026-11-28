package com.example.karen.ui.accuracy

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.karen.domain.voice.SpeechModelOption
import org.koin.androidx.compose.koinViewModel

@Composable
fun AccuracyTestScreen(
    modifier: Modifier = Modifier,
    viewModel: AccuracyTestViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val phrase = viewModel.phrases[state.currentIndex]
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.toggleRecordPhrase(granted)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Speech Accuracy Test (30 Phrases)", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Audio stays in RAM only during each recording and is discarded immediately.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpeechModelOption.entries.take(2).forEach { option ->
                    FilterChip(
                        selected = state.selectedModel == option,
                        onClick = { viewModel.selectModel(option) },
                        label = { Text(if (option == SpeechModelOption.VOSK_EN_US) "Vosk US" else "Vosk IN") }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpeechModelOption.entries.drop(2).forEach { option ->
                    FilterChip(
                        selected = state.selectedModel == option,
                        onClick = { viewModel.selectModel(option) },
                        label = { Text(if (option == SpeechModelOption.WHISPER_TINY_EN) "Whisper Tiny" else "Whisper Base") }
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Phrase ${phrase.index} / ${viewModel.phrases.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "\"${phrase.reference}\"",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (phrase.expectedSkillName != null) {
                        Text(
                            "Expected skill: ${phrase.expectedSkillName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = viewModel::previousPhrase) { Text("Prev") }
                        Button(
                            enabled = state.isModelReady,
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    viewModel.toggleRecordPhrase(true)
                                } else {
                                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        ) {
                            Text(if (state.isListening) "Stop" else "Record")
                        }
                        OutlinedButton(onClick = viewModel::nextPhrase) { Text("Next") }
                    }
                    if (!state.isModelReady) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Download ${state.selectedModel.displayName} on the Voice screen first.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (state.partialText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Live: ${state.partialText}", color = MaterialTheme.colorScheme.primary)
                    }
                    state.statusMessage?.let {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        if (state.summaries.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Results Per Model", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(onClick = {
                        clipboard.setText(AnnotatedString(viewModel.buildMarkdownReport()))
                    }) {
                        Text("Copy Markdown")
                    }
                }
            }
            items(state.summaries.values.toList(), key = { it.model.id }) { summary ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(summary.model.displayName, style = MaterialTheme.typography.titleSmall)
                        Text("Recorded: ${summary.count} / 30 phrases")
                        Text("Avg WER: ${"%.1f".format(summary.avgWerPercent)}%")
                        Text("Command Success Rate: ${"%.1f".format(summary.commandSuccessPercent)}%")
                        Text("Avg Load: ${summary.avgLoadMs} ms | Avg Transcribe: ${summary.avgTranscribeMs} ms")
                    }
                }
            }
        }
    }
}
