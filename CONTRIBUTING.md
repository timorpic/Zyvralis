# Contributing to Zyvralis

Thanks for your interest in improving Zyvralis.

## Development environment

- JDK 17
- Go 1.27.4
- Android SDK Platform 37.2, Build-Tools 37.0.0
- Android NDK 28.2.13676358

The proxy core is mihomo compiled with gomobile. Build it before Gradle:

```bash
(cd core && ./build.sh libs)
```

Then run the tests and build the app:

```bash
./gradlew testDebugUnitTest
./gradlew :app:assembleDebug
```

`core/build.sh` downloads Go modules, so the first build needs network access. The generated AAR is not committed.

When a Go import changes, run `cd core && go mod tidy` and commit both `go.mod` and `go.sum`.

## Code conventions

- Keep the module boundaries: `app → design, common, core, service, data`, `data → core, common, service`, `service → core, common`, `core → common`. Do not add reverse dependencies.
- Colors, type and spacing come from design tokens in `:design`. `ArchitectureTest` enforces this.
- User-visible strings go through `t()` in `:common`; add the English mapping in `Translations.kt`.
- UI state must come from the real core API. Do not add placeholder data or switches without behavior.
- Add unit tests for parsing, merging, validation and state logic when behavior changes.

## Commits and pull requests

- Use Conventional Commits: `feat:`, `fix:`, `chore:`, `docs:`, `test:`, `refactor:`.
- Keep a pull request focused. Describe the problem, the change, and how you verified it.
- Run `./gradlew testDebugUnitTest` before opening the pull request. Include the command and result in the description.
- Do not commit build outputs, APKs, keystores, `local.properties` or editor files.
- Do not include generated attribution lines or tool signatures in commits or pull requests.

## Signing

Official APKs use the maintainer's private release key. A locally built release APK has a different signature and cannot upgrade over an official installation. Uninstall the existing app first.

## License

Zyvralis is released under GPL-3.0. By contributing, you agree that your contribution is licensed under the same terms. Only submit code and assets you have the right to license; do not copy code from projects with incompatible licenses.

## Security

Do not report vulnerabilities in a public issue. See [SECURITY.md](SECURITY.md).
