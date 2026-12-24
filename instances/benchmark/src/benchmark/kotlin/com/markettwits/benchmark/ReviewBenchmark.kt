package com.markettwits.benchmark

import androidx.benchmark.ExperimentalBenchmarkConfigApi
import androidx.benchmark.ExperimentalConfig
import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.benchmark.perfetto.ExperimentalPerfettoCaptureApi
import androidx.benchmark.perfetto.PerfettoConfig
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalBenchmarkConfigApi::class, ExperimentalPerfettoCaptureApi::class)
@RunWith(AndroidJUnit4::class)
class ReviewBenchmark {
    @get:Rule val rule = MacrobenchmarkRule()

    private val baseline = CompilationMode.Partial(baselineProfileMode = BaselineProfileMode.Require)

    // Avoid waiting for unrelated track_event producers on the device. Both metrics
    // use FrameTimeline and the activity, UI and RenderThread slices from atrace.
    private val capture = ExperimentalConfig(
        perfettoConfig = PerfettoConfig.Text(
            """
            buffers { size_kb: 32768 fill_policy: RING_BUFFER }
            data_sources { config { name: "android.surfaceflinger.frametimeline" } }
            data_sources { config { name: "linux.process_stats" process_stats_config { scan_all_processes_on_start: true } } }
            data_sources { config {
                name: "linux.ftrace"
                ftrace_config {
                    ftrace_events: "sched/sched_switch"
                    ftrace_events: "sched/sched_waking"
                    ftrace_events: "task/task_rename"
                    atrace_categories: "am"
                    atrace_categories: "wm"
                    atrace_categories: "gfx"
                    atrace_categories: "view"
                    atrace_apps: "$Target"
                }
            } }
            """.trimIndent(),
        ),
    )

    @Test fun coldWithoutProfile() = startup(CompilationMode.None())
    @Test fun coldWithProfile() = startup(baseline)

    private fun startup(mode: CompilationMode) = rule.measureRepeated(
        packageName = Target,
        experimentalConfig = capture,
        metrics = listOf(StartupTimingMetric(), FrameTimingMetric()),
        compilationMode = mode,
        startupMode = StartupMode.COLD,
        iterations = 5,
        setupBlock = { pressHome() },
    ) { openReview() }

    @Test fun tabs() = rule.measureRepeated(
        packageName = Target,
        experimentalConfig = capture,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = baseline,
        iterations = 5,
        setupBlock = { openReview() },
    ) { switchTabs() }

    @Test fun scroll() = rule.measureRepeated(
        packageName = Target,
        experimentalConfig = capture,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = baseline,
        iterations = 5,
        setupBlock = { openReview() },
    ) { scrollReview() }

    @Test fun pastPosters() = rule.measureRepeated(
        packageName = Target,
        experimentalConfig = capture,
        metrics = listOf(StartupTimingMetric(), FrameTimingMetric()),
        compilationMode = baseline,
        startupMode = StartupMode.COLD,
        iterations = 5,
        setupBlock = { pressHome() },
    ) {
        openReview()
        android.os.SystemClock.sleep(5_000)
        openPastStarts()
        android.os.SystemClock.sleep(6_000)
        scrollPosters(fast = false)
    }

    @Test fun reversePosterScroll() = rule.measureRepeated(
        packageName = Target,
        experimentalConfig = capture,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = baseline,
        iterations = 5,
        setupBlock = {
            killProcess()
            openReview()
            openPastStarts()
            android.os.SystemClock.sleep(6_000)
        },
    ) { scrollPosters(fast = true) }
}
