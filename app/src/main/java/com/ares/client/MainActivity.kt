package com.ares.client

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.ares.client.performance.AresPerformanceMonitor
import com.ares.client.ui.screens.AresHomeScreen
import com.ares.client.ui.theme.AresTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as AresApplication

        setContent {
            AresTheme {
                val account by app.authService.account.collectAsState()
                val prefs by app.settingsRepository.preferences.collectAsState(initial = com.ares.client.settings.AresPreferences())
                val tasks by app.downloadManager.tasks.collectAsState()
                val installed by app.versionManager.installedVersions.collectAsState()

                var selectedVersion by remember(installed) {
                    mutableStateOf(installed.firstOrNull() ?: "1.21.4")
                }
                val memory = remember { AresPerformanceMonitor.getMemorySnapshot(this) }

                AresHomeScreen(
                    selectedVersion = selectedVersion,
                    selectedLoader = "Vanilla",
                    account = account,
                    memory = memory,
                    allocatedRamMb = prefs.ramMb,
                    activeDownloads = tasks.values.filter {
                        it.status == com.ares.client.download.DownloadTaskState.Status.DOWNLOADING
                    },
                    onPlayClick = {
                        if (account == null) {
                            Toast.makeText(this, "Sign in with Microsoft first.", Toast.LENGTH_SHORT).show()
                        } else {
                            startActivity(
                                Intent(this, GameActivity::class.java)
                                    .putExtra("version_id", selectedVersion)
                            )
                        }
                    },
                    onSelectVersionClick = {
                        Toast.makeText(this, "Installed: ${installed.joinToString()}", Toast.LENGTH_SHORT).show()
                    },
                    onAuthClick = {
                        Toast.makeText(this, "OAuth URL: ${app.authService.buildAuthorizeUrl()}", Toast.LENGTH_LONG).show()
                    },
                    onModsClick = {
                        Toast.makeText(this, "Mod Manager ready", Toast.LENGTH_SHORT).show()
                    },
                    onDownloadsClick = {
                        Toast.makeText(this, "Active downloads: ${tasks.size}", Toast.LENGTH_SHORT).show()
                    },
                    onPerformanceClick = {
                        Toast.makeText(this, "Recommended RAM: ${memory.recommendedMaxAllocMb} MB", Toast.LENGTH_SHORT).show()
                    },
                    onSettingsClick = {
                        Toast.makeText(this, "Settings ready", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }
}
