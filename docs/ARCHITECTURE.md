# Swiss — Architecture & Technical Overview

Swiss is a single-module (`:app`) native Android application written in **Kotlin** and **Jetpack Compose**, engineered for minimal APK size (~2.0 MB), instant cold start, and 100% offline operation.

## Stack

- **Language:** Kotlin (AGP 9.x built-in Kotlin support)
- **UI:** Jetpack Compose (`foundation` + `material3`), custom hand-drawn monochrome `ImageVector` icons, single-activity (`MainActivity : FragmentActivity`)
- **Navigation:** Typed `Route` sealed interface with a lightweight `Navigator` back stack persisted via `Saver`
- **Dependency Injection:** Manual constructor injection via `AppContainer` (`SwissApp.kt`)
- **Persistence:** Room (SQLite + KSP, 20 entities, explicit `Migration(1, 2)`) for structured tool data; `SharedPreferences` exposed as reactive `Flow`s for settings
- **Reminders:** `AlarmManager` (`setExactAndAllowWhileIdle` for notifications, `setAlarmClock` for Doze-exempt alarms), `ReminderReceiver`, lock-screen `AlarmActivity`, and `BootReceiver`
- **Security:** Android Keystore AES-256-GCM (`Crypto.kt`), `BiometricPrompt` (`BiometricGate.kt`), `FLAG_SECURE` window protection, and 30-second sensitive clipboard auto-clear
- **QR Generation:** Pure-Java ZXing `core` (`QRCodeWriter`) rendered directly to Canvas and 1024px PNG via `FileProvider`
- **Widgets, Tile & Cards:** Classic `RemoteViews` (8 monochrome home screen widgets, zero Glance overhead), Android `TileService`, static launcher shortcuts, `ACTION_SEND` Share-to-Swiss, and pure `Canvas`/`Bitmap` 1080×1920 PNG story cards.

## Package Layout

```text
app/src/main/java/app/swiss/
├─ SwissApp.kt               # Application + AppContainer + notification channels
├─ MainActivity.kt           # Single activity, edge-to-edge, optional App Lock
├─ core/
│  ├─ backup/                # BackupCodec (JSON) & transactional BackupRepository
│  ├─ data/                  # SwissDatabase & MoodDao
│  ├─ designsystem/          # Palettes, Type, Motion, SwissTheme, components, icons
│  ├─ link/                  # TaskSink cross-feature interface ("Send to Tasks")
│  ├─ money/                 # Money value class & BDT/USD/EUR/GBP/JPY formatter
│  ├─ navigation/            # Route, Navigator, SwissNavHost
│  ├─ notify/                # ReminderScheduler, ReminderReceiver, BootReceiver, AlarmActivity
│  ├─ search/                # GlobalSearch & SearchProvider interface
│  ├─ security/              # Crypto (AES-256-GCM), BiometricGate, PasswordGenerator, SecureClipboard
│  ├─ settings/              # Settings (SharedPreferences -> Flow) & HomeLayout
│  └─ time/                  # Recurrence (clamping, leap-year repeats) & DeadlinePresets
└─ feature/
   ├─ home/  search/  settings/  vibe/
   ├─ tasks/  habits/  focus/  countdowns/  tally/
   ├─ spend/  split/  subscriptions/
   └─ notes/  qr/  calculators/  vault/
```

## Key Design Decisions

- **Monetary precision:** All financial values are stored as integer minor units (`Long`) rather than floating-point numbers. Group split remainders are distributed deterministically.
- **Zero network footprint:** `INTERNET` and `ACCESS_NETWORK_STATE` are explicitly stripped in `AndroidManifest.xml` using `tools:node="remove"` and verified on every CI build.
- **Vault isolation:** `VaultRepository` is intentionally excluded from `GlobalSearch` and `BackupRepository` because Android Keystore keys cannot be exported.
- **Release optimization:** Release builds enable R8 code shrinking (`isMinifyEnabled = true`), resource shrinking (`isShrinkResources = true`), English-only resource filtering, and log stripping via ProGuard rules.

## Building Locally

```bash
# Run JVM unit tests
gradle testDebugUnitTest

# Build R8-shrunk release APK
gradle assembleRelease
```

Release signing automatically reads `SWISS_KEYSTORE_PATH`, `SWISS_KEYSTORE_PASSWORD`, `SWISS_KEY_ALIAS`, and `SWISS_KEY_PASSWORD` from environment variables when present, and falls back to the debug keystore for local/personal builds.
