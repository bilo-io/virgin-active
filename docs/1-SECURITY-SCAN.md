# Security scan: `vactive-mock-api-macos-arm64.zip`

| | |
|---|---|
| **Scanned** | 2026-11-28 by Claude Code, a static review. The server was **not run** during the scan. |
| **File** | `vactive-mock-api-macos-arm64.zip` (86,965,599 bytes) |
| **SHA-256** | `437d9d935d7567a992dbdf36f3c587d23d6b0af3e0c820b64f845b67207b2700` |
| **Origin** | Downloaded in Chrome from a Smash transfer (`download.eu-west-3.fromsmash.co`), referred from `https://transfer.virginactive.co.za/` |
| **Verdict** | ✅ **Safe to extract and run locally.** No malware, spyware, exfiltration code or prompt injection found. Three low-risk config notes are listed below. |

---

## 1. What is in the archive

333 entries, one top-level folder `vactive-mock-api-macos-arm64/`:

| Item | What it is | Result |
|---|---|---|
| `jre/` | Eclipse Temurin **21.0.12.1+1** JRE for macOS arm64 (a bundled Java runtime) | ✅ Official build. Signature verified (§3) |
| `vactive-mock-api.jar` (42 MB) | Kotlin/Ktor "fat JAR": the mock server plus all of its libraries | ✅ Reviewed (§4, §5) |
| `start.command` | 23-line bash launcher | ✅ Only runs `./jre/.../java -jar vactive-mock-api.jar -p 8080` |
| `readme.md` | The assessment brief | ✅ No hidden text or instructions aimed at AI tools (§6) |
| `example_screens.jpeg` | 1320×706 mock-up of the app screens | ✅ Nothing appended after the image data. No hidden text (§6) |

## 2. Is it safe to extract?

| Check | Result |
|---|---|
| Path traversal (`../`, absolute paths, backslashes) | ✅ None |
| Symlinks | ✅ None |
| Files outside the single top-level folder | ✅ None |
| Executable bits | ✅ Only `jre/.../bin/java` and `start.command` |
| Zip CRC integrity (`unzip -t`) | ✅ No errors |
| Zip bomb | ✅ 87 MB unpacks to 200 MB |

## 3. Bundled Java runtime (`jre/`)

- `codesign --verify --deep --strict jre` → **valid**. The bundle's sealed resources (`lib/modules`, `conf/security/*`, the `.jsa` files and the rest) match Eclipse's signature, so nothing was added or changed after Eclipse signed it.
- **All 47 Mach-O binaries** (native macOS programs) verify individually, signed `Developer ID Application: Eclipse Foundation, Inc. (JCDTMS22B4)` and timestamped 18 Aug 2026.
- There is no native code outside `jre/`.
- `release` file: `IMPLEMENTOR="Eclipse Adoptium"`, `IMAGE_TYPE="JRE"`, built from `adoptium/jdk21u`.
- `start.command` does not enable remote debugging (JDWP) or JMX.

## 4. The mock server's own code (`com.virginactive.*`, 170 classes)

Disassembled with `javap -c -p -v`. I reviewed every external class it references and every string constant.

**It references only:** Ktor server (routing, auth, CORS, Swagger/OpenAPI, status pages), `com.auth0.jwt`, kotlinx serialization, `java.time`, `java.util` collections and SLF4J logging.

| Risky capability | Present? |
|---|---|
| Process execution (`Runtime.exec`, `ProcessBuilder`) | ❌ none |
| Outbound network (`java.net.*`, `java.net.http`, Ktor **client**) | ❌ none |
| File system reads or writes (`java.io.File*`, `java.nio.file.*`) | ❌ none |
| Dynamic class loading (`ClassLoader`, `defineClass`, `Class.forName`) | ❌ none |
| Scripting (`javax.script`), `Unsafe`, native libraries | ❌ none |
| Base64 or crypto blobs (hidden payloads) | ❌ none |
| Hosts or URLs | Only `http://localhost:8080` and `*.virginactive.mock` test emails |
| Environment variables read | Only `CHAOS_FAILURE_RATE`, `CHAOS_LATENCY_RATE`, `CHAOS_LATENCY_MIN_MS`, `CHAOS_LATENCY_MAX_MS` (fault injection, part of the test) |
| System properties read | Only `vactive.dev`. When `true`, it logs request and response bodies to stdout |

`main()` only rewrites `-p` / `--port` into Ktor's `-port=` and calls `io.ktor.server.netty.EngineMain`. All state lives in memory (`ConcurrentHashMap` stores and seed data).

## 5. Third-party libraries in the JAR: byte-for-byte check

The JAR holds 26,434 files. I downloaded the matching official artifacts from **Maven Central** (≈140 artifacts: Ktor 3.4.0, Kotlin 2.3.x, kotlinx, Netty 4.2.9, Jackson 2.19.2, Swagger, Logback, Guava, Rhino and others) and compared the SHA-256 of every entry.

| | Files |
|---|---|
| ✅ Identical to an official Maven Central release | **26,113** |
| ✅ App code, reviewed in §4 | 170 |
| ✅ App config (`application.yaml`, `logback.xml`), read: module list and console logging only | 2 |
| ⚪ Licence texts, `.kotlin_module`, native-image JSON, proguard rules, `MANIFEST.MF` (data only, not executable) | ~145 |
| ⚪ Not matched, inspected by hand: 4 `checker-qual` signedness annotation interfaces (no code) and `fge.jackson.JsonNumEquivalence` (a 10-line Guava `Equivalence` wrapper, older library version) | 5 |
| 🔴 Tampered or unexplained code | **0** |

- **Native code inside the JAR** (`jansi` `.so`/`.jnilib`/`.dll`) and the nested `gradle-wrapper.jar` files (Swagger-codegen templates): all identical to the official releases.
- **`META-INF/services` entries** (classes Java loads automatically): all point to verified library classes.
- **Manifest:** `Main-Class: com.virginactive.MainKt`. No `Premain-Class`/`Agent-Class` (which would let it load a Java agent) and no external `Class-Path`.

## 6. Prompt injection and hidden content

The concern here: text planted in the files or in API responses that tells an AI coding assistant to do something harmful.

- **`readme.md`:** the only non-ASCII characters are em/en dashes. No HTML comments, zero-width characters, or instructions aimed at AI tools. The "A note on AI assistance" section is a normal policy note for candidates.
- **API strings** (all 561 string constants in the app, including seed data served by `/home/manifest` and others, and the OpenAPI descriptions): ordinary fitness-app copy and error messages. Nothing addressed to an assistant, no shell commands, no URLs.
- **`example_screens.jpeg`:** standard JFIF/ICC markers, no bytes after the end-of-image marker, and the visible content is only app screenshots.

## 7. Low-risk notes (expected for a mock, not malicious)

| # | Note | Impact | Mitigation |
|---|---|---|---|
| ⚠️ 1 | The server binds to **`0.0.0.0:8080`** (all network interfaces) | Other devices on the same Wi-Fi can reach the mock while it runs | Click **Deny** when macOS asks to let `java` accept incoming connections (localhost still works), or run with `-host=127.0.0.1` (see below) |
| ⚠️ 2 | CORS is `anyHost()` with `allowCredentials = true` | Any website open in your browser could call `localhost:8080` while it runs | Only mock data is exposed. Stop the server when you're not using it |
| ⚪ 3 | Hard-coded JWT secret `vactive-mock-jwt-secret-do-not-use-in-production` and test passwords `password123` | None, these are deliberate test fixtures | Don't reuse them in real code |
| ⚪ 4 | Opening `/swagger` in a browser loads Swagger UI from `unpkg.com/swagger-ui-dist` | The browser makes that request, not the server | None needed |
| ⚪ 5 | `readme.md` mentions `start.bat` / `start.sh`, which aren't in the zip | None, this is the macOS-only package | None needed |

## 8. Not covered

- **No antivirus signature scan.** ClamAV isn't installed and there's no YARA rule set on this machine. The byte-for-byte check in §5 and the signature check in §3 cover the same ground more strictly for this package. For a second opinion, look up the SHA-256 above on VirusTotal yourself; a hash lookup uploads nothing.
- **Nothing was executed.** Runtime behaviour was inferred from the bytecode.
- **Known-CVE audit of library versions:** not done. That matters for production use, not for running a local mock.

## 9. How to run it

```bash
cd ~/Dev/virgin-active
unzip vactive-mock-api-macos-arm64.zip          # Terminal unzip: no Gatekeeper prompt
cd vactive-mock-api-macos-arm64
./start.command                                  # → http://localhost:8080/swagger

# Recommended: localhost only (confirmed working: logs "Responding at http://127.0.0.1:8080")
./jre/Contents/Home/bin/java -jar vactive-mock-api.jar -p 8080 -host=127.0.0.1
```

> **Update (same day):** the server has since been extracted and run with `-host=127.0.0.1`. `lsof` confirms it listens on localhost only, which removes note ⚠️ 1. A point-in-time `lsof` on the running process matched the static analysis: its only socket was the `127.0.0.1:8080` listener, and the only file open for writing was its own stdout/stderr log. See [2-API.md](2-API.md).
