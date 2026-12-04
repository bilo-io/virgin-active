# Virgin Active · Kotlin Multiplatform client

A take-home client for the Virgin Active mock API: login, a server-driven home screen, class booking,
reminders and the weekly timetable. Android and iOS share networking, data, business logic **and UI**
(Compose Multiplatform).

| Sign in | Book → reminder → cancel | Under 30 % injected server errors |
|:---:|:---:|:---:|
| <img src="docs/images/flow-login.gif" width="200" alt="Signing in"> | <img src="docs/images/flow-book.gif" width="200" alt="Booking, setting a reminder, cancelling"> | <img src="docs/images/flow-chaos.gif" width="200" alt="Book and cancel with chaos on"> |

More flows and screenshots: [write-up §0](docs/WRITEUP.md#0-see-it-running).

| Doc | What it holds |
|---|---|
| [docs/WRITEUP.md](docs/WRITEUP.md) | **The submission write-up**: how to run, approach, API observations, testing, next steps |
| [docs/APPROACH.md](docs/APPROACH.md) | How I worked through the assessment, step by step |
| [docs/3-ASSIGNMENT.md](docs/3-ASSIGNMENT.md) | The spec: features F1–F5, cross-cutting requirements, stack and test plan |
| [docs/2-API.md](docs/2-API.md) | How the mock API really behaves (quirks, errors, tokens) |
| [docs/1-SECURITY-SCAN.md](docs/1-SECURITY-SCAN.md) | Scan of the supplied package before running it |
| [CLAUDE.md](CLAUDE.md) | Layout, architecture and testing rules for contributors (human or agent) |

## Layout

```
shared/       KMP module: all Kotlin + Compose UI (android, iosArm64, iosSimulatorArm64)
androidApp/   Android application: Application (starts Koin) + MainActivity
iosApp/       Xcode project: SwiftUI host for the shared Compose UI
config/       detekt config
```

## Requirements

- JDK 21, Android SDK (compileSdk 37). Gradle comes from the wrapper.
- iOS only: Xcode 16+ on macOS.

## Run the mock API

The mock ships separately (`vactive-mock-api-macos-arm64.zip`, not committed). Unzip it next to the repo
and start it bound to localhost (see [docs/2-API.md](docs/2-API.md) for the chaos flags):

```bash
cd vactive-mock-api-macos-arm64
# Chaos on (default): random 500s and latency on protected routes
./jre/Contents/Home/bin/java -jar vactive-mock-api.jar -p 8080 -host=127.0.0.1
# Deterministic: chaos off
CHAOS_FAILURE_RATE=0 CHAOS_LATENCY_RATE=0 ./jre/Contents/Home/bin/java -jar vactive-mock-api.jar -p 8080 -host=127.0.0.1
```

If the bundled JRE hangs on start (it did on my Mac: even `java -version` never returned), run the same JAR with
any JDK 21, e.g. `$JAVA_HOME/bin/java -jar vactive-mock-api.jar -p 8080 -host=127.0.0.1`.

Test users: `avid.runner@virginactive.mock` and `competitive.swimmer@virginactive.mock`
(passwords in [docs/2-API.md](docs/2-API.md)).

## Run the app

| Platform | How | Base URL |
|---|---|---|
| Android emulator | `./gradlew :androidApp:installDebug` | `http://10.0.2.2:8080` (the emulator's alias for the host) |
| Android device / other host | `./gradlew :androidApp:installDebug -Pvactive.apiBaseUrl=http://<host>:8080` | from the property |
| iOS simulator | open `iosApp/iosApp.xcodeproj` in Xcode and run | `http://localhost:8080`, set by `API_BASE_URL` in `iosApp/Configuration/Config.xcconfig` |

Cleartext HTTP is allowed only for `10.0.2.2`, `localhost` and `127.0.0.1` on Android
(`network_security_config.xml`) and local networking on iOS (`NSAllowsLocalNetworking`).

## Test and lint

Everything except `e2eCheck` and the Maestro flows runs headless (no emulator or simulator).

| Command | What it does |
|---|---|
| `./gradlew ciCheck` | Everything CI runs: Spotless, detekt, unit tests, screenshot verification, debug APK |
| `./gradlew :shared:testAndroidHostTest` | Shared unit + Compose UI tests on the JVM (Robolectric) |
| `./gradlew :shared:recordRoborazziAndroidHostTest` | Record screenshot baselines into `shared/src/androidHostTest/screenshots/` |
| `./gradlew :shared:verifyRoborazziAndroidHostTest` | Fail on any screenshot difference; diffs land in `shared/build/outputs/roborazzi/` |
| `./gradlew :shared:compareRoborazziAndroidHostTest` | Write comparison images without failing |
| `./gradlew spotlessApply` | Format Kotlin and Gradle files (ktlint) |
| `./gradlew detekt` | Static analysis, including Compose rules |
| `./gradlew e2eCheck` | 14 on-device journeys against the live mock; needs a running emulator and the mock ([docs/E2E.md](docs/E2E.md)) |
| `maestro test .maestro/` | End-to-end flows on an emulator against the live mock ([`.maestro/README.md`](.maestro/README.md)) |

`./gradlew check` also exists but includes iOS test tasks, which need Xcode; prefer `ciCheck`.

## CI

[`.github/workflows/ci.yml`](.github/workflows/ci.yml) runs lint, unit tests, Roborazzi verification and the
debug build on every PR, and uploads screenshot diffs and reports when it fails. The iOS job is manual
(`workflow_dispatch`) until the Xcode project has been verified on a Mac.
