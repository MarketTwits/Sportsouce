package com.markettwits.sportsouce.profile.authorized.receipts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import com.markettwits.IosPresenter

@Composable
internal actual fun ReceiptDocument(html: String, modifier: Modifier) {
    val document = receiptDisplayHtml(html, rememberReceiptDocumentColors())
    val presenter = IosPresenter.current ?: return
    key(document) {
        UIKitView(factory = { presenter.receipt(document) }, modifier = modifier)
    }
}
