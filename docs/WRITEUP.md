# Write-up · Virgin Active KMP client

I used this take-home to show how I'd build a production-shaped mobile client today: understand the API and its
traps first, write the spec, then let AI agents do most of the typing while I own the decisions and the review.
About six hours of my own time went into steering, reviewing and checking; the depth is in auth, resilience and
tests rather than in extra screens.

A Kotlin Multiplatform client for the Virgin Active mock API. Android and iOS share networking, data, business
logic **and UI** (Compose Multiplatform). All five features from the brief are built (login, the server-driven
home screen, class booking with the waitlist, reminders / add-to-calendar, and the weekly timetable). Most of
the depth went into the parts the brief cares about: token handling, retries, defensive parsing and the API's
quirks.

| Doc | What it holds |
|---|---|
| This file | The write-up the brief asks for |
| [APPROACH.md](APPROACH.md) | How I worked, step by step |
| [1-SECURITY-SCAN.md](1-SECURITY-SCAN.md) | Scan of the supplied package before running it |
| [2-API.md](2-API.md) | How the mock API really behaves (probed live, every quirk) |
| [3-ASSIGNMENT.md](3-ASSIGNMENT.md) | The spec I built against: acceptance criteria F1–F5, stack, test plan |
| [../CLAUDE.md](../CLAUDE.md) | Layout, architecture and testing rules for contributors (human or agent) |

### At a glance

| | |
|---|---|
| ✅ **Scope** | F1–F5 built and checked on an Android emulator against the live mock. iOS shares all of the code, UI included, but has not been linked yet (§1) |
| 🛡️ **Resilience** | Backoff with jitter and `Retry-After`; one `X-Request-ID` across retries; a `409` after a retry counts as success. With 30 % injected `500`s the user sees no errors (§0, §2) |
| 🔐 **Auth** | Refresh before expiry and after a `401`, single-flight (a test fires 5 parallel `401`s and gets one refresh), sign-out when refresh fails, tokens encrypted with a Keystore key (§2) |
| 🧩 **Server-driven Home** | A manifest decoder that can't throw: unknown or broken blocks are skipped, never crash the screen (§3) |
| 🧪 **Tests** | 192 unit · 27 UI · 59 pixel-exact screenshots · 14 on-device journeys. The screenshot flakes were fixed at the root cause, not with thresholds (§5) |
| 🔍 **API findings** | The documented rate limit was wrong by a factor of 60, found and measured; plus the spec gaps the client guards against (§4) |
| ⚖️ **Honest gaps** | What's missing and what I'd do next, in order (§6) |

Short on time? Read §0, *Resilience design* in §2, and §5.

---

## 0. See it running

Recorded on a Pixel 7 emulator (Android 15) against the real mock API. The status bar is in demo mode, so the
clock always reads 9:30. Every image lives in [`docs/images/`](images).

| Sign in | Home → timetable | Book → reminder → cancel |
|:---:|:---:|:---:|
| <img src="images/flow-login.gif" width="220" alt="Signing in as competitive.swimmer and landing on Home"> | <img src="images/flow-browse.gif" width="220" alt="Scrolling Home, View all, filtering the timetable by day"> | <img src="images/flow-book.gif" width="220" alt="Booking Friday Flow, setting a reminder one hour before, cancelling"> |
| **Waitlist on a full class** | **Two users, two server-driven homes** | **30 % injected server errors** |
| <img src="images/flow-waitlist.gif" width="220" alt="Joining the waitlist as number 1, then leaving it"> | <img src="images/flow-switch-user.gif" width="220" alt="Signing out and signing in as avid.runner, whose home layout differs"> | <img src="images/flow-chaos.gif" width="220" alt="A full book and cancel journey with chaos at 30 % failures and up to 3.5 s latency"> |
| **API down → Try again** | **Notifications blocked → Settings** | **Loading skeletons (2 s latency)** |
| <img src="images/flow-offline.gif" width="220" alt="Mock API stopped: Home skeleton, then the error state with Try again; API back: skeleton, then Home loads"> | <img src="images/flow-notify-denied.gif" width="220" alt="Reminder with notifications blocked: the app explains, opens Settings, and clears the message once they are on"> | <img src="images/flow-loading.gif" width="220" alt="With 2 seconds of injected latency: shimmer skeletons on Home, the timetable and class details, each replaced by its content"> |

The chaos run's server log ([`chaos-run.log`](chaos-run.log)) shows what the user didn't see. Of 12 requests,
5 were injected `500`s. The cancel failed twice and succeeded on the third attempt, and every retry carried the
**same `X-Request-ID`**. The user saw loading states (this run predates the skeletons), no errors, and a correct booking state.

<details>
<summary>Screenshots (tap to expand)</summary>

| Login | Home · competitive.swimmer | Home · avid.runner | Timetable |
|:---:|:---:|:---:|:---:|
| <img src="images/login.png" width="180" alt="Login"> | <img src="images/home-competitive-swimmer.png" width="180" alt="Home for competitive.swimmer"> | <img src="images/home-avid-runner.png" width="180" alt="Home for avid.runner"> | <img src="images/timetable.png" width="180" alt="Timetable"> |
| **Class details** | **Booking confirmed** | **Reminder lead time** | **Reminder set** |
| <img src="images/class-details.png" width="180" alt="Class details"> | <img src="images/booking-confirmed.png" width="180" alt="Booking confirmed with booking ID"> | <img src="images/reminder-picker.png" width="180" alt="Reminder lead-time picker"> | <img src="images/reminder-set.png" width="180" alt="Reminder set one hour before"> |
| **Cancel dialog** | **Full class** | **On the waitlist** | **API unreachable** |
| <img src="images/cancel-dialog.png" width="180" alt="Cancel booking dialog"> | <img src="images/class-full.png" width="180" alt="Full class with Join Waitlist"> | <img src="images/waitlisted.png" width="180" alt="Number 1 on the waitlist"> | <img src="images/offline-error.png" width="180" alt="Error state with Try again"> |

States that are hard to reach live, such as the 12-hour cancel warning, loading and empty states, and the second
user's data, are covered by the 59 Roborazzi baselines in
[`shared/src/androidHostTest/screenshots/`](../shared/src/androidHostTest/screenshots).

</details>

---

## 1. How to run it

### Mock API

Unzip `vactive-mock-api-macos-arm64.zip` next to the repo (it isn't committed). The server listens on all
interfaces by default, so I bind it to localhost:

```bash
cd vactive-mock-api-macos-arm64
# Chaos on (the default): ~15 % random 500s and 0.5–3.5 s latency on protected routes
./jre/Contents/Home/bin/java -jar vactive-mock-api.jar -p 8080 -host=127.0.0.1
# Deterministic: chaos off
CHAOS_FAILURE_RATE=0 CHAOS_LATENCY_RATE=0 ./jre/Contents/Home/bin/java -jar vactive-mock-api.jar -p 8080 -host=127.0.0.1
```

Test users: `avid.runner@virginactive.mock` and `competitive.swimmer@virginactive.mock`, both `password123`.
The app is meant to be used with chaos **on**; turning it off just makes manual testing faster.

If the bundled `./jre` hangs on start (it did once on my Mac, even for `java -version`, probably a pending
Gatekeeper check), any JDK 21 runs the same JAR: `/path/to/jdk-21/bin/java -jar vactive-mock-api.jar …`.

### Android (the platform the brief reviews on)

Needs JDK 21 and the Android SDK; Gradle comes from the wrapper.

```bash
export JAVA_HOME=/path/to/jdk-21
./gradlew :androidApp:installDebug                                    # emulator → http://10.0.2.2:8080
./gradlew :androidApp:installDebug -Pvactive.apiBaseUrl=http://<host>:8080   # device or other host
```

`10.0.2.2` is the emulator's alias for the host machine. Cleartext HTTP is allowed only for `10.0.2.2`,
`localhost` and `127.0.0.1` (`network_security_config.xml`).

### iOS

Open `iosApp/iosApp.xcodeproj` in Xcode 16+ and run on a simulator; the base URL is `http://localhost:8080`
from `iosApp/Configuration/Config.xcconfig`.

**Honest status:** the shared Kotlin compiles for iOS (`:shared:compileKotlinIosSimulatorArm64`), including the
Keychain token store, `UNUserNotificationCenter` reminders and EventKit calendar code. Xcode wasn't installed on
the machine I built on, so the framework was **never linked and the app never run on iOS**. The CI iOS job is
manual-only until that has been done once.

### Tests

Everything except the on-device end-to-end layer runs headless from Gradle, with no emulator or simulator.

| Command | What it does |
|---|---|
| `./gradlew ciCheck` | What CI runs: Spotless, detekt, all unit + UI tests, Roborazzi verify, debug APK |
| `./gradlew e2eCheck` | On-device end-to-end journeys on a running emulator against the live mock (see [E2E.md](E2E.md)) |
| `./gradlew :shared:testAndroidHostTest` | Shared unit + Compose UI tests on the JVM (Robolectric) |
| `./gradlew :shared:recordRoborazziAndroidHostTest` | Re-record screenshot baselines |
| `./gradlew :shared:verifyRoborazziAndroidHostTest` | Fail on any screenshot diff; diffs land in `shared/build/outputs/roborazzi/` |
| `./gradlew :shared:testAndroidHostTest --tests '*LiveApiSmokeTest*' -Pvactive.liveTests=true` | Opt-in smoke test against the real mock on `:8080` |
| `maestro test .maestro/` | End-to-end flows on an emulator against the live mock (see [`.maestro/README.md`](../.maestro/README.md)) |

Avoid `./gradlew check` / `build` on a Mac without Xcode: they include iOS link and test tasks.

---

## 2. Approach and architecture

### Why Compose Multiplatform

The brief asks for shared networking, data and logic; the UI could have been native per platform. I chose
Compose Multiplatform so there is **one UI codebase**, and the time that would have gone into writing every screen
twice went into depth instead: auth, resilience, state handling and tests. The cost is that the iOS UI is Compose
rather than SwiftUI, and (in my case) it is the least verified part of the project.

### Layout

One `shared` KMP module (targets `android`, `iosArm64`, `iosSimulatorArm64`) holds all logic **and** all UI,
packaged by feature. `androidApp` and `iosApp` are thin hosts that start Koin and show the root composable.

```
shared/src/commonMain/kotlin/com/bilo/vactive/
├── app/            root NavHost, session routing, Main (Home / Classes tabs), splash
├── core/
│   ├── config/     AppConfig (base URL)
│   ├── di/         initKoin, appModules()
│   ├── domain/     AppResult, DomainError, VenueDateTime
│   ├── network/    Ktor client, BearerAuth, retry, X-Request-ID, error mapping, lenient serializers
│   ├── storage/    SecureStorage (expect/actual: Tink + Android Keystore / iOS Keychain)
│   └── ui/theme/   VActiveTheme
├── auth/           F1  ─┐
├── home/           F2   │ each: data/ (DTOs, API, repository impl)
├── booking/        F3   │       domain/ (models, repository interfaces)
├── reminder/       F4   │       presentation/ (ViewModel, UiState, Route + stateless Screen)
└── timetable/      F5  ─┘
```

### Layers and data flow

```mermaid
flowchart LR
  subgraph presentation
    Screen["XScreen (stateless)"] -- events --> VM["XViewModel"]
    VM -- "StateFlow of XUiState" --> Screen
  end
  subgraph domain
    Repo["XRepository (interface)"]
    Models["models · AppResult · DomainError"]
  end
  subgraph data
    Impl["XRepositoryImpl"] --> DTO["DTOs + mappers"]
    Impl --> Authorized["AuthorizedHttpClient"]
  end
  VM --> Repo
  Impl -. implements .-> Repo
  Authorized --> Bearer["BearerAuth"] --> Retry["HttpRequestRetry"] --> API[(mock API)]
  Bearer -- "token / refresh" --> Session["AuthSession (Mutex)"]
  Session --> Public["PublicHttpClient /auth/*"] --> API
  Session --> Store["SessionStore → SecureStorage"]
```

- **data → domain → presentation.** Presentation never sees a DTO and the domain has no Ktor or Compose. A
  repository returns `AppResult<T>`; nothing except cancellation escapes the data layer as an exception.
- **UDF ViewModels.** One immutable `XUiState` per screen exposed as `StateFlow`, events in as functions,
  one-off messages (snackbars) through a `Channel`/`SharedFlow` so a state reset can't swallow them.
- **Dumb composables.** A stateful `XRoute` reads the ViewModel and passes state + lambdas to a stateless
  `XScreen`. That split is what makes the screenshot tests cheap: every screen state is just a fixture.
- **DI with Koin**, constructor injection only. `kotlin.time.Clock` is injected everywhere, so "now" is a test
  input (the 12-hour rule, past classes and reminder times are all clock-driven).
- **Type-safe navigation** (`@Serializable` routes). Screens take callbacks, never a `NavController`. Session
  routing is a pure function of `SessionState` (`Unknown` → splash, `LoggedOut` → login, `LoggedIn` → main) and
  is unit-tested on its own.

### Data management

- **Server is the source of truth.** There is no local database: the API is small, the week is the only data
  set, and every screen refetches on resume and on pull-to-refresh, so booking changes made on Class Details show
  up on Home and the Timetable when you go back. A local DB is the first thing I'd add for offline support
  (see §6).
- **No class-by-id endpoint.** Class Details finds its class by id in the club's current timetable. After a
  booking it shows the `classInstance` from the response; when there is none (a retried 409) or after a cancel,
  it refetches without a spinner. A newer write cancels any refetch still in flight, so an older response can't
  overwrite newer state.
- **Tokens** live in one encrypted blob (access + refresh + expiry + user), written atomically before the new
  pair is used. Android: Tink AES-256-GCM with the keyset wrapped by an Android Keystore key. iOS: Keychain,
  `AfterFirstUnlockThisDeviceOnly`.
- **Reminders** are device-local only (WorkManager + notification on Android, `UNUserNotificationCenter` on iOS),
  persisted with Multiplatform-Settings so cancelling a booking can remove its reminder.

### Resilience design

The mock adds deliberate friction (2-API.md §6): 15 % random `500`s, 0.5–3.5 s latency on every protected call,
a rate limit (a 60-request burst that refills at only ~1 request per second), 300-second access tokens with rotating refresh tokens, and one session per
user. This is where most of the depth went.

| Concern | What the client does | Where |
|---|---|---|
| **Auth** | My own small `BearerAuth` Ktor plugin (one ~50-line file) instead of Ktor's `Auth { bearer }`: Ktor caches `loadTokens`, so it can't refresh proactively from a clock, and login/logout would need outside `clearToken()` calls | `core/network/BearerAuth.kt` |
| Proactive refresh | Refresh when the access token is within **15 s** of its locally tracked expiry (the API's `401` can't tell expired from invalid) | `AuthSession.DEFAULT_REFRESH_MARGIN` |
| Reactive refresh | On a `401`, refresh once and replay the request | `BearerAuth`, `AuthSession` |
| **Single-flight** | One `Mutex` serialises every refresh. A caller whose failed token is no longer current just takes the new one, so **5 concurrent 401s cause exactly 1 `/auth/refresh`** (tested) | `AuthSession` |
| Rotation / revocation | A rejected refresh (rotated, revoked by a login elsewhere, expired) clears the store and routes to login with "Your session expired". A transient refresh failure (5xx, network) keeps the session | `AuthSession`, `SessionRouting` |
| No refresh recursion | Two clients: `PublicHttpClient` for `/auth/*`, `AuthorizedHttpClient` for the rest | `NetworkModule` |
| **Retries** | `429`, `500`, `502`, `503`, `504` and IO errors (incl. timeouts): up to 3 retries, `500 ms × 2^(n-1)` capped at 8 s, plus 0–250 ms jitter, **never shorter than `Retry-After`** | `RetryPolicy`, `HttpClientFactory` |
| **Timeouts** | 15 s request/socket timeout per attempt, 10 s connect (chaos latency tops out at 3.5 s) | `HttpClientSettings` |
| **Idempotent booking** | The booking `POST` is retried on purpose. Each retry is stamped; a `409 AlreadyBooked`/`AlreadyWaitlisted` **on a retried attempt** means the first attempt landed and its response was lost, so it counts as success and the screen refetches. A 409 on the first attempt stays an error | `BookingRepositoryImpl` |
| Double submit | Buttons ignore taps while a request is in flight (login, book, cancel) | ViewModels |
| **Lenient parsing** | `ignoreUnknownKeys`, `explicitNulls = false`, `coerceInputValues`. A `TypeDiscriminatedSerializer` turns an unknown or missing `type`, or a known type with bad fields, into `Unknown(raw)`, and `LenientListSerializer` drops just the bad element, so one broken tile or class never fails a whole response. Enums stay strings in DTOs and map to `UNKNOWN`; dates stay strings and a bad one drops only that item | `LenientSerializers.kt`, `NetworkJson.kt` |
| Errors | One `ApiError` model, mapped from the machine-readable `error` field (never `message`) to a sealed `DomainError`, falling back to the status code for empty bodies (unknown route `404`, `415`) | `ErrorMapping.kt` |
| **Venue-local time** | `VenueDateTime` keeps the local time **and** offset exactly as sent (`06:00+02:00` reads 06:00 on any device); `.instant` is for comparisons only. Never converted to the device zone | `core/domain/VenueDateTime.kt` |
| Tracing | A UUID `X-Request-ID` per logical call, kept across retries, logged with errors. Logging is Kermit at `INFO`, with no headers or bodies (tokens never reach the log) | `RequestId.kt` |

---

## 3. Highlights (things I think are cool)

- **Idempotent booking from a lost response.** Retrying a non-idempotent `POST` is usually avoided. Here the API
  gives enough signal (`409 AlreadyBooked` only ever means "you already have it") to retry safely and treat that
  409 as success, but only when it follows a retry. A first-attempt 409 is still shown as an error.
- **Single-flight refresh that's proven, not assumed.** A test fires 5 parallel requests that all get `401` and
  asserts exactly one `/auth/refresh` call, plus the "my token was already replaced" shortcut.
- **A manifest decoder that cannot throw.** Unknown block types, a missing `type`, a non-object element, a known
  block with a missing field and a bad date all degrade to "skip that one thing". The always-present
  `experimental` block (a trap for strict decoders) is just another `Unknown`.
- **Time is an input.** An injected `Clock` everywhere means the 12-hour cancel warning, past classes and
  reminder lead times are tested at exact boundaries, and a class that starts while its screen is open stops
  being bookable without a reload.
- **Client-side guards the server doesn't enforce.** The API accepts bookings outside the timetable week and
  cancelling past bookings; the client never sends either.
- **Headless screenshot tests for every screen and state, made deterministic.** Roborazzi on Robolectric renders
  the stateless screens from real-response fixtures and a fixed clock, so CI diffs 59 committed baselines for
  both test users without an emulator. When they flaked under load I traced it to Robolectric's async capture
  on API 37 and fixed the cause. Then I proved it 10 of 10 under CPU stress, and the fix flushed out a baseline
  that had been recorded blank (§5).
- **Resilience you can watch.** The chaos GIF in §0 runs a full book-and-cancel journey with 30 % injected
  `500`s. The server log shows a cancel that failed twice and succeeded on the third attempt, all under one
  `X-Request-ID`, invisible to the user.
- **Secrets stay out of logs.** `LoginUiState.toString()` redacts the password, the
  password is never stored, and the HTTP logger never prints headers or bodies.

---

## 4. API observations for the team

What I'd raise on day one. Full detail and evidence in [2-API.md](2-API.md) (§5 quirks, §7 spec vs reality).

| # | Observation | How the client handles it |
|---|---|---|
| 1 | **The OpenAPI spec doesn't define the manifest block schemas.** The discriminator points at missing `#/components/schemas/greeting` etc.; `ActionRef` and `TileItem` aren't in the spec at all; `TimetableDay.classes` is typed `kotlin.collections.ArrayList` | Shapes were documented from live responses (2-API.md §4) and modelled as sealed classes with an `Unknown` fallback |
| 2 | **`experimental` block is always present** with an arbitrary payload | Decoded to `Unknown` and dropped; never fails the screen |
| 3 | **Bookings outside the current week succeed** (`201`), although the timetable rejects that date with `DateOutOfRange` | The client only books classes it got from the current week's timetable |
| 4 | **Cancelling a past booking succeeds** (`204`), and the **12-hour cancellation rule isn't enforced** | The client re-checks "has it started?" on confirm and on retry and never sends it; the 12 h cost warning is client-side |
| 5 | **One session per user.** A new login revokes the previous refresh token, so two devices logged in as the same user log each other out at the next refresh | A rejected refresh ends the session cleanly with "Your session expired, please sign in again" |
| 6 | **`401` doesn't distinguish expired from invalid**, and there's no access-token revocation or logout endpoint | Expiry is tracked locally from `expiresIn`; logout is local only (an old access token stays valid until `exp`) |
| 7 | **Classes within a day are not sorted** by start time (17:00 can come before 12:00) | Sorted client-side in the mapper |
| 8 | The timetable only serves the **current week**; `?date=` only moves `selectedDate` | No week navigation; day chips come from `days[].date` |
| 9 | **Chaos is on by default** (15 % `500`s, 100 % of protected calls delayed 0.5–3.5 s) and the spec lists `500` without saying so | Retries with backoff + jitter, 15 s timeouts, visible loading and retry states |
| 10 | **Rate limit**: a 60-token bucket shared across all routes that refills at **~1 token per second**, not 60/s. `429` says `Retry-After: 1`, but after 1 s only about one request gets through | Retried with exponential backoff and jitter, never sooner than `Retry-After`; the login screen shows the wait. Back-to-back on-device test runs hit it at 2–3 requests/s and every `429` was absorbed. The docs should state the refill rate, or `Retry-After` should reflect it |
| 11 | **`X-Request-ID` is emitted twice** on every response | The client generates and sends its own id, and logs that id with errors; a support ticket can quote it without anyone reading response headers |
| 12 | **CORS reflects any `Origin` with credentials allowed**, and the server binds `0.0.0.0` by default | Not a mobile-client issue, but worth fixing before anything like this leaves a dev box; I run it with `-host=127.0.0.1` |
| 13 | Unknown routes return `404` with an **empty body**; missing `Content-Type` returns an empty `415` | Error mapping falls back to the status when there's no `ApiError` body |
| 14 | `ApiError.code` is only ever `"VALIDATION"`; the `error` field is the useful discriminator | Mapping keys on `error`, never `message` |
| 15 | The carousel can contain **past** classes; `imageRef` is a **key** not a URL; the second user's goal tile has only `id` and `title` | Past tiles are greyed; keys map to bundled vector icons with a placeholder; every optional field is optional |
| 16 | A `202` (waitlisted) uses the same body as `201`, so the class can fill between viewing and booking | Distinguished by status/`status`; "Book" that lands on the waitlist says "The class just filled up…" |
| 17 | Usernames are **case-sensitive** | Trimmed but never lowercased |
| 18 | Small doc drift: `/openapi.json` is a `302` to `/swagger/documentation.yaml` (which serves JSON); a mismatched quote in the readme's credentials; the readme mentions `start.bat`/`start.sh`, not in the macOS package | Documented only |

---

## 5. Testing strategy

The brief says "some tests on the parts you care most about". The parts I care most about are the network layer
and the state machines, so that's where the unit tests are densest. Every screen state also has a pixel-exact
screenshot, and real journeys run on a device against the live API.

### The pyramid

```
                    ▲  slow, real device, real API          14 on-device journeys (e2eCheck)
                   ╱ ╲
                  ╱   ╲   Chaos QA (manual, recorded)       30 % 500s + latency, offline → retry
                 ╱─────╲
                ╱       ╲  Screenshots (Roborazzi)          59 pixel-exact baselines, both users, every state
               ╱─────────╲
              ╱           ╲ Compose UI behaviour            27 tests on Robolectric, JVM only
             ╱─────────────╲
            ╱               ╲ Unit (commonTest)             192 tests: network, auth, parsing, ViewModels
           ╱─────────────────╲
                    ▼  fast, headless, every commit (ciCheck: 278 shared + 1 app test, ~30 s warm)
```

📊 Counted from `@Test` annotations and committed PNGs on `main`:

| Layer | Tool | Tests | What it covers |
|---|---|---|---|
| Unit (`commonTest`) | `kotlin.test`, coroutines-test, Turbine, Ktor `MockEngine`, koin-test | 192 | Manifest parsing (unknown and broken blocks); auth (refresh, single-flight, rotation, restore); retry, backoff and `Retry-After`; error mapping for every observed `error`; booking 409-after-retry; timetable sorting; the 12-hour boundary; reminder scheduling; every ViewModel's state transitions (Class Details alone has 37) |
| Compose UI behaviour (`androidHostTest`) | `createComposeRule` + `KoinIsolationRule` on Robolectric | 27 | Buttons enabling and disabling; IME submit; a failed pull-to-refresh snackbar; the login error announced to screen readers; the shipped day and month names; a loading skeleton read as one "loading" item; navigation callbacks (including Home "View all" → Classes for that club); session routing (expired → login, sign out); the booking flow on a two-screen nav graph; cancel dialogs |
| Screenshots (`androidHostTest`) | Roborazzi on Robolectric, `ScreenshotTest` base | 59 baselines | Every screen in its loading (skeleton, plus one frame mid-shimmer), content, empty and error states, for both test users where the data differs, plus dialogs and banners |
| Live smoke (opt-in) | real HTTP against the mock | 1 | Login, `/me`, manifest, timetable sorting and refresh |
| On-device end to end | androidx.test + Compose UI test on an emulator, `./gradlew e2eCheck` | 14 | The real `MainActivity`, Koin graph, Ktor client and Keystore token store against the live mock. F1: wrong password, login, session restored after restart, sign out. F2: both users' homes, View all. F5: week, day filter, past classes disabled. F3: book → confirm → "Booked" on the timetable → cancel; the 12-hour warning (skipped when no class starts within 12 h); waitlist join → leave. F4: reminder set, then removed by cancelling. Every booking is cancelled in cleanup, a failing test saves a device screenshot, and the robots dismiss snackbars before tapping ([E2E.md](E2E.md)) |
| Chaos QA | the mock's own fault injection, recorded | 2 runs | A full journey at 30 % `500`s and 0.5–3.5 s latency; API down → error → Try again (see §0) |
| Android app | JUnit | 1 | `BuildConfig` base URL |

**Visual checks without a device (the Playwright question).** Playwright drives browsers, so it can't drive a
native Compose app. The native equivalents are:

- **Roborazzi on Robolectric:** pixel-exact visual regression on the JVM, no emulator, on every commit.
- **Instrumented Compose UI tests:** on-device journeys, the closest thing to Playwright, saving a device
  screenshot when a test fails.
- **Maestro flows** in [`.maestro/`](../.maestro): optional YAML end-to-end flows, if the Maestro CLI is installed.

Screenshot tests render the stateless `XScreen` with fixture state (real API responses with the dates shifted to
a fixed week) and a `FixedClock`. Baselines are committed in `shared/src/androidHostTest/screenshots/`.
`verifyRoborazziAndroidHostTest` fails on any pixel diff and writes a reference / diff / new comparison image,
which CI uploads.

**Making screenshots deterministic (a story worth telling).** Under load, screenshot tests sometimes captured a
blank frame. Here is how it was solved:

- **Root cause.** `compileSdk` 37 made Robolectric run the tests on API 37. From that API it always uses real
  draw traversals, and Roborazzi's `PixelCopy` reads whatever frame HWUI's *asynchronous* render thread last
  queued. On a busy machine that is still the empty window background (`#FAFAFA`).
- **Fixes that didn't work:**
  - a software render mode (ignored on API 37)
  - a frame-commit callback (never fires under Robolectric)
  - a render-thread fence (it cut blank frames from about 50 % to 1 in 9, but not to zero)
- **The fix** ([#10](https://github.com/bilo-io/virgin-active/pull/10)):
  - host tests run on API 36, where capture is synchronous, while the app still compiles against 37
  - a shared `ScreenshotTest` base turns ripples off and isolates Koin per test
  - a written rule: never use thresholds or retries; a diff that comes and goes is a determinism bug
- **Proof.** 10 consecutive runs with `--rerun-tasks --no-build-cache`, 3 of them under four CPU stressors:
  10 of 10 green, 181 of 181 tests each time.
- **What the fix flushed out.** It exposed two latent bugs, both fixed:
  - one committed baseline (Home · loading) *was itself a blank frame*, recorded under the old bug
  - a dialog screenshot drifted by 2 pixels until it ran on a fixed clock

  The build cache had been hiding all of this: it replays a green test task, so a plain rerun proves nothing.

**What isn't automated:**

- **The iOS Keychain store.** There's no simulator on this machine. The Android Keystore store *is* exercised by
  the on-device journeys; host tests use an in-memory store behind the same interface.
- **Notification delivery and the calendar app.** The e2e tests check the reminder state and the scheduled work,
  and I checked the notification itself and the calendar insert by hand on the emulator.
- **The system permission dialog.** Denied, rationale, permanently denied and the Settings round trip are
  unit-tested in the ViewModel. The real dialog and Settings page were checked by hand on the emulator (GIF in §0);
  that check found a stale "notifications are off" message after returning from Settings, now fixed.
- **A true cold start.** An instrumented test can't kill its own process, so "restart" rebuilds the Koin graph
  and the activity instead.

---

## 6. Trade-offs, known gaps and what I'd do next

### Trade-offs I made on purpose

| Choice | Why | Cost |
|---|---|---|
| One `shared` module, packaged by feature | Fast to build and navigate at this size | Feature boundaries are conventions, not compiler-enforced |
| No local database | The API is small and current-week only; refetch on resume is simple and always correct | No offline mode, a loading skeleton on cold start |
| Plain ViewModel + `StateFlow`, no MVI framework | The pattern is small enough to read in one file | Each ViewModel repeats a little boilerplate |
| Own `BearerAuth` instead of Ktor `Auth` | Proactive refresh from a clock and clean login/logout | A small plugin I own and test |
| Compose Multiplatform for iOS too | Depth over duplicated UI | iOS UI isn't native SwiftUI and isn't verified yet |
| Generic vector icons for `imageRef` keys | No Virgin Active assets or branding in a public-ish repo | Less faithful to the mock-up |

### Known gaps (collected from the PRs)

| Area | Gap |
|---|---|
| iOS | Never linked or run (no Xcode on the build machine). Foreground notifications need a `UNUserNotificationCenterDelegate`, not added |
| CI | GitHub Actions fails with `startup_failure` on every private repo on this account (an account/billing block, not the workflow: `actionlint` passes). The workflow is ready; every PR was merged on a local `./gradlew ciCheck` gate instead |
| Timetable | The club name shows only for the home club (the API has no club lookup) |
| Booking | The waitlist position is known only right after joining; reopening the class shows the waitlist count, because the timetable doesn't carry the position |
| Home | Only a pull-to-refresh failure is reported; a failed refresh on returning to the screen keeps the stale tiles quietly. `now` isn't re-evaluated while the screen stays open, so a tile that starts meanwhile greys out only on the next refresh |
| Login | No screenshot of the top bar / sign-out menu; disabled fields drop focus; duplicated auth test fakes; `AuthRepositoryImpl.login` can throw if the secure-storage write fails |
| Dates | Names come from string resources, but the order of day and month is still English. A real locale pass would use per-locale patterns |
| Tests | Screenshot tests run on API 36 while the app compiles against 37: the price of a synchronous capture (see §5). Revisit when Robolectric's API 37 capture path is synchronous |
| Tokens | A failed secure-storage write after a refresh is logged, not surfaced (next launch: "session expired") |

### What I'd add next, in order

1. **Run iOS end to end** in Xcode, add the notification delegate, and turn the iOS CI job on.
2. **Turn on CI** once the account block is lifted; the workflow already verifies screenshots and uploads diffs.
3. **End-to-end in CI** on an emulator with the mock (`e2eCheck`, with `android-emulator-runner`), run once
   with chaos off and once with chaos on.
4. **Offline-first cache** (SQLDelight): show the last timetable and home instantly, sync in the background, queue
   bookings made offline with the same idempotent-retry rule.
5. **Multi-module** split (`core:network`, `core:ui`, one module per feature) with convention plugins, once more
   than one team works on it.
6. **Observability**: send `X-Request-ID` + error to crash reporting / analytics so a support ticket can be
   matched to a server log line.
7. **Localisation and accessibility pass** (date formats, live regions, focus order), then dark mode.
8. Ask the API team for: a class-by-id endpoint, waitlist position on the timetable, server-side enforcement of
   the week and past-class rules, a logout/revoke endpoint, and a fixed OpenAPI document.

---

## 7. Process

The brief rewards depth, and an unfamiliar API with injected failures is where client bugs hide. So I started by
understanding the package and the API before any code, then wrote one spec that every agent built
against, and kept my own time for decisions and review rather than typing.

1. **Security scan first.** The package was an unsigned launcher, a bundled JRE and a 42 MB JAR, and the readme
   says to bypass Gatekeeper. Before running anything I checked it for malware and for prompt injection aimed at
   AI tools: verified the JRE signature, disassembled the server's own classes, diffed the libraries against
   Maven Central. Safe; bind to `127.0.0.1`. → [1-SECURITY-SCAN.md](1-SECURITY-SCAN.md)
2. **Probe the API before writing client code.** Every endpoint as both users, every documented error and the
   edge cases, chaos defaults read from the bytecode, and a Postman collection that runs end to end.
   → [2-API.md](2-API.md), [`postman/`](../postman)
3. **Write the spec.** Acceptance criteria per feature with the quirks each must survive, the stack and the
   test plan, decided before any code. → [3-ASSIGNMENT.md](3-ASSIGNMENT.md)
4. **Build with a parallel agent fleet.** A scaffold PR (#1) and a core data-layer PR (#3) first, then one PR per
   feature built in parallel in separate git worktrees: reminder (#4), timetable (#5), login (#6), home (#7) and
   booking (#8). Every PR opened as a draft, got a `code-review` self-review whose findings were fixed, and was
   merged only after a local `./gradlew ciCheck` gate (CI was blocked). A dedicated task (T8, #10) chased the
   screenshot-test flakiness that appeared under load down to its root cause instead of loosening thresholds.
5. **Prove it on a device**: on-device end-to-end journeys against the live mock, a recorded chaos-on QA pass
   (30 % injected `500`s) and an API-down recovery, and the screenshots and GIFs in §0.
6. **Write-up**: this document.

---

## 8. AI usage

- **Where I used it.** Substantively, throughout, with Claude Code. I used it for the security scan of the
  package, for probing the API and drafting [2-API.md](2-API.md), and for turning the brief into the spec. For
  the build I ran it as an orchestrated fleet: one agent per task in its own worktree and branch, each opening a
  PR, running a `code-review` self-review and fixing the findings, with me (and an orchestrating agent) reviewing
  and merging. I made the architecture and stack decisions in [3-ASSIGNMENT.md §6](3-ASSIGNMENT.md#6-decisions)
  up front and the agents built against them.
- **What I accepted vs rejected, and why.**
  - Accepted: the layered structure, the resilience design and most feature code, **after** a self-review pass on
    each PR and a green local gate. The reviews caught real bugs before merge, e.g. a stale refetch overwriting a
    newer booking, a cancel that could still be sent for a class that had started, a login form re-enabling
    during its exit transition, and a permission request that could hang forever.
  - Rejected or overrode: Ktor's built-in bearer `Auth` (couldn't refresh proactively) in favour of a small
    plugin; `EncryptedSharedPreferences` (deprecated) in favour of Tink + Keystore; detekt 2.0 (alpha); an
    automated "Configure Renovate" PR I closed. Merging needed my go-ahead: worker agents opened drafts, and
    a PR was readied and merged only after its self-review findings were fixed and the local gate was green.
- **Concrete places I changed or threw away what it produced.**
  - An agent made a flaky screenshot pass by adding a 0.1 % `changeThreshold`. I rejected that, had the cause
    found (Robolectric's asynchronous capture on API 37, §5), and made "no thresholds" a written rule. The real fix
    then showed that another agent had committed a *blank* Home loading baseline.
  - The rate limit in [2-API.md](2-API.md) was first written from the vendor readme as 60 requests per second. When
    the on-device tests hit `429`s at 2–3 per second, I had it measured instead of retried around: a 60-request
    burst refilling at about one per second. The docs were corrected.
  - The end-to-end agent probed the API with `curl` logins while I was recording on the same emulator, which
    revoked the app's session (a login revokes that user's previous refresh token). I stopped it. Its tests now
    undo bookings through the UI and log in directly only to clean up after a failed test, when the revoked
    session no longer matters.
  - The reminder journey started failing on some runs and passing on others, depending on the time of day. It was
    first written off as a flake. I had it root-caused instead. The failure screenshot showed the "You're booked
    in!" snackbar covering **Confirm reminder**: for a class within 12 hours, the warning banner pushes the button
    down under the snackbar, so the test's tap hit the snackbar. A larger system font reproduced it at any hour.
    The test robot now dismisses snackbars before tapping, proven to fail before and pass after (#16).
- **What I'd do differently with more time.** Give the fleet a shared test-isolation harness from day one: the
  screenshot flakiness came from parallel agents each adding Koin test setups that leaked between tests, and it
  only showed up when several Gradle builds ran at once. I'd also verify on iOS before parallelising, and keep
  fewer agents running at once so the local gate stays representative of CI.

---

## 9. Time spent

**About 6 hours of my own active time**: steering the agents, reviewing the code and the PRs, and checking the app.
The timeline below is wall-clock and is longer, because agents ran builds and tests in between.

Timeline (SAST), from the build log:

| When | What |
|---|---|
| Sat 28 Nov ~09:30 | Start: security scan, API probing, spec (docs committed by ~09:57) |
| ~09:45 | Repo created; scaffold task (#1) started |
| ~10:50 | #1 scaffold merged |
| ~12:12 | #3 core data layer merged; feature tasks fan out in parallel |
| ~12:42 | #4 reminder and #5 timetable merged |
| ~12:58 | #6 login merged |
| ~13:10 | #8 booking reviewed; #7 home reviewed; both wait on the screenshot-flakiness fix (T8) |
| ~13:12 | Write-up and Maestro flows started |
| Thu 3 Dec | Screenshot determinism fix (#10) proven 10/10 and merged; #7 home and #8 booking merged on top; on-device end-to-end tests; chaos-on QA; screenshots and GIFs |
| Fri 4 Dec | Polish pass (#12, #13): dates from resources, Home/Login/Reminder edge cases, fresh-clone check. Shimmer loading skeletons and re-recorded GIFs (#15); the time-of-day reminder e2e failure root-caused and fixed (#16), then 14 of 14 on-device journeys passed with none skipped; submitted |

The brief suggests 3–4 hours. The engineering manager confirmed that's a guideline, so I gave myself a window
of Sat 28 Nov 09:30 → Mon 30 Nov 09:30 SAST and say here what I actually spent. The Thu 3 Dec work (the
screenshot fix, the last two merges, on-device tests, QA and the visual tour) came after that window, as extra polish.
