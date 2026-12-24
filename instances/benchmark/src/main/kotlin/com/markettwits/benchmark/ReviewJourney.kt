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

// Separate from the profile journey. Wait for navigation, never for image success:
// unavailable photos and timeouts are part of the measured sample.
internal fun MacrobenchmarkScope.openPastStarts() {
    awaitNode("nav_starts").click()
    awaitNode("starts_tabs")
    android.os.SystemClock.sleep(4_000)
    checkNotNull(device.wait(Until.findObject(By.text("Прошедшие").pkg(Target)), 5_000)) {
        "Past tab missing in $Target"
    }.click()
}

internal fun MacrobenchmarkScope.scrollPosters(fast: Boolean) {
    val x = device.displayWidth / 2
    val top = device.displayHeight * 22 / 100
    val bottom = device.displayHeight * 77 / 100
    repeat(4) { step ->
        check(device.currentPackageName == Target) { "Lost benchmark window" }
        val reverse = fast && step >= 2
        // UiDevice.swipe uses steps. A busy renderer can stretch 140 steps into several seconds.
        val from = if (reverse) top else bottom
        val to = if (reverse) bottom else top
        val duration = if (fast) 110 else 700
        device.executeShellCommand("input swipe $x $from $x $to $duration")
        android.os.SystemClock.sleep(if (fast) 150 else 1_000)
    }
    android.os.SystemClock.sleep(5_000)
}
