package com.quickfast

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.slider.Slider

/** Launcher screen and widget configuration screen (same thing). Changes apply immediately. */
class SettingsActivity : AppCompatActivity() {

    private lateinit var statusCard: MaterialCardView
    private lateinit var statusIcon: ImageView
    private lateinit var statusTitle: TextView
    private lateinit var statusDetail: TextView
    private lateinit var ratioGroup: ChipGroup
    private lateinit var fastingSlider: Slider
    private lateinit var ratioLabel: TextView
    private lateinit var timeline: TimelineView
    private lateinit var windowLabel: TextView
    private lateinit var wrapNote: TextView
    private lateinit var notifySwitch: MaterialSwitch
    private lateinit var modeGroup: RadioGroup
    private lateinit var previewButton: Button

    private var schedule = FastingSchedule.DEFAULT
    private var binding = false

    private val handler = Handler(Looper.getMainLooper())
    private val statusTicker = object : Runnable {
        override fun run() {
            bindStatus()
            handler.postDelayed(this, 1_000)
        }
    }

    private val askNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                Prefs.setNotificationsEnabled(this, false)
                Toast.makeText(this, R.string.notif_permission_denied, Toast.LENGTH_LONG).show()
            }
            bindNotifications()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val root = findViewById<View>(R.id.root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.updatePadding(top = bars.top, bottom = bars.bottom, left = bars.left, right = bars.right)
            insets
        }

        // When launched to configure a newly placed widget, report success right away so
        // backing out still keeps the widget (settings are global and have sensible defaults).
        val widgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        }

        Notifier.ensureChannels(this)

        statusCard = findViewById(R.id.status_card)
        statusIcon = findViewById(R.id.status_icon)
        statusTitle = findViewById(R.id.status_title)
        statusDetail = findViewById(R.id.status_detail)
        ratioGroup = findViewById(R.id.ratio_group)
        fastingSlider = findViewById(R.id.fasting_slider)
        ratioLabel = findViewById(R.id.ratio_label)
        timeline = findViewById(R.id.timeline)
        windowLabel = findViewById(R.id.window_label)
        wrapNote = findViewById(R.id.wrap_note)
        notifySwitch = findViewById(R.id.notify_switch)
        modeGroup = findViewById(R.id.notify_mode)
        previewButton = findViewById(R.id.preview_notification)

        schedule = Prefs.schedule(this)

        // Ratio presets
        ratioGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            if (binding) return@setOnCheckedStateChangeListener
            val chip = checkedIds.firstOrNull()?.let { group.findViewById<Chip>(it) } ?: return@setOnCheckedStateChangeListener
            val fastingHours = (chip.tag as String).toInt()
            setSchedule(schedule.withFastingHours(fastingHours), commit = true)
        }

        // Custom ratio
        fastingSlider.setLabelFormatter { v -> getString(R.string.slider_label, v.toInt(), 24 - v.toInt()) }
        fastingSlider.addOnChangeListener { _, value, fromUser ->
            if (fromUser && !binding) setSchedule(schedule.withFastingHours(value.toInt()), commit = true)
        }

        // Window position
        timeline.onWindowDragged = { setSchedule(it, commit = false) }
        timeline.onWindowCommitted = { setSchedule(it, commit = true) }
        findViewById<Button>(R.id.shift_earlier).setOnClickListener {
            setSchedule(schedule.shiftedBy(-TimelineView.SNAP_MINUTES), commit = true)
        }
        findViewById<Button>(R.id.shift_later).setOnClickListener {
            setSchedule(schedule.shiftedBy(TimelineView.SNAP_MINUTES), commit = true)
        }

        // Notifications
        notifySwitch.setOnCheckedChangeListener { _, checked ->
            if (binding) return@setOnCheckedChangeListener
            Prefs.setNotificationsEnabled(this, checked)
            if (checked && !Notifier.hasPermission(this) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                askNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            bindNotifications()
        }
        modeGroup.setOnCheckedChangeListener { _, id ->
            if (binding) return@setOnCheckedChangeListener
            val mode = when (id) {
                R.id.mode_vibrate -> NotifyMode.VIBRATE
                R.id.mode_silent -> NotifyMode.SILENT
                else -> NotifyMode.SOUND
            }
            Prefs.setNotifyMode(this, mode)
        }
        previewButton.setOnClickListener {
            if (!Notifier.notifyPhase(this, QuickFastSync.snapshot(this))) {
                Toast.makeText(this, R.string.notif_blocked, Toast.LENGTH_LONG).show()
            }
        }

        findViewById<Button>(R.id.done).setOnClickListener { finish() }

        bindSchedule()
        bindNotifications()
        QuickFastSync.refresh(this, fromAlarm = false)
    }

    override fun onResume() {
        super.onResume()
        handler.post(statusTicker)
        // Permission may have been changed from system settings while we were away.
        if (Prefs.notificationsEnabled(this) && !Notifier.hasPermission(this)) {
            Prefs.setNotificationsEnabled(this, false)
        }
        bindNotifications()
    }

    override fun onPause() {
        handler.removeCallbacks(statusTicker)
        super.onPause()
    }

    private fun setSchedule(next: FastingSchedule, commit: Boolean) {
        schedule = next
        bindSchedule()
        if (commit) {
            Prefs.saveSchedule(this, next)
            QuickFastSync.refresh(this, fromAlarm = false)
        }
    }

    private fun bindSchedule() {
        binding = true
        val fastingHours = schedule.fastMinutes / 60
        fastingSlider.value = fastingHours.coerceIn(1, 23).toFloat()
        var matched = false
        for (i in 0 until ratioGroup.childCount) {
            val chip = ratioGroup.getChildAt(i) as Chip
            val match = (chip.tag as String).toInt() == fastingHours
            chip.isChecked = match
            matched = matched || match
        }
        if (!matched) ratioGroup.clearCheck()
        ratioLabel.text = getString(
            R.string.ratio_label,
            Fmt.hoursMinutes(schedule.fastMinutes),
            Fmt.hoursMinutes(schedule.eatMinutes),
        )

        if (timeline.schedule != schedule) timeline.schedule = schedule
        windowLabel.text = getString(
            R.string.window_label,
            Fmt.clock(this, schedule.eatStartMinute),
            Fmt.clock(this, schedule.eatEndMinute),
        )
        wrapNote.visibility = if (schedule.wrapsMidnight) View.VISIBLE else View.GONE
        binding = false
        bindStatus()
    }

    private fun bindStatus() {
        // Uses the on-screen (possibly mid-drag) schedule rather than the saved one.
        val now = java.time.ZonedDateTime.now()
        val st = schedule.stateAt(now.toLocalDateTime())
        val remaining = java.time.Duration.between(now, st.endsAt.atZone(now.zone)).toMillis()
        val eating = st.phase == Phase.EATING
        statusCard.setCardBackgroundColor(
            ContextCompat.getColor(this, if (eating) R.color.eat_green else R.color.fast_red)
        )
        statusIcon.setImageResource(if (eating) R.drawable.ic_broccoli else R.drawable.ic_stop)
        statusTitle.setText(if (eating) R.string.widget_eat else R.string.widget_fast)
        statusDetail.text = if (eating) {
            getString(R.string.status_eat_detail, Fmt.countdown(remaining), Fmt.clock(this, schedule.eatEndMinute))
        } else {
            getString(R.string.status_fast_detail, Fmt.countdown(remaining), Fmt.clock(this, schedule.eatStartMinute))
        }
    }

    private fun bindNotifications() {
        binding = true
        val on = Prefs.notificationsEnabled(this)
        notifySwitch.isChecked = on
        modeGroup.check(
            when (Prefs.notifyMode(this)) {
                NotifyMode.SOUND -> R.id.mode_sound
                NotifyMode.VIBRATE -> R.id.mode_vibrate
                NotifyMode.SILENT -> R.id.mode_silent
            }
        )
        for (i in 0 until modeGroup.childCount) modeGroup.getChildAt(i).isEnabled = on
        previewButton.isEnabled = on
        binding = false
    }
}
