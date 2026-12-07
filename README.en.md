English | [简体中文](README.md)

# hopLink

An Android proxy client built on the mihomo core. The UI uses Kotlin, Jetpack
Compose, Material 3 and MVVM; the proxy runs inside the app process through a
gomobile-built mihomo AAR.

The current release implements the core, VpnService, proxy, profiles,
connections, logs, rules, settings and a YAML editor. VPN start/stop, traffic,
proxy selection and Tailscale have been verified on real devices. Proxy,
connection, log, rule and latency data all come from the core API; when the
core is unavailable the app shows real errors and empty states instead of
placeholder data.

## Preview

| Home | Proxies | Profiles | Connections | Settings |
|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/home.webp" width="180" alt="Home"> | <img src="docs/screenshots/proxy.webp" width="180" alt="Proxies"> | <img src="docs/screenshots/profiles.webp" width="180" alt="Profiles"> | <img src="docs/screenshots/connections.webp" width="180" alt="Connections"> | <img src="docs/screenshots/settings.webp" width="180" alt="Settings"> |

The screenshots use the Simplified Chinese UI.

## Features

- Five-tab floating navigation: Home, Proxies, Profiles, Connections, Settings.
- Home: session state, live rates, a 60-second chart, cumulative traffic,
  connection count, network details and core information.
- Proxies: policy groups and node selection, latency tests, sorting, search and
  filters; provider pages can update proxy/rule providers.
- Profiles: URL, file and clipboard import, `clash://install-config` links,
  multiple profiles, per-profile YAML overrides, manual and scheduled updates,
  subscription traffic and expiry information.
- Connections: live connection list and details, sorting, closing one or all.
- Logs and rules: real-time logs with filters, rule browsing and search.
- Settings: appearance, language (system / Simplified Chinese / Traditional
  Chinese / English), boot start, LAN access, IPv6, split tunneling, DNS, TUN
  stack, controller port and secret, GeoIP/GeoSite updates, backup and restore.
- Android TV: leanback launcher entry and banner; basic remote navigation.
- Quick Settings tile and long-press shortcuts.

## Tech stack

| Area | Choice |
|:---|:---|
| Language | Kotlin 2.5.0, Coroutines + StateFlow |
| Build | AGP 9.5.3 (Gradle 9.9.3) |
| UI | Jetpack Compose + Material 3 (Compose BOM 2026.12.00) |
| Navigation | Navigation Compose 2.10.2 |
| DI | Hilt 2.61 |
| Network | OkHttp 5.5.1 (HTTP + WebSocket) |
| Core | mihomo Alpha `8800161758a6` (2026-12-04), gomobile AAR |
| SDK | compileSdk 37.2 / targetSdk 37, minSdk 33 |

The project has six Gradle modules: `:app`, `:data`, `:service`, `:core`,
`:common` and `:design`. Dependencies are one-way; see
[docs/architecture.md](docs/architecture.md).

## Build from source

Requirements: JDK 17, Go 1.27.4, Android SDK Platform 37.2, Build-Tools 37.0.0
and NDK 28.2.13676358.

```bash
# 1. Build the core AAR (not committed)
(cd core && ./build.sh libs)

# 2. Tests and APKs
./gradlew testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

Release builds need `ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`,
`ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD`. Without them the release APK
stays unsigned. Official APKs use the maintainer's private key; self-built APKs
have a different signature and cannot upgrade over an official installation.

CI follows the same flow (`.github/workflows/android.yml`): on a `v*` tag it
builds the core AAR, runs unit tests, assembles the release APKs and publishes a
GitHub Release. `main` pushes do not build.

## Install

Android 13 (API 33) or newer. Download the APK for your ABI from
[Releases](https://github.com/timorpic/hopLink/releases):

```bash
adb install -r hoplink-arm64-v8a.apk
```

Use `hoplink-armeabi-v7a.apk` on 32-bit devices. Check the ABI with
`adb shell getprop ro.product.cpu.abi`.

## Known limitations

- Release APKs are split by ABI and bundle one mihomo core plus Geo data. R8 is
  disabled; native libraries are compressed in the APK.
- Debug and release signatures differ; uninstall before switching.
- The external controller listens on `127.0.0.1` by default. Enabling LAN
  access exposes it over plain HTTP and should only be used on trusted networks.
- Region labels are inferred from node names and are hidden when ambiguous.
- Some device test cases (split tunneling, boot start, connections and logs)
  are still tracked in `docs/testing.md`.
- Scheduled updates only refresh the profile file; reload or reconnect for the
  running VPN to pick up changes.

## Acknowledgements

- [mihomo](https://github.com/metacubex/mihomo): the proxy core, built with
  gomobile and licensed under GPL-3.0.
- [meta-rules-dat](https://github.com/MetaCubeX/meta-rules-dat): bundled
  GeoIP/GeoSite data, licensed under GPL-3.0.
- AndroidX, Jetpack Compose, Kotlin, Hilt, OkHttp, kotlinx.coroutines,
  kotlinx.serialization and SnakeYAML.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Report security issues privately as
described in [SECURITY.md](SECURITY.md).

## License

hopLink is licensed under GNU GPL v3.0; see [LICENSE](LICENSE). Third-party
components and their licenses are listed in
[THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).
