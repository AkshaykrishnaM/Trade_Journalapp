package com.example

import android.app.Activity
import android.app.Application
import android.os.Bundle
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@HiltAndroidApp
class BacktestApplication : Application() {

    private var startedActivityCount = 0
    private var isConfigChanging = false
    private var wasInBackground = false

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}

            override fun onActivityStarted(activity: Activity) {
                val wasZero = startedActivityCount == 0
                startedActivityCount++
                if (wasZero) {
                    if (suppressNextResumeTrigger) {
                        suppressNextResumeTrigger = false
                        wasInBackground = false
                    } else if (wasInBackground && !isConfigChanging) {
                        _foregroundSessionToken.value = _foregroundSessionToken.value + 1L
                    }
                    wasInBackground = false
                    isConfigChanging = false
                }
            }

            override fun onActivityResumed(activity: Activity) {}
            override fun onActivityPaused(activity: Activity) {}

            override fun onActivityStopped(activity: Activity) {
                startedActivityCount = (startedActivityCount - 1).coerceAtLeast(0)
                isConfigChanging = activity.isChangingConfigurations
                if (startedActivityCount == 0 && !isConfigChanging) {
                    wasInBackground = true
                }
            }

            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
    }

    companion object {
        // Starts at 1L for initial cold launch session; increments only on genuine background -> foreground transitions.
        private val _foregroundSessionToken = MutableStateFlow(1L)
        val foregroundSessionToken: StateFlow<Long> = _foregroundSessionToken.asStateFlow()

        @Volatile
        private var suppressNextResumeTrigger: Boolean = false

        /**
         * Call before launching Photo Picker, Camera, SAF document picker, external browser,
         * or system permission dialogs so returning to EdgePrinter does not falsely re-trigger
         * the opening discipline modal.
         */
        fun suppressNextForegroundTrigger() {
            suppressNextResumeTrigger = true
        }
    }
}
