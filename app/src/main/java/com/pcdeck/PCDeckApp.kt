package com.pcdeck

import android.app.Application
import android.app.Activity
import android.os.Bundle
import com.pcdeck.data.SettingsStore

class PCDeckApp : Application(), Application.ActivityLifecycleCallbacks {
    lateinit var store: SettingsStore
        private set

    override fun onCreate() {
        super.onCreate()
        store = SettingsStore(this)
        registerActivityLifecycleCallbacks(this)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}
