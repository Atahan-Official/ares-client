package com.ares.client.versions

import kotlinx.serialization.Serializable

@Serializable
data class VersionManifestV2(
    val latest: LatestVersions,
    val versions: List<VersionSummary>
)

@Serializable
data class LatestVersions(
    val release: String,
    val snapshot: String
)

@Serializable
data class VersionSummary(
    val id: String,
    val type: String, // release, snapshot, old_beta, old_alpha
    val url: String,
    val time: String,
    val releaseTime: String,
    val sha1: String
)

@Serializable
data class VersionDetail(
    val id: String,
    val type: String,
    val mainClass: String,
    val assets: String,
    val assetIndex: AssetIndexRef,
    val downloads: VersionDownloads,
    val libraries: List<LibraryEntry> = emptyList(),
    val javaVersion: JavaVersionRef? = null
)

@Serializable
data class AssetIndexRef(
    val id: String,
    val sha1: String,
    val size: Long,
    val url: String
)

@Serializable
data class VersionDownloads(
    val client: DownloadArtifact
)

@Serializable
data class DownloadArtifact(
    val sha1: String,
    val size: Long,
    val url: String
)

@Serializable
data class LibraryEntry(
    val name: String,
    val downloads: LibraryDownloads? = null
)

@Serializable
data class LibraryDownloads(
    val artifact: LibraryArtifact? = null
)

@Serializable
data class LibraryArtifact(
    val path: String,
    val sha1: String,
    val size: Long,
    val url: String
)

@Serializable
data class JavaVersionRef(
    val majorVersion: Int
)

@Serializable
data class GameInstance(
    val id: String,
    val name: String,
    val minecraftVersion: String,
    val loaderType: String = "Vanilla",
    val loaderVersion: String? = null,
    val gameDirPath: String
)
