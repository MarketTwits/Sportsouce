package com.markettwits.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 33)
class GenerateProfile {
    @get:Rule val rule = BaselineProfileRule()

    @Test
    fun reviewAndStarts() = rule.collect(
        packageName = Target,
        maxIterations = 5,
        stableIterations = 2,
        // Library profiles already ship in their AARs. Keep only our own classes.
        filterPredicate = { it.substringBefore("->").contains("Lcom/markettwits/") },
    ) {
        pressHome()
        openReview()
        switchTabs()
        scrollReview()
    }
}
