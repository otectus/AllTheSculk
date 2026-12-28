# Dependencies and pins

| Artifact | Mod ID, metadata version | Distribution | Build coordinate | SHA-256 |
|---|---|---|---|---|
| Java Runtime | Java 17 (required by Forge 1.20.1) | Adoptium / system JDK 17 | `JavaLanguageVersion.of(17)` | - |
| Deeper and Darker 1.3.3 | `deeperdarker` 1.3.3 | CurseForge file 5906086; same bytes as Modrinth version `e2oirgc2` | `maven.modrinth:deeperdarker:e2oirgc2` | `d07dc6155e0b751c7d1ec26dabb7284a41798c85e48b0d809fd1254e489ed455` |
| Call from the Depths 1.22.1 | `callfromthedepth_` 1.22.1 | CurseForge project 1013658, file 8608390 (`callfromthedepth_-1.22.1-forge-1.20.1.jar`) | `curse.maven:call-from-the-depths-1013658:8608390` | `2098447c42102d38dd1e1f14cab079661c0ddcb16503f3571199c9775cd1a47e` |
| Arda's Sculks 1.4.3.5_1 | `sculks_of_arda` 1.4.3.5 | Modrinth version `haa8Slx0` | `maven.modrinth:LfM2UVYA:haa8Slx0` | `13111a01dd7261c68a4980c14e0775f0a6c5fc318946535d45c1110c94eef19f` |
| GeckoLib 4.8.4 | `geckolib` 4.8.4 | GeckoLib Maven (`software.bernie.geckolib:geckolib-forge-1.20.1:4.8.4`) | runtime only | `33765775385857e7be6dca712d37f1cf05b48d052b86a8453c93631009ea1106` |
| Forge | 47.4.23 (minimum declared: 47.1.3) | Forge Maven | `net.minecraftforge:forge:1.20.1-47.4.23` | - |
| JEI *(optional, client-only)* | `jei` 15.20.0.135 (declared range: `[15.0,)`) | BlameJared Maven | `mezz.jei:jei-1.20.1-forge:15.20.0.135` | - |

The coordinates live in `gradle.properties`. `./gradlew verifyUpstreamPins` (run before every `compileJava`) fails
the build if any resolved archive's SHA-256 differs from the table.

`mods.toml` declares all three content mods and GeckoLib as mandatory on both sides, with ranges matching the
metadata versions: `minecraft [1.20.1,1.20.2)`, `forge [47.1.3,)`, `deeperdarker [1.3.3,1.4)`,
`callfromthedepth_ [1.22.1,1.23)`, `sculks_of_arda [1.4.3.5,1.4.4)`, `geckolib [4.4,)`, and optional client-side
`jei [15.0,)`. Arda's Sculks itself requires GeckoLib; Call from the Depths lists it as optional. Ordering
`AFTER` on the three content mods places `mod:allthesculk` above them in the data pack list, which the integrated
overrides rely on. `/allthesculk status` reports the actual position.

No other runtime dependency was found in the boot logs of the pinned set on a dev server, a production Forge 47.4.23
server, or a dev client.

## Optional integration test pins (`0.3.0`)

Optional integrations auto-activate only when installed and carry no mandatory dependency in `mods.toml` (`ordering = "AFTER"`
optional entries ensure conditional built-in packs load above supported add-ons). Every optional profile below is
reproducible locally via `-PoptionalProfile=<name>` after placing the archives under `upstream/optional/`:

| # | Archive (`upstream/optional/...`) | Mod ID, internal version | Side | SHA-256 | Notes / Transitive Deps |
|---|---|---|---|---|---|
| 1 | `01_dungeons_dd/dungeons-and-villages-deeper-and-darker-1481113-9049315.jar` | `pv_dav_darker_structures` `1.3` | Both | `f014e9101b3d0ce019dc81cdd107f6a342a6824c492fb895944c0e07e6c0d367` | Standalone |
| 2 | `02_resonant_synthesis/resonant-synthesis-1374600-8082368.jar` | `resonant_synthesis` `0.3.0` | Both | `3ab507a666c74180417f2b862c122d7d1e26798878b8d36ca474f04c7a6415a8` | Requires `curios`; Create craftings require `create 6.0.8` |
| 3A | `03_dd_spellbooks_a/darkermagic-1.4.0-1.20.1-ver.a.jar` | `darkermagic` `1.4.0-1.20.1` (Ver A) | Both | `1c19a79bf6de18ef95a261898c813e86c637e86b0c84eb3f2671d6f630ee4316` | `irons_spellbooks`, `irons_lib`, `playeranimator`, `caelus`, `curios` |
| 3B | `03_dd_spellbooks_b/deeper-and-darker-spellbooks-1432746-9326774.jar` | `darkermagic` `1.4.0-1.20.1` (Ver B) | Both | `86d7625ba859b7aaad3f72e4e2d7457dbf90850000996c70724535bfbd8d0665` | Same deps (`0.10` Eldritch Spell Power variant) |
| 4 | `04_dd_cataclysm/deeper-and-darker-to-cataclysm-progression-1207952-6973586.jar` | `deeper_and_darker_to_cataclysm` `1.0.0` | Both | `ded36f8bdee2e3fc195ca459f57abbc7543a0639da4b411305812350370d8cfb` | Requires `cataclysm` + `lionfishapi`; opt. `cataclysm_tools`, `cataclysm_weaponery` |
| 5 | `05_dd_delight/deeper-and-darker-delight-a-farmers-delight-add-on-1836894-9879650.jar` | `deeperdelight` `1.0.1` | Both | `03ef506d773d4b5e038218ea410b7a555104480021f6ff58c41ca95ac0fb31a8` | Requires `farmersdelight`, `komikans_pantry` |
| 6 | `06_soul_elytra_cataclysm/deeper-and-darker-soul-elytra-with-cataclysm-1397446-8209747.jar` | `deeperenderelytra` `1.1-1.20.1` | Both | `bfc82d1e56c26896a633f85de4f262870daa2337e995d42e1e6bee200efbba12` | Requires `cataclysm` |
| 7 | `07_emc_dd/projecte-emc-for-deeperdarker-1670641-8747445.jar` | `deeperdarker_emc` `0.1.0` | Both | `6451c118e4cc4aa42acde98611f8cf933f6a88dbe20a0b939b71793888512908` | Requires `projecte` |
| 8 | `08_regrowth/deep-dark-regrowth-827619-5308579.jar` | `deep_dark_regrowth` `1.2.6.1` | Both | `3a2d487db40e1fe13307f8203ca69627787aede9bd332cf8bb2c29b41ec3fe88` | Uses core `geckolib` |
| 9 | `09_create_deep_dark/create-deep-dark-1020173-5868515.jar` | `create_deep_dark` `1.7.0` | Both | `320bb02b461dbe6e1d9f24321e33e52d761ea12bdcc6c26d977ce325d9f91afa` | Tested with `create` `0.5.1.j` and `6.0.8` |
| 10 | `10_deep_dark_trader/deep-dark-trader-1233118-7697164.jar` | `deep_dark_trader` `1.0.2` | Both | `20972694ad52d99bf64b14089d91bcf6932611c4356005f06dc43a60d584ac00` | Standalone (enriched when `deeperdelight` loaded) |
| 11 | `11_sculk_horde/sculk-horde-501766-8704762.jar` | `sculkhorde` `1.20.1-0.12.7` | Both | `5e6f1c43a82e075a16844a75d88736b18ba094ccb72fbb2e51033bcc4a7b8d9b` | Uses `geckolib` |
| 12 | `12_epic_fight_super_warden/epic-fight-super-warden-1272352-7144759.jar` | `super_warden` `20.13.0` | Both | `d6a5ca943ce726e5260132622c5c865fceb0c68b25b9ab1f01b130ffae1990b9` | Requires `epicfight` `20.13.6` + `epic_fight_avalon` |
| 13 | `13_one_warden/one-warden-for-each-ancient-city-953869-4981393.jar` | `blockwardens` `1.0` | Server/Both | `44f88f6040877b2ba7aed9f7d9d25291d14118671082405f475c94f42dabe663` | Mixin uses empty refmap (production obfuscated Forge) |
| 14 | `14_warden_reborn/warden-reborn-1609494-10286094.jar` | `wardenreborn` `2.0.1` | Both | `cdb91feb41550aa8608990e9341fa2440cae843f2b65443384c440f28bbe0674` | CF file `2.1.1`; uses `geckolib` |
| 15 | `15_beyond_deepest_dark/beyond-deepest-dark-sculk-dimension-1450057-7710516.jar` | `beyond_deepest_dark` `1.271` | Both | `de95fe5a938d5cfea68ad2b10bce0fb9e2a2da6487067fca0bc699b3eaa8ad65` | Uses `geckolib`; opt-in merge |

Transitive libraries verified under `upstream/optional/_deps/`: `curios` `5.14.1+1.20.1` (`1e817919a35b37cf30524aaec73f0ca5130452f23f168f844854df282eb8e51f`), `caelus` `3.2.0+1.20.1` (`43cabe35f0618c0bd01af02e7568ca6f15fd32bb6a90d04c9898bb01e8dc1e81`), `playeranimator` `1.0.2-rc1+1.20` (`90d9965cb9efdbda29fdc5610be3914cf7008bf5c392ff34f7ab25f96a852691`), `irons_spellbooks` `1.20.1-3.16.4` (`fcb035bb4041d4d9b0288da31ee770535c51aa6fa1f79476428e50a116dba20c`), `irons_lib` `1.20.1-2.5.0` (`7b2e15ab14e7b17a45ed77600ff2cede5c132f00c1cddc1a46368f7b17043968`), `create` `6.0.8` (`6fbb910c367dbce8e4fc7e5bf64b6edd4de980906ed00af8e47e4af843c0d9b0`), `create` `0.5.1.j` (`a18763be04f6a7921d2e3bc5e9150b0bb5bc89b5ef45a607e93939972021f932`), `cataclysm` `3.28` (`345c320ada178145e74de79cff48ef6ee6fe7039872111c2df1cd4f86b301873`), `lionfishapi` `3.0` (`d2fdaf7e9bc53fde7da4a86ab17018a3ed6c16fc2d46de5054e5a83e2bef7871`), `cataclysm_tools` `2.0.0` (`521239e330050ba785261953a13e009c68180c846902bf3b439f6cf0208be1a7`), `cataclysm_weaponery` `2.0` (`2a50a0456670461b282399758b899a256825c1dbd010f2c3a790c1f544a2cb0f`), `farmersdelight` `1.20.1-1.3.4` (`34f03eb671ea1ca579b00c98e4541404cb96d1a292014aed9cc5eb45ad8afbce`), `komikans_pantry` `1.0.0` (`b388d83582e700801424798cf1c19bfcfb17c380bce41bed239a6d8d9e33684d`), `projecte` `1.0.1` (`f51f387e56307e7cda26915ca0c789760d85e97a8b40b8bfa0988be66371d018`), `epicfight` `20.13.6` (`763a3cc1d2a1fad5b8fd8f3841e362acd99311118d7f8216331687ac1e16f8fd`), and `epic_fight_avalon` `20.12.6.3` (`34a768934f7f4d7607268e58665eb1b02be22ba7c5a7d709f999ac2c623e9a94`).

## Re-creating the local evidence

The repository keeps the upstream archives out of version control and out of the release JAR (`.gitignore`:
`upstream/`, `.extract/`, `.decompiled/`). To regenerate them after cloning:

1. Download the three files above into `upstream/<mod>/` and check their SHA-256.
2. Extract each into `.extract/<mod>/` (data only; nothing is executed). `tools/gen_data.py`, `tools/worldgen_trace.py`
   and `tools/template_audit.py` read from `.extract/`.
3. Optional, for reading upstream code: decompile with Vineflower into `.decompiled/<mod>/` and run
   `tools/remap_srg.py <srg_to_official.tsrg> .decompiled` to replace SRG names with official names.
