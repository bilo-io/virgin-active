# CLAUDE.md

Working notes for anyone (human or agent) changing this repo. Read [docs/3-ASSIGNMENT.md](docs/3-ASSIGNMENT.md)
for what to build and [docs/2-API.md](docs/2-API.md) for how the API really behaves.

## Modules

| Module | Holds |
|---|---|
| `shared` | Kotlin Multiplatform (`android`, `iosArm64`, `iosSimulatorArm64`). All logic **and** all Compose UI |
| `androidApp` | `VActiveApplication` (starts Koin with `BuildConfig.API_BASE_URL`) + `MainActivity` |
| `iosApp` | Xcode project. `iOSApp.swift` starts Koin, `ContentView.swift` hosts `MainViewController()` |

Versions live only in `gradle/libs.versions.toml`. Don't hard-code a version in a build file.

## Packages in `shared` (root `com.bilo.vactive`)

| Package | Owns |
|---|---|
| `app` | `VActiveApp` (root NavHost), `MainScreen` (bottom tabs), `app.navigation` routes |
| `core.config` | `AppConfig` (base URL) |
| `core.di` | `initKoin`, `appModules()`; add each feature's Koin module to `appModules` |
| `core.network` | Ktor client, auth/refresh, retry, error mapping (T1) |
| `core.ui.theme` | `VActiveTheme`, colours, `VActiveTheme.statusColors` |
| `core.ui.format` | `VenueDateFormat` (dates and times from string resources), reached as `VActiveTheme.dateFormat` |
| `core.ui.skeleton` | `Skeleton` + `Bone`: shimmer placeholders for a screen's first load (not for in-progress actions) |
| `core.util` | Small cross-feature helpers |
| `auth`, `home`, `timetable`, `booking`, `reminder` | One feature each |

Inside a feature use sub-packages `data` (DTOs, API, repository impl), `domain` (models, repository
interfaces, use cases) and `presentation` (ViewModel, UiState, screens). Platform code goes in
`androidMain` / `iosMain` behind an `expect`/`actual` or an interface bound in Koin.

Compose resources (strings, drawables) live in `shared/src/commonMain/composeResources`, accessed as
`com.bilo.vactive.resources.Res`. User-visible text goes through `stringResource`, never literals.

## Architecture rules

- **Layers:** data → domain → presentation. Presentation never sees DTOs; domain has no Ktor or Compose.
- **UDF ViewModels:** one immutable `data class XUiState` exposed as `StateFlow`; events in as functions;
  one-off effects as a `Channel`/`SharedFlow`. JetBrains lifecycle `ViewModel`, created with `koinViewModel()`.
- **Composables are dumb:** a stateful `XRoute` reads the ViewModel and passes state + lambdas to a
  stateless `XScreen`. No business logic, formatting rules or API calls in composables.
- **Text is resolved at the edge:** `UiState` holds values (`LocalDate`, `LocalTime`, enums), not display text.
  Composables turn them into words with `stringResource` and `VActiveTheme.dateFormat` (`core.ui.format`), which
  hold the rules and the resource-backed names. Calling those is allowed; writing a format inline is not.
- **DI via Koin.** Constructor injection; no `KoinComponent` in domain or data classes.
- **Navigation:** type-safe `@Serializable` routes in `app.navigation`. Screens take callbacks, not a
  `NavController`.
- **Time:** inject `kotlin.time.Clock` (bound in `coreModule`); never call `Clock.System` directly. Show venue
  local time as the API sends it; never convert to the device zone.
- **Errors:** map the API's `error` field to domain errors; no exceptions escape the data layer.

## Testing rules

Every feature PR adds **unit tests and Roborazzi screenshot tests**, all headless.

| Source set | For | Tools |
|---|---|---|
| `shared/src/commonTest` | Parsing, repositories, use cases, ViewModels | `kotlin.test`, coroutines-test, Turbine, Ktor `MockEngine`, koin-test |
| `shared/src/androidHostTest` | Compose UI behaviour + screenshots on Robolectric | `createComposeRule` + `KoinIsolationRule` (behaviour), `ScreenshotTest` base + Roborazzi (screenshots) |
| `androidApp/src/androidTest` | On-device e2e journeys: real `MainActivity` against the running mock ([docs/E2E.md](docs/E2E.md)) | `E2eRule` + robots, Compose UI test, androidx.test; not in `ciCheck` |

- **Fixtures:** fake data mirrors real API responses. Put it in `<Feature>Fixtures` objects under
  `commonTest/.../testing` (next to `Fixtures` and `FixedClock`) so unit and screenshot tests share it.
- **Fixed clock:** use `FixedClock` (defaults to `Fixtures.NOW`, Fri 15 May 2026). Never depend on real time.
  The one exception is `androidApp/src/androidTest`: those journeys run against the live mock, whose week is
  relative to now, so they read real time and pick their classes at run time.
- **Screenshots:** extend `ScreenshotTest` (it carries the runner, `NATIVE` graphics and the Pixel 7 device; add no
  class annotations). In each test, `setContent { XScreen(state) }` with fixture state, then `capture()`: one PNG per
  screen and state (loading, content, error, empty; both test users where data differs). The base renders inside
  `VActiveTheme`, turns ripples off and resets Koin. See `AppShellScreenshotTest`. For a state reached by
  interaction, set `composeRule.mainClock.autoAdvance = false`, act, then `advanceTimeBy` a fixed amount.
- **Screenshot SDK:** host tests run on API 36 (`src/androidHostTest/resources/robolectric.properties`) while
  `compileSdk` is 37. On API 37 Robolectric copies the window from HWUI's asynchronous render thread, which under
  load returns a blank frame. Don't raise it until that path is synchronous again.
- **No thresholds:** never add a `changeThreshold` (or retries) to make a screenshot pass. A diff that comes and goes
  is a determinism bug: fix the cause (time, animation, ripple, async load).
- **Checking for flakes:** the build cache restores a green test task, so a rerun proves nothing. Use
  `./gradlew :shared:verifyRoborazziAndroidHostTest --rerun-tasks --no-build-cache` and repeat it.
- **UI behaviour tests** (`createComposeRule`, no screenshot) add `@get:Rule(order = 0) val koin = KoinIsolationRule()`
  ahead of the compose rule (`order = 1`), so no test inherits another's Koin context.
- **Baselines** are committed in `shared/src/androidHostTest/screenshots/`. A UI change re-records them and
  the PR body shows the new images (links to the PNGs on the branch with `?raw=true`).
- CI fails on any screenshot diff and uploads the comparison images.

## Commands

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21            # JDK 21
./gradlew ciCheck                                         # everything CI runs
./gradlew spotlessApply                                   # format
./gradlew detekt                                          # static analysis (incl. Compose rules)
./gradlew :shared:testAndroidHostTest                     # shared unit + UI tests
./gradlew :shared:recordRoborazziAndroidHostTest          # re-record screenshot baselines
./gradlew :shared:verifyRoborazziAndroidHostTest          # compare against baselines
./gradlew :androidApp:assembleDebug                       # debug APK
./gradlew :androidApp:installDebug -Pvactive.apiBaseUrl=http://10.0.2.2:8080
./gradlew e2eCheck                                        # on-device e2e journeys (emulator + mock running)
```

Avoid `./gradlew check` / `build` on a Mac without Xcode: they include iOS link and test tasks.

## Commits and PRs

- Conventional commits (`feat(home): …`, `fix(auth): …`, `test: …`, `build: …`), one logical step each.
- **No attribution trailers** of any kind (no `Co-Authored-By`, no "Generated with").
- PRs open as drafts, get a self-review, then are marked ready. Run `./gradlew ciCheck` before pushing.
