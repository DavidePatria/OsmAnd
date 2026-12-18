# Fēnix 6 Pro Solar standalone build

The `fenix6pro` profile also covers the Fēnix 6 Pro Solar. It has a 260 × 260
round display and Connect IQ API 3.4. This is the standalone app, using the
same app identity and bridge protocol as the Forerunner build. It is not a
build for the 6S Pro Solar or 6X Pro Solar.

Install Garmin's `fenix6pro` device profile and simulator fonts, and use the
same private development key as the other Junction builds. Then run:

```sh
python3 integrations/garmin/dev.py build --target fenix6pro --out build/garmin-review/fenix6pro/watch
python3 integrations/garmin/dev.py check --suite fenix6pro --out build/garmin-review/fenix6pro/watch-tests
```

On 2026-11-21 the standalone build compiled and 35 SDK simulator state tests
passed on the Fēnix profile. The earlier compile hit the older platform's
nine-argument limit; the label-layout function now groups existing parameters.
The SDK test harness uses a test heap and does not establish production heap
capacity. Rendering, the new screen layout, live phone delivery, older-device
transport compatibility, vibration and physical-device behavior remain untested.
No watch transfer was performed. The build and private source/device evidence
are under `build/garmin-review/fenix6pro/`.
