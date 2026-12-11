# Architecture

WiFi Weakspot is one Android module, `app`, in the package `com.github.kusl.wifiweakspot`. Screens are
Jetpack Compose with Material 3; state lives in `ViewModel`s that expose `StateFlow`s; data comes from
small classes that wrap Android services.

## Layout

| Package | What's in it |
|---|---|
| `WifiWeakspotApp`, `MainActivity`, `App.kt` | Start-up (logging, crash handler, the container), the activity, and the app's navigation |
| `di` | `AppContainer`: every long-lived object, wired by hand, plus the `inject()` and `appViewModel()` helpers |
| `navigation` | Navigation 3 destinations, one back stack per tab, the bottom bar / side rail and transitions |
| `feature/*` | One package per screen: `overview` (Home), `analyze` (Networks), `walk` (Rooms), `survey` (coverage map), `linktest` (router check), `lan` (devices), `tools` (ping, DNS, ports), `history`, `settings` (including Log and About), `setup` (faster scans), `onboarding` |
| `core/wifi` | Wi-Fi scanning, Android's scan quota, signal quality and channel maths |
| `core/data`, `core/domain`, `core/model` | The current connection (`NetworkStatusRepository`) and the models screens share |
| `core/database` | SQLite: `AppDatabase` (schema), `WifiWeakspotDao` (interface), `SqliteWifiWeakspotDao` (implementation) |
| `core/datastore` | Preferences in DataStore: theme, colours, signal display, favourites, onboarding |
| `core/rooms` | Room readings and their rules |
| `core/backup` | The ZIP backup format and the service that writes and restores it |
| `core/lan`, `core/router`, `core/tools` | Device discovery (ARP, ping sweep, mDNS), router latency, ping, DNS and port checks |
| `core/permissions`, `core/platform`, `core/root` | Permission state and launchers; settings pages, sharing and the clipboard; optional root for unthrottled scans |
| `core/designsystem` | Theme, colours (MaterialKolor), shapes, haptics, adaptive layout helpers |
| `core/i18n` | Every user-facing string, in ten languages (see [localization.md](localization.md)) |
| `core/log` | Logging |

Screens reach Android only through interfaces (`PlatformActions`, `PermissionGate`, `WifiScanner`,
`NetworkStatusRepository`, `WifiWeakspotDao`, ...), so their logic runs in plain JVM unit tests with
MockK fakes.

## Wiring

`WifiWeakspotApp.onCreate` installs logging and creates one `AppContainer`. `MainActivity` provides it
to Compose through `LocalAppContainer`. A composable asks for a long-lived object by type:

```kotlin
val settings: SettingsRepository = inject()
```

and for a screen-scoped view model:

```kotlin
fun ToolsScreen(viewModel: ToolsViewModel = appViewModel()) { ... }
```

`AppContainer.resolve` and `AppContainer.createViewModel` are plain `when` expressions over the types
they know. Adding a service or a view model means adding one line to each. There is no reflection and
nothing for R8 to keep.

## Database

`wifiweakspot.db` is opened with Android's own `SQLiteOpenHelper` (write-ahead logging, foreign keys on).

| Table | Rows | Kept |
|---|---|---|
| `wifi_scan_results` | One access point seen in one scan | Newest 3,000 |
| `lan_devices` | One device per network (`networkKey`, `ipAddress`) | Named or trusted devices, plus the newest 1,000 others |
| `tool_results` | Ping, DNS and port check results (JSON) | Newest 1,000 |
| `speed_test_results` | Router checks, optionally tagged with a room | Newest 1,000 |
| `survey_projects` | Coverage maps and their floor plan paths | Until deleted |
| `survey_points` | Readings on a map (`ON DELETE CASCADE` with their map) | Until deleted |
| `room_readings` | Room measurements | Until deleted |
| `restored_archives` | IDs of backup archives already restored | Forever |

Every table has a version counter in `SqliteWifiWeakspotDao`. Each write runs in a transaction and bumps
the counters of the tables it touched; every `Flow` query re-runs when one of its tables' counters
moves. This gives the same "the screen updates when the data changes" behaviour Room had, without
annotation processing.

Changing the schema: bump `AppDatabase.VERSION` and add a step to `onUpgrade` that brings an older
database forward. Never edit a released step. `SqliteWifiWeakspotDaoTest` runs the real schema under
Robolectric.

## Logging

`core/log/Logging.kt` is plain Kotlin:

- `Logger("Tag")` with `v`, `d`, `i`, `w(error)` and `e(error)`. Messages are lambdas, so a line below
  the current level is never built.
- `Logs` holds the minimum level and the sinks. A failing sink is ignored.
- `RecentLogs` keeps the newest 2,000 entries in memory for the Log screen.

`core/log/AndroidLogSinks.kt` adds `LogcatSink` (tag `WifiWeakspot.<Tag>`) and `FileLogSink`, which
appends to `files/logs/app.log` on a single background thread and rolls over to `app.log.1` at 512 KB.
`WifiWeakspotApp` installs all three and logs uncaught exceptions before the app dies.

Use one logger per class. Log what happened and the values that explain it: requests and their
results, state changes, failures with their exception. Debug for routine detail, info for things a
person did or would want to know, warn for something that went wrong but was handled, error for
failures. Don't log in tight loops or per frame. In debug builds, StrictMode reports disk and network
work on the main thread to logcat.

The Log screen (`feature/settings/LogScreen.kt`) filters by level, copies the newest part of the
in-memory log (the clipboard can't hold more than a few hundred kilobytes), shares the log file through
the share sheet, and clears both.

## Backup format

A ZIP with `manifest.json` (`format: "wifiweakspot-backup"`, `version: 1`, an archive ID, the maps with
their points, and the room readings) and the floor plan images as `images/<n>.bin`. Device paths and
database IDs are never written. `BackupZip` checks sizes and names when reading, and the service checks
each image decodes before anything is written. A restore runs in one transaction and records the
archive ID, so a second restore of the same file changes nothing.

## Navigation

Each of the four tabs (Home, Networks, Rooms, Settings) keeps its own Navigation 3 back stack; other
screens are pushed onto the current tab. Destinations are `@Serializable` so the stacks survive process
death. Phones get a bottom bar; wide windows get a side rail, and pushed screens are kept to a readable
width.

## Adding things

- **A screen:** add a destination to `navigation/Destinations.kt` (and to the serializers module there),
  an `entry<...>` in `App.kt`, a view model if it needs one, and a line in `AppContainer.createViewModel`.
- **A setting:** a key and setter in `SettingsRepository` (log the change), strings in every language,
  and a row in `SettingsScreen`.
- **A string:** see [localization.md](localization.md).

## Build and AGP 10

AGP 9.5's built-in Kotlin and new DSL only: no `org.jetbrains.kotlin.android` plugin, no
`android.newDsl=false`, `android.builtInKotlin=false` or `android.disallowKotlinSourceSets=false`, no
legacy variant API (`applicationVariants`), no kapt or KSP. Version code and name are set through
`androidComponents.onVariants`; signing reads environment variables. These are the pieces AGP 10
removes or makes mandatory.

`compileSdk` is `release(37) { minorApiLevel = 2 }` because Compose 1.13 needs a 37.x minor SDK at
compile time; `targetSdk` stays 37. If a library update asks for a newer minor level, raise
`minorApiLevel`.

Known deprecations kept on purpose: `WifiManager.startScan()` is deprecated with no replacement and is
still the only way to ask for a scan; `material-icons-extended` is frozen at 1.7.8 but still the newest
release of the icon set the screens use.
