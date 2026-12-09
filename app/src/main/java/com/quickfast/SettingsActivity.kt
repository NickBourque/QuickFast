package com.quickfast

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableIntStateOf
import com.quickfast.ui.QuickFastTheme
import com.quickfast.ui.SettingsScreen

/** Launcher screen and widget configuration screen (same thing). Changes apply immediately. */
class SettingsActivity : ComponentActivity() {

    /** Bumped on every resume so the UI re-reads things that can change outside the app. */
    private val resumeTick = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // When opened to configure a newly placed widget, report success right away so backing
        // out still keeps the widget: settings are global and have sensible defaults.
        val widgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        val isWidgetConfig = widgetId != AppWidgetManager.INVALID_APPWIDGET_ID
        if (isWidgetConfig) {
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        }

        Notifier.ensureChannels(this)
        QuickFastSync.refresh(this, fromAlarm = false)

        setContent {
            QuickFastTheme {
                SettingsScreen(
                    isWidgetConfig = isWidgetConfig,
                    resumeTick = resumeTick.intValue,
                    onDone = ::finish,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Permission may have been revoked from system settings while we were away.
        if (Prefs.notificationsEnabled(this) && !Notifier.hasPermission(this)) {
            Prefs.setNotificationsEnabled(this, false)
        }
        resumeTick.intValue++
    }
}
