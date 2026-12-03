package com.ares.client

import android.os.Bundle
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.lifecycleScope
import com.ares.client.nativeruntime.AresNativeBridge
import com.ares.client.settings.AresPreferences
import com.ares.client.touch.TouchControlsOverlay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class GameActivity : ComponentActivity(), SurfaceHolder.Callback {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val versionId = intent.getStringExtra("version_id") ?: "1.21.4"
        val app = application as AresApplication

        val root = FrameLayout(this)
        val surfaceView = SurfaceView(this).apply {
            holder.addCallback(this@GameActivity)
        }
        val overlay = ComposeView(this).apply {
            setContent {
                TouchControlsOverlay(
                    editMode = false,
                    sensitivity = 1.0f,
                    onActionEvent = { _, _ -> },
                    onLookDelta = { _, _ -> }
                )
            }
        }

        root.addView(surfaceView)
        root.addView(overlay)
        setContentView(root)

        lifecycleScope.launch {
            val account = app.authService.account.value ?: run {
                finish()
                return@launch
            }
            val prefs = app.settingsRepository.preferences.first()
            val result = app.gameLauncher.launch(versionId, account, prefs)
            result.onFailure { err ->
                Toast.makeText(this@GameActivity, err.message ?: "Launch failed", Toast.LENGTH_LONG).show()
                finish()
            }
        }
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        AresNativeBridge.nativeAttachSurface(holder.surface)
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        AresNativeBridge.nativeAttachSurface(holder.surface)
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        AresNativeBridge.nativeDetachSurface()
    }
}
