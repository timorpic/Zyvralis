# Third-Party Notices

Zyvralis is licensed under GPL-3.0 (see [LICENSE](LICENSE)). This file lists the
third-party components that are included in or linked with the application.

## Runtime components

| Component | License | Source | Notes |
|:---|:---|:---|:---|
| mihomo | GPL-3.0 | https://github.com/MetaCubeX/mihomo | Proxy core, pinned at commit `8800161758a6` (v1.19.35 Alpha). The AAR is built from source by `core/build.sh` and is not committed to the repository. |
| meta-rules-dat | GPL-3.0 | https://github.com/MetaCubeX/meta-rules-dat | Bundled `geoip.dat`, `geoip.metadb` and `geosite.dat`. The data is copied into the core home directory on first start. |
| Go runtime and golang.org/x/mobile | BSD-3-Clause | https://go.dev, https://go.googlesource.com/mobile | Runtime embedded in the mihomo AAR built by gomobile. |
| AndroidX, Jetpack Compose, Material 3 | Apache-2.0 | https://developer.android.com/jetpack | UI, lifecycle, navigation and DataStore. |
| Kotlin, kotlinx.coroutines, kotlinx.serialization | Apache-2.0 | https://kotlinlang.org | Language and asynchronous/serialization runtime. |
| Hilt / Dagger | Apache-2.0 | https://dagger.dev | Dependency injection. |
| OkHttp | Apache-2.0 | https://square.github.io/okhttp/ | HTTP and WebSocket client. |
| SnakeYAML | Apache-2.0 | https://bitbucket.org/snakeyaml/snakeyaml | YAML parsing and validation. |
| WorkManager | Apache-2.0 | https://developer.android.com/jetpack/androidx/releases/work | Subscription update scheduling. |

mihomo's transitive Go dependencies keep their own licenses. The authoritative
list is the `go.mod`/`go.sum` of the pinned mihomo commit; its source tree
contains the corresponding license files.

## Build and test only

The following are not distributed in the APK:

- JUnit 4 — EPL-1.0 — https://junit.org/junit4/
- AndroidX Test and Espresso — Apache-2.0 — https://developer.android.com/training/testing
- Android Gradle Plugin, Gradle, Kotlin compiler, KSP — Apache-2.0 — https://developer.android.com/build, https://gradle.org, https://kotlinlang.org

Full Apache-2.0 and BSD-3-Clause texts are in [LICENSES](LICENSES/). The GPL-3.0
text is in [LICENSE](LICENSE).
