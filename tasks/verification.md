## Forerunner 970 data field selected on watch (2026-11-12)

The user reported that Junction was not visible after USB transfer. On
following the activity data-screen selection instructions, the user reported
"it works." This is physical-watch confirmation of usable field selection,
without detailed evidence of junction rendering, phone communication, haptics
or sustained activity behavior. The earlier USB check is preserved below. On
reconnection, MTP still identified the device as Forerunner 970. `JUNCFILD.PRG`
was no longer in the MTP-visible Apps folder. Device metadata names
`GARMIN/APPS/MEDIA` as data-field storage, which MTP did not expose, so this
disappearance is consistent with normal processing but does not prove
acceptance. `GARMIN/Quarantine` was empty;
`GARMIN/Apps/LOGS/Junction.TXT` and `.BAK` contained only older standalone-app
activity, with no field startup or rejection message. The device's
`GarminDevice.xml` Connect IQ index listed other data fields but neither
Junction identity; it also omitted the previously used sideloaded standalone
Junction app, so absence from this index is not proof of rejection. The general
debug error log had no relevant Connect IQ installation entry. Read-only copies
are under ignored `build/garmin-review/datafield/fr970-20261112-missing-field/`.
No watch files were changed in this diagnostic check.

## Forerunner 970 data-field USB transfer (2026-11-12)

The user's USB-connected device was identified as `091e:51d5` and named
`Forerunner 970` by desktop MTP. The 2026-11-11 production data-field build
still matched all recorded source hashes in its `build.json` and had a passing
build and 34 simulator field unit tests. Its 135,148-byte `Junction.prg` was
copied to `Internal Storage/GARMIN/Apps/JUNCFILD.PRG`; MTP readback matched the
source SHA-256 `c1b8656b4dcc662e261609a1d26c6dd60565965f18ef5b869255de3c2dd9eff3`.
No phone or other watch app was modified. Watch processing after USB disconnect,
activity-page selection, launch and physical rendering were not observed.

## Android app installation on connected phone (2026-11-11)

After USB debugging was authorized, the user-requested clean ARM64 OsmAnd
Junction and Junction Diagnostics builds were installed via targeted ADB on the
connected Pixel 8 Pro. Both install commands succeeded, and the installed base
APK SHA-256 values matched the source APKs. The existing `net.osmand.plus`
package remained installed. No data was cleared. Permission setup, Bluetooth
pairing, launch and live navigation were not checked.

## Forerunner 265 physical transfer (2026-11-11)

The connected device identified itself through desktop MTP as Forerunner 265.
The prepared `fr265/release-watch/Junction.prg` and
`fr265/release-datafield/Junction.prg` were copied to `GARMIN/Apps` as
`JUNCAPP.PRG` and `JUNCFILD.PRG`, respectively. Both were copied back and their
SHA-256 hashes matched the source files. Private readback artifacts are under
`build/garmin-review/fr265/physical-transfer/`. No launch, installation after
USB disconnect, visual review, communication or physical behavior was tested.
The field's earlier separate simulator startup timed out; its unit suite passed.

# Verification record — junction companion

Reviewed/continued on 2026-11-05 from `/tmp/opencode/handoff-junction-companion.md`. This record distinguishes observed behavior, inference and unexecuted checks. The detailed task acceptance criteria remain in [todo.md](todo.md).

## Historical initial verdict

| Area | Observed result | Remaining gate |
| --- | --- | --- |
| T00 setup | Android toolchain, sibling inputs, Garmin compiler/profile/fonts and authorized phone ready; doctor corrected | Linux simulator compatibility libraries are a temporary host workaround |
| T01 baseline | pristine and isolated Android APK/API builds; update installation; actual offline calculated route | motorcycle profile and active navigation/simulation |
| T02 watch scaffold | real fr970 compilation, current-build drawing callbacks, repeated update and automatic cold launch; readable text confirmed by user | physical 970 installation and repeated update |
| T03 echo | one real tethered request/reply/draw/ACK run passed; repeat launch timed out | reliable iteration, rate/size, reconnect and physical Bluetooth; deferred |
| T06 raw-data probe | debug-only shell-protected capture and motorcycle-mode data validation passed | physical junction/map comparison and geometry-usability verdict |
| Other T04–T17 feature work | not implemented | contract, bounded production geometry/export, live delivery and full desk automation |

No GitHub fork, remote change or push was performed. The user subsequently authorized focused local commits for this checkpoint. Original F-Droid installation/data were not replaced. Generated evidence and private configurations remain outside the index.

## T00 review corrections

`doctor` previously accepted broken installed optional tools, missing wrapper files and failed Java startup; it also omitted the required `build/` sibling and could not find configured-SDK ADB or select uniquely among attached devices. These cases now have focused regression tests. SDK readiness checks compiler execution, fr970 profile files and the development signing key, while explicitly avoiding a claim of GUI runtime success based on file presence.

Run:

```sh
python3 integrations/garmin/dev.py doctor --out build/garmin-review/review-T00-host
PYTHONDONTWRITEBYTECODE=1 python3 -m unittest discover -s integrations/garmin/tests -v
```

The authorized host doctor exits 0, `ready_with_warnings`, missing only optional `kvm` and local OpenGL `core/`. Sandboxed ADB cannot open its server socket and is correctly reported unavailable there. Twenty-three focused tooling/validation tests passed; they cover environment false positives, unusable signing keys, stale PRG removal, current-build frame matching and refusal to deploy after a failed rebuild.

Current evidence: `build/garmin-review/review-T00-host/{environment.json,doctor.md,source-lock.json}`. The original `T00/` report is historical; its “not installed” statements do not describe the current environment. The current lock records sibling commits, cached remote OpenGL AAR hashes and built Android artifacts.

## T01 Android baseline

The previous model's successful build logs were inspected and copied to `build/garmin-review/review-T01/` for persistence. The initial ENOSPC log is retained as a failure, not a passing build. No unrelated source was removed to compile.

| Artifact | SHA-256 |
| --- | --- |
| Pristine APK (previous build record; overwritten by later output) | `01dacc06252002547a410b769e91cb66f0e4038c3155dad07d6859fec4a0128e` |
| Identity-only APK before the debug probe (rehashed during review) | `d2551fd22316288417c18d1ac221aa5c5ed1c144d0a4e7dd037451fc0018a61c` |
| Current API debug AAR | `c70bd7b23e284129abe61f2021074ff4570261a0c26f243ef9d597e96747037d` |
| Legacy ARM64 `libosmand.so` | `8320730ff21be057277f2f9f7acb80b2a33d5b992c19b84c663a5a15ba073596` |

Identity changes are confined to debug package/label/icon configuration and a FileProvider placeholder. Code already obtains FileProvider authority from the installed package name. Final review moved the provider override into the debug manifest with `tools:replace`; the main manifest is unchanged, preserving all release-flavor provider declarations. Install/update targets `net.osmand.plus.junction`; the user's F-Droid app remains separate.

A correctly remote-shell-quoted route deep link produced an actual offline route, shown in `route-screen.png` and confirmed by app-PID-filtered native routing logs:

- public start `41.4472,12.6286`, end `41.4675,12.9030`;
- map `Italy_lazio_europe.road.obf`, SHA-256 `db01a72e15bdf1cb4e74660e4f88e62f27476216ab71287294ea29d2d91518a0` (queried on phone);
- native HH/JNI backend, 946 points, distance 26,708.8 m;
- native backend logs reported vehicle **car**. The later probe established that the first application mode was also car, and then explicitly verified motorcycle mode after test-profile preparation.

The URL parser falls back when the requested profile key is unavailable and enters route planning. Do not label this as motorcycle-mode or active-navigation proof. Remote shell quoting matters: an unprotected `&` previously truncated the query.

Evidence: `build/garmin-review/review-T01/{route.json,route-screen.png,app-logcat.txt,artifacts.json,t01-build2.log,t01-identity.log}`.

## T02 actual Garmin execution

Installed SDK 9.3.0, fr970 device profile and fonts; corrected manifest `minSdkVersion` and string-resource application name. UUID stays `9d7c2b1a-4f6e-4b3a-9c1d-2e8f5a6b7c8d`.

The previous handoff's key was a 2048-bit RSA PEM. Converting it to DER allowed compilation but the simulator rejected the signature. The simulator error was found in `/tmp/com.garmin.connectiq/GARMIN/APPS/LOGS/CIQ_LOG.YML`. A new 4096-bit RSA PKCS#8 DER development key was created privately; the old key was preserved. All subsequent successful update tests use the same corrected key. The doctor now rejects 2048-bit keys before compilation. [Garmin signing requirements](https://developer.garmin.com/connect-iq/connect-iq-basics/getting-started/).

The automated command really compiles and runs the PRG:

```sh
python3 integrations/garmin/dev.py run --mode watch-smoke --out build/garmin-review/review-T02/cold-launch-T02-5
```

Verified runs: `smoke-T02-3`, `smoke-T02-4`, `smoke-T02-5`, and `cold-launch-T02-5`. The cold test first closed only this session's simulator, then the tool started the actual simulator and observed:

```text
JUNCTION_START build=T02-5
JUNCTION_FRAME build=T02-5 width=454 height=454
```

Each run has `run.json`, `runtime.log`, compiler log and source/artifact hashes. Runtime callbacks are deliberately recorded separately from visual confirmation. The user supplied an image exposing white text drawn on white text backgrounds; `JunctionView` now explicitly uses white foreground on black. The user confirmed readable “Junction / BUILD T02-4”; do not retroactively claim a screenshot of T02-5 was reviewed.

Desktop screenshot capture was rejected by automatic approval review because native UI capture must use CUA, whose available surfaces here contain no native apps. No alternate capture workaround was attempted after rejection. The user will supply screenshots when useful. Physical watch transfer, launch, update count and firmware behavior remain untested; T02 is partial.

## T03 transport checkpoint — deferred in favor of route data

The standalone Kotlin bridge uses Garmin Android SDK 2.4.0 and the actual locally built OsmAnd API AAR; no AIDL declarations were copied. Its separate package is `net.osmand.junction.bridge.debug`. The watch UUID and corrected private signing key remain stable. This is a labeled transport probe, without navigation Binder access or a background service.

Observed and fixed:

- Simulator packets arrived with an **empty application ID**. An additional empty-ID listener restores callback delivery **only in explicit TETHERED test mode**; wireless mode stays scoped to the real UUID. This was observed, not just inferred from the [developer report](https://forums.garmin.com/developer/connect-iq/f/discussion/379720/android-mobile-sdk---tethered-connection---app-status-unknown).
- Tethered `sendMessage` performs synchronous socket I/O. Moving sends to one worker fixed the probe's `NetworkOnMainThreadException`; UI and one-in-flight state remain on the main thread.
- Decoded Monkey C strings need value comparison. The `.equals` fix changed received-but-rejected replies into accepted, drawn replies.
- Android can restore an updated activity without the requested mode argument. `echo-prepare` retries a bounded number of times and requires current-PID TETHERED SDK readiness; the exercised preparation needed two launches. A successful `am start` exit alone did not prove the mode.
- The bridge keeps the latest 256 events atomically in its private app storage. Run epochs prevent old acknowledgments with repeated numeric IDs from passing a new test.

`echo-smoke-2` **passed**: T03-3 drew replies 1–6; the phone acknowledged drawn replies 1–5; `monkeydo` exited normally with code 0. The observed USB/simulator round trips were 26–50 ms. These are not Bluetooth latency measurements.

The unchanged `echo-smoke-3` **failed**: no app-start output before its 45-second deadline. ADB forwarding disappeared again and the phone recorded NOT_CONNECTED. Later ADB reported no device at all. USB availability is a demonstrated blocker, but the cause of every earlier forwarding loss is not established. A separate simulator reconnection also aborted natively with `malloc_consolidate(): invalid chunk size`, exit 134. Do not claim a reliable repeated-launch loop or a resolved native SDK issue.

Commands implemented: `build --target bridge|watch`, `run --mode watch-smoke|echo-prepare|echo-smoke`. After bridge update/simulator restart, its ADB menu connection remains a measured human action. One watch-only iteration did reuse the existing connection without phone installation/reconnect.

Evidence: `build/garmin-review/review-T03/{prepared-worker-bridge,echo-smoke-1,echo-smoke-2,echo-smoke-3}/`. Physical 970 installation, actual Garmin Connect Bluetooth exchange, packet headroom, background operation and reconnection remain unverified. T03 and Checkpoint A stay open. The user explicitly prioritized actual OsmAnd data usefulness before further transport work.

## T06 raw-route probe checkpoint — passed; usability assessment remains open

The debug-only Kotlin receiver is under `OsmAnd/src-debug/`, explicitly added only to the debug source set. Its exported manifest entry requires the signature/privileged `android.permission.DUMP` held by ADB shell. It writes only the latest capture atomically in app-private storage. It neither modifies the native router nor queries a second road database.

`CAPTURE_ROUTE` reads the calculated route, exact location-to-segment references, original maneuver offsets, selected road geometry, attached and pre-attached branch geometry, road direction metadata and actual mode settings. Missing/cleared attachment storage, bounded truncation, initialization, recalculation and route/progress changes during capture are explicit. The process-local route object token is **not** presented as a production navigation-generation counter. The diagnostic before/after checks do not substitute for the eventual lifecycle-safe exporter.

`PREPARE_MOTORCYCLE` is a separate shell-only test setup action: it makes the built-in motorcycle profile available and selects it in the isolated test instance. Capture itself is read-only. The setup is performed only with the CLI's explicit `--motorcycle --baseline` options.

The first build failed in unchanged `OsmAnd-java` from the default heap. The final source builds with:

```sh
ANDROID_SDK_ROOT=/path/to/android-sdk \
ANDROID_NDK_ROOT=/path/to/android-sdk/ndk/27.2.12479018 \
./gradlew '-Dorg.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8' --max-workers=2 \
  :OsmAnd:assembleAndroidFullOpenglArm64Debug --console=plain
```

The probe source build passed in 23 seconds (`review-T06-build-checkpoint.log`); the final debug-manifest-only isolation check is recorded in `review-T06-build-commit.log`. The final debug-isolated probe APK SHA-256 is `7c2b1ae063262f436c3c1985defd0b6894c109e65bf3becaea08b05b22371b43`; its final build passed in 25 seconds.

The actual capture command passed on the connected phone:

```sh
PYTHONDONTWRITEBYTECODE=1 python3 integrations/garmin/route_probe.py \
  --install --baseline --motorcycle --out build/garmin-review/review-T06/motorcycle
```

It verifies APK package identity before update installation, uses remote-shell-safe route URLs, waits for the matching atomic response, rejects inconsistent indexed data/stale captures, and produces `route.json`, `summary.json`, `run.json` and self-contained `review.html`. No raw private captures are staged.

Verified motorcycle-mode capture on the public Lazio baseline:

| Field | Observed |
| --- | --- |
| application / derived / base routing profile | `motorcycle` / `motorcycle` / `car` |
| route locations / indexed segment references | 946 / 946 |
| unique selected segment objects | 99 |
| maneuvers | 20 |
| inspected attachment points | 1,044; storage available at all inspected points |
| attached / pre-attached entries | 252 / 1,336 (entries, not unique physical roads) |
| route API whole distance | 26,748 m (distinct from the earlier native core distance metric) |
| capture status | `captured`, coherent, not truncated |
| route JSON SHA-256 | `b78b92af50754d42ee9103e1804f1ecfd24863744edaee7bb9b3b2400dcb0575` |

The exact final APK was also update-installed and captured successfully under `review-T06/commit-check/` (same mode/counts; route SHA-256 `0a58cf1db4cbec158e5e24c09563c357d1e559740f67aa489133489866c86c51`). A second capture without installation or route setup also passed; its full content matches the first motorcycle capture after removing only request ID and capture time. The capture retains the original native/JNI route data. Two right-turn records at indexes 5 and 6 are about 42 m apart along the calculated route. The HTML reviewer was exercised in the permitted browser at maneuver 5 and the slight-left/fork candidate at maneuver 10, including its raw-candidate toggle. It renders actual captured points, selected route and competing road geometry with approach-up orientation. Browser evidence: `review.png` in the local motorcycle output directory.

This is encouraging evidence that useful data exists. **T06 as a whole is not closed:** candidate junctions still need comparison with the underlying map/physical layout; duplicates, filtering and missing-road behavior need review. The diagnostic viewer is not a topology-preserving simplifier or the watch renderer, and crossings of drawn lines alone do not establish connectivity. Active navigation/simulation and production snapshot lifecycle behavior are not tested.

## Portable source setup and next step

`JUNCTION.md` is the entry point for another computer. The current OsmAnd Git root holds all customization, companion code, tooling and authoritative docs; required siblings are recreated from `workspace.lock.json` using `bootstrap.py`. The offline bootstrap check passes for all three pinned inputs. It never resets or overwrites existing checkouts; three regression tests cover this behavior. SDKs, signing keys, device identifiers and raw evidence remain local.

That committed checkpoint is superseded by the simulator/layout-review work below. The user will push manually; future commits still require authorization.

## T04/T05/T06 — fixed junction scene, actual simulator and user review

User clarification: stable next-junction layout, all recognizable road arms gray,
selected route yellow, distance refreshed each second. No moving map/rider marker.
OsmAnd alone chooses and advances the junction. Small optional anticipation is
limited to one second of known route-matched sample delay. Real position cadence
must be measured separately from display refresh. The user selected a meaningful
route on the phone; capture did not replace endpoints/profile or reinstall.

**Real data:** the new read-only motorcycle capture has 163 indexed points,
32 selected segments, 12 maneuvers and API distance 2,986 m. Its local SHA-256 is
`fe56fe0c1f81c04b80c00d59cf65ee47a3fe5c65dc7df0070c7c43cad8fc90dd`.
The same Lazio OBF was copied read-only from the isolated test app; SHA-256
`db01a72e15bdf1cb4e74660e4f88e62f27476216ab71287294ea29d2d91518a0`.
Coordinates, road names and raw data remain under ignored
`build/garmin-review/user-route/`, not tracked fixtures.

Filtered attached turns are insufficient: source inspection confirms one-way
filtering in RouteResultPreparation and profile acceptance in RoutingContext.
The new optional `road-context.gradle` / `RoadContextProbe.java` uses OsmAnd's
existing BinaryMapIndexReader on a dedicated desktop read-only stream, with a
400 m query box, ≤512 roads / 50,000 points, explicit truncation and no router
profile/one-way filter. This adds no Android production code or second database.
The first isolated Gradle task failed from a shadowed Groovy `source` name;
corrected task compiled and ran successfully (12 s, then 14 s batch). Logs:
`user-route/{road-context-build,contexts-build}.log`.

Diagnostic Python conversion clips to 75 m with an 80 m fixed scale, preserves
shared map vertices and original decision indexes, and does not assert topology
for context lines. The three review scenes (original maneuver indexes 3, 6, 7)
contain 29/30/29 paths and 113/90/88 points. Map-context limits are explicitly
32 paths / 48 points per path / 512 total; legacy branch scenes retain 8/24/96.
These bounds are not transport/heap certification. Any overflow or unsupported
grade-separated context yields an explicit limited route-only view. Maneuver 2
exposed the grade-separation gap and was excluded from the full-context gallery;
it has not been fixed or claimed complete.

**Actual watch:** shared Monkey C decoder/state/renderer, recorded input adapter,
pause/frame stepping/speed, fixed diagram and one-second countdown execute in the
real fr970 simulator. Idle/rerouting/stale states clear geometry. Optional distance
estimation is capped, stops at zero and never advances a decision. The live echo
build remains separate. Generated fixtures live under ignored build output.

`T05/user-full-layout-final/` passed using the actual captured scene. Its trace:

```text
JUNCTION_START build=T05-2
JUNCTION_DRAW seq=1 state=active mode=map_context paths=29 anchors=2 distance=118 elapsedMs=4
JUNCTION_DRAW seq=2 state=active mode=map_context paths=29 anchors=2 distance=108 elapsedMs=1013
JUNCTION_DRAW seq=3 state=active mode=map_context paths=29 anchors=2 distance=98 elapsedMs=2009
JUNCTION_DRAW seq=4 state=active mode=map_context paths=29 anchors=2 distance=88 elapsedMs=3009
```

The route geometry is real; progress, speed, fix ages and lifecycle events in this
replay are SYNTHETIC. This does not establish a continuous OsmAnd position feed,
real GPS cadence, live navigation simulation or phone-to-watch delivery.
`run.json` records PRG/capture/generated-source/frame hashes. Repeated deployments
reused the simulator without phone installation, ADB forwarding or menu actions.

**Checks:** 42 Python tests pass. Eleven real Monkey C tests pass under
`T05/full-layout-tests/`, including rejection/freshness/generation, geometry ownership,
bounded distance prediction, stop/zero and context capacity/connectivity rules.
The initial test wrapper falsely failed because SDK 9.3.0 emits exit 1 even on
success and uses a different result summary. Calibration under
`T05/test-runner-calibration/{pass,fail}/` proved BOTH known pass and intentional
failure return 1; their complete summaries differ. The corrected checker requires
positive matching counts and an all-pass summary and preserves the raw code.
It rejects missing/inconsistent/failing summaries and crash exit codes.

The old temporary Linux WebKitGTK library directory had disappeared. Restoring
hash-verified official Ubuntu packages into the persistent user cache recovered
actual SDK startup; no system packages were changed. URLs/versions/hashes are in
`integrations/garmin/linux-runtime.lock.json`; setup is documented in its README.

**Visual review:** `preview.py` produced three SVG/PNG watch-layout examples and a
coordinate-linked HTML gallery under `user-route/watch-review/`. The gallery was
opened in the permitted browser at `http://127.0.0.1:8766/index.html`; its accessible
state contains all three images and four expected coordinate links. PNG previews
were inspected locally. They use actual scene geometry and watch transforms,
colors and strokes, but approximate fonts: they are NOT simulator screenshots.
The user will open OpenStreetMap links and assess the junctions. Do not record that
review as passed before feedback. Actual simulator drawing callbacks remain
distinct from pixel/physical-watch approval. The simulator is left on a held
review scene (`T05/user-layout-held/`) when that final launch passes.

**Next:** incorporate the user's geometry feedback, resolve grade-separated and
roundabout layout coverage, then implement/measure a lightweight route-matched
progress probe with OsmAnd desk simulation. Target 1 Hz fresh phone progress,
measure real fix ages and transport delay, and only then reconnect live delivery.
T04 full envelope, T07 production Java geometry/lifecycle, T08/T09 live exporter,
physical-watch/Bluetooth checks and end-to-end field validation remain open.

### User visual feedback — omit non-motor roads

The user inspected the previews/map links and identified cycleways/footpaths
appearing misleadingly as solid roads. They explicitly authorized filtering those
out and deferred traffic-light/stop-sign symbols. The diagnostic display filter
now uses highway class plus motorcycle/motor_vehicle/vehicle/access precedence,
preserves motor-permission overrides, tracks/service roads and the yellow route,
and records omission reasons. Dashed map styling is not itself a filter. It does
not decide country-specific or conditional legal access.

The same desktop OBF queries were rebuilt with access fields and an explicit
`accessTagsVersion:1` marker; older extracts are rejected until refreshed. Build
passed in 12 s (`user-route/contexts-filter-build.log`). The three review scenes
changed from 29/30/29 to **24/14/16 paths**, with 94/47/52 points. Their endpoints,
decision indexes and yellow selected geometry are preserved. **45 Python tests
pass**, including class defaults, access precedence/overrides, unpaved-track and
restricted-road retention, and unchanged selected route. The unchanged watch
decoder/state still has eleven real passing tests; the filtered replay is rebuilt
and checked separately under `T05/user-layout-motorcycle-filter/`.

The local gallery at port 8766 is regenerated with the same coordinate links and
filtered layouts. Traffic lights/stop signs have NOT been added. Traffic lights
are a plausible junction landmark if associated with the correct approach;
stop-sign direction needs particular care. They remain a later design question.

## Offline Java geometry and optional exporter checkpoint — 2026-11-06

The user authorized continuing without the phone. This phase has used no ADB,
installation or route changes. `JunctionGeometry` owns immutable route/decision/
road/scene data; `JunctionCompiler` implements fixed approach-up projection,
anchored simplification, edge clipping, motor-road filtering and explicit limits.
`JunctionRoadReader` opens dedicated worker-owned OBF streams and bounds reads;
it never queries ResourceManager's shared streams. Grade-separated context and
dateline map-query wrapping remain explicit limited cases.

Ten geometry, four cache and two fix-clock JVM tests passed. Tests cover original
indexes, shared vertices, clipping through/outside the circle, access overrides,
capacity/grade fallback, ownership, deterministic output, roundabout metadata,
dateline distance, reroute/pause/cancel/off-route invalidation, stale worker
rejection, one worker slot, stable geometry across progress and monotonic fix age.
Commands/logs: `T07-java-tests.log`, `T08-offline-build.log`; reproducible wrapper:
`dev.py check --suite geometry --out build/garmin-review/T07/host-check`.

The desktop `JunctionCaptureRunner` invokes the SAME Java reader/compiler intended
for Android on the saved user route + same OBF. Four scenes were generated under
`T07/java-scenes/`. The three approved scenes contain 24/14/16 paths and 95/48/51
points. Original decision anchors match the Python prototype exactly; measured
maximum vertex-to-corresponding-polyline distances are 0.0743 / 0.0989 / 0.8740 m
(`T07/comparison.json`). The fourth remains explicitly route-only for grade
separation. The initial desktop adapter build failed from an ambiguous `Path`
import; its corrected build passed in 12 s (`T07-java-capture.log`).

Actual watch replay accepts precompiled Java scenes via `--scene`; no Python
geometry conversion is involved in this path. `T07/watch-java-scene/run.json`
passed and records a real draw: map_context, 24 paths, 2 anchors, 454×454. Distance
samples remain explicitly synthetic. This is simulator execution, not a physical
watch/phone integration or pixel approval.

The optional API Bundle uses `navigationSnapshot` without changing constructors
or existing turnInfo/keys. Its v1 wrapper carries sceneJson (same scene fields),
capturedElapsedMs and exportAgeMs; all clock-long fields stay phone-side. Eight
Robolectric Parcel checks passed on API 24 and 36: current round trip, old writer /
new reader, new writer / old reader, absent-field clearing and wrapper ownership.
Robolectric 4.17 initially failed Jetifier on bcprov 1.85's class version 69;
pinning test-only Robolectric 4.16.1 resolved it. Logs:
`T08-api-parcel-tests.log` (failed), `T08-api-parcel-tests-compatible.log` (passed).
Test source is under `OsmAnd-api/test/java`, explicitly separate from production's
custom `src` root. These are actual host Android Parcel checks, not phone Binder
interruption tests.

`JunctionSnapshotProvider` serializes lifecycle observation on the UI queue, bounds
the caller's observation wait at 200 ms, copies route data under the routing lock,
uses one geometry worker and validates the current route/junction/state before
publishing. Gson serialization is outside the routing lock. Busy UI returns no
snapshot instead of cached old guidance. Pause/off-route/recalc invalidate geometry.
Live anticipation remains OFF pending real timestamp/projection verification.
An earlier provider/API/app revision assembled successfully in 1m13s; final edited
source build is still required before closing this offline checkpoint.

No claim yet: actual GPS/progress cadence, roundabout progress semantics, Android
UI/Binder lifecycle, physical Bluetooth, screen-off behavior or physical Garmin
execution. Next work is bridge/watch delivery gating, source age conversion and
final-source builds. Keep hardware gates open.


## Final offline implementation checkpoint — 2026-11-06

This section supersedes the earlier pending final-build/delivery notes. No phone
access, ADB, installation, endpoint changes or route replacement was performed.
All changes after `0c6b7f8` remain uncommitted pending a new user commit request.

**Final builds:** `offline-final-root.log` records a successful 29-second Android
app/API build, Parcel checks, core checks and saved-route Java compilation. The
source includes the final bounded route-window provider and anchor-relative
cumulative geometry; subsequent additions were two test fixtures/tests only.
`offline-final-bridge.log` records successful bridge assembly, seven host tests
and lint (0 errors, 3 advisory warnings). APK identities were read from the build
artifacts without accessing a device: `net.osmand.plus.junction` (ARM64) and
`net.osmand.junction.bridge.debug` (version 2 / 0.2-navigation). These are separate
from the user's F-Droid app. The bridge artifact is named
`integrations/garmin/bridge/build/outputs/apk/debug/JunctionBridge-debug.apk`.

**105 passing tests:** 53 Python, 20 JVM geometry/cache/fix-clock, 8 Android host
Parcel (API 24/36), 7 bridge and 17 actual Monkey C tests. The 30 protocol tests
are a subset of the 53 Python tests, not an additional count. Evidence:
`offline-checkpoint/python-tests.log`, `offline-final-geometry/check.json`, API
and bridge JUnit XML, and `offline-final-watch-tests/check.json`. SDK exit 1 is
accepted only with the previously calibrated complete matching all-pass summary.
The schema check in `T04/schemas.json` also validates both schemas and three
contract examples. Aggregate report `offline-checkpoint/summary.json` records
report/artifact hashes, APK identities and open gates; all evidence paths here
are relative to ignored `build/garmin-review/` unless stated otherwise.

**Portable real-data tests:** two PUBLIC baseline native route windows and raw
OBF contexts are under `OsmAnd-java/src/test/resources/junction/`, with source/map
hashes and OSM/ODbL attribution. They test independently known native TR/TR and
fork decisions and geometry direction, without the private route or full OBF.
A million-point source test confirms only a bounded local window is copied.
The desktop runner asserts exact full-route/window output equality on all four
saved user examples. Current outputs in `T07/java-final-scenes/` preserve approved
24/14/16 paths (95/48/51 points); the grade-separated example remains route-only.

**Actual simulator:** production `navigation.jungle` compiles with the final
source (`offline-final-navigation-build/build.json`, T09-1). A fresh held replay
from the final Java output passed under `offline-final-java-watch/`:

```text
JUNCTION_START build=T09-1
JUNCTION_DRAW seq=1 state=active mode=map_context paths=24 anchors=2 distance=118 elapsedMs=0
JUNCTION_FRAME build=T09-1 width=454 height=454
```

The client is retained for inspection. This is actual simulator drawing execution;
it is not a screenshot/pixel review, live position evidence or physical-watch
validation. Replay distance/progress samples remain synthetic.

**Delivery implemented, hardware verification open:** the optional app-info Bundle
is compatible with old callers; a read-only provider observes lifecycle on the UI
queue, uses a single geometry worker and rejects obsolete results. The bridge's
user-started foreground service/Start-Stop UI binds only the separate development
OsmAnd identity. Requests have bounded epochs/deadlines, one pending work/send
slot, typed scene decoding and drawing acknowledgments. Age conversion preserves
source/fix/progress age; stale/unsupported/unavailable sources clear guidance.
The existing API returns null both for denied access and source failure, so the
bridge honestly reports that ambiguity. Live speed/anticipation stays disabled.

**Simulator failure boundary:** early real-navigation/no-phone launches stalled
native SDK communication/client termination; an epoch-string correction and
first-tick deferral did not establish a complete transport fix. Only task-owned
simulator/client processes were recovered; no user hardware or simulator state
reset was used. The bounded `navigation-smoke` uses the SAME input initialization
and renderer but explicitly disables the transport timer, draws and exits normally
through the SDK (`T09/navigation-bounded-startup/run.json`). Its pass proves that
limited startup path only. Production transport stays an open hardware gate.
Do not repeatedly deploy unattended live input with no phone and treat a compile
or startup-only pass as a communication pass.

**Next checkpoint:** update-install the two APKs without uninstalling, preserve the
selected route, enable OsmAnd connected-app access once and exercise its current
route simulation. Grant bridge Nearby Devices permission through Start, then
measure source observation/fix/progress cadence, age semantics, roundabout distance
and advancement, permissions/Binder interruption, foreground/screen-off behavior,
reconnect and real message size/headroom. Physical Bluetooth/sideload/readability
remain separate gates. Grade separation and complex roundabout/coverage tests
also remain open; traffic-light/stop-sign symbols stay deferred.


## Waydroid access checkpoint — 2026-11-06

Waydroid was installed by the user/another model. Container service was active;
starting `waydroid session start` booted Android successfully. API 33 reports
`x86_64,x86`, boot complete, and no initial `net.osmand` packages. The first
explicit-target ADB connection failed authentication. The user approved the
Android trust dialog; subsequent explicit-target shell commands passed without
root. The normal Waydroid administrative shell requires a sudo password and was
not used; no system privilege changes were needed.

The verified existing `JunctionBridge-debug.apk` installed successfully and its
NavigationActivity launched cold (`Status: ok`, 275 ms) with a running process.
Garmin transport was not started. Physical-phone ADB/default configuration was
not used. Private Waydroid address/config and environment results are in ignored
`build/garmin-review/waydroid/`. The first x86 OsmAnd build passed in 10m18s under
`x86-build.log`. Its APK identity was checked with aapt: net.osmand.plus.junction,
version 5550, x86/x86_64. Installation and MapActivity cold launch passed; after an
8-second startup observation the process remained running with no fatal exception
or fatal-signal marker in its process-scoped recent logs. `osmand-launch.json`
records the APK hash/size and limited verdict; raw logs are adjacent. This proves
installation/launch, not native route calculation or full navigation behavior.

The existing offline map was copied into a dedicated Android Download/junction-desk
folder. Android-side SHA-256 exactly matches
`db01a72e15bdf1cb4e74660e4f88e62f27476216ab71287294ea29d2d91518a0`.
It still needs app data-directory placement/indexing. Next: prepare map/profile and
reuse the saved meaningful route's inputs, then verify route calculation,
simulation, optional snapshot export/cadence and only then Garmin exchange.
No further human action is currently known to be required for Android-side setup;
actual watch hardware and visual judgment remain separate gates.


## Waydroid native navigation / actual API checkpoint — 2026-11-06

The user authorized unattended work and asked to minimize remaining physical
checks. No physical-phone access or system permission changes were used. The
existing Android debugging trust approval was sufficient. Waydroid's run-as fails
with a supplementary-group restriction; DEBUG-only evidence is now written to the
isolated apps' own external files directories instead. Debug receivers require
DUMP, accept a fixed current-route scenario/operation allowlist, and cannot take
arbitrary paths, packages or coordinates. Both OsmAnd receivers are absent from
the generated release merged manifest; bridge release separation is checked too.

A native motorcycle route was recalculated from the saved user route's endpoints:
162 points / 11 maneuvers (the original capture had 163 / 12). This is actual native
routing, not GPX-following or desktop-generated geometry. Repeating setup produced
a new route identity with progress reset, retaining maps, Android permissions and
connected-app settings across update installs. An update test caught an activity-
launch/initialization race; the runner now waits for actual profile readiness and
a NEW route identity at progress zero. The failed initial attempts remain in the
ignored evidence directory, not overwritten as passes.

Evidence root: ignored `build/garmin-review/waydroid/desk/`. First lifecycle run:
46/46 actual getAppInfo Binder samples decoded through the PRODUCTION bridge codec.
Pausing cleared geometry; freezing fixes increased age instead of resetting it.
`watch-lifecycle/` replays those actual packets unchanged (including distance,
source order and ages) in the real fr970 decoder/renderer. It completed normally,
showing active, unavailable during pause, and stale_source / POSITION OLD after
fixes stopped. `watch-transition/` completed another 20 actual packets across close
junction/roundabout transitions; sampled used heap peaked at 392824 bytes with
389056 bytes free. This is simulator trace-fixture memory, not physical battery or
production single-scene heap evidence. Existing 17 Monkey C regressions also pass.

The user's journey was sampled in two recorded phases (331 + 151 samples) through
arrival, which cleared route/following/simulation normally. Within the continuous
331-sample phase: median polling ~1.000 s, native fix interval 1500–1501 ms, median
Binder round trip 5 ms / maximum 128 ms, largest raw snapshot JSON 2883 bytes.
The separate-phase sampling gap is not a continuous-delivery pass. Source generation
order and fixed geometry within generations passed; live anticipation stays OFF.
Native roundabout guidance retains its entry anchor at distance zero until OsmAnd
advances beyond the maneuver; this is not independently advanced by the companion.

A named synthetic detour fed positions into the REAL location/routing pipeline:
151 diagnostic samples at 5 Hz saw 16 off-route samples, 10 recalculating samples
and 3 route identities. Geometry was absent during recalculation; source order
never regressed. `reroute-2/measurements.json` records the pass. Permission revocation
returned the existing ambiguous null API result; restoration recovered decoding.
Cancellation produced idle with zero paths. Force-stopping the source followed by
actual bridge re-binding recovered a NEW source session without MapActivity;
`permission-cancel-restart.json` records the pass. This tests actual Binder behavior,
not the production Garmin service's Bluetooth reconnection.

Nine exported scene geometries match the desktop Java compiler EXACTLY (anchors,
paths, mode, road name, maneuver and scale; runtime progress excluded), recorded in
`android-java-parity.json`. A local gallery at http://127.0.0.1:8767/index.html has
five full motor-road layouts first, then four explicitly limited grade-separated
route-only views. SVG/PNG previews use approximate fonts and are NOT simulator
screenshots. Coordinate links let the user compare OpenStreetMap; personal scenes,
coordinates and raw logs remain ignored. The page was opened and its nine images /
map links inspected in the permitted browser. Human correctness/readability approval
is still pending. Traffic-light/stop-sign symbols remain deferred.

Current additional run: a 30-minute Android-framework screen-off source test on the
PUBLIC baseline route is running; no endurance pass is claimed yet. Waydroid power
reports Dozing, but this does not reproduce physical GPS, kernel suspend, OEM power
management, battery use or API 34+ foreground-service policy. The normal bridge
service starts in explicit tethered mode and its port is forwarded without rebinding
another target. Its SDK currently reports NOT_CONNECTED; no live Garmin delivery
pass is claimed. Recorded watch replay and real Android API delivery remain separate.


### Final unattended results and cleanup — 2026-11-06

The PUBLIC-route Android-framework screen-off run completed in 1800.09 s, with
1801/1801 decoded samples and following mode throughout. `screen-off-30min/measurements.json`
passes: median poll interval 1.00006 s / maximum 1.203 s; native fresh-fix interval
1500–1501 ms; median API round trip 2 ms / maximum 7 ms; source-age maximum 4 ms,
fix-age maximum 1297 ms, zero freshness gaps >5 s. All 12 observed geometry
generations stayed fixed while distance decreased. The source route identity
stayed constant. Projection and fix timestamps matched exactly in all 1801 samples.
Anticipation remains OFF: these are native simulation timestamps, not measured
physical GPS behavior. This is a Waydroid API 33 framework pass, not physical
kernel suspend/OEM Doze, battery, GPS, Bluetooth or newer Android FGS-policy proof.

A third actual-packet watch replay (`watch-reroute/`, 39 packets) completed normally,
including native recalculation clearing and new generations; its trace comes from
the actual 5 Hz diagnostic recording after synthetic detour input. `--trace` playback
preserves original scene values/order/ages and exits normally. The exact one-frame
`review/held-1.json` is now paused in the real simulator (`watch-held-final/`):
24 paths, two anchors, recorded distance 125 m, 454×454. It is clearly labeled TEST
REPLAY / PAUSED and freezes logical time; it is not a live phone feed. The gallery
at port 8767 remains open/served, with five full layouts then four limited views.

Capacity verification distinguishes heaps: the unit-test runtime reports a larger
heap, so its passing 512-point ownership/bounds test alone is insufficient for
normal-app headroom. `watch-normal-heap-capacity/` ALSO passed actual decode/render
and normal exit under the normal fr970 app heap: 32 paths / 512 points / 4 anchors,
sampled 63072 bytes used / 718808 free. That drawing is explicitly SYNTHETIC and is
not part of the mapped junction gallery. The normal held real scene sampled about
57 KB used / 724 KB free. These are sampled SDK heap observations, not battery or
physical-watch measurements.

Four added bridge tests use Garmin companion SDK 2.4.0's ACTUAL Serializer, the same
method called by sendMessage. Integer/nested container types, Unicode names and
negative replies round-trip exactly. All 482 recorded user-journey scenes round-
trip in production reply envelopes with a maximum-length stress epoch/request;
maximum encoded bytes 3736 / limit 16384 / headroom 12648. The full 32-path/512-point/
four-anchor case with distinct maximum-length UTF-8 IDs/metadata encodes to 14577,
leaving 1807 bytes. This is serialization/limit evidence, not measured radio traffic.
`verifySdkSamples`, `sdk-wire-report.json` and bridge JUnit XML reproduce it.

Final automated regression counts: 65 Python, 20 JVM geometry/cache/clock, 8 Android
Parcel, 11 bridge (including four real SDK wire tests), 18 actual Monkey C = 122.
The normal-app capacity smoke and three actual Android trace replays are additional
integration evidence. Root x86 app build and both release merged-manifest checks
pass. Bridge build/tests/lint pass (0 errors, 3 advisory warnings). Personal data,
SDK extracts, signing keys/config and generated artifacts remain out of Git.

The standard bridge foreground service started successfully in explicit tethered
mode and the verified Waydroid port forwarding was established with --no-rebind;
the peer still reported NOT_CONNECTED, so no live Android→Garmin SDK delivery pass
is claimed. The SDK shell's help/CIQ commands were inspected; no supported tethered
start command was found. Its --list_transports probe itself exited -11 while normal
help commands worked; this does not prove a failure in our messages or establish
a simulator transport fix. Native UI automation is unavailable; no workaround to
its restrictions was attempted. This remaining SDK integration check can still be
done at a desk; it is NOT inherently a motorcycle/field-test requirement.

Cleanup passed: public simulation canceled, temporary simulation settings restored,
normal tethered service stopped, ONLY the verified task-owned forwarding removed,
Android display awakened. The meaningful saved user route was recalculated/restored
in Waydroid (162 points / 11 maneuvers) in planning mode. No physical-phone state was
accessed. The exact full junction is left paused in the watch; gallery server stays
bound to localhost. All source/docs are staged when this checkpoint closes; no new
commit or push is authorized. Next: user review, grade-separated/complex geometry
coverage, bounded live SDK integration, then physical-only behavior/readability.


## Current checkpoint — full context and connected Rome demo (2026-11-06)

Supersedes earlier grade/transport limits for the MEASURED scenarios. T07c passes:
comparison examples 1–5 preserve exactly the approved visual geometry; former
limited examples 6–9 now have 28/35/20/17 paths, respectively. Nine Android geometries
exactly match the desktop shared compiler on the SAME active route. Building
passages remain ordinary level zero; bridge/tunnel drawing order preserves all
alternatives. All four replacements draw in the actual normal Garmin app.
Ten comparison layouts and seven new Rome layouts have coordinate-linked previews.
Human approval of the new replacements remains separate from callback evidence.

Native simulation startup recalculated the route (163 →162 points), changing its
identity and shifting indexes. The active route was captured before matching scenes;
no coordinate links use the stale capture. desk.monitor now saves coherent native
captures per identity and rejects identity races. Review numbering follows existing
coordinates, preserving example IDs even when indexes shift/missing scenes occur.

The user then requested a genuinely CONNECTED demo using their newly supplied
Rome endpoints. Actual full nested replies exposed SDK 2.4.0's unconditional
floor(bytes/600)-second tethered delay: a 2621-byte reply slept four seconds, outside
the unchanged three-second request deadline. Some smaller scenes alternated between
valid drawing and POSITION OLD. No threshold was relaxed or road removed.
JC1 lossless ByteArray delivery at the SDK boundary fixes the measured route;
see integrations/garmin/wire.md for the full format, alternatives and residuals.

FINAL actual connected run: ignored `rome-challenge/compact-live/summary.json`
relative to build/garmin-review. 241 source samples, seven stable geometry
iterations with decreasing distance, 217 full watch draws, 217 matching subsequent
Android DRAW_ACK events, zero expiry draws between first/last active layout.
Draw interval median1001 ms / min910 / max2001. Maximum actual SDK packet466 bytes
(body453), ZERO simulated BLE sleeps. Native fix intervals1500–1501 ms. API median4 /
max90 ms. Native simulation reached arrival and stopped; the watch cleared to idle.
This is the REAL OsmAnd/Binder/production bridge/SDK request/reply/draw/ACK chain,
not replay or a substitute messaging backend. Anticipation stays OFF (speed zero).
Physical GPS/Bluetooth/watch, OEM sleep and newer Android FGS rules remain gates.

The public golden tests compare complete ordinary/layered Unicode scenes across
independent Python encoding, Kotlin and actual Monkey C decoding; the real SDK
round-trips them as MonkeyByteArray. Every truncated prefix and trailing/unknown
version/noncanonical data is rejected. Invalid UTF-16 is rejected by Android
instead of silently altering names. Maximum layered stress compact wire5762 bytes
(vs legacy15440), safely below16384, but its tethered delay still exceeds our
navigation deadline. Compact encoding alone does NOT establish 1 Hz for every
allowed maximum-size scene. Header-stress serialization of241 Rome samples has
compact max641; normal runtime epoch/header yields the measured max466 above.

Regression totals now77 Python +25 JVM geometry/cache/clock +8 Parcel (unchanged
API code) +15 bridge +23 actual Monkey C =148. Root x86 build passed after level
changes; final compact bridge builds/tests pass. NORMAL fr970 40-path/512-point
layered decode/render passed before compact encoding; current live compact render
covers actual8–25-path scenes, not a maximum binary-packet normal-heap test.
Installed demo APK/hash and watch build are in summary.json. Final bridge source
adds invalid-Unicode rejection after that demo APK; host build/test passes, valid
Rome-path behavior is unchanged, and no further install interrupts the connection.

Separate failure/limit: eager64-frame Rome replay OOMed under normal app heap;
its current frame-count bound does not bound decoded memory. Do not call that a
successful full replay. The user explicitly prefers live connected demonstration.
Background debug FGS start was rejected; opening the bridge activity first fixed
it without permission/system changes. Starting watch sends before SDK connection
caused native errors/exits; establish the real SDK connection FIRST. One user menu
Start remains necessary with current UI tooling after connection-breaking updates.
The current connection is intentionally left intact after arrival for iteration.

The user now requested a checkered destination marker, an arrival screen and
opt-in automatic startup. They chose KEEPING THE BRIDGE SEPARATE. T12a tracks that
next slice; none of those new behaviors is implemented/claimed by this checkpoint.
No SDK binaries, user coordinates, device IDs or keys are staged. No commit/push.

## Fresh-host continuation and restart (2026-11-06)

The ignored local `build/garmin-review/HANDOFF.md` records a later fresh-host
checkpoint: the actual tethered Rome journey delivered successful sends and draw
ACKs at about 1 Hz, and `desk-rome/t12a-arrival2/` captured 1501 native samples,
including destination in 238 samples and native arrival in 788. The watch drew
the arrived state 166 times. These are simulator observations, not physical BLE,
GPS or watch readability. Auto-start end-to-end was interrupted at that checkpoint.

After another desktop restart, Waydroid's visible UI was restored, its explicit
configured target was verified as Waydroid, and the saved Rome route recalculated
with 182 points and 12 maneuvers (`resume-prepare/`). With auto-start enabled and
the bridge stopped, starting native simulation produced `AUTO_START authenticated
OsmAnd caller` and `SOURCE_BOUND`. The normal transport then reported
`GCM_NOT_INSTALLED`, so this is not a watch-open or physical Garmin Connect pass.

For tethered recovery, the exact Waydroid `tcp:7381` forward was verified and the
separate bridge was started in tethered mode. The SDK reported NOT_CONNECTED and
an Android IPv6 listener was observed on port 7381. The user reported a repeating
simulator ADB error even after the forward was verified. The simulator was restarted
with the configured Android SDK tools on PATH; connection and watch opening remain
unverified. Preserve this failure boundary and establish CONNECTED before running a
sending watch app. No physical phone was accessed.

Subsequently, a local TCP probe reached the SDK but may have caused an overlapping
disconnect; the tethered service was restarted. A background debug restart was
rejected with `ForegroundServiceStartNotAllowedException`; foregrounding the bridge
activity allowed it to start. The user selected the simulator connection menu and
the bridge reported `DEVICE_STATUS CONNECTED`. The production navigation watch app
then drew live `map_context` scenes with 11 paths, with observed distance decreasing
from 430 to 374 m. This is live tethered delivery after restart, not recorded replay;
pixel correctness and physical behavior are not established by callbacks. The map
activity was brought back into view. Automatic watch opening remains unverified.

## Physical desk test started (2026-11-06)

The user connected an API 37 ARM64 phone and a paired Forerunner 970. The installed
development OsmAnd signing certificate matched the new ARM64 build; `install -r`
succeeded and the app opened, without changing the saved route. The old development
bridge's certificate did not match this host's key, and its installed version was
the old echo prototype. A separately named `Junction Bridge Test` package was built,
its bridge unit tests passed, and it was installed alongside the old bridge. This
alternate identity requires separate OsmAnd consent and manual bridge startup; it
does not test the normal bridge's automatic startup. See the integration README.

After a power interruption, the user reconnected the watch in MTP mode. The verified
fr970 navigation PRG was copied into the empty visible `GARMIN/Apps` root without
overwriting a file; the reported size matched 134044 bytes, then the MTP volume was
unmounted. This proves transfer only, not watch installation, rendering, BLE or
navigation. The phone and watch share a single USB connection and must be connected
in turn. Continue with phone reconnection, watch app launch, connected-app consent,
real Garmin Connect transport and a user-selected simulated route. Do not access or
replace the personal OsmAnd installation or alter its route.

After reconnecting the phone, the user confirmed Junction is available on the
physical watch and manually opened it. The bridge runs with nearby-device and
notification permissions, sees one watch, and logs repeated Garmin SDK send
successes over the real phone/watch connection. The requests currently return
`permission_or_source_error`; the development OsmAnd had no calculated route and
simulation had not been started. The watch reports waiting/no route. Thus physical
transport is observed, but actual route rendering, data-access consent and automatic
watch opening remain open. The user was asked to grant the separate test bridge's
My location group in OsmAnd Plugins and choose/start a simulated route.

The user enabled access and started an 82-point car-profile simulation. On the
real phone and watch, the bridge logged `source=ok`, successful sends and active
draw acknowledgments. The user observed distance lag and intermittent `DETAIL
LIMITED` after turns. A 35-sample read-only capture on a restarted simulation
found 31 `map_context`, three `layer_context`, and one active `geometry pending`
sample; fix and projection timestamps matched 35/35, simulated speeds 13.3–27.7
m/s. These are indoor simulated fixes, not proof of physical GPS semantics. A few
observed physical SDK sends took about one second; this is not a throughput study.

The exporter now supplies speed for bounded watch anticipation only for valid
speed and matching positive fix/projection timestamps. It still exports unmodified
distance, and the watch applies the existing one-second cap once. The ARM64 app
build and geometry/clock checks passed, and the matching-signed development app
was updated. Actual behavior after this change needs a new run. The watch renderer
was changed at the user's request: 20% greater scale, more screen space, no normal
JUNCTION or MOTOR ROADS labels; partial-data warnings remain. Pending geometry says
LOADING JUNCTION rather than implying a phone connection failure. This does not
reduce the worker's actual preparation time. Watch build and regression checks
passed. The final navigation PRG was copied to the physical watch over MTP, its
reported 134220-byte size verified, and the volume safely unmounted. Watch launch,
the new physical layout and distance comparison are pending user verification.

After the watch update, Garmin Connect stayed paired but the watch and bridge
initially waited without requests. The user closed Junction, stopped and restarted
the bridge, then reopened Junction; physical SDK sends and watch acknowledgments
resumed. After the user restarted simulation, active map-context delivery resumed.
A read-only bridge snapshot showed matching fix/progress age 364 ms and nonzero
speed 342 dm/s from the updated exporter. This verifies the speed is delivered to
the bridge, not that the displayed distance agrees with the phone or that real GPS
speed/timestamps have been validated. The user reported that the enlarged physical
watch layout looks better and that the distance follows the phone during simulation.
This is user visual feedback from an indoor simulated route; real GPS, riding
readability, reconnect robustness and battery/background behavior remain separate.

The user observed unused black space at the sides and requested a more zoomed,
full-round layout with roads twice as wide. The prior renderer mapped the exported
80 m radius to 39.6% of the display width and clipped the drawing to a rectangle;
the compiler itself clips context to a circle. The new renderer centers that circle
and maps its radius to 50% of the display width, removes the rectangular clip,
doubles gray/yellow road widths and their casings, and draws distance/name over the
roads. It retains all exported paths and the partial-data warning. The watch build
and simulator regression checks passed; actual physical transfer and visual review
are pending. Greater scale can crop roads outside the display and thicker casings
may obscure nearby alternatives; the physical review must assess that tradeoff.
At the user's request, a paused Garmin simulator replay was generated from an
actual phone-simulation snapshot (20 paths, layered context). The simulator's
454×454 drawing callback passed; this is recorded input, not live transport or
physical-watch pixel approval. The user reported that this simulator layout looks
good. The first replay attempt rejected missing provenance; the local
review wrapper now records the SHA-256 of the actual snapshot collection.

## Navigation-start prompt (2026-11-07)

The user manually transferred the full-round watch build and reported that it
works well. OsmAnd now offers to open the installed bridge on navigation start,
with a per-profile option to remember automatic startup. Debug OsmAnd prefers the
separately installed physical-test bridge over the older normal bridge. The
following-mode transition now calls the starter after the following state is set.
Physical prompt, bridge startup, Garmin watch-open behavior and connection still
need an end-to-end check; a watch confirmation may be required.
The ARM64 OpenGL debug APK build passed, including OsmAnd-java tests. Output
metadata confirms `net.osmand.plus.junction`; APK SHA-256 is
`751ebafe9c25f50c9fb69bda0a1c914e518f9ccef3324c7e5b777384668feb9d`.
The user later authorized the phone update. The matching separate development
package was updated successfully with `adb install -r`; the installed base APK's
SHA-256 matched the build. The navigation prompt and watch connection have not yet
been exercised on the phone, and no route was started or changed for this update.

## Physical ride crash investigation (2026-11-07)

The user reported Junction crashed a couple of times during a test ride. The
connected Forerunner 970 was inspected read-only through KDE MTP; its visible
`GARMIN/Apps/LOGS` directory was empty and `GARMIN/Debug/err_log.txt` was zero
bytes. The available backup and RAM dumps had old timestamps and were not evidence
of this ride. No cause has been established; the phone's recent Android logs and
symptoms should be checked, and a reproducible crash captured before changing the
watch build. No watch files were modified.

The user clarified that the watch returned to its watch face. On the connected
phone, the Android crash buffer contained no Junction crash; the Bridge process
exit history had no crash, and its foreground service was running at inspection.
Recent filtered logs contained no Bridge delivery events, so neither a watch
exception nor its cause can be inferred. An older OsmAnd low-memory exit was
recorded on November 6, but cannot be tied to the reported ride. Unrelated raw
phone logs collected during inspection were removed. Further diagnosis requires
reproducing the exit with fresh watch and phone evidence; the watch's empty crash
folder alone does not establish whether it crashed or exited another way.

## Fixed simulator endurance suite (2026-11-08)

The user authorized entirely simulated testing with visible Waydroid and the
actual Garmin simulator, initially all directed pairs of five private Rome points,
then only the five routes with most turns. Native OsmAnd motorcycle calculations
completed for all 20 candidates. Frozen active order is R002, R014, R003, R007,
R015, with 28/27/25/25/23 non-straight instructions respectively. Straight C and
arrival are excluded; slight/keep instructions count, ties use route ID. The other
15 are parked. Actual native route captures supply distance and journey estimates;
simulation estimates use distance / 10 m/s. The active simulation total is 3.0053 h
before setup. This is an estimate, not an executed completion measurement.

Separate private reports `sim-suite-rome/routes.md` (active five) and
`all-routes.md` (20 candidates) contain points, lengths, native times, fixed-speed
times, cumulative completion estimates and what the scenarios exercise. Manifest,
selection and capture hashes freeze the planned inputs; installed source/bridge
APK and routing-map hashes are checked during execution. All these files remain
under ignored `build/garmin-review/`; no coordinates or runtime targets are tracked.

`sim_suite.py` implements create/plan/select/prepare/run with an explicit verified
Waydroid-only target. The production navigation input/decoder/renderer are used
through live tethered SDK delivery. A test-only input subclass samples memory
every ten seconds, retains no replay frames, and exits at the requested duration.
Log tails and recent draw/ACK correlation buffers are bounded. Results are atomic,
samples/logs flushed, process identities checked, and unexpected SDK/client/log
termination, active draw/ACK gaps, route timeouts and fatal events are preserved
as distinct failures. A route pass requires native arrival and matching active
and arrived drawing acknowledgements. No crash-recovery/relaunch loop is added.
Normal navigation-start prompts are bypassed by putting the already-running bridge
Activity in front only during debug simulation start; prompt behavior is not tested.

Cold preparation still requires one manual Garmin Connection → Start action.
The user performed it; actual CONNECTED was captured in `prepare-01/ready.json`.
The retained connection supported successive test app launches without a second
click. This does not prove recovery after bridge/simulator restarts. The local
`start-test.sh` wraps the runner in a sleep inhibitor; no persistent host power
policy was changed. Commands and failure boundaries are in
`integrations/garmin/SIMULATOR_TESTS.md`.

Executed checks:

- X86 debug APK build passed, including the debug capture's native
  `remainingTimeSeconds` and loaded `routingMaps` fields. Only the isolated
  Waydroid development app was updated; all 20 native captures contain these data.
- Bounded live observer compiled for fr970 with the normal application heap.
- `PYTHONDONTWRITEBYTECODE=1 python3 -m unittest discover -s integrations/garmin/tests -q`
  passed all 95 tests (15 new suite tests), including private input validation,
  deterministic selection, forward ownership, bounded log tails, generation/mode
  draw-ACK correlation, privacy filtering and initial-frame timer behavior.
- `smoke-01` exposed a runner deadline bug: host timing began before the SDK's
  roughly 11-second app launch. The observer later emitted the normal duration
  exit. Deadline now starts at the first actual watch frame and never shifts with
  subsequent frames. Startup still has a separate 30-second bound.
- Repeated 90-second `smoke-02` exited normally, with 130 active draws and 57
  correlated active ACKs; sampled peak watch memory 33,128 bytes. Status is
  **incomplete**, correctly: no selected route can finish in 90 seconds. It is
  collection/exit evidence, not an endurance or full-route pass.
- User-authorized `endurance-01` started at 07:29:31 UTC, four-hour budget,
  detached from the tool/chat. At the 07:31:53 UTC checkpoint it was **running**
  R002, with 193 active draws, 120 active ACKs, sampled peak 34,312 bytes and no
  recorded failure. Read its current `result.json` and
  `sim-suite-rome/endurance-01-launch.log` for later status; no completed-run claim
  is made here. Approximate end is 11:30 UTC / 12:30 Europe/Rome, allowing setup.

Waydroid was set to persistent 600×1000 logical portrait sizing, accelerometer
rotation disabled and user rotation zero. After a session restart Android reported
1200×2000 physical sizing and both rotation values zero (desktop scale factor 2).
Only the verified Waydroid target was used. Saved prior display state is private.

The reported physical watch exit remains unexplained. Simulator stability would
not establish physical BLE/GPS, firmware exits, API 34+ foreground policy or OEM
sleep behavior. Random stationary intersection stops are deferred; they require
fresh zero-speed fixes, not frozen stale fixes. User-requested upcoming-junction
preloading is the LAST implementation task after bug investigation. Evaluate only
bounded Android-side current/next preparation using native turn identities, with
recalculation invalidation and unchanged OsmAnd advancement/freshness authority.
No prefetch production changes are included in this test baseline.

## Turn density and native speed revision (2026-11-08)

The user corrected selection from total turns to turns per kilometre and requested
higher speed plus mixed edge cases, then asked whether scripting all seven adds
too much complexity. Density selection and native speed controls proceeded;
native-first versus timestamped native-simulator fixtures is awaiting preference.
No custom movement engine, fixture generator or injected schedule was added.
The original `sim-suite-rome/endurance-01` remains running with its original
loaded code/selection/speed; no APK update, bridge restart or new watch deployment
was performed for this revision.

Prepared selection version 2 ranks non-straight native instructions / native
distance, ties by shorter distance then route ID. R014/R004/R007/R017/R020 total
48.952 km and 99 turns, densities 2.406/2.339/2.328/1.609/1.528 turns/km, route
lengths 6.4–13.7 km. The former selection ranked total turns; it did not explicitly
rank length, though longer routes tended to win. Private `sim-suite-density/`
holds copied native captures, a separate version-2 selection, route reports,
`REVIEW.md` and an unimplemented 15-event distribution proposal. The original
suite and baseline evidence were preserved. New selection requests native
CONSTANT 20 m/s (72 km/h), rather than 10 m/s.

Source inspection found a timing limit: native CONSTANT mode consumes at most
one route vertex per 1.5-second tick. Distance/speed gave an overly optimistic
41-minute bound. A host estimate that counts those existing native steps gives
about 94 minutes before setup (24.3/10.4/22.0/11.9/25.4 minutes). This models
timing only, never generates positions or controls advancement. Actual completion
and fix cadence still need a live run. Route deadlines now use this step estimate.

The DUMP-only debug Start accepts bounded native mode/speed options; settings are
restored using the existing stop/cancel lifecycle. `desk.py` validates parameters
before broadcasting and retains the verified explicit Waydroid target. Native
simulation/routing code and Garmin transport are unchanged. State exposes native
mode/speed for a runtime mismatch check; the runner rejects old debug controls
before deploying a watch app. Each future run also copies/hashes its host runner
and desk controller for reproducibility.

Executed: 100 host tests pass, including density/shorter-tie selection, explicit
native speed arguments/invalid controls and native vertex timing floors. The x86
debug APK build initially failed in packaging when Gradle's default 512 MiB heap
exhausted. A per-command 3 GiB heap / 768 MiB metaspace and two workers succeeded;
no persistent Gradle settings were changed. Logs:
`sim-suite-density/native-controls-build{,-2}.log`. APK is NOT installed yet.
The copied plan still fingerprints the old installed APK; it must be regenerated
after update before any new selection is run. No new speed or edge-case coverage
is claimed from compilation/tests alone.

Native REALISTIC already supplies road-dependent speed limits, mapped-light
stops and unseeded coordinate noise. It does not guarantee all seven edge cases,
and its motion does not use the constant-speed slider. A reproducible all-seven
version could use the existing timestamped native simulator but needs an explicit
fixture adapter and validation. That extra harness is on hold following the user's
complexity concern. The proposed allocation covers each case twice plus one extra
approach stop; it is labeled proposal-only, not a saved executable event schedule.

## User-selected native realistic endurance run (2026-11-08)

The user selected native REALISTIC first and deferred unsupported scripted edge
cases. No custom movement engine, timestamped fixture adapter, event injector,
prefetch or production routing changes were added. Native OsmAnd controls road
speeds, mapped-light stops, unseeded noise and maneuver advancement. A constant
72 km/h speed does not apply to REALISTIC; the earlier 94-minute constant-step
estimate is comparison history, not the new run's predicted duration.

The original constant run was gracefully interrupted for this requested revision
at 07:58:59 UTC after about 29.5 minutes: 2,867 active draws, 1,737 active ACKs,
sampled peak watch memory 44,256 bytes, no recorded runtime failure. Its status is
interrupted, never passed. All old results/logs remain under `sim-suite-rome/`.
The observer remained alive until normal SDK app replacement; no native simulator
kill or bridge restart was required, and no new manual Connection click was used.

The final x86 debug APK built successfully with the per-command Gradle heap from
the prior entry, was update-installed ONLY on verified Waydroid, and its controls
report deskVersion 2. A missing version bump was caught during preflight review
and corrected before this install. Source state now exposes native mode/speed and
fix accuracy; these are DUMP-protected debug observations, not release controls.
All 20 candidates were recalculated with the installed APK and unchanged offline
maps, then frozen into selection version 3. Ranking remains R014/R004/R007/R017/
R020, 48.952 km, 99 non-straight instructions, other 15 parked. Native journey
references total about 118 minutes; realistic completion remains unmeasured.

New detached four-hour run: ignored
`build/garmin-review/sim-suite-realistic/endurance-01/`, launched 08:02:58 UTC /
09:02:58 Europe/Rome, expected timer end about 13:04 local with startup. Sleep
inhibitor presence is verified. Actual source sample has `simulationMode=real_mode`,
following/simulating true, a fresh fix and native reported speed 11.111111 m/s.
At 08:04:19 UTC, R014 was running with 95 active watch draws and 58 matched ACKs,
41 distinct observed fix timestamps, two native turn changes, no zero-speed fix
yet and sampled peak 44,896 bytes. No completed-route/endurance pass is claimed.
Consult the current result before acting; do not modify active inputs or restart
either simulator while it is running. Desktop lock was allowed; the inspected
lock flag was still false, so post-lock continuity is not yet proven.

The runner records bounded per-route summaries of distinct observed fixes,
zero-speed fixes, speed range, native turn changes and changes on consecutive
observed zero-speed fixes. Per-scenario `observations.jsonl` retains both source
states for turn changes. Repeated polls of the same fix do not count as extra
stationary evidence, and route replacement is separated from same-route progress.
These are review observations, not an automatic judgment that a junction was
crossed too early. Completed routes record actual simulation and total elapsed
seconds. Realistic route timeout is three times the larger of native journey
seconds and 1.5 seconds per route point, plus 300 seconds (minimum 600). This is
a stall guard, not an ETA; freshness and active draw/ACK gap gates are unchanged.

Readiness diagnostic correction: the original CONNECTED log event rolled out of
Android's finite buffer during endurance, although the existing watch was still
exchanging requests and ACKs. Readiness now accepts a current-PID connection event
or a drawing ACK no older than five seconds, using Android's clock. A recent
NOT_CONNECTED status wins; send-success alone, old ACKs and another PID are
rejected. Native epoch-log leading padding is handled. This avoids an unnecessary
SDK restart/manual click without inventing connection evidence. It is covered by
host regressions; no bridge/SDK implementation change was made.

104 host tests pass, including realistic-mode arguments without constant speed,
fixed density selection, stop-observation deduplication, route replacement and
readiness evidence. Native live watch build passed. Private `REVIEW.md` and
`routes.md` under `sim-suite-realistic/` describe exact routes, timing references,
enabled/observed coverage, deferred cases and launch commands. The older seven-
case/15-event allocation is explicitly superseded and NOT executed. Physical
watch-exit cause, physical BLE/GPS/firmware and sleep/battery gates remain open.

Later running checkpoint at 08:07:24 UTC: 381 active draws, 242 matched active
ACKs, 164 distinct observed fix timestamps, 18 zero-speed fixes, native speed
range 0–13.333333 m/s, five native turn changes and zero flagged changes between
consecutive zero-speed observations. Sampled peak remains 44,896 bytes. No recorded
failure; R014 is not yet completed. Current host tool hashes match the run's saved
snapshots. Native stationary behavior is now observed rather than just enabled;
this still does not establish exact physical traffic-light placement or close the
reported premature-advancement issue.

## Interim analysis on user's return (2026-11-08, 11:32 UTC / 12:32 local)

The four-hour realistic run remains active with no recorded runtime failure.
Seven route executions completed with native and watch arrival evidence: all five
in cycle 1, plus R014 and R004 in cycle 2. Measured first-pass native simulation
times: R014 36.55 min, R004 14.31, R007 34.12, R017 16.21, R020 39.27. Total
including per-route setup is 141.11 min. These replace the earlier uncertainty
about realistic duration but are not a final four-hour verdict. No route or
simulator was stopped/restarted during analysis.

Streaming analysis of the collected trace found no watch runtime exceptions,
scoped Android fatal events or SDK disconnect events. Maximum observed draw gap
was 2.044 seconds. Ten-second watch heap samples have hourly minima around 27 KB,
medians around 38–42 KB and maximum 51,888 bytes, with no sustained upward baseline
evident. Sampling does not exclude shorter peaks or physical-device problems.

A concrete geometry limitation WAS reproduced: on R007 cycle 1, generations
130/131 returned `map context path capacity exceeded: 35` and `...: 33`. Compiler
source confirms the ordinary limit is 32, after the existing same-level compaction
attempt. The exported scene falls back to route_only with only the selected path;
actual watch traces contain two such episodes, 47 and approximately 22 seconds
(69.013 seconds total). This loses surrounding gray context, not a crash. Captured
fallback scenes themselves do not contain the discarded context. Two private case
bundles preserve their actual live sample, matching native route capture, APK/map
hashes and OpenStreetMap decision-location links for later bounded reproduction.
No synthetic full scene, arbitrary branch removal or capacity change was made.

The interim actual draw trace has 128 active/unavailable geometry episodes,
approximately 141.2 seconds total, longest 2.037 seconds, consistent with observed
geometry-pending/loading source snapshots. This quantifies the preloading idea;
it has not been implemented. Offline native-fix inspection found no turn changes
on entering a zero-speed observation or between consecutive zero-speed observations;
19 changes occurred when leaving a stop. This does not establish physical crossing
correctness or disprove the earlier traffic-light report. Five sampled unavailable
source states explicitly report off_route with native deviation true; noise is a
possible contributor, not a proven cause. They recovered without a recorded crash.

Private outputs: `sim-suite-realistic/interim-analysis.json`,
`limited-detail-analysis.json`, `capacity-cases.json`, `INTERIM_FINDINGS.md`,
`findings/path-capacity/case-{01,02}/`. The separate `routes.md` now includes actual
first-pass timing measurements. All remain ignored; active suite/plan/selection,
host code and watch build are unchanged. Run still needs its normal timer exit
and final status inspection around 13:04 Europe/Rome. Physical crash cause is open.

## Short routine tests replace four-hour default (2026-11-08)

The user requested shorter tests. The long realistic runner was gracefully
interrupted, preserving seven completed journeys and the partial eighth, without
calling it a four-hour pass. No crash was recorded before that interruption. The
full parent routes, original 20 candidate captures and saved capacity cases remain
unchanged. No route/bridge was silently restarted to manufacture a successful run.

New private version-2 short suite has five explicit endpoint pairs derived from
approximately 600 m native windows of R014/R004/R007/R017/R020. These are NOT all
pairs among the derived endpoints. Native recalculation gives Q001 596 m/5 turns,
Q002 574/4, Q003 600/3, Q004 588/3, Q005 598/3: 2.956 km and 18 instructions.
Native journey references sum to 571 s; actual full-pass simulation is unmeasured.
Nearby repeated endpoint pairs are avoided. Q003 is anchored on both saved R007
capacity locations and the recalculated route contains both at zero coordinate
distance. Endpoint-window provenance and input capture hashes are private. Native
OsmAnd still calculates routes and owns REALISTIC motion, stops/noise and advancement.
No custom location generator, accelerated simulation clock or prefetch was added.

Profiles: default regression is one pass, 1800-second deployed-watch cap; smoke is
one focused route, 300-second cap; only explicit endurance accepts hours/repeats.
Routine profiles reject long manifests. The test-only input counts arrivals after
active drawings and exits normally ten seconds after the final required arrival,
allowing its real drawing ACK and host check. The host still verifies native and
watch arrival; it does not force-kill the SDK or wait idly to the cap after a pass.
Source is cancelled before watch deployment so old guidance cannot count toward
the new arrival goal. Smoke exclusions are recorded separately from required routes.

Executed smoke-01: pass for native journey/live delivery/normal lifecycle. Q003
native simulation 151.713 s, total command wall time 183.705 s; normal SDK client
exit, observer reason=completed, no repeat, four other short routes explicitly
excluded. Both known geometry failures reproduced: 35-piece fallback at 34.918 s,
33-piece fallback at 85.201 s (45/17 sampled occurrences). This is NOT a geometry
visual pass or a fix for missing gray roads. Captures under `sim-suite-short/`
include actual short route plans, target-check.json, smoke-analysis.json and
smoke-01/. Full short-pass timing is still unexecuted; 15–20 min is a provisional
expectation only, with a 30-minute cap plus startup/cleanup overhead.

Normal early exit exposed an idle-readiness defect in the host harness: after the
original CONNECTED event rolled out, the old fallback required fresh draw ACKs,
which stop when the watch app exits normally. Do NOT accept stale ACKs or fake
connection logs. Instead the DUMP-only debug bridge now handles sdk_state by reading
the existing ConnectIQ singleton's known devices/getDeviceStatus for the same
selected device. It returns actual SDK strategy/status and current process ID;
the fresh request-ID handshake prevents reuse of an old response. It never
initializes transport, changes SDK strategy, opens a watch app or reconnects.
Production bridge/watch delivery and packet/source freshness are unchanged.

108 host tests pass, covering short explicit pairs, caps/no repeats/explicit
endurance, focus smoke coverage, normal completion markers and live current-PID
tethered SDK status rejection. The short observer and debug bridge APK build pass.
The bridge update was installed ONLY on verified Waydroid, restarting that SDK
connection. Live sdk_state now correctly reports NOT_CONNECTED. One simulator
Connection → Start action has been requested; native GUI controls are unavailable.
No watch sends are attempted while it is disconnected. After that action, verify
current idle readiness before/after normal watch exit. This final SDK verification
is pending, not passed. Fresh five-route plan native-plan-sdk-state/ and immutable
selection-sdk-state.json fingerprint the updated bridge; original smoke hashes
are preserved. The launcher and documented commands use the new plan/selection.

Private REVIEW.md/routes.md document exact points, cases, timing references,
measurements, coverage and commands. No personal coordinates or runtime identifiers
are tracked, and no commit/push is authorized. Physical watch-exit cause, precise
scripted edge cases and preloading remain open/deferred.


## SDK idle-exit boundary and turn-cache request (2026-11-08)

After the user's Connection → Start action, the fresh existing-SDK/current-PID
query returned CONNECTED. A five-second live observer built successfully, ran
normal NavigationInput callbacks and exited normally with code 0/reason=duration.
Six idle seconds later the fresh query returned NOT_CONNECTED. Therefore the
normal-exit readiness expectation FAILED; do not call this an idle readiness pass.
The query correctly rejects the disconnected state. Normal deployment exit on
this simulator may require another manual menu action for the next deployment;
there is no such exit between routes in one running suite. No automatic reconnect,
logs/ACK freshness workaround or long route run was introduced. Private evidence:
`sim-suite-short/idle-sdk-probe/{before,after,result}.json` and `watch.log`.

The user then explicitly requested upcoming-turn caching. Implementation/validation
is in progress. Earlier entries describing no prefetch remain historical baseline
evidence. Physical exit and 35/33-piece geometry failures remain unresolved.


## Host simulator native crash, before cache installation (2026-11-08)

The user reported that the Garmin simulator closed/froze when reconnecting.
Process inventory confirmed no simulator; Waydroid source remained healthy and
idle, with actual SDK NOT_CONNECTED. A host coredump records SIGSEGV at 13:16:10
Europe/Rome. The native main-thread stack starts in g_type_check_instance_is_a /
GTK3; the preceding simulator log contains GTK/FreeType drawing warnings. This
establishes a host native crash, not its root cause or the physical watch-exit
cause. The cache APK was still building and had NOT been installed at that time.
The preceding five-second watch observer had exited normally before this event.

Crash metadata, process/source/SDK state, log copy and offline native backtrace
are preserved under private `turn-cache/simulator-failure/`. An initial backtrace
attempt timed out during automatic symbol lookup; the second completed with
symbol downloads disabled. Simulator was reopened only after preserving evidence.
The user selected Connection → Start again. Cache APK then installed only in
verified Waydroid, and all five frozen short routes were recalculated into
`sim-suite-short/native-plan-turn-cache/` with `selection-turn-cache.json`. Earlier
captures/hashes remain untouched. A focused live cache smoke is now in progress;
no full five-case or long pass is claimed.


## Bounded upcoming-turn cache — focused live pass (2026-11-08)

Implemented after the user's explicit request: Java JunctionSnapshotCache holds
at most current + one following native direction; one worker ticket, current-first
priority. The Kotlin provider copies the same independent bounded route window and
uses the same OBF reader/compiler for each target. In-flight next geometry can
survive forward promotion; replacement/recalculation, pause/deviation/unavailable,
arrival/cancel and backwards movement invalidate prepared and pending results.
Forward skips evict obsolete scenes. Preparation never selects a turn, increments
its navigation generation or refreshes fix/progress samples. No watch queue or
wire change. Error cooldown is per failed target/route, not a block on other turns.

32 focused JVM junction tests pass (including promotion/native authority, unfinished
next builds, skipped turns, lifecycle/route replacement, backwards movement,
failed prefetch and fresh distances/ages). 108 host tests pass. x86 development APK
build passes; only verified Waydroid was update-installed. Five frozen native short
cases re-planned into native-plan-turn-cache/ with a new selection/APK hash. The
launcher references these inputs; old baseline hashes/captures are unchanged.

Actual Q003 cache smoke: pass, native arrival plus actual-watch arrival ACK, normal
observer exit reason=completed; 149.420 s native simulation and 188.577 s complete
command. Three native turn changes; four scenes exactly equal uncached baseline
including all paths/anchors/mode/reason/name/maneuver/radius. Baseline source had
three geometry-pending samples (startup + transitions); cache run one (startup).
Actual baseline watch drew two inter-turn geometry-loading episodes 1007/1014 ms;
cache run zero. This is one unseeded REALISTIC run, not universal latency statistics
or a full five-route/physical pass. Sampled watch peak 47,568 bytes. Both known
35/33-piece route_only capacity failures reproduced unchanged, not fixed/passed
as full context. Our 32-piece ordinary format cap is not a Garmin road-count limit.

Private evidence: turn-cache/{source.json,geometry/check.json,android-build/,
installed.json,smoke-01/result.json,analysis.json}. Actual final source is idle,
not simulating; SDK query remains CONNECTED after this route's normal app exit.
Thus earlier idle-probe NOT_CONNECTED does NOT prove every normal exit disconnects
SDK. Host gate must query actual state, without stale logs/ACKs or reconnect loops.
No test is running, no personal device touched, no commit/push. Physical exit,
capacity correction, full short-pass timing and physical cache verification remain
open. The separate host SIGSEGV evidence above is preserved, not attributed to cache.


## Haptic alert and Piazza dei Re di Roma reproduction (2026-11-08)

User accepted the live Q001 cache demonstration after the first deployment stalled
at the Garmin startup triangle with no first frame. That failed run is preserved
in `cache-demo/demo-01/`; a task-owned client and simulator were stopped with
SIGTERM, simulator/bridge restarted and user reconnected. `demo-02/` passed native
and watch arrival, and user reported the cache works. This does not establish a
permanent simulator startup fix.

User requested a watch vibration for each new junction. NavigationInput now calls
Attention.vibrate with one 300 ms profile when a fresh drawable scene is first
rendered. `JunctionAlert` compares session/first anchor route index/maneuver and
retains its last identity across reconnect and unavailable/stale states. Repeated
seq/distance/generation updates do not vibrate; idle/arrival clear the identity.
There is no replay/echo haptic, and no watch protocol change. Different reroutes
that happen to use the same identity can be indistinguishable; physical Forerunner
motor strength and settings remain unverified. The 970 SDK documents Forerunner
fixed duty cycle, so the profile's requested strength is not a hardware guarantee.

Production navigation watch build passed. Official simulator Monkey C tests: 29
passed including new first-junction, duplicate, status and new-route scenarios.
Live native Q001: pass, seven distinct valid scene identities and seven haptic API
calls, zero errors, native/watch arrival. Logs and analysis under private
`junction-vibration/`. This verifies simulator calls, not physical vibration.

User supplied exact Piazza endpoints. Exact native motorcycle route is 2,507 m
with a detour. Focused 825 m case starts from point 125 of its actual capture and
retains the requested destination; native recalculation confirms the same Piazza
entry, second exit and Via Appia Nuova. `piazza-re-di-roma/` contains both fixed
cases, separate native captures, privacy-preserving report and a local launcher.
Native REALISTIC baseline passed actual watch arrival in 124.4 s. Roundabout native
entry/end offsets are 18/46, 130.3 m along route; exporter stops selected geometry
75 m after entry and thus omits the actual exit. After entry with native direction
still retained, 32/33 sequential source/API observations reported distance zero,
spanning 40.7 s. Watch log also records repeated zero-metre draws. Source and API
polls are not simultaneous. Road mode was map_context inside. This reproduces the
reported Piazza problem and identifies two code-level causes; neither is fixed.
This is distinct from the 32-path context fallback and unknown physical app exit.


## Roundabout exit, context capacity and version checkpoint (2026-11-08)

User requested a fix and explicitly chose one full roundabout diagram with an
exit countdown while inside. The source copies native roundabout end offsets; route
windows retain the complete selected arc plus 20 m of exit approach, subject to
existing bounded input limits. Geometry expands its radius only as needed, up to
200 m on the wire, preserving the selected native exit and continuation. Ordinary
junction geometry keeps its earlier scale. Oversized roundabouts are explicitly
unavailable rather than silently inventing or omitting a selected exit.

Before entry, distance targets the native entry; while the native roundabout is
retained after entry, distance targets the native end/exit. The target change can
cause a numerical increase at entry. OsmAnd still selects and advances directions;
the watch does not advance locally, and age/anticipation limits remain unchanged.
Focused target tests cover before, entry, inside, end, after and invalid offsets.

The enlarged Piazza scene exposed the pre-existing 32-path fallback. Ordinary
map-context now supports 40 paths, matching layered context, with the 48/path,
512-total and compact-wire bounds unchanged. Compiler, bridge, watch, Python and
JSON schema were changed together. Older strict bridge/watch versions reject
ordinary scenes with >32 paths, so upgrade both before using the new source.
More complex cases may still fall back; no motor-road arms are silently dropped.

Evidence under private `roundabout-fix/`: 37 focused JVM tests (including roundabouts without an exit number), 19 bridge tests,
29 actual Garmin SDK watch tests, 109 Python tests, source/bridge/watch builds.
A synthetic ordinary 40-path/512-point scene rendered under the normal fr970 app
heap. The actual SDK encoded the tested maximum-length compact ordinary packet in
6,636 bytes; this does not prove physical BLE throughput. The captured Piazza scene
has 36 paths and radius 135.4 m, includes the actual exit and continuation, and
matches full/windowed calculations. The two prior actual overflow captures now
produce map_context with 40/39 paths, also matching full/windowed calculations.

Live native REALISTIC Piazza run passed native and watch arrival with normal exit.
Inside the roundabout, 37 sequentially sampled snapshots decreased from 132 m to
1 m, zero samples at zero; each had 36 map-context paths. Peak sampled watch heap
was 52,544 bytes. The baseline had 32/33 zero snapshots and clipped before exit.
User chose the full diagram with exit countdown; this is not a confirmed pixel or
physical-watch review. The physical watch-exit cause remains unknown, and watch/
phone hardware, BLE, battery and real vibration remain unverified.

The root AGENTS.md has been consolidated to retain the user's current product,
privacy, simulation, device, visual, haptic, documentation and versioning rules.
Five routine short routes were re-planned for current APK hashes; original private
captures are unchanged. The user authorized local commits and pre-1.0 version
tracking. No remote push or GitHub change is authorized.

The final Android build also passed after broadening native roundabout detection to
include RNDB/RNLB directions without a numbered exit. The 37 focused JVM tests
include that case. The live Piazza run above used RNDB2; it predates this narrow
detection change and remains evidence for that numbered-roundabout path.

A final-build live rerun (`roundabout-fix/live-final/`) failed at watch startup
with `no_initial_watch_frame`; no Piazza scenario began. The connected simulator
was retained for diagnosis. This does not replace the earlier RNDB2 live pass and
leaves live validation of the exact final APK open. Both private route suites were
re-planned against the final installed Waydroid APK before this attempt.

Final-build Piazza retry `piazza-re-di-roma/demo-20261108/` passed after restarting
the retained stuck simulator: native and watch arrival acknowledged. Among 33
sampled RNDB observations after entry, distance went 121 m to 8 m with no zeros;
all had 36 map-context paths. Sequential samples do not prove pixel readability.
The earlier `live-final` no-initial-frame failure remains preserved.

## Ride diagnostics and physical simulated watch exit (2026-11-08)

The debug bridge now has an opt-in private rolling recorder and Android document
export. Bridge host tests passed 20/20, the diagnostic bridge and fr970 watch
builds passed, and a fresh ARM64 OsmAnd development build passed. The isolated
OsmAnd phone app was update-installed with matching signing and verified APK hash;
its data was retained. The watch PRG transfer passed a size check; the Garmin MTP
volume was unmounted. Existing bridge signing keys did not match, so a new separate
`net.osmand.junction.bridge.diagnostics` package was installed without removal of
existing apps. This package requires its own OsmAnd connected-app permission and
manual start; automatic startup still targets the older identities.

The user enabled recording and ran native simulated navigation on the physical
phone and watch. Source requests initially returned `permission_or_source_error`;
after granting access, SDK sends and watch active draw acknowledgements succeeded.
The user then reported the watch returned to its face. The current private log and
the user-exported report were preserved under ignored `diagnostics/physical-watch-exit/`.
The export contained 659 valid JSONL records, including watch requests, source
scenes and send results; no absolute GPS or road-name fields were found. No dropped
log events were recorded. Android's picker appended `.json` and saved in Downloads.

The last watch request acknowledged active generation 10/sequence 80. The bridge
sent sequence 81 and Garmin's SDK reported success; that is not proof of watch
receipt or drawing. No further request was present in the captured interval. The
last full preceding geometry was map context with 26 paths/78 points; no conclusion
about the cause of the watch exit follows from those counts. The bridge process was
still running. The user's report and these events narrow the failure window; a
watch crash log and reproduction are still needed before declaring a root cause or
fix. Physical Bluetooth is exercised, but real GPS, riding, battery and haptics
remain separate checks. The user is connecting the watch for read-only log review.

A 16-frame replay was prepared from the last 29 seconds of the exported scenes,
reconstructing repeated geometry from the prior full entry. The diagnostic log
omits session and road name, so replay substitutes a fixed session and blank name;
this is not a complete wire replay or physical Bluetooth test. The Garmin simulator
itself exited during startup, before playback, so the replay is a failure with no
verdict about the captured diagrams. Evidence is in ignored
`diagnostics/physical-watch-exit/simulator-replay/`; no automatic retry was made.

After the reported exit, the physical watch appeared in MTP mode. The visible
`GARMIN/Apps/LOGS` directory was empty and `GARMIN/Debug/err_log.txt` was zero
bytes; no watch stack trace was available. The user said Junction was opened from
the apps/activity menu, so Garmin's documented glance-launch timeout is not an
established explanation. Added best-effort watch start marker including the
`launchedFromGlance` state and an `onStop` marker; the callback is not guaranteed
when a process is terminated. The fr970 diagnostic PRG compiled and was copied to
the watch with a verified size, and a new empty `GARMIN/Apps/LOGS/Junction.TXT`
was created without overwriting a file to permit `System.println` output. The
Garmin simulator exited during startup before the new watch regression suite ran;
the watch markers have compile evidence only. Watch storage was unmounted. Another
physical simulated run and retrieval of its watch log remain in progress.

The user reported the second physical simulated route ended normally. The bridge
continued to receive watch draw acknowledgements and report successful sends, and
its current recording (including both the earlier failure and subsequent run) was
copied separately under `physical-watch-exit/second-run/`; no dropped diagnostic
events were reported. The captured app-specific watch log has not yet been
retrieved, so the lifecycle markers and their file mapping remain unverified.

A further off-wrist simulation ended unexpectedly. The new watch app log was
retrieved: the latest launch reported `fromGlance=false`, its first-to-last draw
interval was 119.263 s, and `JUNCTION_STOP` was the last lifecycle event. No CIQ
exception report was visible. The user said no watch controls were touched.
A subsequent test worn on the wrist also exited: the phone recorded 117.828 s
between request 1 and request 60; the watch log recorded 118.285 s between its
first and last draw and ended with `JUNCTION_STOP`, again `fromGlance=false`.
The user subsequently clarified that both exits followed a phone bridge prompt
on the watch to open Junction. The earlier description 'apps or activity menu'
therefore did not establish the launch path for those two runs. The repeated
approximately 120-second lifetime and normal stop are suggestive of a platform
launch timeout but do not prove it; `fromGlance=false` alone does not identify
whether launch was requested by the phone. Both watch logs and matching private
phone traces were preserved under `diagnostics/physical-watch-exit/`. The user is
now comparing a manual launch from the watch app/activity list before the bridge
starts. Do not declare a root cause or treat the wrist-on exit as an app exception.

## Prompted launch investigation and activity data-field exploration

Garmin's Google Maps support describes a watch launch prompt following phone
navigation. The user confirmed Google Maps remains open for more than two minutes
without interaction, and says its prompt looks identical to Junction's; that does
not identify its underlying API. Both captured Junction phone-prompt tests show
`PROMPT_SHOWN_ON_DEVICE` and watch onStop after approximately 120 s, one on and
one off the wrist. The user observed a manual launch beyond 120 s but has not yet
measured four minutes. The current public Mobile SDK 2.4.0 `openApplication`
has no launch-mode parameter in its exposed signature. Garmin documents a
separate background wake prompt and action-bearing notification; neither has been
shown to avoid the timeout, and Garmin does not document which path Google uses.

A local-only independent launch probe with separate watch and phone identities
compiled successfully. Its four manual, standard prompt, background wake and
notification comparisons are documented in ignored `launch-probe/README.md`.
It has not been installed or run, per the user's choice to test later; do not
report any launch method as a pass. The user wants a simple reliable experience;
do not introduce repeated prompts, fake activity recording or workarounds without
proving they are necessary and acceptable.

An activity data-field variant was explored only, with no implementation. Garmin
supports custom data-field drawing within an activity page and phone communication
for foreground data fields from API 5.0.0; the FR970's local SDK profile supports the
required APIs. The SDK profile lists 131,072 bytes for a data field versus 786,432
bytes for a watch app. Unlike the current watch app, data fields cannot use the
Timer module, so the existing request loop needs adaptation to the field lifecycle
and once-per-second `compute` callback. This is not proof that the full current
scene fits or that messages/alerts work while its page is hidden. Test a separate
watch app ID and the actual data-field heap and page lifecycle before promising
full diagrams, update speed or vibration; Garmin controls the activity page layout.
References: https://developer.garmin.com/connect-iq/api-docs/Toybox/Communications.html
and https://developer.garmin.com/connect-iq/api-docs/Toybox/WatchUi/DataField.html
## Forerunner 265 standalone IQ crash (2026-11-11)

The user reported an IQ exclamation screen after a few seconds in the physical
standalone app. Read-only `CIQ_LOG.YML` identifies `Symbol Not Found Error`,
`abs`, in `JunctionRenderer.junctionNumberFont` line 148, called by `draw`, on
firmware 29.05 / Connect IQ 6.0.4. This establishes the observed failure path,
not the absence of other failures. The shared renderer now uses arithmetic for
absolute values at all three former `Math.abs` sites, including label placement.
Both 265 production builds compiled; standalone and field simulator unit suites
each passed 34 tests. These state tests do not prove physical rendering. A run of
the original standalone build drew a waiting frame and stayed deployed for 25 s,
but a GTK error dialog appeared; this is not a sustained stability pass.

After the user's approval, the fixed standalone PRG was transferred and read
back with matching SHA-256 `d9c6ea5843863c629935168fe483a9fe4f5f51b3e434340019a84d4ec77931dd`.
The field build was not transferred. The physical retest is pending. Private
log, build artifacts, symbols and simulator output are under
`build/garmin-review/fr265/crash-investigation/`. Prior transferred artifacts
are preserved separately. No claim of physical resolution is made.

The user later reported intermittent `POSITION OLD` with a distant unchanged
junction during OsmAnd simulated navigation and no recurring IQ crash in this
test. The watch displays that label when the source, fix or progress age exceeds
five seconds, including accumulated delivery/elapsed age; the report alone does
not identify which age or the cause. Simulation normally assigns a current
timestamp on each emitted location, including simulated stops; actual delivery
and ages have not been measured in this test. Whether diagnostics recorded it
and whether the display recovers were requested. Do not relax freshness limits
based on this observation alone.

The user explicitly requested ADB access to the phone export. The connected USB
target was independently identified as the Pixel 8 Pro; the sole diagnostic JSON
in Downloads was copied read-only into `fr265/crash-investigation/` and the
phone file was retained. Its note is `positioning hold`. It contains 41 watch
requests and 41 source scenes, with no recorded dropped diagnostic events.
One watch request acknowledged `stale_source` on sequence 201; the following
acknowledgement was active on sequence 204. Active source-side fix ages in this
recording were 171–1,458 ms, and source ages 3–24 ms. Before the stale event,
the bridge sent sequence 202 and reported SDK success, but the watch still
acknowledged sequence 201; success is not proof of receipt or acceptance.
The next source scene had a 314 ms fix age. Of 40 measured send start-to-SDK
callback intervals, median was 1,105 ms and maximum 1,510 ms; these are callback
times on this phone, not measured Bluetooth throughput or delivery times.
Watch-side receive/rejection and exact on-screen duration are not logged, so
late/lost/rejected response or conservative age accounting are leads rather than
established causes. The trace does not explain all intermittent episodes.


## Optional Junction plugin refactor (2026-11-20, in progress)

Authorized scope: save moving-map work on a separate development branch and
prepare the stable-junction feature for upstream review as an optional plugin.
Local shared baseline `ad414413bb` preserves watch fixes/evidence; paused
experiment `codex/moving-map` / `8a9bdac28e` retains all its implementation and
failure notes. `be49cac834` removes the experiment from `codex/junction-plugin`.
No remotes, pushes, public repositories or physical devices were changed.

The plugin owns the profile preference, launcher/dialog and lazy exporter.
Disable closes the worker, invalidates tickets and cancels pending observations;
re-enable has a new session. Routing and AIDL use generic, exception-contained
plugin hooks. The existing v1 wrapper, Java geometry and bridge/watch code are
unchanged. General navigation settings and OsmandSettings no longer own the
Junction preference. `-PjunctionDevelopment=true` is required for the isolated
identity/icon/DUMP-only diagnostics; ordinary debug and release retain upstream
identities. See `integrations/garmin/PLUGIN_REVIEW.md` for remaining review seams.

Actual evidence under ignored `build/garmin-review/plugin-refactor/`:

- 109 Python host tests passed (`python-tests.log`).
- 39 Java junction tests passed, no skipped/failing tests (`java-results.json`;
  fresh Gradle XML reports). They ran as a dependency of the first Android build.
- 21 bridge tests passed (`bridge-tests/check.json`). Bridge sources/wire are
  unchanged from `ad414413bb`; that source HEAD is recorded by the runner.
- 34 actual Garmin simulator tests passed (`watch-tests-desktop/`). The first
  sandboxed attempt failed at compiler desktop access and is preserved separately.
  This is state-test evidence, not physical delivery, pixel review or vibration.
- First Android attempt failed at resource merge, Java heap space with 2 GB
  (`build.log`). A 4 GB retry built source/test APKs and passed all 8 API Parcel
  tests (`build-retry.log`). Final incremental build, after prompt cleanup and
  the settings test, passed in 1m20s (`build-final.log`).
- Actual Gradle configuration checks passed with and without the development
  flag. Debug IDs are respectively the isolated package and ordinary upstream
  package; release remains ordinary in both. Optional diagnostic Java/resources
  and manifest are selected only in opted-in debug. This is configuration/source
  evidence, not a release-APK binary scan (`default-build-boundary.log` and the
  `JUNCTION_BUILD_BOUNDARY` line in `build-final.log`).
- Waydroid full UI was restored. Initially ADB had no configured device. Automatic
  approval review rejected reconnecting an unverified endpoint; read-only
  Waydroid status then proved its RUNNING IP matched the configured target, and
  a permitted reconnect reached Android's unauthorized state. The user accepted
  the debugging prompt. Every subsequent ADB command used this explicit target
  after verifying `ro.product.device=waydroid_x86_64`.
- Pre-update source probes initially reported initialization; a later bounded
  probe confirmed idle/default profile with no calculated route. No existing
  calculated route was replaced during this checkpoint.
- Final source and test APKs were update-installed only in Waydroid, with both
  installed hashes matching their builds (`runtime/installed.json`). No data
  clear/uninstall occurred. The first focused instrumentation command reported
  `Process crashed` before any test result. Crash and runner buffers were empty;
  this is a failure, not an instrumentation pass. Investigation continues.

Open: diagnose/run the five plugin instrumentation tests, visually inspect the
plugin settings, verify actual active native route export/disable/re-enable and
worker cleanup. Physical BLE/GPS, foreground policy, haptics, watch exits and
riding readability remain open. No active/source/watch route run has passed for
this refactor yet. Historical evidence above is retained with its original scope.


Instrumentation follow-up: Android exit history identified the first termination
as LOW_MEMORY, with other source-app LOW_MEMORY exits predating installation.
Two Gradle daemons started for this task retained about 7 GB after their builds;
their exact logs showed completed builds and idle state before targeted SIGTERM.
No unrelated process or Android memory policy was changed. The retry then passed
the first two plugin tests, but the settings test found an actual InflateException:
SegmentedList is a helper object, not a View. The layout now uses a normal
LinearLayout plus SegmentedList.apply, following the existing AIS usage. This
failed run remains in `runtime/instrumentation-retry.log`; the corrected build
uses --no-daemon to release its Gradle process after completion. Final rerun pending.


Corrected settings build passed (`build-settings-fix.log`, 1m37s). Source/test
APKs were update-installed with matching read-back hashes. All five actual
Waydroid instrumentation tests passed (`runtime/instrumentation-final.log`,
5.462s). The settings-only visual test also passed (4.851s); actual screenshots
are private under `runtime/`. Initial screenshot contained the earlier crash
report overlay; no diagnostic report was sent. The later screenshot has no
report overlay, but was taken during the UI transition; full color/animation
review is not claimed from that frame.

Saved private demo inputs were retained unchanged and recalculated natively as a
2,465 m motorcycle route (182 points, 12 directions, no roundabout). Its existing
OBF hashes are in `runtime/native/maps.json`. A nominal 678 m initial slice was
recalculated by OsmAnd as 1,487 m / 111 points / 9 directions. The bounded REALISTIC
source smoke (`runtime/native/focused/`) sampled 178 responses over 180.764s:
disabled export was absent, disabled geometry workers were zero, full gray-road
context was exported while enabled, native navigation continued unchanged across
disable, and re-enable produced a fresh session with exactly equal paths for the
same native junction. Arrival was not reached before the bound, so its overall
status remains FAIL/incomplete-arrival, not an arrival pass. Cleanup left native
simulation stopped, following false, plugin disabled and geometry workers zero.
A separate final-approach check retaining the original saved destination is
being prepared; it is not the historical Piazza roundabout reproduction.


Final-approach native result: PASS (`runtime/native/arrival/summary.json`). The
458 m / 35-point / 4-direction motorcycle route was calculated by OsmAnd from a
point on the preserved original route to its unchanged destination. REALISTIC
simulation reached both native finished-route state and decoded API `arrived`
in 67.471s. Of 66 samples, 63 were full `map_context`; 3 were explicit unavailable
frames (loading/lifecycle/arrival), none route-only. Maximum context had 13 paths;
maximum active fix age was 1,347 ms. The same native junction's paths were exactly
equal across plugin disable/re-enable, session changed, no export was delivered
while disabled, worker count reached zero, and native route/following remained
unchanged during disable. Cleanup: plugin disabled, workers zero, native
simulation stopped/following false, native arrival retained. See `native-analysis.json`.

The earlier 1,487 m run had 176 map-context / 2 unavailable responses, maximum
27 paths and 1,272 ms active fix age, no route-only fallback. Its missing arrival
at the 180s bound remains FAIL. The two native runs are source/Binder/production
codec evidence only: no Garmin SDK messages or watch frames were sent. Neither
includes a roundabout. Current Java roundabout target/window tests pass, but no
fresh native Piazza roundabout or physical-device regression was performed.

Current installed source/test hashes are in `runtime/installed.json`; map hashes
and preserved original/focused route inputs are under `runtime/native/`. Those
personal captures/paths and device identifiers remain outside Git. Screenshot
capture is being adjusted to wait 600 ms for the opening animation; this changes
only the optional screenshot branch of the test, not production behavior.


Final settled-screen check: test-only rebuild passed in 57s, final installed test
APK hash was verified, and all five tests passed again in 5.285s
(`runtime/instrumentation-settled.log`). `runtime/plugin-settings-settled.png`
was visually inspected: toolbar, text, rounded setting row, checked switch and
profile footer are visible with settled theme colors, without clipping or the
old crash-report overlay. Earlier transition/dim frames remain preserved. This
is Android settings UI evidence only, not watch-pixel evidence. The test restores
the original profile preference and plugin-enabled state; native smoke cleanup
was verified separately as above.

Remaining public-release gates: choose/authenticate production package identities;
agree upstream API ownership/request semantics and the generic hook design;
repeat the saved Piazza roundabout case on this refactor; scan a release binary
if release packaging is proposed; perform the previously open physical Android,
Garmin, haptic and riding checks. This checkpoint does not claim those passed.

## Standalone startup scope clarification (2026-11-20)

The user requested an OsmAnd prompt followed by Go to start/connect the separate
bridge automatically, then limited the new flow to the standalone Junction
watch app. Automatic data-field connection is deferred because Junction is not
used for every activity; indefinite attempts are unwanted. T19 records the
requested scope. Only task documentation changed at this checkpoint; no revised
startup code, connection timeout, runtime test or physical result is claimed.

Standalone-start implementation is now authorized and in progress. The first
bridge build and 28 JVM tests passed, including seven new connection deadline /
matching drawing-ACK tests. All 109 host tests passed. The first OsmAnd build
failed on an incorrect Retry resource name; it now uses the existing `retry`
string. That failure remains in `standalone-start/source-build.log`; the retry
build and Android runtime checks are pending. Waydroid is independently verified
RUNNING and idle. Its `run-as` command failed with setegid permission denied;
no privilege workaround was used. Fixed DUMP-protected debug operations now
prepare tethered transport without starting it and report bounded startup state.
The Garmin simulator was opened once; live connection/delivery is not yet proven.
Evidence stays under ignored `build/garmin-review/standalone-start/`.

Startup implementation details: the existing per-profile preference now controls
whether navigation offers the prompt; it no longer bypasses Go. The bridge
foreground handoff is a new transparent Activity authenticated by for-result
callingPackage, with per-attempt ResultReceiver feedback and an immutable,
session-scoped cancellation PendingIntent. The service's 30 s initial deadline
requires a matching active/arrival drawing acknowledgement, not SDK success.
After acknowledgement, 30 s without valid watch requests stops it. Manual bridge
and data-field sessions keep their existing behavior; Go never replaces an
already active data field. No routing algorithm, source freshness rule, watch
renderer or snapshot/wire format changed. First-time setup may use bridge UI;
setup feedback is deferred until OsmAnd is resumed to avoid losing its action
behind the foreground handoff. Actual runtime results remain pending below.

Final initial builds passed (bridge 30 s, source/test 1m18s), and the isolated
source, test and bridge APKs were update-installed in verified Waydroid with
matching installed SHA-256 hashes. All five plugin instrumentation tests passed
in 10.48 s. The settled settings screen was visually inspected: Connect row has
no switch; the per-profile prompt row and footer are legible and unclipped.

The first UI harness attempts are retained: source initialization required a
bounded wait; a missing private output directory aborted route preparation;
and case-sensitive button matching failed because Android renders GO/CANCEL in
uppercase. Cleanup stopped native simulation and restored plugin/preferences.
A subsequent actual UI attempt passed prompt cancellation, then Go selected the
physicaltest component and no expected bridge service started. Inspection found
an existing launcher bug: Intent.resolveActivity returns an explicit component
without checking installation. The launcher now asks PackageManager for an
actual enabled/exported Activity. The failure and its screenshots/logs are in
`runtime/wrong-bridge-discovery/`; corrected build/runtime checks are pending.

The standalone production simulator build passed. The exact task-owned Waydroid
forward was verified. Shell-only SDK preparation did not return ok; opening the
normal bridge setup screen before preparation succeeded. The SDK initially
reported NOT_CONNECTED. After the user's Connection → Start action, it reported
CONNECTED (`runtime/sdk-after-user-start.json`). The temporary preparation
service was stopped before the app update. No watch messages have been deployed
for this startup checkpoint yet; SDK connection alone is not an end-to-end pass.

The corrected discovery build passed (source 2m06s) and its installed hashes
matched, but the next actual Go attempt exposed a second integration failure:
the separate bridge crashed while unmarshalling OsmAnd's anonymous ResultReceiver
subclass (BadParcelableException / ClassNotFoundException). The failure and exact
stack trace are preserved in `runtime/receiver-class-failure/`. The startup
handoff now parcels a base Android ResultReceiver containing the callback Binder,
so it has no OsmAnd class dependency. No simulated/watch-ready pass is claimed
for the failing builds. Cleanup again stopped native simulation and restored
plugin/profile flags. The receiver-fix build/runtime checks are pending.

User steering: make the simulator window light because the dark window was
unreadable. Only this task's simulator process was gracefully closed after
verifying its exact executable and absence of a watch client. It was reopened
once with GTK_THEME=Adwaita:light; environment and SDK listener were verified.
Current configuration is in private `runtime/simulator-theme.json`; pixel review
has not been claimed. The launch tools now default to that per-process light
theme, with private `garmin_gtk_theme` override. The global desktop theme and
accepted watch diagram style were not changed. All 109 host tests passed again.
The user's earlier SDK CONNECTED evidence predates the requested theme restart;
a new live connection must be verified before deploying watch messages.

### Final-build follow-ups and disconnected-simulator investigation (2026-11-20)

The receiver-corrected initial live smoke passed on the original native route:
readiness at 13.033 s (including watch deployment), 51 full map-context draws,
normal observer exit and bridge expiry after watch silence while native following
continued. The light OsmAnd ready screen was visually inspected. Evidence is
preserved in `standalone-start/live-before-loading-and-arrival-fix/`. Review then
found that its first readiness ACK referred to an active/unavailable loading
frame. Readiness now requires offered usable guidance geometry or native arrival;
two additional bridge tests bring the total to 30. Review also found that native
arrival clears following before setting finished-route state in the same routing
transaction. The plugin now observes that state after the transaction, retaining
arrival while the watch requests it; pause/cancel/new start/disable still stop
its session. Bridge and source/test builds passed (13.7 s and 106.6 s), their
Waydroid installed hashes match, all five plugin instrumentation tests passed
again (11.89 s including invocation), and the final five actual UI checks passed
with timeout observed at 30.155 s. These do not establish final live arrival.

The user reported “ADB disconnected.” Independent Waydroid ADB/property checks
passed; the Garmin SDK reported NOT_CONNECTED. After reconnect, the final live
arrival attempt failed: the watch stayed at a blue triangle, no startup/drawing
log arrived, and the 25 s readiness bound expired. The SDK client remained
stalled beyond its declared observer duration without starting the observer.
That is FAIL, not arrival or stability proof. Java thread dump, empty watch/log
streams and recovery metadata remain in `live-stalled-blue-triangle/`. Native
ptrace attachment was denied; no policy/sysctl workaround was attempted.

A single recovered simulator launched the observer, but starting it before the
SDK data connection was live caused repeated native “There is no data connection”
modal dialogs. The user could not reach Connection → Start. That diagnostic
launch was a mistake; do not repeat it. The app's phoneConnected setting was true
while the actual ADB data connection was absent. The SDK closeApp operation was
sent, but no normal app stop was observed. The simulator subsequently disappeared;
its precise exit cause at that point was not established. A quiet window with no
watch client was opened for connection recovery. Connection → Start then crashed
both the Android bridge and desktop simulator, with actual logs establishing the
failure chain below. No further automatic restart was attempted during diagnosis.

Android bridge SDK 2.4.0: ConnectIQ.shutdown clears mMessageReceiver while its
AdbConnection server thread survives. A later connection-status callback executes
ConnectIQ$2.run (ConnectIQ.java:1077), dereferencing that null receiver, and kills
the bridge process. The task's actual Android trace records this at two socket
transitions, including the user's last Connection → Start. The corresponding
simulator coredump records SIGABRT in GTK gtk_css_value_inherit_free, with an error
dialog running on a second thread while the main thread draws. The GTK abort is
observed; the exact upstream simulator implementation defect is not established.
See `live/after-connection-crash-android.log`, `connection-start-crash.txt` and
`simulator-quiet.log`. Private core metadata/device identifiers stay outside Git.

Two no-payload socket experiments ruled out the earlier tentative explanations:
replacing the same temporary forward left its established socket open, and
service stop/restart retained the same process/socket. The latter exposed why
shutdown is unsafe rather than proving a healthy SDK: its receiver can be cleared
while the socket survives. The temporary forward was removed; the exact existing
task-owned forward was preserved. No phone, device-wide reset or synthetic road
was used. A proposed quiet connection-status probe failed Monkey C compilation;
it was never deployed and supplied no evidence.

The fix now being verified retains one application-context SDK receiver only for
opt-in debug tethered transport. Ending a navigation session still stops its
foreground service, native-source binding, worker, deadlines and Garmin event
listeners. No Service/Activity callback remains owned after release. Wireless and
release SDK shutdown behavior is unchanged. Debug echo uses the same ownership
boundary, and switching the retained debug transport to wireless requires ending
the debug process first. The remaining debug socket is a desktop test resource,
not a navigation session or an unbounded connection attempt. Build/runtime
reconnect-cycle and final live arrival verification are pending below.

SDK lifecycle fix verification: bridge build/tests passed in 49.8 s, then the
final source state was rebuilt/verified in 34.1 s and update-installed only in
Waydroid with matching APK read-back hash, while the simulator was closed.
All 30 bridge JVM tests pass. Three actual no-payload connection cycles after
navigation-service destruction pass: SDK queries remain valid, a new socket
reports CONNECTED, closing it reports NOT_CONNECTED, process identity stays
unchanged, and neither foreground navigation service nor standalone session is
left active (`runtime/sdk-lifecycle-cycles.json`). The old build crashed on this
callback boundary. These cycles prove the lifecycle regression, not watch pixels
or native arrival. The first subsequent UI rerun failed because the shell-only
unauthenticated gateway check returned to the previously foreground bridge UI,
so the source MapActivity was not resumed. The harness now explicitly returns
to OsmAnd before each native navigation start; this changes no product code.
The failed run is preserved in `runtime/sdk-cycle-ui-focus-failure/`.

The corrected-focus UI rerun passes all five native/Waydroid checks again,
including initial timeout at 30.157 s, native following continuing, Retry then
Cancel, and native navigation-stop cancellation. Cleanup left no native
simulation or automatic bridge session. The short arrival route and a manual
SDK listener are prepared. The final bridge installed SHA-256 is recorded in
`runtime/installed.json`; source/test APKs are unchanged from their last verified
build. A quiet light simulator was opened only after the reconnect cycles and UI
checks passed. No transmitting watch client has been deployed in this window;
manual SDK Connection → Start is pending before final live arrival verification.

### Final live startup, native arrival and idle cleanup — PASS (2026-11-20)

The user initially thought the corrected simulator crashed, then corrected that
report: it had started and connected. Inspection found its process still alive,
no coredump for that PID, and the corrected bridge SDK CONNECTED in the same
process used by the successful reconnect cycles. The desktop `waydroid status`
command encountered a ContainerManager D-Bus NoReply; Android ADB remained
healthy. No container/session reset was attempted. The private harness used the
explicit configured target with Desk's actual Waydroid product-property check,
plus the exact task-owned forward and live SDK state, before deployment.

The final live run PASSES on the preserved 458 m, 35-point native motorcycle final
approach using REALISTIC simulation and the production NavigationInput/decoder/
renderer with a bounded arrival observer. Go started the automatic standalone
session without switching to the bridge. Readiness arrived at 14.034 s including
SDK deployment: active/unavailable seq 1 was acknowledged but did NOT trigger
ready; usable map-context seq 3 did. The actual OsmAnd ready toast was captured
and visually inspected; the connecting dialog was absent. The map itself used
its native nighttime palette; this is not a claim of watch-pixel inspection.

Watch callbacks: 81 map-context draws, maximum 13 paths; one initial unavailable
view, one active/unavailable loading draw and 11 native-arrival draws. All 81
usable active draws had map context; no route-only fallback was observed. The
bridge recorded 10 matching arrived ACKs. The watch reached native arrival,
remained connected while following was false, then exited normally with SDK
exit 0 and JUNCTION_SUITE_EXIT reason=completed followed by JUNCTION_STOP.
No injected roads, motion engine or replay replaced native navigation.

After watch requests ceased, the navigation service stopped; the measured host
check completed 30.444 s after watch exit (includes probing/screenshot overhead,
not a physical BLE timing measurement). Native finished-route state remained
true until explicit test cleanup. The same bridge PID and simulator remained
alive and live SDK CONNECTED after timeout and cleanup. This verifies the former
null-receiver reconnect boundary without keeping navigation running indefinitely.
Cleanup verified following=false, simulating=false, plugin and profile prompt
flags restored=false, geometry workers=0, standaloneActive=false, no navigation
foreground service, and saved dataField=false unchanged. The debug socket is
intentionally retained with application context and no session owner/listeners.

Current source/test/bridge installed APK hashes are in runtime/installed.json;
actual map hashes, native route and original inputs are in live/maps.json and
live/native/. Watch observer SHA-256:
517c01aca25f6ee8fb3d961a812eebdb8f863fb9614a8b39461aed4aad590add.
The private final-checkpoint-evidence.json combines checks, installed hashes,
callback counts and final source/bridge/SDK state. All failures above remain
preserved and are not retroactively passes. No further SDK/watch source change
or simulator restart occurred during the successful live run.

Remaining gates: physical phone/watch Garmin Connect/Bluetooth and GPS behavior,
Android API 34+ foreground restrictions/OEM battery policy, fresh first-permission
and multiple-watch/busy-field UI exercises, actual haptic feel and riding
readability, production package authentication/release packaging, and the saved
Piazza roundabout regression. This short route contains no roundabout. The
simulator's GTK error-dialog defect is not repaired upstream; preventing the
observed invalid SDK lifecycle and disconnected watch launch avoids those known
triggers, not every possible SDK crash.

## Phone update requested (2026-11-20)

The user connected the phone and explicitly requested updating it. USB inventory
identified one authorized Google Pixel 8 Pro, ARM64/API 37, independently of the
Waydroid target. Its owner-user development packages are net.osmand.plus.junction
and net.osmand.junction.bridge.diagnostics; the separate personal net.osmand.plus
is also present. Installed development APKs were backed up privately and their
signing certificates match the local source/bridge build keys. Existing versions
are OsmAnd 5.5.0/5550 and bridge 0.2-navigation/2. No uninstall, data clearing,
permission change, route replacement, navigation start or watch transfer is part
of this update. A bounded read-only capture found no calculated native route.
A broad package listing initially hit an unrelated user-10 shell permission
restriction; subsequent package paths target owner user 0 explicitly.

The current startup lookup omitted the phone's existing Diagnostics identity.
It now includes that enabled/exported debug companion after the physical-test
identity and before the normal debug bridge. The authenticated source caller and
wire protocol are unchanged. Fresh isolated ARM64 source and matching Diagnostics
bridge builds are in progress; installation and read-back hashes are pending.
Private artifacts, certificates and device identifiers remain under ignored
build/garmin-review/phone-update-20261120/.

While the phone build was running, the user required ARM phone builds at every
milestone. AGENTS.md now requires the isolated ARM64 OsmAnd APK and the matching
phone companion APK, with source revision/package/hash evidence and current
installable artifacts ready for a phone update. Physical installation remains a
separately authorized task; the current phone update is already authorized.

Phone deployment completed: the ARM64 OsmAnd build passed in 340.2 s and the
Diagnostics bridge build/tests in 38.4 s; all 30 bridge JVM tests passed. Fresh
package metadata and signing certificates were checked before installing.
Both owner-user development packages were updated with targeted install --user 0
-r, without uninstall/data clear or permission grants. Installed base APK SHA-256
hashes match their prepared builds. Both packages retain their first-install
identity and data directory, and all captured private settings-file hashes are
identical before any updated app launch. Personal net.osmand.plus package metadata
(code path, data directory, version and install/update times) is unchanged.
The updated Diagnostics StandaloneStartActivity resolves on the phone. This
checks the new debug companion candidate's installed component, not a successful
for-result foreground/Bluetooth handoff on API 37.

APK copies, original installed APK backups, build/test logs, certificate checks,
installed hashes and settings-hash evidence remain privately under
phone-update-20261120/. summary.json records PASS for deployment only. The plugin
still requires explicit enabling in Plugins, with its existing per-profile prompt
choice retained. No new app UI launch, navigation, pairing, simulation or watch
transfer was performed. The prior physical Android foreground/Bluetooth/GPS,
haptic and riding gates remain unexecuted. The new milestone ARM64/companion
readiness requirement is satisfied by these current installable APKs.
## Watch pages in progress (2026-11-21)

The user requested two standalone Garmin pages, navigable with up/down: native
remaining time to destination with distance to the next turn, and time of day.
The implementation negotiates JC3 with the new standalone app, keeping JC2 for
older watches and the activity field. Remaining time is displayed only for a
fresh active scene; it is not locally extrapolated. While another page is shown,
the watch does not acknowledge a junction as drawn or vibrate for one. Native
arrival returns to the arrival screen. The first watch compile failed because the
local X11 display was unavailable; a headless compiler build subsequently passed.
The final standalone watch and its unit-test build compile headlessly; tests
were not executed because the simulator display is unavailable. The isolated
ARM64 OsmAnd and matching Diagnostics companion APK builds passed; all 31 bridge
JVM tests passed. Private source-state, package and APK hashes are in
`build/garmin-review/pages-milestone/source-evidence.json`. No watch-pixel,
live transport, physical control or phone-installation result has been
established for this change. Build evidence is under `pages-milestone/`,
`pages-watch-tests/` and `pages-watch-final/` in `build/garmin-review/`.

On the user's request, a visible desk demo was started on 2026-11-21. After
restoring Waydroid's full UI, the explicitly verified isolated Waydroid apps
were updated and their installed hashes checked. The user started the Garmin
SDK connection; CONNECTED and the exact task-owned forward were verified before
launch. OsmAnd calculated the saved native motorcycle route (182 points, 12
maneuvers) and started REALISTIC simulation. The current standalone watch build
received live map-context scenes; 30 active drawing callbacks were observed at
the checkpoint. The user was directed to up/down controls. Simulator pixels,
page interaction and physical behavior were not independently inspected. The
demo was left running for the user. Evidence is under `pages-demo/`. The first
Waydroid ADB check found the target disconnected after restart; it was connected
only after matching its address against running Waydroid status.

The user requested a larger clock and 24-hour display. The watch clock now uses
two-digit 24-hour time and large numeric fonts, selecting a smaller numeric font
if needed to fit the screen. The updated standalone build compiled and was
launched once after the previous task-owned watch client exited and the exact
forward and SDK CONNECTED state were rechecked. A startup drawing callback was
observed; the clock page's pixels and interaction have not been inspected by the
agent. Evidence: `pages-clock-update/` and `pages-demo/watch-clock.log` under
`build/garmin-review/`. The previous SDK close request returned successfully and
the client exited, but the previous log did not contain a normal stop callback.

The user then requested a screen-filling clock and a next-turn indication of
where to go. The clock uses large drawn 24-hour digits; the journey page shows
the native maneuver direction and road name when available. The new watch build
compiled and was launched on the verified connected simulator. The original
demo route had reached arrival during the rebuild; restarting it from the old
start immediately returned to arrival, so a native REALISTIC return route was
calculated from the current destination. Live map-context callbacks resumed.
Neither the clock pixels nor the new journey-page pixels were independently
inspected. Evidence: `pages-full-clock/` and `pages-demo/`.

The user preferred the preceding clock size and requested a turn arrow. The
earlier numeric-font clock is restored; the journey page now places an arrow by
the distance for straight, left/right and slight/keep maneuvers. Unsupported
turn shapes retain their text and diagram without a guessed arrow. The updated
watch build compiled and was deployed after verifying the task-owned forward and
SDK connection; a drawing callback was observed. Pixel layout and arrow-page
interaction have not been independently reviewed. Evidence is in
`pages-turn-arrow/` and `pages-demo/watch-turn-arrow.log`.

## Fēnix 6 Pro Solar standalone build (2026-11-21)

The user requested a Fēnix 6 Pro Solar build, then deferred visual review. The
official `fenix6pro` profile identifies the 260 × 260 watch and includes the
Pro Solar. The graphical Garmin SDK Manager aborted in WebKit; the installed
command-line manager successfully downloaded the target profile and simulator
fonts. Some font names containing spaces were skipped by that tool. The first
sandboxed compile failed because the SDK cache was read-only; the next compile
exposed the device platform's nine-argument limit. Grouping the existing label
layout parameters resolved that compiler failure. The resulting production
standalone watch build passes, as do 35 actual SDK Fēnix simulator state tests.
The simulator test exit code 1 matches the harness's calibrated passing summary.
No watch pixel review, live Garmin delivery, physical transfer or hardware
behavior was checked. `build/garmin-review/fenix6pro/` preserves build and test
evidence; the failed compile log is described here because the final build
directory replaces the earlier failed compiler log.
The required isolated ARM64 OsmAnd and Diagnostics companion milestone builds
also passed. Their package identities, APK hashes and source-state hashes are
recorded privately in `fenix6pro/milestone-evidence.json`; no phone installation
was performed.

## Forerunner 970 standalone pages transfer (2026-11-21)

At the user's request, USB Garmin `091e:51d5` identified itself in its device
metadata as Forerunner 970. The current standalone build compiled and was copied
to `GARMIN/Apps/JUNCAPP.PRG`; readback SHA-256 matched the source build
(`617feec7295838800e44654f471d0adf16c10986d38925cc9f5b8c726530138f`). The
watch storage was unmounted. USB transfer and readback are verified; processing
after disconnect, launch, page rendering and physical communication are not.
The phone was not changed. The new remaining-time field requires both the
current isolated OsmAnd and matching Diagnostics companion builds, already
prepared in `build/garmin-review/fenix6pro/phone/` with private hashes. Watch
build and readback evidence are in `build/garmin-review/fr970-pages-update/`.

## Phone update for watch pages (2026-11-21)

The user connected the phone and requested the update. A fresh USB inventory
identified the Pixel 8 Pro; the targeted phone was verified by model, vendor
and ARM64 properties rather than reusing an earlier target. Both installed
development APKs were backed up privately; their signing certificates matched
the prepared ARM64 OsmAnd Junction and Junction Diagnostics builds. Owner-user
in-place updates succeeded and installed SHA-256 hashes matched those builds.
Both app installation identities and pre-launch preference hashes were retained;
the separate personal OsmAnd package metadata was unchanged. No app launch,
navigation, Garmin communication or physical display check was performed.
Private evidence is under `build/garmin-review/phone-update-20261121/`.

## Two-minute physical watch exit: current-code review (2026-11-21)

The user asked about the previously observed approximately two-minute watch
exit. The two preserved physical observations and launch-path distinction are
documented above under prompted launch investigation; they do not establish a
cause. A fresh read of the current standalone Go path confirms it asks the user
to open the watch app manually and suppresses the Mobile SDK `openApplication`
call for that standalone session. A separate manual bridge launch can still
request that SDK prompt. The bridge's current 30-second deadline controls bridge
session readiness or silence, not a two-minute watch exit. No current two-minute
watch timer was found in these components. The physical result after the latest
updates, Garmin launch semantics and a controlled launch comparison remain open.
No physical test or change to the running apps was made during this review.

## Selectable watch opening (2026-11-21)

The user requested an OsmAnd choice between requesting automatic watch opening
and asking the user to open the app and tap Go; both then connect automatically.
The existing per-profile offer remains opt-in. A separate per-profile
`junction_auto_open_watch` preference defaults false, preserving manual opening.
With it enabled, the authenticated foreground handoff carries the choice to
the separate companion, which requests `openApplication` once after SDK and
selected-device readiness. Garmin may require watch confirmation. The choice
survives the first-time companion setup path, does not automate the data field,
and does not re-arm on reconnect. The bridge's 30-second readiness/silence
deadlines and session cancellation remain in force. The old approximately
two-minute physical exit is not claimed fixed.

The bridge JVM suite passes 33 tests, including new per-session and cancellation
checks. The isolated Waydroid source, test and bridge builds passed, as did all
five actual Android plugin instrumentation tests, including profile persistence
and clicking the new setting. The isolated ARM64 OsmAnd and Diagnostics
companion phone APKs also built successfully. The last bridge gate test was
added after the Waydroid bridge install and ran in the final phone build; the
installed Waydroid bridge has not been refreshed for an end-to-end automatic
opening test. No new live watch-opening, watch pixels, physical Bluetooth or
two-minute behavior was verified. The updated phone APKs were not installed.
Private build, installed hashes and source-state evidence are under
`build/garmin-review/watch-open-setting/`.

## Web investigation of the physical two-minute exit (2026-11-21)

Garmin documents that app launches from the glance list time out after
inactivity, whereas activity-list launches do not use that timeout:
https://developer.garmin.com/connect-iq/articles/core-topics/Application_and_System_Modules.html
On Garmin's developer forum a developer reports around two minutes on newer
watches and that user interaction can reset the timeout, with simulator behavior
not necessarily reproducing it:
https://forums.garmin.com/developer/connect-iq/f/discussion/402551/app-exits-when-started-with-glance-view
A separate first-hand report describes timeout after background wake on a Venu 2:
https://forums.garmin.com/developer/connect-iq/i/bug-reports/venu2-apps-auto-closing-after-inactivity-from-background-or-glance-launch
These sources concern glance/background launches, not proof that a Mobile SDK
`openApplication` request on a Forerunner 970 uses the same policy. Our previous
two prompted physical runs had `fromGlance=false`; this flag alone does not
identify the phone-prompt launch mode. No authoritative documented API was
found to force the phone request to use the non-timeout activity-list mode.
An informative physical comparison would repeat the same phone-prompt launch
without interaction, and with one deliberate button press roughly one minute
after launch, timing both past four minutes and recording phone/watch evidence.
An app-list launch without interaction is the comparison. A shifted timeout
would support an inactivity timer, not prove its internal mechanism. No new
physical test or workaround was performed during this investigation.

### User-reported physical inactivity comparison

The user subsequently reported that the phone-prompted watch app closed after
approximately two minutes without interaction, and approximately three minutes
when a watch button was pressed once at one minute. These are user-reported
observations, not independently timed traces. The one-minute shift strongly
supports an inactivity timeout reset by interaction. It does not prove the
internal Garmin launch mode, identify a supported timeout override, or prove
the app was launched from a glance. The user reports that opening Junction from
the watch app list has always worked. No new diagnostic trace, code change or
workaround was produced from this comparison.

### Further API and source investigation

The installed Mobile SDK 2.4.0 exposes a single `openApplication` signature
with device, app and listener; its Android device strategy forwards package,
action, device and app to Garmin Connect. No launch-mode or inactivity-timeout
parameter is exposed. That does not establish undocumented watch firmware
behavior. Junction is already a `watch-app` and does not implement a glance;
removing a glance or changing a widget to a watch app therefore does not apply.
The navigation input already requests an update each second during operation,
yet the observed prompted run timed out; redrawing is not evidence of a reset.

An independent report on Garmin's forum describes a phone message followed by
`Background.requestApplicationWake`, a two-minute timeout on a Forerunner 255s,
and no timeout on the reporter's Fēnix 6. It is a different launch API and
device, not proof of our 970's mechanism:
https://forums.garmin.com/developer/connect-iq/f/discussion/371772/requestapplicationwake-closes-after-2-minutes-of-inactivity
Garmin's `System.exitTo` opens another app with a confirmation dialog and exits
the current one; it is not a demonstrated silent promotion to activity-list
launch: https://developer.garmin.com/connect-iq/api-docs/Toybox/System.html
Repeated backlight calls do not document an inactivity-timer reset and can be
limited by device policy:
https://developer.garmin.com/connect-iq/api-docs/Toybox/Attention.html
No documented way to synthesize user interaction or override the timeout was
found. User activity-list launch remains the observed reliable path. The 970
manual permits reordering the app list for quicker access:
https://www8.garmin.com/manuals-apac/webhelp/forerunner970/EN-SG/GUID-581BE386-4338-45BB-8882-1CF96A2B5A4A-3186.html
The previously prepared independent launch-probe alternatives have not been
run; background wake and notification are hypotheses, not established fixes.

### Separate notification-action physical test prepared (2026-11-22)

At the user's request, the connected Pixel 8 Pro and Forerunner 970 were
identified independently. The earlier local launch-probe files were not found,
so a new separate one-shot probe was prepared under
`build/garmin-review/notification-launch-probe/`. It sends no route or location
data. The watch app registers for phone messages when opened once; its background
service posts an action-bearing notification, whose Open action should launch
the separate watch test app. Both artifacts compile. The test phone package
`net.osmand.junction.launchprobe` was installed as a separate identity and its
installed APK hash verified. The separate watch app was copied to
`GARMIN/Apps/JUNCTEST.PRG`, read back with matching SHA-256
`02d56097b8f2f5471add1f3edffb18eefc5268967a41a465c2edfce3cc5afb57`, and the
watch volume unmounted. The phone test activity was opened. An initial phone
install attempt stopped before installation because it guessed the wrong APK
filename; reading Gradle output metadata corrected the path. No existing
Junction identity was updated. Watch processing, registration, notification
delivery, action launch, timing and resulting lifecycle remain unverified.

The user subsequently reported that the phone showed notification success but
no notification appeared on the watch. This confirms neither watch-side message
processing nor display; the action-launch timing test has not yet run. The phone
was disconnected when a log read was attempted, so no diagnostic logs were
collected. Reconnection was requested for a further check.

On a repeat attempt the user confirmed opening the watch test and seeing its
timer before sending; no notification appeared. The connected Pixel test-app
log recorded `Sending notification request` followed by `Request sent:
SUCCESS` at 14:20:00 (twice). This is the phone SDK callback, not evidence that
the watch background service ran or posted a notification. The watch-side
error log has not yet been inspected.

After the watch was connected and identified as Forerunner 970, its existing
`GARMIN/Debug/err_log.txt` was searched for the test identity and Connect IQ
errors; no matching entries were found. An empty, separate
`GARMIN/Apps/LOGS/JUNCTEST.TXT` was created to capture the test app's output and
possible runtime errors during a repeat attempt; existing logs were retained.
The watch was unmounted. The new diagnostic log has not yet been reviewed.
On the next attempt the user reported that a notification appeared. Its exact
content and action, and whether opening it changes the timeout, still need
confirmation. On reconnection the USB device appeared as Garmin 091e:0003;
the expected watch file-transfer volume was not available, so the test log was
not read. The reason the earlier attempts showed no notification is unknown.
The user later identified Do Not Disturb as the reason for the missing
notification and reported that the notification now appears but does not
persist in the notification glance. Notification-action launch and its
inactivity behavior still have not been observed.
The user subsequently reported that no Open action was available or selectable;
the notification-launch timing experiment therefore remains incomplete.
The user also reported that pressing the top-right watch button brought up
nothing. No conclusion can be drawn about the inactivity timeout from this
notification experiment.

The user reports that the official Google Maps Garmin app opens through a
prompt and remains open. Garmin's support documentation describes a prompt
when phone navigation starts and says no activity recording is started:
https://support.garmin.com/en-US/?faq=KrKdkFDgkz5cMcqghYnTo6 . This is a
relevant counterexample to treating prompted launch alone as a confirmed cause.
Its internal launch path and behavior under the same timed conditions remain
unverified; neither special access nor a workaround is established.

### Selectable opening installed on physical phone (2026-11-22)

At the user's request, the verified connected Pixel 8 Pro received the already
built selectable-opening milestone APKs as in-place updates for
`net.osmand.plus.junction` and `net.osmand.junction.bridge.diagnostics`.
Prepared source hashes (excluding changed task documentation) and APK hashes
matched the recorded milestone evidence; both installs succeeded and installed
APK hashes matched. The updates preserve application data. Private before and
after hashes are in `build/garmin-review/phone-update-watch-open/`. The watch
was not updated. The setting remains default-off, and physical prompt behavior
and the two-minute issue have not yet been retested with these phone builds.
During setup the user initially enabled automatic opening in the Default
profile while navigating with Motorcycle. A subsequent read-only preference
check showed automatic start and automatic opening enabled for Motorcycle and
Motorcycle selected. The user then reported no watch prompt. At inspection the
Diagnostics companion process was not running and no `JunctionBridge` log was
present in the current capture; this does not establish why the handoff did not
run. No prompted-launch timing test has yet completed.
The user confirmed restarting navigation. Android system logs then showed
OsmAnd's lookup of `net.osmand.junction.bridge.diagnostics` blocked by package
visibility. The junction manifest listed the debug and physical-test packages
but omitted Diagnostics. Added the missing query; ARM64 OsmAnd and Diagnostics
companion builds passed, and inspection of the built OsmAnd manifest confirmed
the Diagnostics query. The corrected OsmAnd APK was installed in place on the
verified Pixel and its installed hash matched. Build and install evidence is in
`build/garmin-review/phone-visibility-fix/`. The companion was already at the
required version. The actual watch-opening prompt and inactivity timing remain
unverified after this fix.
On retry the user confirmed the watch prompt appeared. The phone log records
`PROMPT_SHOWN_ON_DEVICE`, followed by successful sends and watch drawing
acknowledgements; a complete untouched-duration result remains pending.
The user reported the watch closed while navigation information kept updating.
The captured phone log records 90 successful sends and 89 drawing
acknowledgements; the first and last acknowledgements were 14:52:42.834 and
14:55:38.838 (176.004 seconds apart). Some intermediate acknowledgements report
`stale_source`, so continuity of fresh route data is not established. The log
does not record the exact watch closing time or prove the reason for closure;
it establishes repeated phone/watch communication during this run. Capture is
at `build/garmin-review/physical-update-repeat/bridge-logcat-updated.txt`.

### Independent phone-prompt comparison prepared (2026-11-22)

The separate temporary launch probe phone app was changed from posting a
notification request to calling the same Garmin Mobile SDK `openApplication`
API as Junction, targeting the existing separate watch test app. The unchanged
watch probe displays an elapsed timer and updates it once per second. The phone
probe compiled, was installed in place on the verified Pixel, and its installed
APK hash matched; its activity opened and listed the prompt-test instruction.
Phone test logs are being captured under
`build/garmin-review/notification-launch-probe/phone-prompt-log.txt`. This
probe does not send navigation traffic, and no watch prompt or timing result is
claimed until the physical test is performed.
In the physical test, the phone log recorded `PROMPT_SHOWN_ON_DEVICE` at
15:54:07 and the user reported the independent test app closed before four
minutes. The exact closure duration was not given, and no watch log was read
for this run. This reproduces a closure on a different app with the same phone
SDK opening API, but does not establish the watch system's internal cause or
prove the behavior of other launch APIs. The independent probe does not send
ongoing navigation traffic.
The user estimated the independent test ran for two minutes and some seconds,
not exactly 120 seconds. This is an estimate, not an instrumented stop time.

### Independent background-wake comparison prepared (2026-11-22)

The separate temporary watch probe now handles a phone message by calling
`Background.requestApplicationWake` and then `Background.exit`; its timer view
remains unchanged. The separate phone probe now sends that background message.
Both compiled; the first watch compile failed due to unavailable X11 and the
headless retry succeeded. The phone APK was updated on the verified Pixel with
a matching installed hash. The test PRG was copied to the verified Forerunner
970 as `GARMIN/Apps/JUNCTEST.PRG`, read back with a matching hash and unmounted.
The phone probe was opened and its wake-request instruction appeared in its log.
Processing on the watch, the wake prompt and the duration remain unverified.
Private evidence remains under `build/garmin-review/notification-launch-probe/`.
The user subsequently reported the test closed before four minutes after the
background-wake instructions. The phone log records a successful SDK send at
16:01:51; that callback does not itself establish watch-side processing or
prompt acceptance. The exact duration and watch-side log were not yet captured.
The user then confirmed accepting the watch prompt and observed the displayed
test timer reach approximately 125 seconds before closure. This is a physical
background-wake launch, distinct from the Mobile SDK `openApplication` test;
neither route kept the independent probe open in these observations.
For the direct comparison, the user reported starting a Google Maps route,
accepting its watch prompt, and Google Maps remaining open after four minutes
untouched on the same watch. This reinforces the need to identify differences
in Google Maps' launch and integration; its underlying APIs and runtime state
have not been determined. The phone was disconnected when a read-only startup
log comparison was considered, so none was collected.
After the user reconnected the Pixel, a bounded read-only search of recent phone
logs found no Google Maps watch app ID, `openApplication`,
`requestApplicationWake`, or identifiable Garmin/Google Maps launch markers.
Only aggregate match counts were examined; this cannot identify or exclude any
underlying launch mechanism and no route details were retained.

The user asked whether wrist movement or screen wake could reset the inactivity
timeout. Garmin's Forerunner 970 documentation describes Wake On Gesture and
display timeout, but does not say that a gesture resets a Connect IQ app's
inactivity timer:
https://www8.garmin.com/manuals/webhelp/GUID-025D75CF-3445-49E1-8D81-1AA74AB4E00F/EN-GB/GUID-5E2FECFE-27DC-49D3-BFDD-E3D3B0A41575.html
An older prompted Junction test closed both worn and off-wrist, but whether
wrist gestures occurred in the worn run is unknown. Deliberately waking the
display by wrist gesture, with no touch or button input, has not been tested.
