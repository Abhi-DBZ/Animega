// Adapted from Cloudstream (https://github.com/recloudstream/cloudstream), GPL-3.0

package com.lagradost.cloudstream3.plugins

import android.content.Context
import android.content.res.Resources

/** A Cloudstream extension that needs more of Android than [BasePlugin] gives it. */
abstract class Plugin : BasePlugin() {

    @Throws(Throwable::class)
    open fun load(context: Context) {
        load()
    }

    /** Its own resources, if it was built with any. */
    var resources: Resources? = null

    /** Opens the settings of the extension, if it has any. */
    var openSettings: ((context: Context) -> Unit)? = null
}
