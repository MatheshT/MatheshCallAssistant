# RingMind (Priority, Sound Scheduler & AI Receptionist)

An Android AI Call Receptionist, Top Priority Hub (with Silent/Vibrate Loud Ring Override), Offline Jarvis Phone Controller, Spam Call & SMS Shield, and Instant Money Received Notifier built with **Kotlin**, **Jetpack Compose (Neo-Brutalism UI)**, and **Room**.

## Key Features

- **Top Priority Hub + Silent/Vibrate Loud Ring Override**:
  - Add Top Priority people by **Mobile Number**, **Caller Name**, or **Contacts Picker** (`VIP`, `FAMILY`, `BOSS`, `BANK`).
  - Unified Priority Feed gathers **all missed calls, SMS replies, and money received** from Top Priority contacts in one tab (`VIP`).
  - **Silent / Vibrate Bypass (`LoudAlertService`)**: Plays a loud alarm ring (`USAGE_ALARM`) even when your phone is on **Silent or Vibrate**, with configurable **duration (`5s – 120s`)**, **volume (`70% / 85% / 100%`)**, **trigger toggles**, and **active timing window**.

- **Offline Jarvis AI Tab (Voice + Full Phone Control)**:
  - Query your call logs, urgent messages, spam threats, and received money in plain English (*"Daily briefing"*, *"How much money from Arun?"*, *"Any urgent calls?"*).
  - Full device control: **Tell Time & Date**, **Check Battery**, **Call Contacts by Name** (`CALL_PHONE`), **Send SMS by Contact Name**, **Toggle Flashlight/Torch**, **Display Brightness**, **Media Volume**, **Set Alarms & Timers**, **Open Installed Apps**, and **Wi-Fi/Bluetooth Quick Panels**.
  - Speaks responses aloud using Android `TextToSpeech` and accepts microphone voice commands.
- **Neo-Brutalism UI (`Cream Brutal` & `Midnight Brutal`)**: Bold ink borders, hard offset drop shadows, vivid status color blocks, monospace accents, and a custom brutalist adaptive launcher logo.
- **AI Missed-Call Receptionist + Smart Context**:
  - Detects missed/declined calls and automatically texts callers with customizable or preset greetings.
  - **Urgent Repeat Caller Breakthrough**: Automatically escalates alerts when the same caller rings 2+ times within 5 minutes.
  - **Caller Intent Classifier**: Tags replies as `URGENT`, `DELIVERY`, `WORK`, `CALLBACK`, or `MESSAGE`.
  - **Active Schedule (Quiet Hours)**: Optionally restrict auto-replies to specific hours (e.g., 10 PM – 7 AM).
  - **Inbox Search & Filters**: Filter by `ALL`, `URGENT`, or `REPLIES` and search by caller name, number, or message.
- **Spam Call & SMS Shield**: Identifies `140`/`160` telemarketers, repeating/spoofed numbers, KYC/phishing links, shortened scam URLs, and supports Android 10+ `CallScreeningService` auto-reject plus custom blocklists, VIP whitelists, and blocked keywords.
- **Instant Money Received Alerts & Analytics**:
  - Parses UPI, Google Pay, PhonePe, Paytm, IMPS, NEFT, and Bank credit SMS messages.
  - Tracks **Today**, **7-Day**, and **All-Time** totals, **Top Sender**, and a **Payment Rail Breakdown** bar chart.
  - Supports **Minimum Alert Threshold**, **Voice Readout (TTS)**, **Lock-screen Privacy Mode**, and **1-Tap Share Report**.
- **Sound Scheduler & Voice Modulation Studio**:
  - Automatically switches ringer modes (`Silent` / `Vibrate` / `Normal`) on custom daily or weekday/weekend windows (`SoundScheduleEvaluator`).
  - Tunes TTS pitch/rate profiles and formats phone numbers and INR/USD amounts clearly for speech (`SpokenTextFormatter`).
- **Built-in Simulator**: Test missed calls, repeat urgent calls, smart reply classification, money alerts, spam calls, and spam SMS right inside the app.

## Tech Stack

- **Language**: Kotlin 2.0
- **UI**: Jetpack Compose + Material 3 (Custom Neo-Brutalist Component System)
- **Database**: Room v5 (`call_logs`, `money_transactions`, `spam_rules`, `top_priority`, `sound_schedules`)
- **Min SDK**: 26 (Android 8.0+) | **Target SDK**: 35 (Android 15)

## Build & Unit Tests

Run all local JVM unit tests (detectors, parsers, schedule evaluators, and Jarvis engine):

```bash
./gradlew testDebugUnitTest
```
