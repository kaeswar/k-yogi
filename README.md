# K-Yogi

A simple, distraction-free meditation timer for Android.
Press start, close your eyes, and let K-Yogi silence your phone, guide you with gentle voice reminders, and ring a bell when you're done.

<p>
  <img src="docs/home.png" width="240" alt="Home screen">
  <img src="docs/session.png" width="240" alt="Session in progress">
  <img src="docs/history.png" width="240" alt="History">
</p>

## Features

**Breath watching**
- Ready-made 25 and 45 minute sessions
- A 10 second countdown to settle in
- Calm background sound: a 10 Hz alpha binaural beat with soft rain-like noise (use earphones)
- Recorded voice reminders at regular intervals ("bring your attention back to the breath")
- Create your own sessions: any length, any reminder interval, and reminders read aloud from your own text

**Mantra**
- Add any mantra MP3 from your phone and choose how long to sit
- The mantra loops for the whole session, then fades out into the bell

**During every session**
- Do Not Disturb turns on automatically and is restored afterwards
- Pause and resume, from the app or the notification
- Keeps running with the screen off

**History**
- Every session recorded, grouped by month and day
- This month's sessions and minutes, all-time totals, and your day streak

## Install

1. Download the latest **K-Yogi-public APK** from the [Releases](../../releases) page onto your Android phone (Android 10 or newer).
2. Open it. If Android asks, allow installing apps from that source.
3. If Play Protect warns that the app is unknown, choose **Install anyway**. K-Yogi is not on the Play Store yet.
4. On first launch, allow notifications and tap **Allow access** so K-Yogi can switch on Do Not Disturb during sessions.

## Permissions

| Permission | Why |
|---|---|
| Do Not Disturb access | Silence calls and notifications during a session, then restore your setting |
| Notifications | Show the session controls (pause, stop) while the screen is off |
| Foreground service, wake lock | Keep the timer and audio running with the screen off |

K-Yogi has no internet permission. Your sessions, history and audio files stay on your phone.

## A note on binaural beats

Binaural beats only work with earphones. Research on whether they change brainwaves is mixed; many people simply find the sound calming and a helpful cue to settle. Treat it as an aid, not a promise.

## Build from source

Requirements: JDK 17 and the Android SDK (platform 35).

```bash
./gradlew assemblePublicDebug
# APK: app/build/outputs/apk/public/debug/app-public-debug.apk
```

## Support K-Yogi

K-Yogi is free. If it helps your practice and you'd like to support it, you can send any amount by UPI:

**UPI ID: `kaeswar@okicici`**

<img src="docs/upi-qr.png" width="200" alt="UPI QR code for kaeswar@okicici">

Scan the QR code with any UPI app (GPay, PhonePe, Paytm, BHIM), or use **Support K-Yogi** at the bottom of the app's home screen.

Feedback and suggestions are welcome through [Issues](../../issues).

## License

K-Yogi is open source under the [MIT License](LICENSE). This covers everything in this repository: the code and the audio, including the recorded voice guidance, binaural background and bell.
