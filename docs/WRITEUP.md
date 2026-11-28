# Write-up · Virgin Active KMP client

<!-- TODO(owner): a two- or three-sentence personal intro: who you are, what you set out to show with this submission. -->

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
<!-- TODO(owner): update if you get the iOS build running in Xcode before submitting. -->

### Tests

Everything runs headless from Gradle: no emulator or simulator.

| Command | What it does |
|---|---|
| `./gradlew ciCheck` | What CI runs: Spotless, detekt, all unit + UI tests, Roborazzi verify, debug APK |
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
a 60-requests-per-second rate limit, 300-second access tokens with rotating refresh tokens, and one session per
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

<!-- TODO(owner): reorder or trim to the ones you'd actually want to talk about in the interview. -->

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
- **Headless screenshot tests for every screen and state.** Roborazzi on Robolectric renders the stateless
  screens from real-response fixtures and a fixed clock, so there are 57 committed baselines for both test users
  that CI diffs without an emulator.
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
| 10 | **Rate limit**: 60-token bucket shared across all routes; `429` with `Retry-After: 1` | Retried, never sooner than `Retry-After`; the login screen shows the wait |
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

<!-- TODO(owner): refresh this table after #7, #8 and the screenshot-stability fix (T8) merge; phase 2 re-counts. -->

The brief says "some tests on the parts you care most about". The parts I care most about are the network layer
and the state machines, so that's where the unit tests are densest; every screen also has screenshot tests.

📊 Counted from the source (`@Test` annotations and committed PNGs) on `main` + #7 (Home) + #8 (Booking):

| Layer | Tool | Tests | What it covers |
|---|---|---|---|
| Unit (`commonTest`) | `kotlin.test`, coroutines-test, Turbine, Ktor `MockEngine`, koin-test | 183 | Manifest parsing (unknown/broken blocks), auth: refresh, single-flight, rotation, restore; retry/backoff/`Retry-After`; error mapping for every observed `error`; booking 409-after-retry; timetable sorting; 12-hour boundary; reminder scheduling; every ViewModel's state transitions (Class Details alone has 37) |
| Compose UI behaviour (`androidHostTest`) | `createComposeRule` on Robolectric | 24 | Buttons enable/disable, IME submit, navigation callbacks (incl. Home "View all" → Classes for that club), session routing (expired → login, sign out), cancel dialogs |
| Screenshots (`androidHostTest`) | Roborazzi on Robolectric | 57 baselines | Every screen in loading / content / empty / error states, for both test users where data differs, plus dialogs and banners |
| Live smoke (opt-in) | real HTTP | 1 | Login, `/me`, manifest, timetable sorting and refresh against the running mock |
| Android app | JUnit | 1 | `BuildConfig` base URL |
| End to end | Maestro | 4 flows | Login, book → reminder → cancel, waitlist (best effort), logout, with screenshots (`.maestro/`) |

**How screenshots are verified headlessly.** Screenshot tests render the stateless `XScreen` inside
`VActiveTheme` with fixture state (real API responses with dates shifted to a fixed week) and a `FixedClock`,
on Robolectric with native graphics and Pixel 7 qualifiers. Baselines are committed in
`shared/src/androidHostTest/screenshots/`; `verifyRoborazziAndroidHostTest` fails on any pixel diff and writes the
comparison images, which CI uploads as an artifact.

**What isn't automated:** the Android Keystore and iOS Keychain stores (no Keystore on Robolectric, no simulator
here; every test uses an in-memory store behind the same interface), and the real notification/calendar
integrations, which I checked by hand on the emulator.

---

## 6. Trade-offs, known gaps and what I'd do next

### Trade-offs I made on purpose

| Choice | Why | Cost |
|---|---|---|
| One `shared` module, packaged by feature | Fast to build and navigate at this size | Feature boundaries are conventions, not compiler-enforced |
| No local database | The API is small and current-week only; refetch on resume is simple and always correct | No offline mode, a spinner on cold start |
| Plain ViewModel + `StateFlow`, no MVI framework | The pattern is small enough to read in one file | Each ViewModel repeats a little boilerplate |
| Own `BearerAuth` instead of Ktor `Auth` | Proactive refresh from a clock and clean login/logout | A small plugin I own and test |
| Compose Multiplatform for iOS too | Depth over duplicated UI | iOS UI isn't native SwiftUI and isn't verified yet |
| Generic vector icons for `imageRef` keys | No Virgin Active assets or branding in a public-ish repo | Less faithful to the mock-up |

### Known gaps (collected from the PRs)

| Area | Gap |
|---|---|
| iOS | Never linked or run (no Xcode on the build machine). Foreground notifications need a `UNUserNotificationCenterDelegate`, not added |
| CI | GitHub Actions fails with `startup_failure` on every private repo on this account (an account/billing block, not the workflow: `actionlint` passes). The workflow is ready; every PR was merged on a local `./gradlew ciCheck` gate instead |
| Timetable | The club name shows only for the home club (the API has no club lookup). Weekday/month names are hard-coded English |
| Booking | The waitlist position is known only right after joining; reopening the class shows the waitlist count, because the timetable doesn't carry the position |
| Home | A failed silent refresh keeps stale content without a snackbar; `now` isn't re-evaluated while the screen stays open; "Try again" shows on a session-expired error; day/month literals in `HomeFormat` |
| Login | No screenshot of the top bar / sign-out menu; the "session expired" banner reappears after editing a field; disabled fields drop focus; the error banner isn't a live region; duplicated auth test fakes; `AuthRepositoryImpl.login` can throw if the secure-storage write fails |
| Reminder | Two "expression unused" compiler warnings in `ReminderActions.kt` |
| Tests | Screenshot tests sometimes captured a blank frame on a heavily loaded machine, and `FakeKoin` leaked a Koin context across tests in one fork. <!-- TODO(owner): replace with the T8 outcome once it merges. --> |
| Tokens | A failed secure-storage write after a refresh is logged, not surfaced (next launch: "session expired") |

### What I'd add next, in order

1. **Run iOS end to end** in Xcode, add the notification delegate, and turn the iOS CI job on.
2. **Turn on CI** once the account block is lifted; the workflow already verifies screenshots and uploads diffs.
3. **Maestro in CI** on an emulator with the mock (flows are in `.maestro/`), run with chaos on.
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

<!-- TODO(owner): add your own framing: why you worked this way. -->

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
   merged only after a local `./gradlew ciCheck` gate (CI was blocked). A dedicated task (T8) chased the
   screenshot-test flakiness that appeared under load.
5. **Write-up and end-to-end QA**: this document and the Maestro flows, then a QA pass with chaos on.

---

## 8. AI usage

<!-- TODO(owner): this is a draft from the build log. Rewrite in your own words; keep it to three bullets if you prefer the brief's format. -->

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
    automated "Configure Renovate" PR I closed. Merging was gated on a human decision: agents could open drafts
    but not mark them ready.
  - <!-- TODO(owner): add one or two concrete places where you changed or threw away what the AI produced. -->
- **What I'd do differently with more time.** Give the fleet a shared test-isolation harness from day one: the
  screenshot flakiness came from parallel agents each adding Koin test setups that leaked between tests, and it
  only showed up when several Gradle builds ran at once. I'd also verify on iOS before parallelising, and keep
  fewer agents running at once so the local gate stays representative of CI.

---

## 9. Time spent

<!-- TODO(owner): state the real total time spent (the brief asks for it), and split it if you like: research/spec vs build vs write-up. -->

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
| <!-- TODO(owner) --> | #7, #8, T8 merged; chaos-on QA; submission |

The brief suggests 3–4 hours. The engineering manager confirmed that's a guideline, so I gave myself a window
of Sat 28 Nov 09:30 → Mon 30 Nov 09:30 SAST and say here what I actually spent.
