<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/assets/banner-dark.svg" />
  <source media="(prefers-color-scheme: light)" srcset="docs/assets/banner.svg" />
  <img src="docs/assets/banner.svg" alt="Swiss — 100% Offline Monochrome Workspace for Android" width="100%" />
</picture>

<br />

**12 everyday tools in one calm, monochrome Ink &amp; Paper workspace for Android.**<br />
Native Kotlin &amp; Jetpack Compose · Zero ads, zero trackers, zero `INTERNET` permission.

<br />

<a href="https://github.com/Niloy2005/swiss/releases/latest">
  <img src="https://img.shields.io/badge/DOWNLOAD-Swiss.apk-1A1A1A?style=for-the-badge&labelColor=F5F2EA" alt="Download Swiss.apk" />
</a>
<a href="https://github.com/Niloy2005/swiss/actions/workflows/android.yml">
  <img src="https://img.shields.io/github/actions/workflow/status/Niloy2005/swiss/android.yml?branch=main&style=for-the-badge&label=CI&color=1A1A1A&labelColor=F5F2EA" alt="Android CI" />
</a>
<img src="https://img.shields.io/badge/APK-~2.2_MB-1A1A1A?style=for-the-badge&labelColor=F5F2EA" alt="~2.2 MB APK" />
<img src="https://img.shields.io/badge/OFFLINE-100%25-1A1A1A?style=for-the-badge&labelColor=F5F2EA" alt="100% Offline" />
<img src="https://img.shields.io/badge/ANDROID-8.0%2B-1A1A1A?style=for-the-badge&labelColor=F5F2EA" alt="Android 8.0+" />

<br /><br />

[Screenshots](#screenshots) · [Tools](#tools) · [Design](#design) · [Install](#install) · [Privacy](#privacy) · [Architecture](#architecture)

</div>

---

<a id="screenshots"></a>
## Screenshots

<div align="center">
  <table>
    <tr>
      <td align="center"><img src="docs/screenshots/01-home.png" width="220" alt="Home & Daily Vibe" /><br /><sub><b>Home &amp; Daily Vibe</b></sub></td>
      <td align="center"><img src="docs/screenshots/02-tools.png" width="220" alt="All 12 Tools" /><br /><sub><b>All 12 Tools</b></sub></td>
      <td align="center"><img src="docs/screenshots/03-spend.png" width="220" alt="Spend Tracker" /><br /><sub><b>Spend Tracker</b></sub></td>
    </tr>
  </table>
  <table>
    <tr>
      <td align="center"><img src="docs/screenshots/04-subscriptions.png" width="220" alt="Subscriptions & Alarms" /><br /><sub><b>Subscriptions &amp; Alarms</b></sub></td>
      <td align="center"><img src="docs/screenshots/05-tasks.png" width="220" alt="Task Reminders" /><br /><sub><b>Task Reminders</b></sub></td>
    </tr>
  </table>
</div>

---

<a id="tools"></a>
## 12 Built-In Tools

### Productivity
| Tool | What It Does |
| --- | --- |
| **Task Reminders** | Overdue / Today / Upcoming / Done buckets, priority bars, calendar + time picker, sticky notifications with **Done** & **Snooze**, full-screen ringing **Alarm** mode, and swipe-to-delete with Undo. |
| **Habit Tracker** | Interactive 7-day dot strip, current & best streaks, **1/week Streak Freeze** (long-press a missed day), weekly completion rate, and 1080×1920 PNG streak card sharing. |
| **Focus Timer** | Monochrome Canvas dial ring, `15 / 25 / 45 / 60m` presets, daily goal bar, optional 5m auto-break, background completion alerts, and a built-in **Stopwatch & Lap Timer** (centiseconds, fastest/slowest lap markers, persists across restarts). |
| **Event Countdowns** | Days until trips, exams, or birthdays with leap-year-safe annual repeats (`Feb 29 → Feb 28`), pin to top, text sharing, and one-tap **Send to Tasks**. |
| **Tally / Multi-Counter** | Daily or open counters (water, reps, pages) with custom step sizes, optional target progress bars, automatic midnight reset, and swipe-to-delete with Undo. |

### Money (Bangladeshi Taka `৳` Default)
| Tool | What It Does |
| --- | --- |
| **Spend Tracker** | Track expenses & income across Cash, Bank, Mobile Wallet (e.g. bKash), and Cards. Includes monthly budget bar, daily Canvas wave chart, top-5 categories, search & filters, CSV export, and shareable PNG **Spend Receipt**. |
| **Group Split** | Equal splits (exact minor-unit remainder distribution) or custom splits with live remaining validation, greedy simplified balances ("who pays whom"), settlements, and shareable summaries. |
| **Subscriptions & Bills** | Recurring weekly/monthly/yearly expenses & income with non-drifting 29th–31st month clamping, custom **Reminder Time** picker, due-date Notification or Alarm alerts, and one-tap **Mark Paid** (logs directly into Spend and advances the next due date). |

### Utilities
| Tool | What It Does |
| --- | --- |
| **Notes & Lists** | 2-column staggered grid, plain notes & checklists with 400ms debounced autosave, pinning, subtle monochrome paper tints, note ↔ checklist conversion, duplicate, share, and **Send to Tasks**. |
| **QR Generator** | Offline QR generation via ZXing for **Text**, **URL**, and **Wi-Fi** with dark-on-light preview for reliable scanning, 1024px PNG sharing, payload copy, and history. |
| **Calculators** | Offline **EMI** (Years ↔ Months toggle), **SIP / Savings**, **Tip & Split** (with remainder handling), **Unit Converter** (Length, Weight, Temperature, binary 1024 Data), and **Date & Duration** (between dates + add/subtract) with shareable summaries. |
| **Secure Vault** | **AES-256-GCM** encryption backed by **Android Keystore**, biometric/device-credential lock, built-in **Password Generator** (Fisher–Yates + entropy strength), tag filters, **30s sensitive clipboard auto-clear**, screenshot blocking (`FLAG_SECURE`), and auto-lock on background. Excluded from global search and JSON backups. |

---

<a id="design"></a>
## Ink & Paper Design System

<div align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/palettes-dark.svg" />
    <source media="(prefers-color-scheme: light)" srcset="docs/assets/palettes.svg" />
    <img src="docs/assets/palettes.svg" alt="Swiss Ink & Paper Palettes — Paper, Cream, OLED, Sage" width="100%" />
  </picture>
</div>

- **4 Calm Monochrome Palettes** (*Paper*, *Cream*, *OLED Pure Black*, *Sage*) with System / Light / Dark modes and 200ms crossfade transitions.
- **Editorial Typography** using system Serif headlines, Sans body copy, and tabular numerals (`tnum`) so timers and amounts never jitter — zero bundled font bloat.
- **Daily Vibe & Custom Home Grid** — 1-tap mood strip (*Locked in / Chill / Tired / Stressed*) with 7-day dot log, pin up to 3 tools, hide or reorder tools, **Global Cross-Tool Search**, **Hide Amounts** privacy mode, **Biometric App Lock**, and **Local JSON Backup / Restore**.
- **8 Monochrome Home Screen Widgets** — *Daily Pulse (`4×2`)*, *Spend Ring (`2×2`)*, *Quick Spend (`4×1`)*, *Habit Dots (`2×2`)*, *Top Task (`2×2` with Mark Done)*, *Focus Dial (`2×2`)*, *Countdown (`2×1`)*, and *Quick Dock (`4×1`)*.
- **1080×1920 PNG Story Cards & Monthly Wrapped** — Export pure-Canvas monochrome PNG cards for your **Spend Receipt**, **Habit Streak**, **Daily Snapshot**, or 4-slide **Monthly Wrapped** recap.
- **Quick Entry Everywhere** — 4 launcher **App Shortcuts**, **Share-to-Swiss** (Save as Note / Add as Task / Generate QR), and a configurable **Quick Settings Tile**.

---

<a id="install"></a>
## Install

1. Open the **[Releases](https://github.com/Niloy2005/swiss/releases/latest)** tab.
2. Download the single **`Swiss.apk`** file (~2.2 MB).
3. Open it on your Android 8.0+ phone and allow **Install unknown apps** if prompted.
4. Inside Swiss, open **Settings → Reminders** to allow notifications, exact alarms, and full-screen alarms, then tap **Test Notification (5s)** or **Test Alarm (5s)** to verify delivery.

---

<a id="privacy"></a>
<details>
<summary><strong>Privacy &amp; Permissions (Zero Internet)</strong></summary>

<br />

Swiss explicitly strips `INTERNET` and `ACCESS_NETWORK_STATE` from the merged release manifest (`tools:node="remove"`), verified automatically by CI on every commit.

| Permission | Purpose |
| --- | --- |
| `POST_NOTIFICATIONS` | Task, bill, and focus timer notifications |
| `SCHEDULE_EXACT_ALARM` | On-time reminders and Doze-exempt alarms |
| `USE_FULL_SCREEN_INTENT` | Full-screen ringing alarm UI on lock screen |
| `RECEIVE_BOOT_COMPLETED` | Rescheduling active reminders after reboot |
| `VIBRATE` | Subtle haptics and alarm vibration |
| `USE_BIOMETRIC` | Unlocking Secure Vault and optional App Lock |

</details>

<a id="architecture"></a>
<details>
<summary><strong>Lightweight Architecture &amp; Verification</strong></summary>

<br />

| Metric | Swiss |
| --- | --- |
| **Release APK Size** | **~2.2 MB** (R8 code + resource shrinking, English-only resources) |
| **Stack** | Native Kotlin, Jetpack Compose (`foundation` + `material3`), Room (SQLite + KSP), `AlarmManager`, Android Keystore |
| **Zero Bloat** | No Firebase, no Play Services, no Hilt, no `navigation-compose`, no `material-icons-extended`, no WorkManager, no raster images |
| **Unit Tests** | JVM unit tests covering split math, date clamping, streaks, task buckets, spend summaries, finance/unit/date formulas, stopwatch laps, tally reset, mood toggle, subscription reminder times, QR payloads, password generation, monthly wrapped, and JSON backup round-trips |

Full technical overview lives in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

</details>

<details>
<summary><strong>Build from Source &amp; Verify Zero Internet Permission</strong></summary>

<br />

```bash
git clone https://github.com/Niloy2005/swiss.git
cd swiss
gradle testDebugUnitTest assembleRelease
```

Verify the built APK requests **zero** `INTERNET` or `ACCESS_NETWORK_STATE` permissions:

```bash
aapt2 dump permissions app/build/outputs/apk/release/app-release-unsigned.apk
```

</details>
