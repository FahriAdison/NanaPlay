package com.opencloudgaming.opennow

import android.content.Context
import android.content.Intent
import android.os.Process
import android.util.Log
import androidx.core.content.ContextCompat
import java.io.File
import kotlin.system.exitProcess

private const val APP_DATA_RESET_LOG_TAG = "NanaPlay.AppDataReset"

internal fun wipeAppDataAndRelaunch(context: Context): Nothing {
    val appContext = context.applicationContext
    val relaunchIntent = buildAppRelaunchIntent(appContext)
    // 1.0.121: launch the new app instance directly instead of via AlarmManager —
    // Android 10+ Background Activity Launch restrictions block alarm-triggered
    // activities, leaving the app dead after the reset. The app is in the
    // foreground here (user tapped reset), so startActivity() is allowed.
    clearAppDataDirectories(appContext)
    appContext.startActivity(relaunchIntent)
    Process.killProcess(Process.myPid())
    exitProcess(0)
}

private fun buildAppRelaunchIntent(context: Context): Intent =
    (context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent(context, MainActivity::class.java)).apply {
        action = Intent.ACTION_MAIN
        addCategory(Intent.CATEGORY_LAUNCHER)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
    }

private fun getAppDataDir(context: Context): File? =
    ContextCompat.getDataDir(context) ?: File(context.applicationInfo.dataDir)

private fun clearAppDataDirectories(context: Context) {
    val dataDir = getAppDataDir(context)
    // F-02 (revisit): external dirs (getExternalFilesDir holds opennow_native.xml and
    // externalCacheDir) are outside dataDir, so they must be deleted on every reset,
    // not only when dataDir is empty (it never is).
    deleteAppDataPath(context.getExternalFilesDir(null))
    deleteAppDataPath(context.externalCacheDir)
    val children = dataDir?.listFiles().orEmpty()
    if (children.isEmpty()) {
        deleteKnownAppDataDirectories(context)
        return
    }
    children.forEach { child ->
        if (child.name == "lib") return@forEach
        deleteAppDataPath(child)
    }
}

private fun deleteKnownAppDataDirectories(context: Context) {
    val dataDir = getAppDataDir(context)
    listOfNotNull(
        context.filesDir,
        context.cacheDir,
        context.codeCacheDir,
        context.noBackupFilesDir,
        dataDir?.let { File(it, "shared_prefs") },
        dataDir?.let { File(it, "databases") },
        // F-02 fix: ExternalPrefs stores opennow_native.xml in getExternalFilesDir(null);
        // without this the "reset" leaves the main settings file behind.
        context.getExternalFilesDir(null),
        context.externalCacheDir,
    ).forEach(::deleteAppDataPath)
}

private fun deleteAppDataPath(path: File?) {
    if (path == null || !path.exists()) return
    val deleted = runCatching { path.deleteRecursively() }
        .onFailure { error -> Log.w(APP_DATA_RESET_LOG_TAG, "Failed to delete ${path.name}", error) }
        .getOrDefault(false)
    if (!deleted && path.exists()) {
        Log.w(APP_DATA_RESET_LOG_TAG, "Failed to delete ${path.name}")
    }
}
