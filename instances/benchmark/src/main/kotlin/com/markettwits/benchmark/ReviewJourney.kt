package com.markettwits.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until

internal const val Target = "com.markettwits.sportsouce.dev.perf"

internal fun MacrobenchmarkScope.openReview() {
    startActivityAndWait()
    awaitNode("review_actual")
}

private fun MacrobenchmarkScope.awaitNode(tag: String): UiObject2 =
    checkNotNull(device.wait(Until.findObject(By.res(tag).pkg(Target)), 15_000)) {
        "Missing '$tag' in $Target. Check the Dev feed and the selected tab."
    }

internal fun MacrobenchmarkScope.switchTabs() {
    awaitNode("nav_starts").click()
    awaitNode("starts_tabs")
    awaitNode("nav_review").click()
    awaitNode("review_actual")
}

internal fun MacrobenchmarkScope.scrollReview() {
    val x = device.displayWidth / 2
    val y = device.displayHeight
    device.swipe(x, y * 3 / 4, x, y / 4, 60)
    device.waitForIdle(1_000)
    device.swipe(x, y / 4, x, y * 3 / 4, 60)
    device.waitForIdle(1_000)
}
