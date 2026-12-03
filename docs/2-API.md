# 2 · Virgin Active Mock API reference

Built from the served OpenAPI document **and** from live requests against the running mock (2026-11-28, server `Ktor/3.4.0`). The readme warns that the docs are "inconsistent or out-of-date", so wherever the spec and the server disagree, this document follows the **observed** behaviour and flags the gap with ⚠️.

| | |
|---|---|
| **Base URL** | `http://localhost:8080` (port set by `-p`, host by `-host=`) |
| **Auth** | `Authorization: Bearer <accessToken>` (JWT, HS256) |
| **Content type** | `application/json`. A request body without it gets `415` |
| **Docs** | Swagger UI at `/swagger`; OpenAPI 3.1.1 at `/swagger/documentation.yaml` (JSON despite the name); `/openapi.json` → `302` to that document |
| **Postman** | [`postman/`](../postman): collection plus `Virgin Active - Local` environment (see §8) |

## 1. Endpoints at a glance

| # | Method | Path | Auth | Success | Errors |
|---|---|---|---|---|---|
| 1 | `POST` | `/auth/login` | – | `200` LoginResponse | `400` `401` `415` `429` |
| 2 | `POST` | `/auth/refresh` | – | `200` RefreshResponse | `400` `401` `429` |
| 3 | `GET` | `/me` | 🔒 | `200` UserProfile | `401` `404` `429` `500` |
| 4 | `GET` | `/home/manifest` | 🔒 | `200` ManifestResponse | `401` `429` `500` |
| 5 | `GET` | `/clubs/{clubId}/classes/timetable?date=` | 🔒 | `200` TimetableResponse | `400` `401` `404` `429` `500` |
| 6 | `POST` | `/clubs/{clubId}/classes/{classId}/bookings` | 🔒 | `201` booked · `202` waitlisted | `401` `404` `409` `422` `429` `500` |
| 7 | `DELETE` | `/clubs/{clubId}/classes/{classId}/bookings` | 🔒 | `204` | `401` `404` `429` `500` |
| – | `GET` | `/swagger`, `/swagger/documentation.yaml`, `/openapi.json` | – | `200` / `302` | – |

🔒 marks a protected route. These go through the **chaos** layer (§6).

## 2. Cross-cutting behaviour

### Errors: `ApiError`

Every handled error returns the same body:

```json
{ "error": "ClassNotFound", "message": "The requested class was not found at this club.", "code": null, "requestId": "9e6ead34-…" }
```

| Field | Type | Notes |
|---|---|---|
| `error` | string | Machine-readable. Use this, not `message` |
| `message` | string | Human-readable |
| `code` | string? | Only seen as `"VALIDATION"` on `ValidationFailed`; otherwise omitted |
| `requestId` | string | Same value as the `X-Request-ID` header |

**All `error` values observed:** `BadRequest`, `ValidationFailed`, `InvalidCredentials`, `InvalidRefreshToken`, `Unauthorized`, `InvalidDate`, `DateOutOfRange`, `ClubNotFound`, `ClassNotFound`, `BookingNotFound`, `AlreadyBooked`, `AlreadyWaitlisted`, `ClassInPast`, `RateLimited`, `InternalServerError`. The bytecode also defines `UserNotFound` (404 on `/me`).

⚠️ An unknown route returns `404` with an **empty body**, not an `ApiError`.

### Headers

| Header | Behaviour |
|---|---|
| `X-Request-ID` | On every response. If the client sends one, it is echoed back (useful for tracing). ⚠️ The server emits it **twice** |
| `Retry-After` | `1` on `429` |
| `Content-Encoding` | gzip when the request sends `Accept-Encoding: gzip` |
| CORS | Reflects any `Origin` with `Access-Control-Allow-Credentials: true`; exposes `X-Request-ID` |

### Rate limiting

A token bucket of **60 requests that refills at about 1 request per second** (≈ 60 per minute, not 60 per second), shared across all routes. Over the limit you get `429 RateLimited` with `Retry-After: 1`, although a second later only about one more request is allowed. Measured on 3 Dec (`GET /me`, parallel bursts):

| Burst | Wait before it | 2xx | `429` |
|---|---|---|---|
| 80 | none (full bucket) | 59 | 21 |
| 30 | 1 s | 1 | 29 |
| 30 | 5 s | 5 | 25 |
| 70 | 30 s | 30 | 40 |

(An earlier probe of 90 parallel requests gave 61 × 2xx/4xx and 29 × `429`, which matches the 60 burst. I first misread that as "60 per second"; the on-device test runs exposed it, hitting `429`s at only 2–3 requests per second after back-to-back runs.)

## 3. Auth

### `POST /auth/login`

```json
// request
{ "username": "avid.runner@virginactive.mock", "password": "password123" }
```

```json
// 200
{
  "accessToken": "eyJ…",
  "refreshToken": "eyJ…",
  "tokenType": "Bearer",
  "expiresIn": 300,
  "user": {
    "id": "user_001", "firstName": "Avid", "lastName": "Runner",
    "email": "avid.runner@virginactive.mock", "membershipTier": "premium",
    "homeClub": { "id": "club_sea_point", "name": "Virgin Active Sea Point" }
  }
}
```

| Case | Status | `error` |
|---|---|---|
| Wrong password / unknown user | 401 | `InvalidCredentials` |
| Username in a different case | 401 | `InvalidCredentials` (usernames are case-sensitive) |
| Empty `username` or `password` | 400 | `ValidationFailed`, `code: "VALIDATION"` |
| Missing property / malformed JSON | 400 | `BadRequest` |
| No `Content-Type: application/json` | 415 | (empty body) |
| Unknown extra properties | 200 | ignored |

### `POST /auth/refresh`

```json
// request
{ "refreshToken": "eyJ…" }
// 200
{ "accessToken": "eyJ…", "refreshToken": "eyJ…", "tokenType": "Bearer", "expiresIn": 300 }
```

| Case | Status | `error` / message |
|---|---|---|
| Token already used (rotated) **or user logged in again since** | 401 | `InvalidRefreshToken`: "rotated or revoked" |
| Garbage, expired, or an **access** token | 401 | `InvalidRefreshToken`: "invalid, malformed, or has expired" |
| Empty string | 400 | `ValidationFailed` |

### Token model

| | Access | Refresh |
|---|---|---|
| Lifetime | **300 s** (= `expiresIn`; confirmed: `401` at 310 s) | **24 h** (`exp` claim) |
| Claims | `iss=vactive-mock-api`, `aud=vactive-mobile`, `sub` (user id), `email`, `type=access`, `jti`, `exp` | same minus `email`, `type=refresh` |
| Accepted as the other type? | No | No |

- **Rotation:** each refresh returns a new refresh token and revokes the one used.
- **Refresh works after the access token has expired** (confirmed: refresh succeeded 315 s after login, with no other login in between).
- **One session per user:** a new `/auth/login` revokes that user's previous refresh token. ⚠️ Two devices, or two app instances, logged in as the same user will log each other out at the next refresh.
- **No access-token revocation:** an old access token keeps working until `exp`, even after a refresh.
- Unauthenticated, expired, wrong-type and bad-signature tokens all return the same `401 Unauthorized` body, so the client can't tell "expired" from "invalid". Track expiry locally from `expiresIn` and refresh before it runs out.

### Test users

| | `avid.runner@virginactive.mock` | `competitive.swimmer@virginactive.mock` |
|---|---|---|
| Password | `password123` | `password123` |
| id | `user_001` | `user_002` |
| Tier | `premium` | `essential` |
| Home club | `club_sea_point`, Cape Town, `+02:00` | `club_aldersgate`, London, `Z` / `+00:00` (BST in summer) |
| Manifest | 8 blocks: rewards, 3 goals, bookings in the carousel | 6 blocks: "new member" hero, a single goal, promotion before the carousel, no rewards |

## 4. Profile and home

### `GET /me` → `UserProfile`

```json
{ "id": "user_002", "firstName": "Competitive", "lastName": "Swimmer",
  "email": "competitive.swimmer@virginactive.mock", "membershipTier": "essential",
  "homeClub": { "id": "club_aldersgate", "name": "Virgin Active Aldersgate" } }
```

`membershipTier` ∈ `essential | premium | club`.

### `GET /home/manifest` → `ManifestResponse`

`{ "blocks": ManifestBlock[] }`, a **polymorphic** list keyed on `type`. Block order and presence vary per user. The spec says clients must skip unknown types.

| `type` | Fields (`?` = optional) |
|---|---|
| `greeting` | `title` |
| `hero` | `title`, `subtitle` |
| `myClub` | `name`, `addressLine`, `openingHoursToday`, `phoneNumber` |
| `classCarousel` | `title`, `viewAllAction: ActionRef`, `items: TileItem[]` |
| `myRewards` | `title`, `items: TileItem[]` |
| `myGoals` | `title`, `items: TileItem[]` |
| `promotion` | `title`, `subtitle`, `imageRef` |
| `experimental` | `payload: object` (arbitrary, e.g. `{ "kind": "futureFeature", "title": "Coming soon", "data": { "foo": "bar" } }`). **Always present**, a trap for strict decoders |

**`TileItem`:** `id`, `title`, `subtitle?`, `imageRef?`, `badge?`, `startsAt?`, `actionLabel?`, `actionRef?`. Carousel items carry `startsAt`, `actionLabel` and `actionRef`. Reward and goal items don't. Badges seen: `Booked`, `Waitlisted`, `Expires Sunday`, `Limited time`. The second user's goal item has **only** `id` and `title`.

**`ActionRef`** (a discriminated union on `type`):

| `type` | Fields | Navigate to |
|---|---|---|
| `openTimetable` | `clubId` | Timetable for the club |
| `openClass` | `clubId`, `classId` | Class details / booking |

`imageRef` is a **key**, not a URL (`spin`, `yoga`, `hiit`, `groupWorkout`, `swimming`, `reward_smoothie`, `promo_summer_challenge`…), so the client maps it to local assets.

Example carousel item:

```json
{ "id": "sp-power-spin::2026-11-23", "title": "Power Spin", "subtitle": "Thabo Ndlovu", "imageRef": "spin",
  "badge": "Booked", "startsAt": "2026-11-23T06:00:00+02:00", "actionLabel": "View",
  "actionRef": { "type": "openClass", "clubId": "club_sea_point", "classId": "sp-power-spin::2026-11-23" } }
```

⚠️ The carousel can include **past** classes (Monday's bookings still appeared on Saturday). ⚠️ The greeting is time-of-day dependent ("Good morning, Avid") for user 1, but "Welcome, Competitive" for user 2.

## 5. Timetable and bookings

### `GET /clubs/{clubId}/classes/timetable?date=YYYY-MM-DD` → `TimetableResponse`

```json
{
  "clubId": "club_sea_point",
  "weekStart": "2026-11-23", "weekEnd": "2026-11-29", "selectedDate": "2026-11-28",
  "days": [
    { "date": "2026-11-23", "classes": [ ClassInstance, … ] },
    … 7 days, Monday → Sunday
  ]
}
```

**`ClassInstance`** (also embedded in `BookingResponse`):

| Field | Type | Example / values |
|---|---|---|
| `classId` | string | `sp-power-spin::2026-11-23` = `{definitionId}::{date}` |
| `clubId` | string | `club_sea_point` |
| `title`, `trainer` | string | `Power Spin`, `Thabo Ndlovu` |
| `type` | enum | `groupWorkout · yoga · spin · pilates · hiit · swimming` |
| `startsAt`, `endsAt` | ISO-8601 with offset | `2026-11-23T06:00:00+02:00` (render as-is, no TZ conversion) |
| `timezone` | IANA | `Africa/Johannesburg`, `Europe/London` |
| `spots` | int | capacity |
| `available` | int | spots left |
| `waitlistCount` | int | |
| `status` | enum | `available · full · cancelled` (`cancelled` never observed) |
| `userBookingStatus` | enum | `none · booked · waitlisted` (for the caller) |

| Behaviour | Detail |
|---|---|
| Week | Always the **current** Mon-Sun week in the club's timezone. `date` only changes `selectedDate` |
| `date` omitted | Defaults to today in the club's timezone |
| Bad format (`28-11-2026`) | `400 InvalidDate` |
| Outside the current week | `400 DateOutOfRange` ("…must fall within the current week (2026-11-23 to 2026-11-29)") |
| Unknown club | `404 ClubNotFound` |
| Other user's club | Allowed (`200`) |
| Order | ⚠️ Classes **within a day are not sorted by start time** (e.g. 17:00 before 12:00). Sort client-side |
| Past classes | Included in the week, with their state at the time |

Seed data: ~2-3 classes a day per club, e.g. Sea Point `sp-power-spin`, `sp-sunrise-yoga`, `sp-hiit-lab`, `sp-aqua-lanes`, `sp-pilates-core`, `sp-evening-flow`, `sp-lunchtime-spin`, `sp-group-power`, `sp-total-body-hiit`, `sp-deep-stretch`, `sp-rpm-spin`, `sp-lane-swim`, `sp-weekend-warrior`, `sp-restorative-yoga`, `sp-strength-tone`. Aldersgate: `ag-*`.

### `POST /clubs/{clubId}/classes/{classId}/bookings`

No body: the user comes from the JWT. `::` in `classId` works raw or URL-encoded (`%3A%3A`).

```json
// 201 booked
{ "bookingId": "c8771da0-…", "status": "booked", "classInstance": { …ClassInstance, "available": 19, "userBookingStatus": "booked" } }
// 202 waitlisted (class full)
{ "bookingId": "0472bb43-…", "status": "waitlisted", "waitlistPosition": 1, "classInstance": { …, "status": "full", "waitlistCount": 1, "userBookingStatus": "waitlisted" } }
```

| Case | Status | `error` |
|---|---|---|
| Already booked | 409 | `AlreadyBooked` |
| Already on the waitlist | 409 | `AlreadyWaitlisted` |
| Class started or finished | 422 | `ClassInPast` |
| Unknown class, malformed `classId` (no `::date`), or class at another club | 404 | `ClassNotFound` |
| Unknown club | 404 | `ClubNotFound` |
| No / invalid token | 401 | `Unauthorized` (checked before the lookup) |

### `DELETE /clubs/{clubId}/classes/{classId}/bookings`

Cancels a booking **or** leaves a waitlist. `204`, empty body. `404 BookingNotFound` when there is nothing to cancel.

### Booking quirks (observed)

- ⚠️ **Bookings outside the current week succeed**: `sp-strength-tone::2026-12-06` → `201`, even though the timetable rejects that date.
- ⚠️ **Cancelling a past booking succeeds** (`204`).
- ⚠️ **The 12-hour cancellation rule isn't enforced** by the API. Per the readme, the client must show the warning.
- Users can book at any club, not only their home club.
- `202` responses use the same `BookingResponse` shape, so tell them apart by status code or by `status`.
- All state is in memory: restarting the server resets seed bookings and capacity.

## 6. Chaos (fault injection)

The protected routes (§1 🔒) pass through a chaos plugin, **on by default**. `/auth/*` and `/swagger` are not affected.

| Env var | Default | Effect |
|---|---|---|
| `CHAOS_FAILURE_RATE` | `0.15` | Share of requests answered `500 InternalServerError` ("An unexpected error occurred.") |
| `CHAOS_LATENCY_RATE` | `1.0` | Share of requests delayed |
| `CHAOS_LATENCY_MIN_MS` | `500` | Minimum added delay |
| `CHAOS_LATENCY_MAX_MS` | `3500` | Maximum added delay |

Observed over 40 sequential `GET /me` calls: 2 × `500` (failed fast, ~10 ms) and the rest `200` in 0.7-3.5 s. The client needs timeouts above 3.5 s, retries with backoff for `500`/`429`, and loading states.

```bash
# deterministic local run
CHAOS_FAILURE_RATE=0 CHAOS_LATENCY_RATE=0 ./jre/Contents/Home/bin/java -jar vactive-mock-api.jar -p 8080 -host=127.0.0.1
```

`-Dvactive.dev=true` turns on request/response **body** logging to stdout.

## 7. Spec vs reality

| # | Spec says | Server does |
|---|---|---|
| 1 | Readme: spec at `/openapi.json` | `302` → `/swagger/documentation.yaml`, which serves JSON |
| 2 | Manifest block schemas `#/components/schemas/greeting` and the others | **Not defined**. The discriminator mapping points at missing schemas, so block shapes are documented only here (§4) |
| 3 | `TimetableDay.classes` → `kotlin.collections.ArrayList` | **Not defined**. It is really `ClassInstance[]` |
| 4 | `ActionRef`, `TileItem` | Not in the spec at all |
| 5 | `ApiError.code` is a nullable string | Present only on validation errors; otherwise omitted |
| 6 | Two identical bearer schemes (`bearerAuth`, `access-jwt`) | Either works; they are the same JWT |
| 7 | `DateOutOfRange` implies bookings are limited to the current week | Bookings beyond it succeed |
| 8 | Lists `500` without explaining it | Deliberate chaos at 15% |
| 9 | Readme credentials line ``avid.runner@virginactive.mock' `` has a mismatched quote | Username is `avid.runner@virginactive.mock` |
| 10 | Readme describes `start.bat` / `start.sh` | Not in the macOS package |

## 8. Postman

Files in [`postman/`](../postman):

| File | Purpose |
|---|---|
| `virgin-active-mock-api.postman_collection.json` | 38 requests in 7 folders: `0. Docs`, `1. Auth` (+ `Auth errors`), `2. Profile`, `3. Home`, `4. Timetable`, `5. Bookings`, `6. Second user` |
| `local.postman_environment.json` | `Virgin Active - Local`: `baseUrl`, both test users, `maxRetries`, and the slots the scripts fill (tokens, `homeClubId`, picked class IDs) |

How it hangs together:
- **Login** stores the token pair, its expiry time and `homeClubId`. A collection pre-request script **auto-refreshes** the access token within 15 s of expiry.
- **Get timetable (home club)** picks `bookableClassId`, `fullClassId` and `pastClassId` from the live week, so the booking tests survive the rolling week. Requests whose class doesn't exist that week are skipped.
- The **booking folder cleans up** (book → cancel, waitlist → leave), so it can be re-run.
- A collection test script **retries chaos `500`s and `429`s** up to `maxRetries` (4) and checks for `X-Request-ID` on every response.
- `6. Second user` uses folder-level auth with `secondAccessToken`, so the main user's session isn't touched.

Run the whole collection:

```bash
# Postman app: Import both files → pick "Virgin Active - Local" → Run collection (in order)
# CLI:
npx newman run postman/virgin-active-mock-api.postman_collection.json -e postman/local.postman_environment.json
```

> **Verified 2026-11-28 (Saturday morning), chaos disabled:** `newman@6` ran 35 requests, 130 assertions, **0 failures** in 9.9 s. The 3 waitlist requests were skipped: no full class remained later in the week to join.
