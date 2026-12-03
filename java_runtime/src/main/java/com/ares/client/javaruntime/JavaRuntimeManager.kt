package com.ares.client.javaruntime

import com.ares.client.download.AresDownloadManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

data class JavaRuntimeInfo(
    val majorVersion: Int, // 8, 17, 21
    val displayName: String,
    val installDir: File,
    val isInstalled: Boolean,
    val libJliPath: File
)

class JavaRuntimeManager(
    private val runtimesRoot: File,
    private val downloadManager: AresDownloadManager
) {
    private val _runtimes = MutableStateFlow<List<JavaRuntimeInfo>>(emptyList())
    val runtimes: StateFlow<List<JavaRuntimeInfo>> = _runtimes.asStateFlow()

    init {
        scanRuntimes()
    }

    fun scanRuntimes() {
        val supported = listOf(8, 17, 21).map { major ->
            val dir = File(runtimesRoot, "jre-$major-arm64")
            val jli = findLibJli(dir)
            JavaRuntimeInfo(
                majorVersion = major,
                displayName = "OpenJDK $major (ARM64)",
                installDir = dir,
                isInstalled = jli != null && jli.exists(),
                libJliPath = jli ?: File(dir, "lib/aarch64/jli/libjli.so")
            )
        }
        _runtimes.value = supported
    }

    fun requiredJavaForMinecraft(mcVersion: String, declaredMajor: Int?): Int {
        if (declaredMajor != null && declaredMajor in listOf(8, 17, 21)) return declaredMajor
        val parts = mcVersion.split(".").mapNotNull { it.toIntOrNull() }
        if (parts.size >= 2) {
            val minor = parts[1]
            val patch = parts.getOrElse(2) { 0 }
            return when {
                minor <= 16 -> 8
                minor < 20 || (minor == 20 && patch <= 4) -> 17
                else -> 21
            }
        }
        return 21
    }

    suspend fun installRuntime(major: Int, archiveUrl: String): Result<JavaRuntimeInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val archive = File(runtimesRoot, "jre-$major-arm64.tar.gz")
            downloadManager.downloadFile(
                taskId = "jre_$major",
                label = "OpenJDK $major ARM64",
                url = archiveUrl,
                destination = archive
            ).getOrThrow()

            val targetDir = File(runtimesRoot, "jre-$major-arm64").apply { mkdirs() }
            // Extraction invoked via tar in Android runtime environment
            val proc = ProcessBuilder("tar", "-xzf", archive.absolutePath, "-C", targetDir.absolutePath)
                .redirectErrorStream(true)
                .start()
            val exit = proc.waitFor()
            if (exit != 0) {
                val out = proc.inputStream.bufferedReader().readText()
                error("JRE $major extraction failed (exit $exit): $out")
            }
            archive.delete()
            scanRuntimes()
            _runtimes.value.first { it.majorVersion == major }
        }
    }

    private fun findLibJli(root: File): File? {
        if (!root.exists()) return null
        val candidates = listOf(
            File(root, "lib/jli/libjli.so"),
            File(root, "lib/aarch64/jli/libjli.so"),
            File(root, "jre/lib/aarch64/jli/libjli.so")
        )
        return candidates.firstOrNull { it.exists() }
    }
}
