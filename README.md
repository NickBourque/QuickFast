# QuickFast

**Intermittent fasting, super simple, on purpose.**

QuickFast is one widget that answers one question: *can I eat right now?*

Glance at your home screen. **Red** means you're fasting. **Green** means it's time to eat. A live countdown tells you how long until that changes. No accounts, no streaks, no meal logging, no paywall. Just your window, on your home screen.

<p align="center">
  <img src="docs/screenshots/widget-fasting.png" alt="QuickFast widget while fasting: red, with a stop sign and a countdown to the next meal" width="45%" />
  &nbsp;
  <img src="docs/screenshots/widget-eating.png" alt="QuickFast widget during the eating window: green, with a broccoli and a countdown to when the window closes" width="45%" />
</p>

## Why QuickFast

Most fasting apps want to be your coach, your food diary and your subscription. QuickFast wants to be a traffic light.

- **🛑 Red means wait.** While you're fasting, the widget shows a stop sign and counts down to your next meal.
- **🥦 Green means go.** When your eating window opens, it turns green, shows a broccoli, and counts down to when the window closes.
- **📍 See your whole day.** A slim 24-hour bar along the bottom shows where your eating window sits and where you are right now.
- **📐 Fits any spot.** Shrink it to a 2×1 sliver and it shows only the icon and the countdown.

## Set it once, then forget it

<p align="center">
  <img src="docs/screenshots/app-status.png" alt="QuickFast app: a green 'Time to eat' card with a live countdown, above ratio presets and a ratio slider" width="45%" />
  &nbsp;
  <img src="docs/screenshots/app-controls.png" alt="QuickFast app: a draggable eating window on a 24-hour timeline, and notification options for sound, vibrate or silent" width="45%" />
</p>

- **Pick your ratio.** One tap for 12:12, 14:10, 16:8, 18:6, 20:4 or 23:1, or slide to any whole-hour split.
- **Drag your window.** Slide your eating window along a 24-hour timeline, with a little haptic tick every 15 minutes. Late eater? Drag it past midnight and it wraps around: starts tonight, ends tomorrow morning.
- **Choose how it nudges you.** Get a notification when each window starts, with sound, vibration only, or silently in your notification tray. Or switch notifications off entirely.

## Feels like part of your phone

QuickFast is built with Google's latest design system, **Material 3 Expressive**.

- **Your colors.** The app picks up your wallpaper's palette through Material You, so it matches the rest of your phone. Red and green stay put, because they're the message.
- **Expressive by default.** Buttons change shape when you choose them, the header shrinks as you scroll, and the icons sit in Material's playful cookie shape.
- **Launcher-native widget.** The widget uses your launcher's own corner radius and opening animation.

## Small by design

- **Private.** Nothing leaves your phone. No account, no sign-in, no tracking.
- **Light.** A handful of alarms a day. No background polling.
- **Honest.** It does one thing and gets out of your way.

---

## Install

QuickFast isn't on the Play Store yet. To build and install it yourself:

1. Install [Android Studio](https://developer.android.com/studio), then **File → Open** this folder and press **Run** with your phone connected.
2. Or build from a terminal (needs JDK 17 and an Android SDK path in `local.properties`):

   ```powershell
   .\gradlew.bat assembleDebug testDebugUnitTest
   ```

   Then install `app/build/outputs/apk/debug/app-debug.apk` with `adb install -r`.

3. Long-press your home screen → **Widgets** → **QuickFast**, and drag it out.

Requires Android 8.0 or later. Wallpaper-matched colors need Android 12 or later; older phones get QuickFast's own green theme.

## Good to know

- **On-the-minute changes.** On Android 13 and later, apps can't set exact-time alarms by default, so the switch between red and green can arrive a few minutes late. Allow it under **Settings → Apps → QuickFast → Alarms & reminders** for on-the-minute changes.
- **The "now" marker.** The countdown ticks live. The small "now" marker on the widget's timeline moves when a window starts or ends, and every 30 minutes in between.
- **Channel settings win.** Android sets sound and vibration per notification channel, so QuickFast uses one channel each for sound, vibrate and silent. If you change one of those channels in system settings, your change wins.
