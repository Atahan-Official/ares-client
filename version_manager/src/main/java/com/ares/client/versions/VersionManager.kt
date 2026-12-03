package com.ares.client.versions

import com.ares.client.download.AresDownloadManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

class VersionManager(
    private val gameRootDir: File,
    private val downloadManager: AresDownloadManager,
    private val http: OkHttpClient = OkHttpClient()
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val _manifest = MutableStateFlow<VersionManifestV2?>(null)
    val manifest: StateFlow<VersionManifestV2?> = _manifest.asStateFlow()

    private val _installedVersions = MutableStateFlow<List<String>>(emptyList())
    val installedVersions: StateFlow<List<String>> = _installedVersions.asStateFlow()

    companion object {
        const val MANIFEST_URL = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
        const val RESOURCES_BASE = "https://resources.download.minecraft.net"
    }

    init {
        refreshInstalled()
    }

    fun refreshInstalled() {
        val versionsDir = File(gameRootDir, "versions")
        val list = versionsDir.listFiles()
            ?.filter { it.isDirectory && File(it, "${it.name}.jar").exists() && File(it, "${it.name}.json").exists() }
            ?.map { it.name }
            ?.sortedDescending()
            .orEmpty()
        _installedVersions.value = list
    }

    suspend fun fetchManifest(): Result<VersionManifestV2> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url(MANIFEST_URL).get().build()
            val body = http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Manifest HTTP ${resp.code}")
                resp.body?.string() ?: error("Empty manifest")
            }
            val parsed = json.decodeFromString<VersionManifestV2>(body)
            _manifest.value = parsed
            parsed
        }
    }

    suspend fun installVersion(summary: VersionSummary): Result<VersionDetail> = withContext(Dispatchers.IO) {
        runCatching {
            val versionDir = File(gameRootDir, "versions/${summary.id}").apply { mkdirs() }
            val jsonFile = File(versionDir, "${summary.id}.json")
            downloadManager.downloadFile(
                taskId = "json_${summary.id}",
                label = "${summary.id} metadata",
                url = summary.url,
                destination = jsonFile,
                expectedSha1 = summary.sha1
            ).getOrThrow()

            val detail = json.decodeFromString<VersionDetail>(jsonFile.readText())

            // Client JAR
            val clientJar = File(versionDir, "${summary.id}.jar")
            downloadManager.downloadFile(
                taskId = "client_${summary.id}",
                label = "Minecraft ${summary.id} client",
                url = detail.downloads.client.url,
                destination = clientJar,
                expectedSha1 = detail.downloads.client.sha1
            ).getOrThrow()

            // Libraries
            val libRoot = File(gameRootDir, "libraries")
            coroutineScope {
                detail.libraries.mapNotNull { it.downloads?.artifact }.chunked(6).forEach { batch ->
                    batch.map { art ->
                        async {
                            val target = File(libRoot, art.path)
                            downloadManager.downloadFile(
                                taskId = "lib_${art.sha1}",
                                label = target.name,
                                url = art.url,
                                destination = target,
                                expectedSha1 = art.sha1
                            ).getOrThrow()
                        }
                    }.awaitAll()
                }
            }

            // Asset Index & Objects
            val indexFile = File(gameRootDir, "assets/indexes/${detail.assetIndex.id}.json")
            downloadManager.downloadFile(
                taskId = "asset_idx_${detail.assetIndex.id}",
                label = "Assets index ${detail.assetIndex.id}",
                url = detail.assetIndex.url,
                destination = indexFile,
                expectedSha1 = detail.assetIndex.sha1
            ).getOrThrow()

            val objectsObj = json.parseToJsonElement(indexFile.readText())
                .jsonObject["objects"]!!.jsonObject
            val objectsDir = File(gameRootDir, "assets/objects")

            coroutineScope {
                objectsObj.entries.chunked(12).forEach { batch ->
                    batch.map { (name, elem) ->
                        async {
                            val hash = elem.jsonObject["hash"]!!.jsonPrimitive.content
                            val prefix = hash.substring(0, 2)
                            val dest = File(objectsDir, "$prefix/$hash")
                            if (!dest.exists()) {
                                downloadManager.downloadFile(
                                    taskId = "asset_$hash",
                                    label = name.substringAfterLast('/'),
                                    url = "$RESOURCES_BASE/$prefix/$hash",
                                    destination = dest,
                                    expectedSha1 = hash
                                ).getOrThrow()
                            }
                        }
                    }.awaitAll()
                }
            }

            refreshInstalled()
            detail
        }
    }

    fun loadLocalDetail(versionId: String): VersionDetail? {
        val f = File(gameRootDir, "versions/$versionId/$versionId.json")
        if (!f.exists()) return null
        return runCatching { json.decodeFromString<VersionDetail>(f.readText()) }.getOrNull()
    }
}
