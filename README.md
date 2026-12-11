# WiFi Weakspot

**See where your Wi-Fi gets weak, room by room.** A Wi-Fi analyzer for Android that works entirely on
your phone: no account, no ads, no analytics, no Google Play Services.

Application ID: `com.github.kusl.wifiweakspot`. Distributed only through GitHub Releases, for
[Obtainium](https://github.com/ImranR98/Obtainium) or a manual install.

This is a rewrite of [WiFi Weakspot by Bernardo Ferrari](https://github.com/bernaferrari/wifi-weakspot)
(Apache License 2.0). The features and translations come from that project; the build, storage,
dependency wiring, CI and logging are new, and everything for Google Play, the web demo and the
screenshot pipeline is gone. See [NOTICE](NOTICE).

## What it does

- **Networks.** Every nearby 2.4, 5 and 6 GHz network drawn as a wave on its channel, so crowded
  channels stand out. A suggested channel, a history graph of each signal as you move, and details for
  each access point. Favourite networks stay at the top.
- **Rooms.** Stand in a room, tap **Measure here**, and the app averages a few seconds of readings from
  your connection. Measure every room to see which is weakest, and measure again after moving the router.
- **Coverage map.** Pick a floor plan photo, tap where you stand, and add readings. The map fills in
  from weak (red) to strong (green) between them. Several floors per map; export as CSV or share as an image.
- **Router check.** How fast the router answers, how steady it is, and whether replies go missing.
  Optionally tag the result with the room you're in. A separate, optional internet speed test opens
  fast.com.
- **Devices.** Everything on your Wi-Fi, with names announced over mDNS, vendors, and the ports they
  answer on. Rename devices, then ping, look up and port-check them.
- **History.** Scans, router checks, device sightings and tool results, newest first.
- **Make it yours.** Light, dark or system theme, wallpaper colours or a seed colour with four styles,
  signal as percent, bars or dBm, haptics, reduced motion. Ten languages.
- **Phones, tablets and foldables.** A bottom bar on phones, a side rail on wide screens, and graphs
  and lists side by side where there is room.

Signal strength is not internet speed. The percentage follows the verdicts (Excellent 90–100%,
Good 70–89%, Fair 50–69%, Weak 30–49%), and coverage between readings is an estimate.

## Log

**Settings → Log** shows what the app has been doing: scans requested and refused, connections,
router checks, device scans, backups, errors and crashes. Filter by level, then **Copy** it to the
clipboard or **Share file** to attach it to a bug report.

- The last 2,000 lines are kept in memory, and every line is also written to `files/logs/app.log`
  in the app's private storage (two files of at most 512 KB each), so the log survives a crash or a
  restart. Share file sends that file.
- Nothing is sent anywhere unless you copy or share it. The log can contain network names, access
  point addresses and device IP addresses, so look before you share.
- Release builds log from debug level up; debug builds also log verbose lines. Everything also goes to
  logcat under the tag prefix `WifiWeakspot.`: `adb logcat -s 'WifiWeakspot.*'`.

## Privacy

Readings, maps, floor plans and history stay in the app's private storage. The app has no account,
no analytics and no crash reporting service.

Some features send network traffic because that's what they measure: router checks, device discovery,
ping and port checks talk to your router or the device you're checking; DNS lookups use your phone's
resolver; the optional internet speed test loads fast.com (a Netflix service with its own privacy
policy). Links you open contact that site.

Android only shows Wi-Fi scan results and network names to apps with location access, so the app asks
for it. It never reads GPS coordinates; positions on a coverage map are positions on your floor plan.

Exports, shared images and backups contain whatever you chose to put in them. Backups are not encrypted.

## Backup

**Settings → Backup** saves maps, floor plan images and room readings to a ZIP file you choose, and
restores one: maps come back as copies and existing room readings are kept. Restoring the same file
twice does nothing the second time. Settings and diagnostic history are not included.

The format is the same `wifiweakspot-backup` version 1 archive the original app writes, so a backup
saved in the Google Play version of WiFi Weakspot restores here. That is the way to move your maps to
this app: the two have different application IDs and install side by side.

Android Auto Backup is off (`android:allowBackup="false"`).

## Permissions

| Permission | Why |
|---|---|
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | Android requires location access for Wi-Fi scan results and network names |
| `ACCESS_WIFI_STATE`, `CHANGE_WIFI_STATE` | Reading the connection and asking for a fresh scan |
| `ACCESS_NETWORK_STATE` | Knowing which network is Wi-Fi |
| `ACCESS_LOCAL_NETWORK` (Android 17+) | Talking to the router and other devices on your network; asked for when you open a tool that needs it |
| `CHANGE_WIFI_MULTICAST_STATE` | Hearing devices announce their names over mDNS |
| `INTERNET` | Router checks, ping, DNS, port checks, device discovery and the optional fast.com page |

Android limits apps to four Wi-Fi scans every two minutes. **Settings → Faster scans** explains how to
lift that limit with Developer options, or with root on rooted phones.

## Download

Releases: <https://github.com/kusl/wifi-weakspot/releases>. Each has one APK,
`wifi-weakspot-<version>.apk`, for every device, and `SHA256SUMS.txt`.

### Obtainium

1. Add an app with the source URL `https://github.com/kusl/wifi-weakspot`.
2. Pin the signing certificate. Every release's notes show its SHA-256 fingerprint; compare it with
   what Obtainium or Android shows before the first install. Every later release must match.

Signing certificate SHA-256: 
B9:C8:53:B3:A0:F4:23:0D:02:B8:FB:32:89:D5:8A:89:13:8E:C8:DA:58:CF:8D:03:25:41:43:70:68:AB:99:89
(b9c853b3a0f4230d02b8fb3289d58a89138ec8da58cf8d032541437068ab9989)

## Build

You need JDK 21 or newer (CI uses Temurin 25; the Gradle daemon asks for 25) and the Android SDK with
platform 37.2. Gradle and AGP download everything else.

```bash
./gradlew testDebugUnitTest   # unit tests, including the SQLite store under Robolectric
./gradlew assembleDebug       # app/build/outputs/apk/debug/, installs next to release as .debug
./gradlew assembleRelease     # signed with the debug key unless KEYSTORE_FILE is set
```

The stack: Gradle 9.9.4, AGP 9.5.3 with its built-in Kotlin, Kotlin 2.5.0, Compose BOM 2026.12.00
(Compose 1.13, Material 3 1.5), Navigation 3, `compileSdk` 37.2, `targetSdk` 37, `minSdk` 26
(Android 8.0). One `app` module. No kapt, no KSP, no Room, no dependency injection framework, no AGP
opt-out flags, no legacy variant API, so nothing here depends on what AGP 10 removes. R8 shrinks code
and resources but does not obfuscate, so stack traces in shared logs stay readable. Dependencies
resolve from Google's mirror of Maven Central first, because Central rate-limits shared CI IP ranges.

### Release signing

`.github/workflows/release.yml` signs every release with these repository secrets:

| Secret | Purpose |
|---|---|
| `KEYSTORE_BASE64` | The keystore, base64-encoded (`base64 -w 0 release.jks`) |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Alias of the key inside the keystore |
| `KEY_PASSWORD` | Password of that key |

The workflow checks the secrets with `keytool` before building, so a wrong one fails early and clearly.
It always builds a full signed release APK. To sign locally, set `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`,
`KEY_ALIAS` and `KEY_PASSWORD` before `./gradlew assembleRelease`. Every future release must be signed
with the same key, or phones will refuse the update.

### Versions

The version code is the number of whole minutes since the Unix epoch at build time; the version name
is the UTC build time, such as `2026.12.11.1430`. Local builds are version 1, "dev".

## CI

- `release.yml`: on every push to `main` (and by hand), runs the unit tests, builds the signed release
  APK, writes `SHA256SUMS.txt`, reads the signing certificate with `apksigner`, and publishes a GitHub
  release.
- `pr-check.yml`: on pull requests, runs the tests and a release build signed with the debug key.
- Dependabot proposes Gradle and GitHub Actions updates weekly.

## More

- [docs/architecture.md](docs/architecture.md): how the code is organised, the database, logging,
  and how to add a screen or a setting.
- [docs/localization.md](docs/localization.md): how the ten translations work and how to add a string
  or a language.

## Credits

Based on [WiFi Weakspot](https://github.com/bernaferrari/wifi-weakspot) by Bernardo Ferrari (Apache
License 2.0). Colour palettes by [MaterialKolor](https://github.com/jordond/MaterialKolor) (MIT).
Icons are [Material Icons](https://fonts.google.com/icons) (Apache License 2.0).

## License

Apache License 2.0, the same as the original project. See [LICENSE](LICENSE) and [NOTICE](NOTICE).
