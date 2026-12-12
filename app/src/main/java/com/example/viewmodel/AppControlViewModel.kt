package com.example.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.R
import com.example.data.RemoteAppConfig
import com.example.data.RemoteConfigRepository
import com.example.update.ApkDownloadState
import com.example.update.UpdateDownloadService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class AppControlUiState(
    val isCheckingConfig: Boolean = false,
    val config: RemoteAppConfig? = null,
    val isMaintenanceLocked: Boolean = false,
    val showUpdateDialog: Boolean = false,
    val updateAvailable: Boolean = false,
    val dismissedVersionCode: Int? = null,
    val showContactDialog: Boolean = false,
    val needsInstallPermission: Boolean = false,
    val downloadState: ApkDownloadState = ApkDownloadState.Idle,
    val pendingApkInstallPath: String? = null,
    val statusMessage: String? = null
)

/**
 * Coordinates SoundBox's remote Maintenance Lock / Kill-Switch, In-App Update version checking,
 * background APK downloading via UpdateDownloadService, and in-app APK installation prompts.
 */
class AppControlViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = RemoteConfigRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(AppControlUiState())
    val uiState: StateFlow<AppControlUiState> = _uiState.asStateFlow()

    private var refreshJob: Job? = null
    private var statusJob: Job? = null
    private var autoInstallOnReady = false
    private var pendingInstallAfterPermissionGrant: String? = null

    init {
        viewModelScope.launch {
            UpdateDownloadService.downloadState.collect { dlState ->
                val prev = _uiState.value.downloadState
                _uiState.update { it.copy(downloadState = dlState) }

                if (dlState is ApkDownloadState.ReadyToInstall &&
                    prev !is ApkDownloadState.ReadyToInstall &&
                    autoInstallOnReady &&
                    !_uiState.value.isMaintenanceLocked
                ) {
                    autoInstallOnReady = false
                    triggerInstallOrRequestPermission(dlState.apkFilePath)
                }
            }
        }

        viewModelScope.launch {
            val cached = repository.loadCachedConfig()
            if (cached != null) {
                val cachedLocked = cached.appStatus.isMaintenance
                _uiState.update {
                    it.copy(
                        config = cached,
                        isMaintenanceLocked = cachedLocked,
                        showUpdateDialog = false
                    )
                }
            }
            refreshRemoteConfig(userInitiated = false)
        }
    }

    fun refreshRemoteConfig(userInitiated: Boolean) {
        if (refreshJob?.isActive == true && !userInitiated) return
        refreshJob?.cancel()
        val app = getApplication<Application>()

        if (userInitiated) {
            postStatus(app.getString(R.string.checking_update_status))
        }

        refreshJob = viewModelScope.launch {
            _uiState.update { it.copy(isCheckingConfig = true) }
            repository.fetchRemoteConfig()
                .onSuccess { remoteConfig ->
                    val status = remoteConfig.appStatus
                    val update = remoteConfig.appUpdate

                    if (status.isMaintenance) {
                        _uiState.update {
                            it.copy(
                                isCheckingConfig = false,
                                config = remoteConfig,
                                isMaintenanceLocked = true,
                                showUpdateDialog = false,
                                showContactDialog = false
                            )
                        }
                        return@onSuccess
                    }

                    val hasNewerVersion = update.latestVersionCode > BuildConfig.VERSION_CODE
                    if (hasNewerVersion) {
                        UpdateDownloadService.resetStateToReadyIfCached(
                            app,
                            update.latestVersionName,
                            update.latestVersionCode
                        )
                        val canInstall = UpdateDownloadService.canRequestPackageInstalls(app)
                        _uiState.update { state ->
                            val shouldShow = update.forceUpdate ||
                                userInitiated ||
                                state.dismissedVersionCode != update.latestVersionCode
                            state.copy(
                                isCheckingConfig = false,
                                config = remoteConfig,
                                isMaintenanceLocked = false,
                                updateAvailable = true,
                                showUpdateDialog = shouldShow,
                                needsInstallPermission = !canInstall
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isCheckingConfig = false,
                                config = remoteConfig,
                                isMaintenanceLocked = false,
                                updateAvailable = false,
                                showUpdateDialog = false
                            )
                        }
                        if (userInitiated) {
                            postStatus(app.getString(R.string.already_latest_version, BuildConfig.VERSION_NAME))
                        }
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(isCheckingConfig = false) }
                    if (userInitiated) {
                        postStatus(app.getString(R.string.update_check_offline))
                    }
                }
        }
    }

    fun setContactDialogVisible(visible: Boolean) {
        if (_uiState.value.isMaintenanceLocked) return
        _uiState.update { it.copy(showContactDialog = visible) }
    }

    fun dismissOptionalUpdate() {
        val update = _uiState.value.config?.appUpdate ?: return
        if (update.forceUpdate) return
        _uiState.update {
            it.copy(
                showUpdateDialog = false,
                dismissedVersionCode = update.latestVersionCode
            )
        }
    }

    fun startOrInstallUpdate(onOpenBrowserFallback: (String) -> Unit) {
        val app = getApplication<Application>()
        val update = _uiState.value.config?.appUpdate ?: return
        if (_uiState.value.isMaintenanceLocked) return

        val currentDl = _uiState.value.downloadState
        if (currentDl is ApkDownloadState.ReadyToInstall &&
            currentDl.versionCode == update.latestVersionCode &&
            File(currentDl.apkFilePath).isFile
        ) {
            triggerInstallOrRequestPermission(currentDl.apkFilePath)
            return
        }

        if (currentDl is ApkDownloadState.Downloading) {
            return
        }

        val cachedFile = UpdateDownloadService.findAlreadyDownloadedApk(
            app,
            update.latestVersionName,
            update.latestVersionCode
        )
        if (cachedFile != null) {
            UpdateDownloadService.resetStateToReadyIfCached(
                app,
                update.latestVersionName,
                update.latestVersionCode
            )
            triggerInstallOrRequestPermission(cachedFile.absolutePath)
            return
        }

        val targetUrl = update.preferredInstallUrl
        if (targetUrl.isBlank()) {
            postStatus(app.getString(R.string.update_check_offline))
            return
        }

        if (update.hasDirectApkDownload) {
            autoInstallOnReady = true
            UpdateDownloadService.startDownload(
                context = app,
                apkUrl = targetUrl,
                versionName = update.latestVersionName,
                versionCode = update.latestVersionCode
            )
        } else {
            onOpenBrowserFallback(targetUrl)
        }
    }

    fun cancelUpdateDownload() {
        autoInstallOnReady = false
        UpdateDownloadService.cancelDownload(getApplication())
    }

    fun triggerReadyInstall() {
        val ready = _uiState.value.downloadState as? ApkDownloadState.ReadyToInstall ?: return
        if (File(ready.apkFilePath).isFile) {
            triggerInstallOrRequestPermission(ready.apkFilePath)
        } else {
            cancelUpdateDownload()
        }
    }

    private fun triggerInstallOrRequestPermission(apkFilePath: String) {
        val app = getApplication<Application>()
        if (UpdateDownloadService.canRequestPackageInstalls(app)) {
            pendingInstallAfterPermissionGrant = null
            _uiState.update {
                it.copy(
                    needsInstallPermission = false,
                    pendingApkInstallPath = apkFilePath
                )
            }
        } else {
            pendingInstallAfterPermissionGrant = apkFilePath
            _uiState.update { it.copy(needsInstallPermission = true) }
        }
    }

    fun onResumeCheckInstallPermission() {
        val app = getApplication<Application>()
        val canInstall = UpdateDownloadService.canRequestPackageInstalls(app)
        _uiState.update { it.copy(needsInstallPermission = !canInstall) }
        if (canInstall) {
            val pendingPath = pendingInstallAfterPermissionGrant
                ?: (_uiState.value.downloadState as? ApkDownloadState.ReadyToInstall)?.apkFilePath
                    ?.takeIf { _uiState.value.showUpdateDialog && pendingInstallAfterPermissionGrant != null }
            if (pendingPath != null && File(pendingPath).isFile) {
                pendingInstallAfterPermissionGrant = null
                _uiState.update { it.copy(pendingApkInstallPath = pendingPath) }
            }
        }
    }

    fun handleNotificationInstallIntent(intent: Intent?) {
        if (intent == null) return
        val shouldTrigger = intent.getBooleanExtra(UpdateDownloadService.EXTRA_TRIGGER_INSTALL_APK, false)
        if (!shouldTrigger) return

        val extraPath = intent.getStringExtra(UpdateDownloadService.EXTRA_APK_FILE_PATH)
        intent.removeExtra(UpdateDownloadService.EXTRA_TRIGGER_INSTALL_APK)
        intent.removeExtra(UpdateDownloadService.EXTRA_APK_FILE_PATH)

        if (_uiState.value.isMaintenanceLocked) return

        val readyPath = extraPath?.takeIf { File(it).isFile }
            ?: (_uiState.value.downloadState as? ApkDownloadState.ReadyToInstall)?.apkFilePath
                ?.takeIf { File(it).isFile }

        if (readyPath != null) {
            _uiState.update { it.copy(showUpdateDialog = true) }
            triggerInstallOrRequestPermission(readyPath)
        }
    }

    fun consumePendingApkInstall() {
        _uiState.update { it.copy(pendingApkInstallPath = null) }
    }

    fun postStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
        statusJob?.cancel()
        statusJob = viewModelScope.launch {
            delay(2_600L)
            _uiState.update { it.copy(statusMessage = null) }
        }
    }
}
