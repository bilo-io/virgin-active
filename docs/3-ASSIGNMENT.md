# 3 · Assignment specification

The brief, turned into testable requirements. Sources: the package `readme.md`, the assessment email, `example_screens.jpeg`, and the API's observed behaviour in [2-API.md](2-API.md).

## 1. The brief in one table

| | |
|---|---|
| **Build** | A client app in **Kotlin Multiplatform**, Android + iOS, against the mock API |
| **Shared code** | Networking, data and business logic in shared Kotlin |
| **UI** | **Compose Multiplatform** (decided, see §6) |
| **Reviewed on** | **Android**: it must build and run. iOS should build too; if it can't, say why in the write-up |
| **Time** | The brief suggests ~3–4 h. The engineering manager confirmed this is a **guideline**, set out of respect for candidates' personal time. **Decision: a 48-hour window**, Sat 28 Nov 09:30 → Mon 30 Nov 09:30 SAST (see §6) |
| **Emphasis** | **Technical depth over breadth.** Production-grade code, "don't take shortcuts", built for a "scaled enterprise application" |
| **Scope decision** | **All five features at equal depth** (F1–F5) |
| **Submit** | A git repo (zipped or a public link) + a write-up, "by whatever means you prefer" |
| **Deadline** | Not set by Virgin Active. **Self-set target: a submittable version by Monday 30 Nov 2026, 09:30 SAST** |

## 2. Feature requirements

Each feature has acceptance criteria (AC) and the API behaviour that affects it (⚠️ = a trap found in [2-API.md](2-API.md)).

### F1 · Login

| AC | Requirement |
|---|---|
| F1.1 | Username + password form; Sign In is disabled while a request is in flight |
| F1.2 | On success, store the access and refresh tokens securely and track access expiry from `expiresIn` |
| F1.3 | Clear errors: wrong credentials (401 `InvalidCredentials`), empty fields (validate client-side, and handle 400 `ValidationFailed`), network or server failure, 429 |
| F1.4 | Session restore: on relaunch with a valid refresh token, skip the login screen |
| F1.5 | Logout clears the tokens |

- ⚠️ Usernames are case-sensitive. Trim whitespace, but don't lowercase.
- ⚠️ Access tokens last **300 s**. Refresh proactively before expiry, and once on a 401, behind a single-flight lock so parallel calls don't refresh twice.
- ⚠️ Refresh rotates the token, and **a new login revokes the previous refresh token**. A failed refresh means logging out to the login screen.
- ⚠️ A 401 doesn't say whether the token was expired or invalid, so track expiry locally.

### F2 · Home screen (server-driven)

| AC | Requirement |
|---|---|
| F2.1 | Render `/home/manifest` blocks **in server order**: greeting, hero, myClub, classCarousel, myRewards, myGoals, promotion |
| F2.2 | **Unknown block types are skipped** without failing (`experimental` is always present) |
| F2.3 | Optional fields (`subtitle`, `imageRef`, `badge`, `startsAt`, `actionRef`) are rendered when present and their absence handled gracefully |
| F2.4 | Carousel items with `actionRef.type = openClass` navigate to class details / booking (**the only navigation that must work**) |
| F2.5 | `viewAllAction` (`openTimetable`) opens the timetable |
| F2.6 | Other tiles (rewards, goals, promotion) render but are inactive |
| F2.7 | Loading, error-with-retry and pull-to-refresh states |
| F2.8 | Works for **both test users**: different blocks, order and data |

- ⚠️ The OpenAPI spec doesn't define the block schemas. Model them from [2-API.md §4](2-API.md#4-profile-and-home), using a sealed class with an `Unknown` fallback.
- ⚠️ `imageRef` is a **key**, not a URL. Map it to local assets, with a placeholder for unknown keys.
- ⚠️ The carousel can include **past** classes. Decide how to show them (e.g. greyed out, not bookable).
- ⚠️ Unknown `ActionRef` types should become a no-op, not a crash.

### F3 · Class booking

| AC | Requirement |
|---|---|
| F3.1 | Class details: title, trainer, type, date and time, availability, the user's booking status |
| F3.2 | Book: `POST …/bookings` → **201** shows a confirmation with the booking details |
| F3.3 | Full class: offer **"Join waitlist"** instead; **202** shows the waitlist confirmation with `waitlistPosition` |
| F3.4 | The booking is registered with the API, and home and timetable reflect the new state |
| F3.5 | Cancel a booking or leave a waitlist (`DELETE` → 204) |
| F3.6 | **Cancellation within 12 h of `startsAt` shows a warning** that the user may forfeit the cost. The API doesn't enforce this |
| F3.7 | Errors: 409 (already booked or waitlisted), 422 `ClassInPast`, 404, each with a clear message |

- ⚠️ A retried POST can return **409 `AlreadyBooked`**. Treat it as success and refetch.
- ⚠️ The server allows bookings outside the current week and cancelling past bookings. The client must guard against both.
- ⚠️ The details screen has no class-by-ID endpoint. It gets its data from the timetable (or the carousel item) and `BookingResponse.classInstance`.
- ⚠️ The class can fill up between viewing and booking: a 202 instead of a 201 must be handled.

### F4 · Set reminder / add to calendar

| AC | Requirement |
|---|---|
| F4.1 | On the booking confirmation screen, the user can **set a local reminder** and/or **add the class to their calendar** |
| F4.2 | Device-local only, no API calls |
| F4.3 | Permission request and denial handled (notifications, calendar) |
| F4.4 | Event uses `startsAt`/`endsAt` and the venue `timezone`, with title, trainer and club |

- Shared `expect`/`actual` interface. Android: `AlarmManager`/`WorkManager` + notification, or a Calendar intent. iOS: `UNUserNotificationCenter` / EventKit.
- ⚠️ Cancelling the booking should remove the reminder (state worth persisting locally).

### F5 · Timetable view

| AC | Requirement |
|---|---|
| F5.1 | All classes for **each day of the current week** with their status: available (spots left), full, booked, waitlisted |
| F5.2 | Day filter: All + Mon–Sun (as in the mock-up), defaulting to today |
| F5.3 | Book or join the waitlist from here, through the same flow as F3 |
| F5.4 | Past classes are shown as not bookable |
| F5.5 | Loading, error-with-retry and refresh states; it reflects booking changes made elsewhere |

- ⚠️ Classes within a day **aren't sorted by time**. Sort client-side.
- ⚠️ The API only serves the **current week**. No next/previous-week navigation is possible.
- ⚠️ `?date=` only changes `selectedDate`. The whole week always comes back.

## 3. Cross-cutting requirements

| Area | Requirement | Why |
|---|---|---|
| **Resilience** | Retry 500 and 429 with exponential backoff and jitter; honour `Retry-After`; cap the attempts | Chaos: ~15% 500s, rate limit (60-request burst, refilling at ~1 per second) |
| **Timeouts** | Request timeout ≥ 10 s; visible loading states | Chaos adds 0.5–3.5 s per protected call |
| **Idempotency** | POSTs treat 409 `AlreadyBooked`/`AlreadyWaitlisted` after a retry as success | Retries after a lost response |
| **Errors** | One `ApiError` model; map `error` (not `message`) to domain errors; tolerate empty bodies (404/415) | Consistent handling; unknown routes return an empty 404 |
| **Defensive parsing** | `ignoreUnknownKeys`, optional fields, unknown-enum and unknown-type fallbacks | Data shapes vary per user and over time |
| **Time** | Parse ISO-8601 **with offset** and display the venue's local time as-is; never convert to the device zone | Readme rule; Cape Town `+02:00` vs London `Z` |
| **Auth** | Bearer interceptor, proactive + reactive refresh, single-flight lock, logout on refresh failure | 300 s tokens, rotation, one session per user |
| **Tracing** | Send `X-Request-ID`; log it with errors | The server echoes it; it helps the write-up and support |
| **Architecture** | Layers (data → domain → presentation) in shared code; DI; testable view models | "Scaled enterprise application" |
| **Tests** | Focused tests where they matter most: manifest parsing (unknown blocks), the auth/refresh flow, booking state transitions, the 12 h rule | "Some tests on the parts you care most about" |
| **Config** | Base URL configurable. Android emulator → `10.0.2.2:8080`; iOS simulator → `localhost:8080`; allow cleartext HTTP for local only | The mock is HTTP-only on localhost |

## 4. How I read the unclear points

| # | Unclear point | Interpretation |
|---|---|---|
| 1 | "Feature-complete" vs "depth over breadth" | All five features are done at equal depth (the decision above). Polish goes into resilience and architecture rather than extra screens |
| 2 | "Each day of the given week" | The current week only, since that's all the API serves |
| 3 | "Other tiles can be inactive" | Rewards, goals and promotion render fully but do nothing on tap |
| 4 | "Realistic friction" | The chaos plugin, rate limit, spec gaps and data quirks; all handled and listed in the write-up |
| 5 | Design | Follow `example_screens.jpeg` for structure (two tabs: Home and Classes); styling is at my discretion |
| 6 | Run iOS? | Build it on a Mac; Android is the one that must run |
| 7 | Restarting the mock wipes state | Expected. The client re-syncs on launch and on pull-to-refresh |

## 5. Out of scope (described in the write-up instead)

- Pixel-perfect design, animations, dark mode beyond the defaults
- Weeks other than the current one (not supported by the API)
- Offline mode / persistent cache beyond the session
- Analytics, crash reporting, localisation
- Full test coverage

## 6. Decisions

| Decision | Choice | Reason |
|---|---|---|
| UI framework | Compose Multiplatform | One UI codebase for both platforms within the time budget, so effort goes into depth (data, resilience, state) rather than duplicated UI |
| Scope | All five features at equal depth | Owner's call |
| Time budget | 48 h: Sat 28 Nov 09:30 → Mon 30 Nov 09:30 SAST | The manager confirmed the 4 h is a guideline, and I choose to put in the extra work so the result shows more than the minimum. The write-up states the real time spent, and still separates "built" from "would add next" |

### Stack (accepted 2026-11-28)

The mainstream choice for each job: depth goes into resilience and correctness, not framework count. Exact versions are pinned to the latest stable releases at scaffold time.

| Concern | Choice |
|---|---|
| Build | Kotlin 2.x (K2), Gradle version catalog; one `shared` module with feature packages (`core`, `auth`, `home`, `timetable`, `booking`, `reminder`) + `androidApp` / `iosApp` |
| UI / navigation / state | Compose Multiplatform + Material 3 · JetBrains Navigation Compose (type-safe routes) · JetBrains lifecycle ViewModel + `StateFlow`, one-way data flow |
| DI | Koin |
| Network | Ktor client (OkHttp / Darwin) + `Auth` bearer (refresh on 401, single-flight) + proactive refresh · `HttpRequestRetry` (500/429, backoff + jitter, `Retry-After`) · `HttpTimeout` · `X-Request-ID` plugin |
| Data | kotlinx.serialization (sealed `ManifestBlock`/`ActionRef` + `Unknown` fallback, `ignoreUnknownKeys`) · kotlinx-datetime (venue-local, no conversion) · `AppResult`/`DomainError` from `ApiError.error` |
| Platform | `SecureTokenStore` expect/actual (Keychain / DataStore + Tink) · Multiplatform-Settings · reminders via `AlarmManager`/notifications + Calendar intent (Android), `UNUserNotificationCenter` + EventKit (iOS) · `imageRef` → bundled Compose Resources · Kermit logging |
| Quality | ktlint (Spotless) + detekt · GitHub Actions: lint, unit tests, UI/screenshot tests, Android build (see the test plan below) |
| Left out on purpose | Local DB (SQLDelight/Room), multi-module setup / custom Gradle build plugins, MVI frameworks, Paging. Each is listed as a write-up "next step" |

### Test plan (accepted 2026-11-28)

Every feature ships with **unit tests and visual tests**. All of them run **headless** from Gradle, with no emulator or simulator, both locally and in CI. Playwright doesn't apply because it only drives web browsers; **Roborazzi** is the Compose equivalent for screenshots.

| Layer | Tool | Runs | What it covers |
|---|---|---|---|
| Unit | `kotlin.test` + kotlinx-coroutines-test + **Turbine** + Ktor **`MockEngine`** | `./gradlew :shared:allTests` (JVM) | Parsing (unknown blocks and enums, optional fields), auth refresh / single-flight, retry and backoff on scripted 500/429, 409-as-success, 12-hour rule, timetable sorting, ViewModel state transitions |
| UI behaviour | Compose UI test (`runComposeUiTest` / `createComposeRule`) | JVM via Robolectric | Screens render each state (loading, content, error, empty), buttons enable and disable, navigation intents fire |
| Visual / screenshot | **Roborazzi** (Robolectric, headless) | `./gradlew recordRoborazziDebug` / `verifyRoborazziDebug` | A PNG per screen and state, for both test users' data, plus key components (each manifest block, class card, warning banner). Baselines committed; CI verifies and uploads the diffs as artifacts |
| End to end (optional) | **Maestro** flows against the live mock | Android emulator, local only | Login → home → book → confirm → cancel, with screenshots. Optional because it needs an emulator (T7) |

Rules:
- Every PR that touches UI records or updates its Roborazzi baselines and shows the new screenshots in the PR body.
- Screenshot tests use fixed fake data (fixtures based on the real API responses) and a fixed clock, so the images are deterministic.
- CI fails on a screenshot diff and uploads the comparison images.

## 7. Deliverables checklist

- [ ] Git repo with a clean history (zipped or a public link)
- [ ] Android builds and runs against `localhost:8080` (`10.0.2.2` from the emulator)
- [ ] iOS builds (or the write-up explains why not)
- [ ] F1–F5 meet the ACs in §2
- [ ] Unit, UI and Roborazzi screenshot tests per the test plan (§6), all green headless
- [ ] Write-up:
  - [ ] How to run the client locally (incl. starting the mock, the chaos flags)
  - [ ] Approach: architecture, Compose Multiplatform choice, data management, trade-offs, "cool things"
  - [ ] API observations for the team (from [2-API.md §7](2-API.md#7-spec-vs-reality) and §5 quirks)
  - [ ] What I'd add with more time
  - [ ] AI usage (optional): where, what was accepted or rejected, what I'd do differently
- [ ] Write-up states the actual time spent
