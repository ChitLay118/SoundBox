package com.example.update

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.MainActivity
import com.example.R
import com.example.data.MusicCatalogRepository
import com.example.model.formatFileSize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.roundToInt

sealed interface ApkDownloadState {
    data object Idle : ApkDownloadState

    data class Downloading(
        val versionName: String,
        val versionCode: Int,
        val progress: Float,
        val bytesRead: Long,
        val totalBytes: Long
    ) : ApkDownloadState

    data class ReadyToInstall(
        val apkFilePath: String,
        val versionName: String,
        val versionCode: Int,
        val fileSizeBytes: Long
    ) : ApkDownloadState

    data class Failed(
        val message: String,
        val versionName: String,
        val versionCode: Int
    ) : ApkDownloadState
}

/**
 * Foreground Service (`dataSync`) that downloads SoundBox APK updates cleanly in the background
 * with live system notification progress even if the user leaves the app, handles GitHub Release
 * redirects, and fires an in-app install prompt upon completion.
 */
class UpdateDownloadService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeDownloadJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL_DOWNLOAD -> {
                activeDownloadJob?.cancel()
                activeDownloadJob = null
                _downloadState.value = ApkDownloadState.Idle
                cancelProgressNotification()
                stopSelfSafe()
                return START_NOT_STICKY
            }

            ACTION_START_DOWNLOAD -> {
                val apkUrl = intent.getStringExtra(EXTRA_APK_URL).orEmpty().trim()
                val versionName = intent.getStringExtra(EXTRA_VERSION_NAME).orEmpty().ifBlank { "Update" }
                val versionCode = intent.getIntExtra(EXTRA_VERSION_CODE, 1)

                if (apkUrl.isBlank()) {
                    _downloadState.value = ApkDownloadState.Failed(
                        message = "Update APK URL is empty.",
                        versionName = versionName,
                        versionCode = versionCode
                    )
                    stopSelfSafe()
                    return START_NOT_STICKY
                }

                ensureNotificationChannel(this)
                val initialNotif = buildProgressNotification(
                    versionName = versionName,
                    progress = 0f,
                    indeterminate = true,
                    subtitle = getString(R.string.update_downloading_title)
                )
                promoteToForeground(initialNotif)
                startDownloadJob(apkUrl, versionName, versionCode)
            }
        }
        return START_NOT_STICKY
    }

    private fun startDownloadJob(apkUrl: String, versionName: String, versionCode: Int) {
        activeDownloadJob?.cancel()
        activeDownloadJob = serviceScope.launch {
            val updatesDir = getUpdatesDirectory(applicationContext)
            val fileName = buildApkFileName(versionName, versionCode)
            val destination = File(updatesDir, fileName)
            val partFile = File(updatesDir, "$fileName.part")

            try {
                // Skip network download if valid APK for this version already exists
                if (destination.isFile && destination.length() > 100_000L) {
                    val ready = ApkDownloadState.ReadyToInstall(
                        apkFilePath = destination.absolutePath,
                        versionName = versionName,
                        versionCode = versionCode,
                        fileSizeBytes = destination.length()
                    )
                    _downloadState.value = ready
                    postCompletionNotification(ready)
                    stopSelfSafe()
                    return@launch
                }

                _downloadState.value = ApkDownloadState.Downloading(
                    versionName = versionName,
                    versionCode = versionCode,
                    progress = 0f,
                    bytesRead = 0L,
                    totalBytes = 0L
                )

                val conn = MusicCatalogRepository.openUrlFollowingRedirects(apkUrl)
                try {
                    val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: 0L
                    if (partFile.exists()) partFile.delete()

                    var bytesWritten = 0L
                    var lastUpdateMs = 0L

                    conn.inputStream.use { input ->
                        FileOutputStream(partFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                output.write(buffer, 0, read)
                                bytesWritten += read

                                val now = System.currentTimeMillis()
                                if (now - lastUpdateMs >= 200L) {
                                    lastUpdateMs = now
                                    val progress = if (totalBytes > 0L) {
                                        (bytesWritten.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.99f)
                                    } else {
                                        0f
                                    }
                                    _downloadState.value = ApkDownloadState.Downloading(
                                        versionName = versionName,
                                        versionCode = versionCode,
                                        progress = progress,
                                        bytesRead = bytesWritten,
                                        totalBytes = totalBytes
                                    )
                                    val pctText = if (totalBytes > 0L) {
                                        "${(progress * 100f).roundToInt()}% · ${formatFileSize(bytesWritten)} / ${formatFileSize(totalBytes)}"
                                    } else {
                                        formatFileSize(bytesWritten)
                                    }
                                    updateProgressNotification(
                                        buildProgressNotification(
                                            versionName = versionName,
                                            progress = progress,
                                            indeterminate = totalBytes <= 0L,
                                            subtitle = pctText
                                        )
                                    )
                                }
                            }
                            output.flush()
                        }
                    }

                    if (bytesWritten <= 0L) {
                        throw IOException("Downloaded APK file was empty.")
                    }

                    // Clean older APK files to keep storage tidy
                    updatesDir.listFiles()?.forEach { existing ->
                        if (existing != partFile && existing.name.endsWith(".apk")) {
                            existing.delete()
                        }
                    }

                    if (destination.exists()) destination.delete()
                    if (!partFile.renameTo(destination)) {
                        partFile.copyTo(destination, overwrite = true)
                        partFile.delete()
                    }

                    val ready = ApkDownloadState.ReadyToInstall(
                        apkFilePath = destination.absolutePath,
                        versionName = versionName,
                        versionCode = versionCode,
                        fileSizeBytes = destination.length()
                    )
                    _downloadState.value = ready
                    postCompletionNotification(ready)
                } finally {
                    conn.disconnect()
                }
            } catch (ce: CancellationException) {
                runCatching { if (partFile.exists()) partFile.delete() }
                throw ce
            } catch (t: Throwable) {
                runCatching { if (partFile.exists()) partFile.delete() }
                val message = t.localizedMessage ?: "Failed to download APK update."
                _downloadState.value = ApkDownloadState.Failed(
                    message = message,
                    versionName = versionName,
                    versionCode = versionCode
                )
                postFailureNotification(message)
            } finally {
                stopSelfSafe()
            }
        }
    }

    private fun promoteToForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_PROGRESS_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_PROGRESS_ID, notification)
        }
    }

    private fun stopSelfSafe() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildProgressNotification(
        versionName: String,
        progress: Float,
        indeterminate: Boolean,
        subtitle: String
    ): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            101,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cancelIntent = PendingIntent.getService(
            this,
            102,
            Intent(this, UpdateDownloadService::class.java).apply {
                action = ACTION_CANCEL_DOWNLOAD
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(getString(R.string.update_noti_downloading, versionName))
            .setContentText(subtitle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, (progress * 100f).roundToInt().coerceIn(0, 100), indeterminate)
            .setContentIntent(openAppIntent)
            .addAction(0, getString(R.string.update_cancel_download), cancelIntent)
            .build()
    }

    private fun updateProgressNotification(notification: Notification) {
        if (!canPostNotifications(this)) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.notify(NOTIFICATION_PROGRESS_ID, notification)
    }

    private fun postCompletionNotification(ready: ApkDownloadState.ReadyToInstall) {
        if (!canPostNotifications(this)) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val installActivityIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(EXTRA_TRIGGER_INSTALL_APK, true)
            putExtra(EXTRA_APK_FILE_PATH, ready.apkFilePath)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            103,
            installActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(getString(R.string.update_noti_ready_title, ready.versionName))
            .setContentText(getString(R.string.update_noti_ready_body))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        nm.notify(NOTIFICATION_COMPLETE_ID, notif)
    }

    private fun postFailureNotification(message: String) {
        if (!canPostNotifications(this)) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val openAppIntent = PendingIntent.getActivity(
            this,
            104,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle(getString(R.string.update_noti_failed_title))
            .setContentText(message)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .build()
        nm.notify(NOTIFICATION_COMPLETE_ID, notif)
    }

    private fun cancelProgressNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.cancel(NOTIFICATION_PROGRESS_ID)
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        private const val CHANNEL_ID = "soundbox_app_updates"
        private const val NOTIFICATION_PROGRESS_ID = 4101
        private const val NOTIFICATION_COMPLETE_ID = 4102
        private const val APK_UPDATES_DIR = "apk_updates"

        const val ACTION_START_DOWNLOAD = "com.novanex.soundbox.action.START_UPDATE_DOWNLOAD"
        const val ACTION_CANCEL_DOWNLOAD = "com.novanex.soundbox.action.CANCEL_UPDATE_DOWNLOAD"
        const val EXTRA_APK_URL = "extra_apk_url"
        const val EXTRA_VERSION_NAME = "extra_version_name"
        const val EXTRA_VERSION_CODE = "extra_version_code"
        const val EXTRA_TRIGGER_INSTALL_APK = "extra_trigger_install_apk"
        const val EXTRA_APK_FILE_PATH = "extra_apk_file_path"

        private val _downloadState = MutableStateFlow<ApkDownloadState>(ApkDownloadState.Idle)
        val downloadState: StateFlow<ApkDownloadState> = _downloadState.asStateFlow()

        fun startDownload(context: Context, apkUrl: String, versionName: String, versionCode: Int) {
            val intent = Intent(context, UpdateDownloadService::class.java).apply {
                action = ACTION_START_DOWNLOAD
                putExtra(EXTRA_APK_URL, apkUrl)
                putExtra(EXTRA_VERSION_NAME, versionName)
                putExtra(EXTRA_VERSION_CODE, versionCode)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun cancelDownload(context: Context) {
            val intent = Intent(context, UpdateDownloadService::class.java).apply {
                action = ACTION_CANCEL_DOWNLOAD
            }
            runCatching { context.startService(intent) }
        }

        fun resetStateToReadyIfCached(context: Context, versionName: String, versionCode: Int) {
            val file = findAlreadyDownloadedApk(context, versionName, versionCode) ?: return
            if (_downloadState.value is ApkDownloadState.Idle) {
                _downloadState.value = ApkDownloadState.ReadyToInstall(
                    apkFilePath = file.absolutePath,
                    versionName = versionName,
                    versionCode = versionCode,
                    fileSizeBytes = file.length()
                )
            }
        }

        fun findAlreadyDownloadedApk(context: Context, versionName: String, versionCode: Int): File? {
            val file = File(getUpdatesDirectory(context), buildApkFileName(versionName, versionCode))
            return if (file.isFile && file.length() > 100_000L) file else null
        }

        fun canRequestPackageInstalls(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.packageManager.canRequestPackageInstalls()
            } else {
                true
            }
        }

        fun buildUnknownSourcesSettingsIntent(context: Context): Intent {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                )
            } else {
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                )
            }
        }

        fun buildInstallApkIntent(context: Context, apkFile: File): Intent {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            return Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        internal fun buildApkFileName(versionName: String, versionCode: Int): String {
            val safeVer = versionName.trim().replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "update" }
            return "SoundBox-v${safeVer}-c${versionCode}.apk"
        }

        private fun getUpdatesDirectory(context: Context): File {
            return File(context.filesDir, APK_UPDATES_DIR).apply { if (!exists()) mkdirs() }
        }

        private fun canPostNotifications(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }

        private fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return
                if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        context.getString(R.string.update_noti_channel_name),
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = context.getString(R.string.update_noti_channel_desc)
                        setShowBadge(false)
                    }
                    nm.createNotificationChannel(channel)
                }
            }
        }
    }
}
