# Attendly

**Every class counts.** — A 100% offline, privacy-first native Android attendance companion built in Kotlin and Jetpack Compose.

## Features

- **100% Offline & Private**: No accounts, no backend, no analytics, and **no `INTERNET` permission** in the Android manifest.
- **75% Attendance Engine (`4 * P >= 3 * T`)**: Excludes cancelled and unmarked classes from confirmed attendance; shows safe-absence buffers and exact consecutive classes needed to reach 75%.
- **Saturday Routine Override**: Set any upcoming Saturday to `Off` or to follow any `Mon–Fri` routine, automatically updating scheduled classes and reminders.
- **End-of-Class Notifications**: Triggers alerts when each class ends with direct `Present`, `Absent`, and `Cancelled` actions that work without opening the app.
- **Assignment Reminders & Local Attachments**: Twice-daily `9:00 AM` & `5:00 PM` check-ins while pending; `1 day before` & submission-time alerts once completed; local PDF/image attachments with manual deletion or automatic deletion upon completion.
- **Weekly 75% Recovery Alerts**: Every Sunday at `9:00 AM`, sends a summary notification and displays an in-app recovery banner listing subjects below 75% and the exact consecutive classes needed.
- **Offline OCR Timetable Scanner**: Uses bundled ML Kit Text Recognition on-device to parse timetable images into reviewable slots.
- **Offline PDF & Excel (`.xlsx`) Export**: Generates attendance summaries and class logs directly on-device.
- **Jetpack Glance Home Screen Widget** & **Light / Dark / System** theme modes.

## Tech Stack

- Kotlin + Jetpack Compose + Material 3
- Clean Architecture + MVVM
- Room (KSP) + Hilt + Coroutines / StateFlow + DataStore Preferences
- Navigation Compose + AlarmManager + WorkManager + NotificationCompat
- Jetpack Glance AppWidget + Bundled ML Kit Text Recognition

## Building

```bash
./gradlew testDebugUnitTest assembleDebug
```
