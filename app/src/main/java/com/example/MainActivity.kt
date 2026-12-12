package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.DeckId
import com.example.ui.MixerScreen
import com.example.ui.theme.SoundBoxTheme
import com.example.viewmodel.MixerViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val mixerViewModel: MixerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            SoundBoxTheme {
                val uiState by mixerViewModel.uiState.collectAsStateWithLifecycle()
                val lifecycleOwner = LocalLifecycleOwner.current
                var hasPromptedStartupPermissions by rememberSaveable { mutableStateOf(false) }
                var pendingAudioPickDeck by remember { mutableStateOf(DeckId.A) }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) {
                    val hasAudio = hasAudioReadPermission()
                    val hasRecord = hasRecordAudioPermission()
                    mixerViewModel.onPermissionsUpdated(hasAudio, hasRecord)
                    if (!hasAudio) {
                        mixerViewModel.setPermissionDialogVisible(true)
                    }
                }

                val htmlScreenPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri: Uri? ->
                    if (uri != null) {
                        mixerViewModel.addScreenFromUri(uri)
                    }
                }

                val audioFilePickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri: Uri? ->
                    if (uri != null) {
                        mixerViewModel.importPickedAudioFile(pendingAudioPickDeck, uri)
                    }
                }

                // Sync permission grants whenever returning from system dialogs or Settings
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            mixerViewModel.onPermissionsUpdated(
                                hasAudio = hasAudioReadPermission(),
                                hasRecord = hasRecordAudioPermission()
                            )
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                // Stagger immersive bar transition slightly after initial render frame
                LaunchedEffect(uiState.isFullscreen) {
                    delay(250L)
                    applyImmersiveMode(uiState.isFullscreen)
                }

                // Stagger startup runtime permission prompt to keep first frame responsive
                LaunchedEffect(Unit) {
                    val hasAudio = hasAudioReadPermission()
                    val hasRecord = hasRecordAudioPermission()
                    mixerViewModel.onPermissionsUpdated(hasAudio, hasRecord)
                    if (!hasPromptedStartupPermissions && (!hasAudio || !hasRecord)) {
                        hasPromptedStartupPermissions = true
                        delay(750L)
                        permissionLauncher.launch(requiredRuntimePermissions())
                    }
                }

                MixerScreen(
                    uiState = uiState,
                    viewModel = mixerViewModel,
                    onPickHtmlScreen = {
                        htmlScreenPickerLauncher.launch(arrayOf("text/html", "application/xhtml+xml"))
                    },
                    onPickAudioFile = { deckId ->
                        pendingAudioPickDeck = deckId
                        audioFilePickerLauncher.launch(arrayOf("audio/*"))
                    },
                    onRequestPermissions = {
                        permissionLauncher.launch(requiredRuntimePermissions())
                    },
                    onOpenAppSettings = {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", packageName, null)
                        )
                        startActivity(intent)
                    }
                )
            }
        }
    }

    private fun requiredRuntimePermissions(): Array<String> {
        val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return arrayOf(audioPermission, Manifest.permission.RECORD_AUDIO)
    }

    private fun hasAudioReadPermission(): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    }

    private fun hasRecordAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun applyImmersiveMode(fullscreen: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (fullscreen) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}
