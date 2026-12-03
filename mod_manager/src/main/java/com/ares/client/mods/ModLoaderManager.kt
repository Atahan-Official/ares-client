package com.ares.client.mods

import com.ares.client.download.AresDownloadManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

enum class ModLoaderType { VANILLA, FABRIC, FORGE, NEOFORGE }

@Serializable
data class InstalledMod(
    val fileName: String,
    val filePath: String,
    val enabled: Boolean,
    val sizeBytes: Long
)

class ModLoaderManager(
    private val downloadManager: AresDownloadManager,
    private val http: OkHttpClient = OkHttpClient()
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetchFabricLoaders(mcVersion: String): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://meta.fabricmc.net/v2/versions/loader/$mcVersion"
            val raw = http.newCall(Request.Builder().url(url).get().build()).execute().use { resp ->
                if (!resp.isSuccessful) error("Fabric Meta HTTP ${resp.code}")
                resp.body?.string().orEmpty()
            }
            json.parseToJsonElement(raw).jsonArray.map {
                it.jsonObject["loader"]!!.jsonObject["version"]!!.jsonPrimitive.content
            }
        }
    }

    suspend fun installFabricProfile(
        mcVersion: String,
        loaderVersion: String,
        versionsDir: File
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val profileId = "fabric-loader-$loaderVersion-$mcVersion"
            val url = "https://meta.fabricmc.net/v2/versions/loader/$mcVersion/$loaderVersion/profile/json"
            val dest = File(versionsDir, "$profileId/$profileId.json")
            downloadManager.downloadFile(
                taskId = "fabric_$profileId",
                label = "Fabric $loaderVersion ($mcVersion)",
                url = url,
                destination = dest
            ).getOrThrow()
            dest
        }
    }

    fun listMods(instanceDir: File): List<InstalledMod> {
        val modsDir = File(instanceDir, "mods").apply { mkdirs() }
        return modsDir.listFiles()
            ?.filter { it.isFile && (it.name.endsWith(".jar") || it.name.endsWith(".jar.disabled")) }
            ?.map { f ->
                InstalledMod(
                    fileName = f.name.removeSuffix(".disabled"),
                    filePath = f.absolutePath,
                    enabled = f.name.endsWith(".jar"),
                    sizeBytes = f.length()
                )
            }
            ?.sortedBy { it.fileName.lowercase() }
            .orEmpty()
    }

    fun toggleMod(mod: InstalledMod): Boolean {
        val file = File(mod.filePath)
        if (!file.exists()) return false
        val target = if (mod.enabled) {
            File(file.parentFile, "${mod.fileName}.disabled")
        } else {
            File(file.parentFile, mod.fileName)
        }
        return file.renameTo(target)
    }
}
