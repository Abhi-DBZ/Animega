// Adapted from Cloudstream (https://github.com/recloudstream/cloudstream), GPL-3.0

package com.lagradost.cloudstream3

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import java.lang.ref.WeakReference

/** Gives Cloudstream extensions the screen that is open, for their dialogs and messages. */
object CommonActivity {

    private var current: WeakReference<Activity>? = null

    val activity: Activity?
        get() = current?.get()?.takeUnless { it.isFinishing || it.isDestroyed }

    internal fun track(application: Application) {
        application.registerActivityLifecycleCallbacks(
            object : Application.ActivityLifecycleCallbacks {
                override fun onActivityResumed(activity: Activity) {
                    if (activity is FragmentActivity) current = WeakReference(activity)
                }

                override fun onActivityDestroyed(activity: Activity) {
                    if (current?.get() === activity) current = null
                }

                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
                override fun onActivityStarted(activity: Activity) = Unit
                override fun onActivityPaused(activity: Activity) = Unit
                override fun onActivityStopped(activity: Activity) = Unit
                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            },
        )
    }

    fun showToast(message: String?, duration: Int? = null) {
        showToast(activity, message, duration)
    }

    fun showToast(act: Activity?, message: String?, duration: Int? = null) {
        if (act == null || message.isNullOrBlank()) return
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(act, message.trim(), duration ?: Toast.LENGTH_SHORT).show()
        }
    }
}
