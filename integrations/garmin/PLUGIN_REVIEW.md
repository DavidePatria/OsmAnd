# Junction plugin boundary and upstream review

## Branches and scope

`codex/junction-plugin` contains the optional stable-junction feature. The paused
moving-map experiment is preserved on `codex/moving-map` at `8a9bdac28e`,
including its uncommitted route-position export, bridge mode and investigation.
The shared baseline `ad414413bb` preserves the watch compatibility fixes and
physical observations independently of that experiment. No remote was changed.

This refactor preserves the existing v1 snapshot and bridge/watch wire formats.
It does not change native route calculation, turn selection, map matching,
roundabout distance rules, geometry budgets or the renderer. No Garmin SDK is
added to OsmAnd's dependency graph.

## Ownership

The disabled-by-default `JunctionPlugin` owns the existing `junction_auto_start`
profile preference, launcher and lazily created snapshot provider under
`OsmAnd/src/net/osmand/plus/plugins/junction/`. Disabling it stops new exports,
invalidates geometry tickets, cancels pending observations and shuts down the
worker and dismisses any open startup prompt. Re-enabling creates a fresh
provider and session. Late worker results
cannot publish into the replacement provider.

The existing preference key is retained, so a remembered per-profile startup
choice survives. Enabling the plugin is now a separate, explicit prerequisite.
The switch has moved from general navigation settings to the plugin's settings
screen. It does not enable itself merely because the bridge is installed.

By default, with the startup choice enabled, navigation shows “Open the Junction
app on your Garmin, then tap Go.” A separate per-profile opt-in can request
opening the app on the watch automatically instead. Both paths use the separate
bridge's authenticated transparent activity to start a standalone-only
foreground connection. Garmin may still prompt for confirmation on the watch.
Routine startup needs no bridge
screen or Connect button. First-time permissions/watch selection still use the
companion screen. The settings page also offers Connect/retry during navigation.
Debug startup recognizes the existing physical-test and Diagnostics companion
identities before the normal debug bridge, allowing signed updates to preserve
the phone's companion data. Production identity/authentication remains a release
gate; this does not broaden the authenticated OsmAnd caller identity.

The new v1 startup feedback uses a per-attempt Android ResultReceiver capability;
it is independent of the unchanged snapshot/wire protocol. The bridge validates
Android's for-result callingPackage against the isolated OsmAnd identity. Its
launcher queries PackageManager for a real enabled/exported activity; an
explicit Intent's resolveActivity helper alone does not prove installation.
Feedback is parcelled as the platform ResultReceiver, so the bridge never needs
to load a private OsmAnd callback class. Its
non-exported service and cancellation receiver remain inaccessible directly;
the returned immutable PendingIntent cancels only its matching session. Pausing,
cancelling, starting another navigation or disabling the plugin cancels it.
Native arrival may remain connected while the open watch requests its arrival
screen. The plugin observes native finished-route state after the routing
transaction, because arrival clears following before setting that state.
An initial attempt expires after 30 seconds without an acknowledgement matching
a usable guidance or arrival scene offered in that attempt; loading frames and
SDK send success are insufficient. Once acknowledged, 30 seconds without
valid watch requests stops the connection, including after a disconnect. Retry
is explicit, with no repeated watch-launch prompts. OsmAnd also bounds a missing
handoff callback or bridge failure. These are transport limits, not a second
navigation state machine.

Debug tethered testing has one additional SDK lifetime boundary:
`GarminSdkLifecycle` keeps an application-owned SDK receiver between sessions.
SDK 2.4.0 otherwise leaves its ADB server alive after shutdown, and the next
socket callback crashes against its cleared receiver. Session cleanup still
removes its SDK listeners, foreground service, source binding and worker.
The retained socket has no navigation owner or source access. This applies only
to opt-in debug tethered transport; wireless/release shutdown is unchanged.
End the debug process before switching that transport back to wireless.

This automation targets only the standalone watch app. It neither rewrites the
saved data-field choice nor replaces an already running data-field connection.
Existing manually started data-field behavior is unchanged. The legacy automatic
NavigationActivity launch extra is no longer used. The separate manual bridge
Start action retains its existing single watch-open request behavior.

## Remaining shared integration points

| File / area | Reason | Disabled behavior |
| --- | --- | --- |
| `PluginsHelper` | Register the plugin and dispatch optional snapshot/lifecycle hooks | Does not invoke disabled plugins |
| `OsmandPlugin` | Default no-op following-mode notification and nullable snapshot hook | Existing plugins retain default behavior |
| `RoutingHelper.setFollowingMode` | Notify enabled plugins after an actual transition, in either direction | No companion-specific reference or launch |
| `OsmandAidlApi.getAppInfo` | Append an optional snapshot supplied by an enabled plugin | Snapshot absent; no Junction provider is constructed |
| `AppInfoParams` | Existing additive v1 Bundle serialization | Old fields and method signatures preserved |
| `SettingsScreenType` and resources | Register the plugin settings screen, strings and layout | General navigation settings have no Junction switch |
| `OsmAnd-java/router/junction` | Existing platform-independent bounded geometry, progress and cache logic | Not invoked by the disabled plugin |

The generic hooks contain exceptions so an optional plugin failure does not
interrupt the navigation transition or the base app-info response. The existing
AIDL LOCATION/connected-app authorization remains in force. While the plugin is
enabled, authorized app-info requests still receive the optional export; a
separate request/capability API would be an additional upstream design decision.
With multiple snapshot exporters the first non-null result wins; this narrow
extension is not a general multi-provider registry.

## Development installation

Ordinary debug builds retain their upstream application ID, label, icon and
manifest. Explicitly add `-PjunctionDevelopment=true` for the isolated
`net.osmand.plus.junction` app, dark icon, shell/DUMP-protected diagnostic
receivers and separate FileProvider authority. The flag applies only to debug
source sets and identity. Release never includes those receivers.

```sh
./gradlew -PjunctionDevelopment=true \
  '-Dorg.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8' --max-workers=2 \
  :OsmAnd:assembleAndroidFullOpenglX86Debug :OsmAnd-api:assembleDebug
```

Enable **Garmin Junction** in OsmAnd's Plugins screen before using the bridge.
The settings page edits the active navigation profile shown in its footer; choose
the intended OsmAnd profile before opening the page.
The protected development desk tool also supports explicit `enable_plugin` and
`disable_plugin` operations; it does not auto-enable during capture.

The launcher and bridge still authenticate/select the existing isolated
development package. Choosing production package identities and distribution,
and validating foreground behavior on supported Android versions, remain
release work. This refactor is an upstream review preparation checkpoint,
not a claim of production readiness or upstream approval.

## Verification

Actual commands, outcomes, failures and private evidence are recorded in
`tasks/verification.md`. The instrumentation tests exercise real plugin dispatch,
disabled omission, wrapper compatibility, fresh sessions after re-enable, closed
provider behavior, preference retention and the actual plugin settings row. Existing API Parcel, Java geometry,
bridge and Garmin state tests remain separate checks. Native simulation is
required for active routing/roundabout regression; simulator state tests alone
do not establish map pixels, physical delivery, haptics or watch stability.


Observed checks on 2026-11-20: the development APK/test APK build, 109 host tests,
39 Java junction cases, 21 bridge cases, 8 API Parcel cases, 34 actual Garmin
state tests and five Android plugin tests passed. A 458 m native REALISTIC
source/Binder/codec route reached arrival in 67.471s and exercised worker cleanup
and fresh-session re-enable while preserving the same junction geometry. An
earlier 1,487 m route hit its 180s observer bound and is retained as incomplete
arrival coverage. Neither is a roundabout regression or Garmin transport test.
All test failures and narrower evidence boundaries are retained in verification.

The final settings screenshot was captured after its opening transition and
visually inspected. Test data, route inputs, device identifiers, screenshots and
logs remain under ignored review output. Builds/tests required no physical-phone
or physical-watch access and nothing was pushed or published.
