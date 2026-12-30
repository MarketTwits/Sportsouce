package com.markettwits.core_ui.items.image

import coil3.disk.DiskCache
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CompletableDeferred
import okio.FileSystem
import okio.Path

/**
 * Keeps a single Coil cache on this directory. A limit change waits for existing readers and
 * writers to finish before reopening the same journal with the new size.
 */
internal class ResizableImageDiskCache(
    override val directory: Path,
    private val limit: () -> Long?,
) : DiskCache {
    private val lock = SynchronizedObject()
    private var cache: DiskCache? = null
    private var leases = 0
    private var closed = false
    private var waitingForReaders: CompletableDeferred<Unit>? = null

    override val fileSystem: FileSystem get() = FileSystem.SYSTEM
    override val maxSize: Long get() = limit() ?: 0
    override val size: Long get() = synchronized(lock) {
        currentCache()?.size ?: cache?.size ?: 0
    }

    suspend fun measure(): Long {
        while (true) {
            val pending = synchronized(lock) {
                val current = currentCache()
                if (current != null || closed || leases == 0) return current?.size ?: 0
                waitingForReaders ?: CompletableDeferred<Unit>().also { waitingForReaders = it }
            }
            pending.await()
        }
    }

    private fun currentCache(): DiskCache? {
        if (closed) return null
        val bytes = limit() ?: return null
        val previous = cache
        if (previous?.maxSize == bytes) return previous
        if (leases > 0) return null

        previous?.shutdown()
        cache = null
        val next = buildCache(bytes)
        if (next.size <= bytes) return next.also { cache = it }

        // Coil trims on close. Initialize the journal with the new limit before closing.
        next.shutdown()
        return buildCache(bytes).also { cache = it }
    }

    private fun buildCache(bytes: Long) =
        DiskCache.Builder().directory(directory).fileSystem(fileSystem).maxSizeBytes(bytes).build()

    override fun openSnapshot(key: String): DiskCache.Snapshot? = synchronized(lock) {
        currentCache()?.openSnapshot(key)?.let {
            leases++
            Snapshot(it)
        }
    }

    override fun openEditor(key: String): DiskCache.Editor? = synchronized(lock) {
        currentCache()?.openEditor(key)?.let {
            leases++
            Editor(it)
        }
    }

    override fun remove(key: String): Boolean = synchronized(lock) {
        (currentCache() ?: cache)?.remove(key) ?: false
    }

    override fun clear() {
        synchronized(lock) { (currentCache() ?: cache)?.clear() }
    }

    override fun shutdown() = synchronized(lock) {
        closed = true
        if (leases == 0) closeCache()
    }

    private fun closeCache() {
        cache?.shutdown()
        cache = null
    }

    private fun release() {
        leases--
        if (leases == 0) {
            if (closed) closeCache()
            waitingForReaders?.complete(Unit)
            waitingForReaders = null
        }
    }

    private abstract inner class Lease {
        private var finished = false

        // A successful handoff transfers the lease to the returned reader or writer.
        protected fun <T> finish(operation: () -> T?): T? = synchronized(lock) {
            if (finished) return null
            finished = true
            var transferred: T? = null
            try {
                operation().also { transferred = it }
            } finally {
                if (transferred == null) release()
            }
        }
    }

    private inner class Snapshot(private val snapshot: DiskCache.Snapshot) : Lease(), DiskCache.Snapshot {
        override val metadata get() = snapshot.metadata
        override val data get() = snapshot.data

        override fun close() {
            finish<Nothing> {
                snapshot.close()
                null
            }
        }

        override fun closeAndOpenEditor(): DiskCache.Editor? = finish { snapshot.closeAndOpenEditor()?.let(::Editor) }
    }

    private inner class Editor(private val editor: DiskCache.Editor) : Lease(), DiskCache.Editor {
        override val metadata get() = editor.metadata
        override val data get() = editor.data

        override fun commit() {
            finish<Nothing> {
                editor.commit()
                null
            }
        }

        override fun commitAndOpenSnapshot(): DiskCache.Snapshot? = finish { editor.commitAndOpenSnapshot()?.let(::Snapshot) }

        override fun abort() {
            finish<Nothing> {
                editor.abort()
                null
            }
        }
    }
}
