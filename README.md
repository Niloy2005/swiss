<p align="center">
  <img src="docs/assets/banner.svg" alt="Swiss — 100% Offline Monochrome Workspace for Android" width="100%" />
</p>

<p align="center">
  <a href="https://github.com/Niloy2005/swiss/releases/latest">
    <img src="https://img.shields.io/badge/DOWNLOAD-Swiss.apk-1A1A1A?style=for-the-badge&logo=android&logoColor=F5F2EA" alt="Download Swiss.apk" />
  </a>
  <img src="https://img.shields.io/badge/SIZE-~2.0_MB-2E2C28?style=for-the-badge&logoColor=white" alt="~2.0 MB APK" />
  <img src="https://img.shields.io/badge/INTERNET_PERMISSION-NONE-1A1A1A?style=for-the-badge" alt="Zero Internet Permission" />
  <img src="https://img.shields.io/badge/ANDROID-8.0%2B_(API_26)-2E2C28?style=for-the-badge" alt="Android 8.0+" />
</p>

---

**Swiss** is a lightweight, **100% offline** native Android daily workspace built with **Kotlin** and **Jetpack Compose** in a high-contrast monochrome **Ink & Paper** aesthetic.

No ads. No accounts. No trackers. No Firebase. **Zero `INTERNET` permission** — verified automatically on every build.

---

## Install

1. Open the **[Releases](https://github.com/Niloy2005/swiss/releases/latest)** tab.
2. Download the single **`Swiss.apk`** file (~2.0 MB).
3. Open it on your Android 8.0+ phone and allow **Install unknown apps** if prompted.
4. Inside Swiss, open **Settings → Reminders** to allow notifications, exact alarms, and full-screen alarms.

---

## 12 Built-In Tools

### Productivity
| Tool | What It Does |
| --- | --- |
| **Task Reminders** | Overdue / Today / Upcoming / Done buckets, priority bars, quick deadline presets (`+1h`, Tonight, Tomorrow), sticky notifications with **Done** & **Snooze**, full-screen **Alarm** mode, and swipe-to-delete with Undo. |
| **Habit Tracker** | Interactive 7-day dot strip, current & best streak tracking, **1/week Streak Freeze** (long-press a missed day), weekly completion percentage, and plain-text streak sharing. |
| **Focus Timer** | Monochrome Canvas dial ring, `15 / 25 / 45 / 60m` presets, custom session labels, daily goal progress bar, optional auto-start 5-minute break, background completion alerts, and a built-in **Stopwatch & Lap Timer** (centiseconds, fastest/slowest lap markers, persists across app restarts). |
| **Event Countdowns** | Days until trips, exams, or birthdays with leap-year-safe annual repeats (`Feb 29 → Feb 28`), pin to top, text sharing, and one-tap **Send to Tasks**. |
| **Tally / Multi-Counter** | Track daily or open counters (water, reps, pages) with custom step sizes, optional target progress bars, automatic midnight reset, and swipe-to-delete with Undo. |

### Money (Bangladeshi Taka `৳` Default)
| Tool | What It Does |
| --- | --- |
| **Spend Tracker** | Track expenses & income across Cash, Bank, Mobile Wallet (e.g. bKash), and Cards. Includes monthly budget bar, daily Canvas wave chart, top-5 categories, search & filters, CSV export, and shareable text **Spend Receipt**. |
| **Group Split** | Equal splits (exact minor-unit remainder distribution) or custom splits with live remaining validation, member management, greedy simplified balances ("who pays whom"), Cash/Bank/Card settlements, and shareable summaries. |
| **Subscriptions & Bills** | Recurring weekly/monthly/yearly expenses & income with non-drifting 29th–31st month clamping, monthly/yearly equivalent totals, due-date alerts, and one-tap **Mark Paid** (logs directly into Spend and advances the next due date). |

### Utilities
| Tool | What It Does |
| --- | --- |
| **Notes & Lists** | 2-column staggered grid, plain notes & checklists with 400ms debounced autosave, pinning, subtle monochrome paper tints, note ↔ checklist conversion, duplicate, share, and **Send to Tasks**. |
| **QR Generator** | Offline QR generation via ZXing for **Text**, **URL**, **UPI**, and **Wi-Fi** with dark-on-light preview for reliable scanning, 1024px PNG sharing, payload copy, and history. |
| **Calculators** | Offline **EMI** (Years ↔ Months toggle), **SIP / Savings**, **Tip & Split** (with remainder handling), **Unit Converter** (Length, Weight, Temperature, binary 1024 Data), and **Date & Duration** (between dates + add/subtract) with shareable summaries. |
| **Secure Vault** | **AES-256-GCM** encryption backed by **Android Keystore**, biometric/device-credential lock, built-in **Password Generator** (Fisher–Yates + entropy strength), tag filters, **30s sensitive clipboard auto-clear**, screenshot blocking (`FLAG_SECURE`), and auto-lock on background. Excluded from global search and JSON backups. |

---

## Ink & Paper Design System

<p align="center">
  <img src="docs/assets/palettes.svg" alt="Swiss Ink & Paper Palettes — Paper, Cream, OLED, Sage" width="100%" />
</p>

- **4 Calm Monochrome Palettes** (*Paper*, *Cream*, *OLED Pure Black*, *Sage*) with System / Light / Dark modes and 200ms crossfade transitions.
- **Editorial Typography** using system Serif headlines, Sans body copy, and tabular numerals (`tnum`) so timers and amounts never jitter — zero bundled font bloat.
- **Fluid Motion** with subtle press feedback (`0.97` scale), strong ease-out transitions, interruptible 1:1 swipe-to-delete, and automatic reduced-motion support.
- **Daily Vibe & Custom Home Grid** — 1-tap mood strip (*Locked in / Chill / Tired / Stressed*) with 7-day dot log, pin up to 3 tools, hide or reorder tools, **Global Cross-Tool Search**, **Hide Amounts** privacy mode, **Biometric App Lock**, and **Local JSON Backup / Restore**.
- **8 Monochrome Home Screen Widgets** — *Daily Pulse (`4×2`)*, *Spend Ring (`2×2`)*, *Quick Spend (`4×1`)*, *Habit Dots (`2×2`)*, *Top Task (`2×2` with Mark Done)*, *Focus Dial (`2×2`)*, *Countdown (`2×1`)*, and *Quick Dock (`4×1`)*.
- **1080×1920 PNG Story Cards & Monthly Wrapped** — Export pure-Canvas monochrome PNG cards for your **Spend Receipt**, **Habit Streak**, **Daily Snapshot**, or 4-slide **Monthly Wrapped** recap.
- **Quick Entry Everywhere** — 4 launcher **App Shortcuts**, **Share-to-Swiss** (Save as Note / Add as Task / Generate QR), and a configurable **Quick Settings Tile**.

---

## Privacy & Permissions

Swiss explicitly strips `INTERNET` and `ACCESS_NETWORK_STATE` from the merged release manifest (`tools:node="remove"`), verified by CI on every commit.

| Permission | Purpose |
| --- | --- |
| `POST_NOTIFICATIONS` | Task, bill, and focus timer notifications |
| `SCHEDULE_EXACT_ALARM` | On-time reminders and Doze-exempt alarms |
| `USE_FULL_SCREEN_INTENT` | Full-screen ringing alarm UI on lock screen |
| `RECEIVE_BOOT_COMPLETED` | Rescheduling active reminders after reboot |
| `VIBRATE` | Subtle haptics and alarm vibration |
| `USE_BIOMETRIC` | Unlocking Secure Vault and optional App Lock |

---

## Lightweight Architecture

| Metric | Swiss |
| --- | --- |
| **Release APK Size** | **~2.0 MB** (R8 code + resource shrinking, English-only resources) |
| **Stack** | Native Kotlin, Jetpack Compose (`foundation` + `material3`), Room (SQLite + KSP), `AlarmManager`, Android Keystore |
| **Zero Bloat** | No Firebase, no Play Services, no Hilt, no `navigation-compose`, no `material-icons-extended`, no WorkManager, no raster images |
| **Unit Tests** | 30 JVM unit tests covering split math, date clamping, streaks, task buckets, spend summaries, finance/unit formulas, QR payloads, password generation, and JSON backup round-trips |

Full technical overview lives in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).
