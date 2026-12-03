# All the Sculk

Forge 1.20.1 (47.4.23), Java 17, ForgeGradle 6, mod id `allthesculk`. Compatibility mod: Deeper and Darker's Otherside
becomes the single sculk dimension for Deeper and Darker 1.3.3, Call from the Depths 1.22.1 (`callfromthedepth_`) and
Arda's Sculks 1.4.3.5_1 (`sculks_of_arda`). Spec: `All_the_Sculk_Implementation_Handoff.md`.

- Read `MODMAP.md` (decisions, known issues) and `docs/ARCHITECTURE.md` first.
- Data under `src/main/resources/data` and `assets/allthesculk` is generated: edit `tools/gen_data.py` /
  `tools/gen_assets.py`, then `python3 -I tools/gen_data.py` (validates IDs). Rebuild the manifest with
  `python3 -I tools/build_manifest.py`.
- Upstream archives are local evidence only: `upstream/`, `.extract/`, `.decompiled/` (gitignored, never shipped).
  Pins and hashes: `gradle.properties`, `docs/DEPENDENCIES.md`.
- Checks: `gradlew-quiet.sh . compileJava`; GameTests `runGameTestServer` (delete `run-gametest/world` first);
  dev server with `-PautostopTicks=N -PdevCommands="cmd;cmd" -PserverDirectory=<dir>`; `/allthesculk status|scan|sample`.
  Production server copy: `.cache/prod/forge-1.20.1-47.4.23-server`.
- Client checks: `-PquickPlay=<save> -PmusicTrace -PdevCommands="@ticks:cmd;..."` under `gamescope --backend headless`
  (Quick Play auto-confirms the experimental-settings screen); kill client JVMs by anchored PID match, not `pkill -f`.
- Screenshots: add `-Pshowcase=tools/showcase/<script>.txt -PclientSize=1920x1080`; shots land in `run/screenshots/`.
  The showcase lives in `src/devClient` (runClient only, never in the jar).
- After a worldgen change: regenerate inventory (`/allthesculk inventory`), run `tools/feature_cycles.py`, scan fresh
  chunks and grep for "Tried to load a block entity" and "far chunk".
