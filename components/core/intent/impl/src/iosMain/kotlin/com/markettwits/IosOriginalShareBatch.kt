@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.markettwits

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.contentType
import io.ktor.utils.io.readAvailable
import kotlinx.cinterop.*
import kotlinx.coroutines.*
import platform.Foundation.*
import platform.posix.*
import kotlin.coroutines.resume

internal class IosOriginalShareBatch : OriginalShareBatch {
    private val directory = NSTemporaryDirectory() + "sportsauce-originals-" + NSUUID().UUIDString

    init {
        check(NSFileManager.defaultManager.createDirectoryAtPath(directory, true, null, null))
    }

    override suspend fun download(url: String, index: Int, onBytes: (Long) -> Unit): OriginalShareFile =
        withContext(Dispatchers.IO) {
            client.prepareGet(url).execute { response ->
                val type = response.contentType()?.withoutParameters()?.toString()
                val suffix = when (type) {
                    "image/jpeg" -> "jpg"
                    "image/png" -> "png"
                    "image/webp" -> "webp"
                    "image/heic" -> "heic"
                    "image/avif" -> "avif"
                    else -> error("Unsupported photo format")
                }
                val path = "$directory/photo-${index + 1}.$suffix"
                val channel = response.bodyAsChannel()
                val file = checkNotNull(fopen(path, "wb"))
                var count = 0L
                try {
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        ensureActive()
                        val size = channel.readAvailable(buffer)
                        if (size < 0) break
                        if (size == 0) continue
                        buffer.usePinned {
                            check(fwrite(it.addressOf(0), 1uL, size.toULong(), file) == size.toULong())
                        }
                        count += size
                        onBytes(count)
                    }
                    check(count > 0 && fflush(file) == 0)
                } finally {
                    fclose(file)
                }
                OriginalShareFile(path, type)
            }
        }

    override suspend fun launch(files: List<OriginalShareFile>) = present(files, save = false)

    override suspend fun save(files: List<OriginalShareFile>): String {
        present(files, save = true)
        return "Файлы"
    }

    private suspend fun present(files: List<OriginalShareFile>, save: Boolean) = withContext(Dispatchers.Main.immediate) {
        val presenter = checkNotNull(IosPresenter.current)
        // The system can still be reading the files after the launching screen disappears.
        withContext(NonCancellable) {
            val completed = suspendCancellableCoroutine<Boolean> { result ->
                presenter.publish(files.map { it.path }, save) { result.resume(it) }
            }
            discard()
            if (!completed) throw CancellationException("Export cancelled")
        }
    }

    override fun discard() {
        NSFileManager.defaultManager.removeItemAtPath(directory, null)
    }

    private companion object {
        val client by lazy {
            HttpClient(Darwin) {
                expectSuccess = true
                install(HttpTimeout) {
                    requestTimeoutMillis = 180_000
                    socketTimeoutMillis = 30_000
                }
            }
        }
    }
}
