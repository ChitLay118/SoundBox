package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.ActivityInfo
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
import androidx.activity.result.PickVisualMediaRequest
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
import com.example.model.MixerSkin
import com.example.ui.MixerScreen
import com.example.ui.theme.SoundBoxTheme
import com.example.update.ApkDownloadState
import com.example.update.UpdateDownloadService
import com.example.viewmodel.AppControlViewModel
import com.example.viewmodel.MixerViewModel
import kotlinx.coroutines.delay
import java.io.File

class MainActivity : ComponentActivity() {

    private val mixerViewModel: MixerViewModel by viewModels()
    private val appControlViewModel: AppControlViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        appControlViewModel.handleNotificationInstallIntent(intent)

        setContent {
            SoundBoxTheme {
                val uiState by mixerViewModel.uiState.collectAsStateWithLifecycle()
                val appControlState by appControlViewModel.uiState.collectAsStateWithLifecycle()
                val lifecycleOwner = LocalLifecycleOwner.current
                var hasPromptedStartupPermissions by rememberSaveable { mutableStateOf(false) }
                var pendingAudioPickDeck by remember { mutableStateOf(DeckId.A) }
                var pendingVideoPickDeck by remember { mutableStateOf(DeckId.A) }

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

                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) {
                    appControlViewModel.startOrInstallUpdate(onOpenBrowserFallback = ::openExternalUrl)
                }

                val unknownSourcesLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) {
                    appControlViewModel.onResumeCheckInstallPermission()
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

                val phoneVideoPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia()
                ) { uri: Uri? ->
                    if (uri != null) {
                        mixerViewModel.importPickedVideoUri(pendingVideoPickDeck, uri)
                    }
                }

                // Pause active DJ Mixer playback immediately when Maintenance Kill-Switch engages
                LaunchedEffect(appControlState.isMaintenanceLocked) {
                    if (appControlState.isMaintenanceLocked) {
                        mixerViewModel.pauseAllForMaintenance()
                    }
                }

                // Launch Android's package installer when an APK download completes or user taps Install
                LaunchedEffect(appControlState.pendingApkInstallPath) {
                    val apkPath = appControlState.pendingApkInstallPath ?: return@LaunchedEffect
                    appControlViewModel.consumePendingApkInstall()
                    launchApkInstaller(apkPath)
                }

                // Sync permissions, unknown-sources toggle, and remote maintenance/update config on foreground return
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            mixerViewModel.onPermissionsUpdated(
                                hasAudio = hasAudioReadPermission(),
                                hasRecord = hasRecordAudioPermission()
                            )
                            appControlViewModel.onResumeCheckInstallPermission()
                            appControlViewModel.refreshRemoteConfig(userInitiated = false)
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                val shouldLockPortrait = uiState.activeSkin.number >= 10 &&
                    uiState.activeScreen == null &&
                    !appControlState.isMaintenanceLocked
                LaunchedEffect(shouldLockPortrait) {
                    val targetOrientation = if (shouldLockPortrait) {
                        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                    }
                    if (requestedOrientation != targetOrientation) {
                        requestedOrientation = targetOrientation
                    }
                }

                // Stagger immersive bar transition slightly after initial render frame
                LaunchedEffect(uiState.isFullscreen, shouldLockPortrait) {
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
                    appControlState = appControlState,
                    viewModel = mixerViewModel,
                    onPickHtmlScreen = {
                        htmlScreenPickerLauncher.launch(arrayOf("text/html", "application/xhtml+xml"))
                    },
                    onPickAudioFile = { deckId ->
                        pendingAudioPickDeck = deckId
                        audioFilePickerLauncher.launch(arrayOf("audio/*"))
                    },
                    onPickPhoneVideo = { deckId ->
                        pendingVideoPickDeck = deckId
                        phoneVideoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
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
                    },
                    onOpenContactLinks = {
                        appControlViewModel.setContactDialogVisible(true)
                    },
                    onDismissContactLinks = {
                        appControlViewModel.setContactDialogVisible(false)
                    },
                    onCheckUpdate = {
                        appControlViewModel.refreshRemoteConfig(userInitiated = true)
                    },
                    onStartOrInstallUpdate = {
                        val needsNotiPrompt = appControlState.downloadState !is ApkDownloadState.ReadyToInstall &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !hasPostNotificationPermission()
                        if (needsNotiPrompt) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            appControlViewModel.startOrInstallUpdate(onOpenBrowserFallback = ::openExternalUrl)
                        }
                    },
                    onCancelUpdateDownload = {
                        appControlViewModel.cancelUpdateDownload()
                    },
                    onRequestInstallPermission = {
                        runCatching {
                            unknownSourcesLauncher.launch(
                                UpdateDownloadService.buildUnknownSourcesSettingsIntent(this@MainActivity)
                            )
                        }.onFailure {
                            appControlViewModel.postStatus("Unable to open Install Unknown Apps settings")
                        }
                    },
                    onInstallApk = {
                        appControlViewModel.triggerReadyInstall()
                    },
                    onDismissUpdateDialog = {
                        appControlViewModel.dismissOptionalUpdate()
                    },
                    onOpenExternalUrl = ::openExternalUrl
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        appControlViewModel.handleNotificationInstallIntent(intent)
    }

    private fun openExternalUrl(rawUrl: String) {
        val url = rawUrl.trim()
        if (url.isBlank()) return
        runCatching {
            val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(viewIntent)
        }.onFailure {
            appControlViewModel.postStatus("No app available to open link")
        }
    }

    private fun launchApkInstaller(apkPath: String) {
        val apkFile = File(apkPath)
        if (!apkFile.isFile) {
            appControlViewModel.cancelUpdateDownload()
            return
        }
        runCatching {
            val installIntent = UpdateDownloadService.buildInstallApkIntent(this, apkFile)
            startActivity(installIntent)
        }.onFailure {
            val fallback = appControlViewModel.uiState.value.config?.appUpdate?.preferredInstallUrl.orEmpty()
            if (fallback.isNotBlank()) {
                openExternalUrl(fallback)
            } else {
                appControlViewModel.postStatus("Unable to start APK installer")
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

    private fun hasPostNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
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
