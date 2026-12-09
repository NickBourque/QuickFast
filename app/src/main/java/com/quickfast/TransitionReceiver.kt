package com.quickfast

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Fires at each phase boundary, and after reboot / clock or timezone changes. */
class TransitionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        QuickFastSync.refresh(context, fromAlarm = intent.action == ACTION_PHASE_CHANGE)
    }

    companion object {
        const val ACTION_PHASE_CHANGE = "com.quickfast.action.PHASE_CHANGE"
    }
}
