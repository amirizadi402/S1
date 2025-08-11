package com.example.sttvisualizer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.sttvisualizer.audio.AudioLevelMeter
import com.example.sttvisualizer.stt.SpeechRecognizerManager
import com.example.sttvisualizer.ui.VoiceVisualizer
import com.example.sttvisualizer.ui.theme.AppTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel by viewModels<MainViewModel> {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MainViewModel(this@MainActivity) as T
            }
        }
    }

    private val micPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            viewModel.onPermissionResult(granted)
            if (granted) viewModel.start()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.onPermissionResult(granted)

        setContent {
            AppTheme {
                AppScreen(
                    viewModel = viewModel,
                    onRequestPermission = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.stop()
    }
}

class MainViewModel(private val activity: ComponentActivity) : ViewModel() {
    private val speechManager = SpeechRecognizerManager(activity, viewModelScope)

    private val _hasPermission = MutableStateFlow(false)
    val hasPermission: StateFlow<Boolean> = _hasPermission

    val decibels: StateFlow<Float> = speechManager.rmsDb
    val transcript: StateFlow<String> = speechManager.transcript
    val isListening: StateFlow<Boolean> = speechManager.isListening

    fun onPermissionResult(granted: Boolean) {
        _hasPermission.value = granted
    }

    fun start() {
        if (!_hasPermission.value) return
        speechManager.startListening()
    }

    fun stop() {
        speechManager.stopListening()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScreen(viewModel: MainViewModel, onRequestPermission: () -> Unit) {
    val hasPermission by viewModel.hasPermission.collectAsState(false)
    val decibels by viewModel.decibels.collectAsState(0f)
    val transcript by viewModel.transcript.collectAsState("")
    val isListening by viewModel.isListening.collectAsState(false)

    Scaffold(
        topBar = { TopAppBar(title = { Text("Speech-to-Text Visualizer") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            VoiceVisualizer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                decibels = decibels,
                barsCount = 40
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = if (transcript.isBlank()) "Start speaking to see transcription..." else transcript,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(24.dp))
            Button(onClick = {
                if (!hasPermission) onRequestPermission() else if (!isListening) viewModel.start() else viewModel.stop()
            }) {
                Text(
                    when {
                        !hasPermission -> "Grant Microphone Permission"
                        !isListening -> "Start"
                        else -> "Stop"
                    }
                )
            }
        }
    }
}