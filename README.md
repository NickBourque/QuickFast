# QuickFast

A home-screen widget for intermittent fasting.

- **Red with a stop sign** while you're fasting, with a live countdown to your next meal.
- **Green with a broccoli** during your eating window, with a countdown to when it closes.
- A small 24-hour bar along the bottom shows where your eating window sits in the day, plus a marker for "now".

## Settings (tap the widget, or open the QuickFast app)

- **Ratio**: pick a preset (12:12, 14:10, 16:8, 18:6, 20:4, 23:1) or use the slider for any whole-hour ratio.
- **Eating window**: drag the green block along the 24-hour timeline, or nudge it with −15 / +15 min. If it runs past midnight it wraps around: it starts late one day and ends early the next. The timeline shows both pieces.
- **Notifications**: a switch turns them on or off. When they're on, pick **Sound**, **Vibrate only**, or **Silent (notification tray only)**. "Send a test notification" shows what you'll get.

## Building

The project targets Android 8.0+ (minSdk 26) and compiles against API 35.

1. Install [Android Studio](https://developer.android.com/studio).
2. **File → Open** and pick this folder. Studio reads `gradle/wrapper/gradle-wrapper.properties` and downloads Gradle 8.11.1 itself. Accept any suggested AGP/Kotlin upgrades if you like.
3. Plug in a phone with USB debugging on (or start an emulator) and press **Run**.
4. Long-press your home screen → **Widgets** → **QuickFast**, and drag it out.

Or build from a terminal (needs JDK 17 and an Android SDK path in `local.properties`):

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
```

The APK lands in `app/build/outputs/apk/debug/app-debug.apk`. Unit tests for the schedule maths live in `app/src/test`.

## Notes

- Phase changes are driven by an alarm set for the exact boundary. On Android 13+ exact alarms are off by default for new apps; QuickFast falls back to inexact alarms, which may make the colour flip and notification arrive a few minutes late. To make them exact, go to **Settings → Apps → QuickFast → Alarms & reminders** and allow it.
- The widget countdown ticks live. The small "now" marker on the widget's timeline is redrawn at each phase change and every 30 minutes.
- Sound and vibration are fixed per notification channel on Android 8+, so QuickFast creates three channels (sound / vibrate / silent) and posts to the one you chose. If you edit a channel in system settings, that edit wins.
