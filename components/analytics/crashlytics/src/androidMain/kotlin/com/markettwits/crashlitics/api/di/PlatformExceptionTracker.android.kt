package com.markettwits.crashlitics.api.di

import com.markettwits.crashlitics.api.tracker.ExceptionTracker
import com.markettwits.crashlitics.tracker.TracerExceptionTracker

actual val platformExceptionTracker: ExceptionTracker = TracerExceptionTracker()
