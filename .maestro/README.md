# Maestro end-to-end flows

Black-box flows that drive the real Android app on an emulator against the running mock API, taking
screenshots at each step. They complement the headless unit, UI and Roborazzi tests (see
[docs/WRITEUP.md §5](../docs/WRITEUP.md#5-testing-strategy)); they need a device, so they aren't part of
`ciCheck`.

| Flow | Covers |
|---|---|
| `login.yaml` | F1: invalid credentials error, sign in → Home, session restore on relaunch |
| `book-and-cancel.yaml` | F5 → F3 → F4: Classes → first bookable class → Book → Set Reminder (15 min) → Cancel → back to the timetable |
| `waitlist.yaml` | F3.3: join and leave a waitlist. **Best effort**: skips its steps when no full, not-yet-started class exists |
| `logout.yaml` | F1.5: overflow → Sign out → Login; relaunch stays logged out |
| `subflows/sign-in.yaml` | Shared: fresh install (`clearState`), notifications allowed, sign in |

## Prerequisites

1. [Maestro CLI](https://maestro.mobile.dev) installed.
2. The mock API on the host, bound to localhost (chaos on is the realistic run; the flows wait up to 30 s):
   ```bash
   ./jre/Contents/Home/bin/java -jar vactive-mock-api.jar -p 8080 -host=127.0.0.1
   ```
3. An Android emulator (API 33+) running, with the app installed: `./gradlew :androidApp:installDebug`
   (the emulator reaches the host's mock at `http://10.0.2.2:8080`).

## Run

```bash
maestro test .maestro/                       # all flows, in the order set in config.yaml
maestro test .maestro/book-and-cancel.yaml   # one flow
maestro test -e USERNAME=avid.runner@virginactive.mock .maestro/login.yaml
```

Screenshots are written by `takeScreenshot` to the working directory (`login-01-empty.png`, …); Maestro also
keeps a report and failure screenshots under `~/.maestro/tests/`.

## Notes and limits

- **Selectors are visible text and content descriptions** (from `composeResources/values/strings.xml`). The
  composables have `testTag`s, and debug builds expose them as resource ids (`testTagsAsResourceId` in
  `MainActivity`, #11), so `id:` selectors would also work in the main window; dialogs are separate windows and
  keep text selectors. Changing copy means updating these flows. These flows are optional: the on-device suite
  that runs here is `./gradlew e2eCheck` ([docs/E2E.md](../docs/E2E.md)).
- **Login is case-sensitive** and every flow starts from a clean install (`login.yaml` first checks the wrong-password error), so each one signs in
  fresh. Signing in revokes that user's other session (one session per user), so don't run the flows while
  using the same account elsewhere.
- **`book-and-cancel.yaml` needs a class later today with spots left** on the default day chip (today). Late in
  the evening, pick a later day chip by hand or run it earlier; past rows are disabled.
- The 12-hour forfeit dialog and the plain cancel dialog share their buttons, so the cancel step works for both.
- The mock keeps state in memory: a crashed run can leave a booking behind; restart the mock to reset.
