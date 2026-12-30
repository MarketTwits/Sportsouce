package com.markettwits.crashlitics.api.di

import com.markettwits.crashlitics.api.tracker.EmptyExceptionTracker
import com.markettwits.crashlitics.api.tracker.ExceptionTracker

actual val platformExceptionTracker: ExceptionTracker = EmptyExceptionTracker()
