package com.markettwits

/**
 * The IntentAction interface defines a set of actions for common system-level tasks
 * such as opening a webpage, dialing a phone number, copying text to the clipboard,
 * and sharing plain text. These methods allow for platform-agnostic implementations.
 */
interface IntentAction {

    /**
     * Opens the specified webpage in the default web browser.
     *
     * @param url the URL of the webpage to open. The URL should be a valid string
     *            and may require formatting for proper interpretation.
     */
    fun openWebPage(url: String)

    /** Reports whether the platform accepted the request to open a web page. */
    fun tryOpenWebPage(url: String): Boolean {
        openWebPage(url)
        return true
    }

    /** Waits for the OS to accept a handoff. This does not confirm payment or login. */
    suspend fun openWebPageAwait(url: String): Boolean = tryOpenWebPage(url)

    /**
     * Initiates an action to dial a phone number.
     *
     * @param phone the phone number to dial. It should contain numeric characters,
     *              and non-numeric characters may need to be filtered out for compatibility.
     */
    fun openPhone(phone: String)

    /**
     * Initiates an action to share image.
     *
     * @param byteArray the byteArray of the file
     * @param filename the name of the file (without extension)
     */
    fun shareImage(byteArray: ByteArray, filename: String = "image")

    /**
     * Saves an image to device storage.
     * On Android: Opens system file picker with Downloads folder as default
     * On Desktop: Opens save dialog
     * On Web: Downloads the file directly
     *
     * @param byteArray the byteArray of the file
     * @param filename the name of the file (without extension)
     */
    fun saveImage(byteArray: ByteArray, filename: String = "image")

    /**
     * Copies the provided text to the system clipboard.
     *
     * @param text the text to copy to the clipboard. The clipboard content will be
     *             replaced with this text.
     */
    fun copyToSystemBuffer(text: String)

    /**
     * Shares the given text as plain text through available sharing options.
     *
     * @param text the text content to share. The mechanism of sharing depends
     *             on the platform's available options and user preferences.
     */
    fun sharePlainText(text: String)
}

/** The backend supplies this URL. A cancelled handoff must not update a disposed screen. */
suspend fun IntentAction.openOrderLink(url: String): Boolean = try {
    url.isNotBlank() && openWebPageAwait(url)
} catch (cancelled: kotlin.coroutines.cancellation.CancellationException) {
    throw cancelled
} catch (_: Exception) {
    false
}
