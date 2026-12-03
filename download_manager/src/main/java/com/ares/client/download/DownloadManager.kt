package com.ares.client.download

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class DownloadTaskState(
    val id: String,
    val label: String,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val status: Status,
    val error: String? = null
) {
    enum class Status { QUEUED, DOWNLOADING, VERIFYING, COMPLETED, CANCELLED, FAILED }
    val progress: Float
        get() = if (totalBytes > 0) (bytesDownloaded.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
}

class AresDownloadManager(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
) {
    private val _tasks = MutableStateFlow<Map<String, DownloadTaskState>>(emptyMap())
    val tasks: StateFlow<Map<String, DownloadTaskState>> = _tasks.asStateFlow()

    private val activeJobs = ConcurrentHashMap<String, Job>()

    fun cancel(taskId: String) {
        activeJobs[taskId]?.cancel()
        updateTask(taskId) { it.copy(status = DownloadTaskState.Status.CANCELLED) }
    }

    suspend fun downloadFile(
        taskId: String,
        label: String,
        url: String,
        destination: File,
        expectedSha1: String? = null
    ): Result<File> = withContext(Dispatchers.IO) {
        val job = coroutineContext[Job]
        if (job != null) activeJobs[taskId] = job

        try {
            destination.parentFile?.mkdirs()
            if (destination.exists() && expectedSha1 != null && sha1(destination).equals(expectedSha1, true)) {
                updateTask(taskId, label, destination.length(), destination.length(), DownloadTaskState.Status.COMPLETED)
                return@withContext Result.success(destination)
            }

            val partFile = File(destination.parentFile, "${destination.name}.part")
            val existingLength = if (partFile.exists()) partFile.length() else 0L

            val requestBuilder = Request.Builder().url(url)
            if (existingLength > 0L) {
                requestBuilder.addHeader("Range", "bytes=$existingLength-")
            }

            updateTask(taskId, label, existingLength, -1L, DownloadTaskState.Status.DOWNLOADING)

            client.newCall(requestBuilder.build()).execute().use { response ->
                val isPartial = response.code == 206
                if (!response.isSuccessful && !isPartial) {
                    throw IllegalStateException("HTTP ${response.code} for $url")
                }

                val body = response.body ?: throw IllegalStateException("Empty body for $url")
                val totalBytes = if (isPartial) {
                    existingLength + body.contentLength()
                } else {
                    if (partFile.exists()) partFile.delete()
                    body.contentLength()
                }

                val startOffset = if (isPartial) existingLength else 0L
                var downloaded = startOffset

                RandomAccessFile(partFile, "rw").use { raf ->
                    raf.seek(startOffset)
                    val buffer = ByteArray(16 * 1024)
                    body.byteStream().use { input ->
                        while (isActive) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            raf.write(buffer, 0, read)
                            downloaded += read
                            updateTask(taskId, label, downloaded, totalBytes, DownloadTaskState.Status.DOWNLOADING)
                        }
                    }
                }

                if (!isActive) throw CancellationException("Download cancelled")
            }

            if (expectedSha1 != null) {
                updateTask(taskId) { it.copy(status = DownloadTaskState.Status.VERIFYING) }
                val actual = sha1(partFile)
                if (!actual.equals(expectedSha1, ignoreCase = true)) {
                    partFile.delete()
                    throw SecurityException("SHA-1 mismatch for ${destination.name}: expected $expectedSha1, got $actual")
                }
            }

            if (destination.exists()) destination.delete()
            if (!partFile.renameTo(destination)) {
                partFile.copyTo(destination, overwrite = true)
                partFile.delete()
            }

            updateTask(taskId, label, destination.length(), destination.length(), DownloadTaskState.Status.COMPLETED)
            Result.success(destination)
        } catch (ce: CancellationException) {
            updateTask(taskId) { it.copy(status = DownloadTaskState.Status.CANCELLED) }
            Result.failure(ce)
        } catch (t: Throwable) {
            updateTask(taskId) {
                it.copy(status = DownloadTaskState.Status.FAILED, error = t.message ?: "Download failed")
            }
            Result.failure(t)
        } finally {
            activeJobs.remove(taskId)
        }
    }

    private fun updateTask(
        id: String,
        label: String,
        downloaded: Long,
        total: Long,
        status: DownloadTaskState.Status
    ) {
        _tasks.value = _tasks.value + (id to DownloadTaskState(id, label, downloaded, total, status))
    }

    private fun updateTask(id: String, transform: (DownloadTaskState) -> DownloadTaskState) {
        val current = _tasks.value[id] ?: return
        _tasks.value = _tasks.value + (id to transform(current))
    }

    companion object {
        fun sha1(file: File): String {
            val md = MessageDigest.getInstance("SHA-1")
            file.inputStream().use { input ->
                val buf = ByteArray(8192)
                while (true) {
                    val read = input.read(buf)
                    if (read == -1) break
                    md.update(buf, 0, read)
                }
            }
            return md.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
