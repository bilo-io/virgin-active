# On-device end-to-end tests

The top of the test pyramid. Unit tests (`commonTest`) and Robolectric UI and screenshot tests (`androidHostTest`)
check each piece with fakes. The e2e journeys in `androidApp/src/androidTest` check that the pieces work together:
they launch the real `MainActivity` on an emulator and drive it against the running mock API, with nothing faked.

| Layer | Runs on | Talks to | Command |
|---|---|---|---|
| Unit | JVM | Ktor `MockEngine`, fakes | `./gradlew :shared:testAndroidHostTest` |
| UI + screenshots | Robolectric | fixture state | `./gradlew :shared:verifyRoborazziAndroidHostTest` |
| **End to end** | **Emulator or device** | **The live mock API** | **`./gradlew e2eCheck`** |

What is real in an e2e run: the Koin graph `VActiveApplication` starts, the Ktor/OkHttp client with its auth,
refresh and retry plugins, the Tink + Android Keystore session store, WorkManager reminders, navigation, and every
screen. The tests are Android instrumented tests written with `androidx.test` and Compose UI test, so they need no
extra tooling. Each one is a short "robot" script, so they read like the user journey they check.

## Running them

1. **Start the mock API** on the host, with chaos off so a run is deterministic:

   ```bash
   cd vactive-mock-api-macos-arm64
   CHAOS_FAILURE_RATE=0 CHAOS_LATENCY_RATE=0 java -jar vactive-mock-api.jar -p 8080 -host=127.0.0.1
   ```

2. **Boot an emulator** (API 33 or newer is best: POST_NOTIFICATIONS is granted by `GrantPermissionRule` there).
   The debug build calls `http://10.0.2.2:8080`, the emulator's alias for the host. For a physical device, build
   with `-Pvactive.apiBaseUrl=http://<host-ip>:8080`.

3. **Run the journeys:**

   ```bash
   export JAVA_HOME=/opt/homebrew/opt/openjdk@21
   ./gradlew e2eCheck            # = :androidApp:connectedDebugAndroidTest
   # one class: ./gradlew :androidApp:connectedDebugAndroidTest \
   #   -Pandroid.testInstrumentationRunnerArguments.class=com.bilo.vactive.android.e2e.BookingJourneyTest
   ```

   Reports: `androidApp/build/reports/androidTests/connected/`. A failing test also saves a full-screen device
   screenshot (dialogs included) to `androidApp/build/outputs/connected_android_test_additional_output/`.

`e2eCheck` is not part of `ciCheck`: it needs a device and a server. In CI it would run on an emulator runner
(for example `reactivecircus/android-emulator-runner`) after starting the mock jar.

## What the journeys cover

| Class | Feature | Journeys |
|---|---|---|
| `LoginJourneyTest` | F1 | Wrong password shows "Incorrect email or password." and stays on Login · valid login lands on Home · after a restart the stored session skips Login · sign out returns to Login, clears the stored session and stays signed out after a restart |
| `HomeJourneyTest` | F2 | For each test user: the greeting with their name, their club card and the class carousel · "View all" opens the club's timetable |
| `TimetableJourneyTest` | F5 | The Classes tab lists the home club's current week · a day chip narrows the list to that day and "All" brings the week back · past classes are disabled and don't open |
| `BookingJourneyTest` | F3 | Book a class with free spots → confirmation with a booking id, spots go down by one → the timetable row shows Booked → cancel → back to "Book Class" with the spots restored · inside 12 hours: the warning banner and the forfeit dialog · a full class: join the waitlist (position shown) → leave it |
| `ReminderJourneyTest` | F4 | After booking, "Set Reminder" opens the lead-time picker → "Reminder set" → cancelling the booking removes the reminder |

Classes are picked at run time from what the timetable shows, because the mock's week is relative to today. A
journey whose precondition the data can't meet (no full class left this week, nothing inside the next 12 hours,
no class has started yet) is reported as **skipped** through a JUnit assumption, never as passed.

## Keeping the mock clean

The mock keeps all state in memory and every run shares it, so each test leaves it as it found it.

- **Before each test** `E2eRule` signs out through the app's own `SessionManager`, which deletes the encrypted
  session. Every test starts on Login with nothing cached.
- **Every booking a test makes is tracked** (`e2e.track(...)`) before the tap. The test undoes it through the UI
  (cancel or leave waitlist) and then `untrack`s it. If the test fails first, `E2eRule` cancels it after the test
  with a direct `DELETE` (`MockApiCleanup`) and removes any local reminder for it.
- Signing in from a test revokes that user's previous refresh token on the server (one session per user), so
  don't run the journeys while someone else uses the same test accounts against the same mock.

## Notes

- `MainActivity` sets `testTagsAsResourceId`, so the Compose `testTag`s in the main window are also Android
  resource ids for UI Automator, Maestro or accessibility tools. Dialogs and menus (the cancel dialog, the
  overflow menu) are separate windows, so their tags stay Compose-only. It has no visual effect.
- An instrumented test can't kill its own process, so `E2eRule.restartApp()` does the next best thing: it
  destroys the activity, throws away the whole Koin graph and builds a new one the way `VActiveApplication`
  does. Nothing in memory survives, so "the session is restored" really means it was decrypted from the
  Keystore-backed store.
- Unlike the unit and screenshot tests, the journeys use **real time**: the mock serves the current week, so
  they pick classes at run time and skip (never pass) when the week has nothing that fits. They avoid classes
  starting within 10 minutes, so a class can't start mid-journey.
- `android.injected.androidTest.leaveApksInstalledAfterRun=true` (in `gradle.properties`) keeps the app installed
  after the run, so a shared emulator still has it.
- The calendar path of F4 opens another app, so it is left to the unit tests.
- **Snackbars take taps.** A snackbar floats over the bottom of the screen, and a tap on a control under it hits
  the snackbar instead. `ClassDetailsRobot` dismisses any snackbar before each tap (`dismissSnackbars()` in
  `ComposeWaits.kt`). Without that, the reminder journey failed whenever the class started within 12 hours: the
  warning banner pushed "Confirm reminder" down under the "You're booked in!" snackbar. A larger system font
  (`adb shell settings put system font_scale 1.15`) produces the same layout at any time of day.
- **Known limitation: rows below the fold.** The timetable is a lazy list, so the robots see only the rows that
  are composed for each day. A journey that looks for a class matching a condition (a full one, one with spots)
  can therefore skip even though a matching class exists further down. A skip is never a false pass. The fix is
  to scroll each day while collecting rows.
