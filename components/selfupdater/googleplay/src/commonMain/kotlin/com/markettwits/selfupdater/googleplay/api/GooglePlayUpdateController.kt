package com.markettwits.selfupdater.googleplay.api

internal enum class PlayAvailability { Available, InProgress, NotAvailable, Unknown }

internal data class PlayUpdateSnapshot<T>(
    val handle: T,
    val availability: PlayAvailability,
    val immediateAllowed: Boolean,
    val downloaded: Boolean,
    val versionCode: Int,
)

internal interface PlayUpdateGateway<T> {
    suspend fun getUpdateInfo(): PlayUpdateSnapshot<T>
    fun startImmediateUpdate(handle: T): Boolean
}

internal sealed interface PlayCheckResult {
    data object Started : PlayCheckResult
    data object ReadyToComplete : PlayCheckResult
    data object NoUpdate : PlayCheckResult
    data object Unavailable : PlayCheckResult
    data class Retry(val versionCode: Int) : PlayCheckResult
}

/** Each call obtains a fresh Play update token. The chosen flow and its permission always match. */
internal class GooglePlayUpdateController<T>(private val gateway: PlayUpdateGateway<T>) {
    private var immediateStarted = false

    suspend fun check(): PlayCheckResult = evaluate(resuming = false)

    suspend fun resume(): PlayCheckResult = evaluate(resuming = true)

    private suspend fun evaluate(resuming: Boolean): PlayCheckResult {
        val info = gateway.getUpdateInfo()
        val result = if (info.downloaded) PlayCheckResult.ReadyToComplete else when (info.availability) {
            PlayAvailability.NotAvailable -> PlayCheckResult.NoUpdate
            PlayAvailability.Unknown -> PlayCheckResult.Unavailable
            PlayAvailability.InProgress -> start(info.handle)
            PlayAvailability.Available -> when {
                !info.immediateAllowed -> if (resuming) PlayCheckResult.NoUpdate else PlayCheckResult.Unavailable
                !resuming -> start(info.handle)
                // Play returned without installing. Offer a retry instead of reopening the dialog.
                immediateStarted -> PlayCheckResult.Retry(info.versionCode)
                else -> PlayCheckResult.NoUpdate
            }
        }
        when (result) {
            PlayCheckResult.Started -> immediateStarted = true
            PlayCheckResult.NoUpdate, PlayCheckResult.ReadyToComplete -> immediateStarted = false
            is PlayCheckResult.Retry, PlayCheckResult.Unavailable -> Unit
        }
        return result
    }

    private fun start(handle: T): PlayCheckResult =
        if (gateway.startImmediateUpdate(handle)) PlayCheckResult.Started else PlayCheckResult.Unavailable
}
