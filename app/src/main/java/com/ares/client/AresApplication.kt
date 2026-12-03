package com.ares.client

import android.app.Application
import com.ares.client.auth.MicrosoftAuthService
import com.ares.client.download.AresDownloadManager
import com.ares.client.javaruntime.JavaRuntimeManager
import com.ares.client.launcher.GameLauncher
import com.ares.client.mods.ModLoaderManager
import com.ares.client.settings.AresSettingsRepository
import com.ares.client.versions.VersionManager
import java.io.File

class AresApplication : Application() {
    lateinit var downloadManager: AresDownloadManager
    lateinit var authService: MicrosoftAuthService
    lateinit var versionManager: VersionManager
    lateinit var javaRuntimeManager: JavaRuntimeManager
    lateinit var modLoaderManager: ModLoaderManager
    lateinit var settingsRepository: AresSettingsRepository
    lateinit var gameLauncher: GameLauncher

    override fun onCreate() {
        super.onCreate()
        val rootDir = File(filesDir, "ares_minecraft").apply { mkdirs() }
        val runtimesDir = File(filesDir, "ares_runtimes").apply { mkdirs() }

        downloadManager = AresDownloadManager()
        authService = MicrosoftAuthService(this)
        versionManager = VersionManager(rootDir, downloadManager)
        javaRuntimeManager = JavaRuntimeManager(runtimesDir, downloadManager)
        modLoaderManager = ModLoaderManager(downloadManager)
        settingsRepository = AresSettingsRepository(this)
        gameLauncher = GameLauncher(rootDir, versionManager, javaRuntimeManager)
    }
}
