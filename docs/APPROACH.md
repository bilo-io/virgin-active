# Approach

How I worked through the Virgin Active take-home assessment, step by step. Each step produced a numbered document in this folder.

> **From the brief (email):** "Herewith the VA Technical take home assessment. Please download the correct zip for your OS. As mentioned, technical depth is preferred over breadth so please don't feel like you have to push past the 4 hour recommended limit to get more done. Add, in the write up, what you will have added."
>
> (The email actually says "technical depth is preferred over depth", which is a typo for "over breadth".)

| # | Step | Output | Status |
|---|---|---|---|
| 1 | Security scan of the package before extracting or running it | [1-SECURITY-SCAN.md](1-SECURITY-SCAN.md) | ✅ |
| 2 | Run the mock API, then understand and document its real behaviour | [2-API.md](2-API.md), [`postman/`](../postman) | ✅ |
| 3 | Pin down the assignment specification | [3-ASSIGNMENT.md](3-ASSIGNMENT.md) | ✅ |

---

## 1. Security scan

**Why:** the package arrived as an 87 MB zip from a file-transfer link. It contains an unsigned launcher script, a bundled Java runtime and a 42 MB JAR, and the readme tells you to bypass macOS Gatekeeper. That is worth checking before running anything, both for malware/spyware and for prompt injection aimed at the AI tools I'd use on the codebase.

**What I did:**
- Inspected the zip without extracting it: no path traversal, symlinks or zip bomb.
- Verified the bundled JRE's Apple code signature (Eclipse Foundation), including all 47 native binaries and the sealed resources.
- Disassembled the server's own 170 classes and checked them for process execution, file I/O, outbound network, dynamic class loading and hidden payloads. Found none.
- Compared all 26k library files byte-for-byte against the official releases on Maven Central: 0 tampered.
- Read the readme, the API strings and the image for hidden or injected instructions. Found none.

**Outcome:** safe to run. Run it bound to `127.0.0.1` because it listens on all interfaces by default. Other low-risk notes (open CORS, hard-coded test secrets) are documented.

## 2. Understanding and documenting the API

**Why:** the readme warns that the API documentation is "inconsistent or out-of-date" and that the mock adds "realistic friction". A client built from the spec alone would break, so the real behaviour comes first.

**What I did:**
- Ran the mock on localhost only and pulled the served OpenAPI document. Found its real location: `/openapi.json` redirects.
- Exercised every endpoint as both test users: happy paths, every documented error, and edge cases (token expiry and rotation, re-login, bad dates, past or full classes, other clubs, malformed IDs, missing content type, rate-limit bursts).
- Read the chaos and rate-limit defaults from the bytecode to explain the random `500`s and the latency.
- Recorded every spec-vs-reality gap, e.g. undefined manifest schemas, bookings allowed outside the timetable week, one refresh token per user, unsorted classes, the always-present `experimental` block.
- Built a Postman collection and a local environment that run end to end: auto token refresh, class IDs picked from the live week, retries for chaos errors, and booking tests that clean up after themselves.

**Outcome:** [2-API.md](2-API.md) is the working reference for the client: endpoints, shapes, error catalogue, token model, quirks and resilience requirements. Its §7 lists the "things I observed about the API" that the write-up asks for.

## 3. Assignment specification

**Why:** the readme mixes the task, the run instructions and the assessment criteria, and leaves several points open ("feature-complete" vs "depth over breadth", which week, the design). A written spec makes those calls explicit before any code exists.

**What I did:**
- Pulled the brief from the readme, the email and the example screens into one place.
- Wrote acceptance criteria for each feature (F1–F5) and attached the API quirks from step 2 that each feature has to survive.
- Listed the cross-cutting requirements the chaos and token model force: retries, timeouts, idempotent booking, auth refresh, defensive parsing, venue-local time.
- Recorded my reading of each unclear point, what's out of scope, and a deliverables checklist.

**Decisions:** **Compose Multiplatform** for the UI (one UI codebase, so time goes into depth); **all five features at equal depth**; the **4-hour mark is a guideline** (the engineering manager confirmed this; it is there out of respect for candidates' personal time), so I've given myself **48 hours, Sat 28 Nov 09:30 → Mon 30 Nov 09:30 SAST**, to deliver a submittable version. I'm deliberately putting in the extra work, and the write-up states the real time spent.

**Stack:** the mainstream KMP choice for each job (Ktor, kotlinx.serialization, kotlinx-datetime, Koin, Navigation Compose, ViewModel + `StateFlow`), with the depth in resilience: auth refresh, retries with backoff, timeouts, idempotent booking, defensive parsing. A local database, a multi-module setup and MVI frameworks are deliberately left out to avoid over-engineering. Full table in [3-ASSIGNMENT.md §6](3-ASSIGNMENT.md#6-decisions).

**Outcome:** [3-ASSIGNMENT.md](3-ASSIGNMENT.md) is the spec to build against and check off.
