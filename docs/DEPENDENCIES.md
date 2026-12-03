# Dependencies and pins

| Artifact | Mod ID, metadata version | Distribution | Build coordinate | SHA-256 |
|---|---|---|---|---|
| Deeper and Darker 1.3.3 | `deeperdarker` 1.3.3 | CurseForge file 5906086; same bytes as Modrinth version `e2oirgc2` | `maven.modrinth:deeperdarker:e2oirgc2` | `d07dc6155e0b751c7d1ec26dabb7284a41798c85e48b0d809fd1254e489ed455` |
| Call from the Depths 1.22.1 | `callfromthedepth_` 1.22.1 | CurseForge project 1013658, file 8608390 (`callfromthedepth_-1.22.1-forge-1.20.1.jar`) | `curse.maven:call-from-the-depths-1013658:8608390` | `2098447c42102d38dd1e1f14cab079661c0ddcb16503f3571199c9775cd1a47e` |
| Arda's Sculks 1.4.3.5_1 | `sculks_of_arda` 1.4.3.5 | Modrinth version `haa8Slx0` | `maven.modrinth:LfM2UVYA:haa8Slx0` | `13111a01dd7261c68a4980c14e0775f0a6c5fc318946535d45c1110c94eef19f` |
| GeckoLib 4.8.4 | `geckolib` 4.8.4 | GeckoLib Maven (`software.bernie.geckolib:geckolib-forge-1.20.1:4.8.4`) | runtime only | `33765775385857e7be6dca712d37f1cf05b48d052b86a8453c93631009ea1106` |
| Forge | 47.4.23 (minimum declared: 47.1.3) | Forge Maven | `net.minecraftforge:forge:1.20.1-47.4.23` | - |

The coordinates live in `gradle.properties`. `./gradlew verifyUpstreamPins` (run before every `compileJava`) fails
the build if any resolved archive's SHA-256 differs from the table.

`mods.toml` declares all three content mods and GeckoLib as mandatory on both sides, with ranges matching the
metadata versions: `deeperdarker [1.3.3,1.4)`, `callfromthedepth_ [1.22.1,1.23)`, `sculks_of_arda [1.4.3.5,1.4.4)`,
`geckolib [4.4,)`. Arda's Sculks itself requires GeckoLib; Call from the Depths lists it as optional. Ordering
`AFTER` on the three content mods places `mod:allthesculk` above them in the data pack list, which the integrated
overrides rely on. `/allthesculk status` reports the actual position.

No other runtime dependency was found in the boot logs of the pinned set on a dev server, a production Forge 47.4.23
server, or a dev client.

## Re-creating the local evidence

The repository keeps the upstream archives out of version control and out of the release JAR (`.gitignore`:
`upstream/`, `.extract/`, `.decompiled/`). To regenerate them after cloning:

1. Download the three files above into `upstream/<mod>/` and check their SHA-256.
2. Extract each into `.extract/<mod>/` (data only; nothing is executed). `tools/gen_data.py`, `tools/worldgen_trace.py`
   and `tools/template_audit.py` read from `.extract/`.
3. Optional, for reading upstream code: decompile with Vineflower into `.decompiled/<mod>/` and run
   `tools/remap_srg.py <srg_to_official.tsrg> .decompiled` to replace SRG names with official names.
