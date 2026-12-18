package com.markettwits.crashlitics.tracker

import android.util.Log
import com.markettwits.crashlitics.api.tracker.ExceptionTracker
import ru.ok.tracer.Tracer
import ru.ok.tracer.crash.report.TracerCrashReport

internal class TracerExceptionTracker : ExceptionTracker {

    override fun reportException(exception: Throwable, key: String?) = withTracer {
        TracerCrashReport.report(exception, key)
    }

    override fun setLog(message: String) = withTracer {
        TracerCrashReport.log(message)
    }

    override fun setUserId(userId: String) = withTracer {
        Tracer.setUserId(userId)
    }

    override fun setKey(key: Pair<String, String>) = withTracer {
        Tracer.setKey(key.first, key.second)
    }

    private inline fun withTracer(action: () -> Unit) {
        try {
            action()
        } catch (failure: Exception) {
            Log.w("TracerExceptionTracker", "Tracer call failed (${failure.javaClass.simpleName})")
        }
    }
}
