package com.brian.chorebuddy.work

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Installing an update stops the app; restore the widget's refresh alarms. */
class UpdateReplacedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            RefreshScheduler.catchUp(context)
        }
    }
}
