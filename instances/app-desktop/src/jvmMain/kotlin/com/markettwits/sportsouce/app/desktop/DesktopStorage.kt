package com.markettwits.sportsouce.app.desktop

import com.markettwits.buildkonfig.SportsauceEnvironment
import com.markettwits.cahce.InStorageCacheDirectory
import com.markettwits.cahce.InStorageFileDirectory
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardOpenOption.CREATE
import java.nio.file.StandardOpenOption.WRITE
import java.nio.file.attribute.PosixFilePermissions
import java.nio.file.attribute.UserPrincipal

internal fun initializeDesktopStorage(environment: SportsauceEnvironment) {
    val home = Path.of(System.getProperty("user.home"))
    val root = home.resolve(if (environment.isDev) ".sportsauce-dev" else ".sportsauce")
    val data = Files.createDirectories(root.resolve("data"))
    val cache = Files.createDirectories(root.resolve("cache"))
    if (!environment.isDev) {
        migrateDesktopStorage(Path.of(System.getProperty("java.io.tmpdir")), data, cache, Files.getOwner(home))
    }
    InStorageCacheDirectory.path = cache.toString()
    InStorageFileDirectory.path = data.toString()
}

internal fun migrateDesktopStorage(
    legacy: Path,
    data: Path,
    cache: Path,
    owner: UserPrincipal,
) {
    val marker = data.resolve(".legacy-storage-migrated")
    if (Files.exists(marker, NOFOLLOW_LINKS)) return

    FileChannel.open(data.resolve(".legacy-storage-lock"), CREATE, WRITE).use { channel ->
        channel.lock().use {
            if (Files.exists(marker, NOFOLLOW_LINKS)) return

            val files = mapOf(
                "sportsouce.auth.credential" to data,
                "sportsouce.auth.user.info" to data,
                "sportsouce.settings" to data,
                "sportsouce.guest-welcome-v1" to data,
                "sportsouce.shop.cart" to cache,
            )
            for ((name, directory) in files) {
                val source = legacy.resolve(name)
                val target = directory.resolve(name)
                if (Files.exists(target, NOFOLLOW_LINKS) || !Files.isRegularFile(source, NOFOLLOW_LINKS) ||
                    Files.getOwner(source, NOFOLLOW_LINKS) != owner
                ) continue

                val temp = if (Files.getFileStore(directory).supportsFileAttributeView("posix")) {
                    val permissions = PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------"))
                    Files.createTempFile(directory, ".migration-", ".tmp", permissions)
                } else {
                    Files.createTempFile(directory, ".migration-", ".tmp")
                }
                try {
                    Files.newInputStream(source, NOFOLLOW_LINKS).use { input ->
                        Files.newOutputStream(temp).use { output -> input.copyTo(output) }
                    }
                    Files.move(temp, target, ATOMIC_MOVE)
                } finally {
                    Files.deleteIfExists(temp)
                }
            }
            Files.createFile(marker)
        }
    }
}
