package com.ares.client.launcher

import com.ares.client.auth.MinecraftAccount
import com.ares.client.javaruntime.JavaRuntimeManager
import com.ares.client.nativeruntime.AresNativeBridge
import com.ares.client.performance.AresPerformanceMonitor
import com.ares.client.settings.AresPreferences
import com.ares.client.versions.VersionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class GameLauncher(
    private val gameRootDir: File,
    private val versionManager: VersionManager,
    private val javaRuntimeManager: JavaRuntimeManager
) {
    suspend fun launch(
        versionId: String,
        account: MinecraftAccount,
        prefs: AresPreferences
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val detail = versionManager.loadLocalDetail(versionId)
                ?: error("Version $versionId is not installed. Download it first.")

            val requiredJava = if (prefs.selectedJavaVersion != 0) {
                prefs.selectedJavaVersion
            } else {
                javaRuntimeManager.requiredJavaForMinecraft(versionId, detail.javaVersion?.majorVersion)
            }

            val runtime = javaRuntimeManager.runtimes.value
                .firstOrNull { it.majorVersion == requiredJava && it.isInstalled }
                ?: error("OpenJDK $requiredJava (ARM64) is not installed. Install it in Runtime Manager.")

            val cpEntries = buildList {
                detail.libraries.mapNotNull { it.downloads?.artifact?.path }.forEach { rel ->
                    add(File(gameRootDir, "libraries/$rel").absolutePath)
                }
                add(File(gameRootDir, "versions/$versionId/$versionId.jar").absolutePath)
            }
            val classpath = cpEntries.joinToString(":")

            AresNativeBridge.nativeSetEnv("HOME", gameRootDir.absolutePath)
            AresNativeBridge.nativeSetEnv("JAVA_HOME", runtime.installDir.absolutePath)
            AresNativeBridge.nativeSetEnv("LIBGL_MIPMAP", "3")

            val jvmArgs = buildList {
                add("java")
                addAll(AresPerformanceMonitor.buildJvmPerformanceArgs(prefs.ramMb))
                add("-Dorg.lwjgl.opengl.libname=libgl4es_114.so")
                add("-cp")
                add(classpath)
                add(detail.mainClass)
                add("--username"); add(account.username)
                add("--uuid"); add(account.uuid)
                add("--accessToken"); add(account.mcAccessToken)
                add("--version"); add(versionId)
                add("--gameDir"); add(File(gameRootDir, "instances/${prefs.selectedProfileId}").apply { mkdirs() }.absolutePath)
                add("--assetsDir"); add(File(gameRootDir, "assets").absolutePath)
                add("--assetIndex"); add(detail.assetIndex.id)
                add("--userType"); add("msa")
            }

            AresNativeBridge.nativeLaunchJvm(
                runtime.libJliPath.absolutePath,
                jvmArgs.toTypedArray()
            )
        }
    }
}
