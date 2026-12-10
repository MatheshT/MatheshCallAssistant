# Mathesh Call Assistant

An Android AI Call Receptionist, Spam Call & SMS Shield, and Instant Money Received Notifier built with Kotlin, Jetpack Compose, and Room.

## Key Features

- **AI Missed-Call Receptionist**: Detects missed/declined calls and automatically replies via SMS asking the caller what message they want to leave for Mathesh, then alerts you when they reply.
- **Spam Call & SMS Shield**: Identifies DLT telemarketers (`140`/`160`), repeating/spoofed numbers, phishing/KYC scam SMS, shortened scam URLs, and supports Android 10+ `CallScreeningService` plus custom blocklists, VIP whitelists, and blocked keywords.
- **Instant Money Received Alerts**: Parses UPI, Google Pay, PhonePe, Paytm, IMPS, NEFT, and Bank credit SMS messages, triggers high-priority notifications (with optional Voice Readout and Lock-screen Privacy Mode), and tracks today's and all-time received totals.
- **Options & In-App Simulator**: Customizable templates, preset modes (Meeting, Driving, Busy), contacts-only mode, anti-spam cooldowns, and a built-in simulator to test every flow without a second phone.

## Tech Stack

- **Language**: Kotlin 2.0
- **UI**: Jetpack Compose + Material 3
- **Database**: Room (`call_logs`, `money_transactions`, `spam_rules`)
- **Min SDK**: 26 (Android 8.0+) | **Target SDK**: 35 (Android 15)
