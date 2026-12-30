# Stargate Command (mod id `sgcommand`)

NeoForge 1.21.1 mod, Java 21. Versions are in `gradle.properties`.

## Layout

```
src/main/java/dev/sgcommand/
  SGCommand.java          mod entry point
  SGCommandClient.java    client-only entry point (config screen, keys, renderers)
  SGConfig.java           common config
  registry/               blocks, items, entities, menus, sounds, creative tab
  block/ blockentity/     gate, DHD, iris control, C4, infirmary, elevator
  gate/                   gate network, planets, code-built sites (SGC, temple, ha'tak...)
  skill/ research/        skills and perks; research lab
  combat/ entity/ item/   weapons, enemies, artifacts
  client/ menu/ network/  screens and renderers, menus, payloads
  event/                  commands, spawn, cold, enemy damage
  test/                   GameTests
src/main/resources/
  assets/sgcommand/       models, textures, lang, sounds.json
  data/                   dimensions, worldgen, loot tables, recipes, advancements, tags
src/main/templates/       neoforge.mods.toml
tools/                    Abydos worldgen generator, empty test structure writer
```

## Commands

Windows (PowerShell): `.\gradlew.bat <task>`. macOS or Linux: `sh ./gradlew <task>` (`gradlew` is
not marked executable in git).

| Task | What it does |
|---|---|
| `runClient` | Opens a dev copy of Minecraft with the mod loaded |
| `runServer` | Starts a dev dedicated server |
| `build` | Builds the mod jar into `build/libs/` |
| `runGameTestServer` | Runs the GameTests in `dev.sgcommand.test` and exits |

If Gradle can't find Java on the Windows dev machine (Temurin 21 is in
`C:\Program Files\Eclipse Adoptium\`):
`$env:JAVA_HOME = (Get-ChildItem "C:\Program Files\Eclipse Adoptium" -Directory -Filter "jdk-21*")[0].FullName`

## Gotchas

- The Abydos and SGC GameTests are `required = false`: the GameTest server has no datapack
  dimensions, so they fail there. Run them with `/test run` in a normal dev world.
- The SGC is built once by code. After changing `gate/SgcBase.java`, run `/sgc rebuild` in an
  existing world.
- Enemy wave timers (`SiteKit.waveDue`, `TrainingCamp`) are held in memory, so they reset on restart.
- P3X-118's 3-minute squad timer is fixed in `TrainingCamp`; `garrisonReturnMinutes` doesn't affect it.
- Art and sounds must be original or vanilla: nothing from the show or other mods (`SCOPE.md` §3, §6).

## Docs

- Design, decisions and the v2 milestones: `SCOPE.md`
- Player behavior: `docs/gates-and-sgc.md`, `docs/worlds.md`, `docs/gear.md`, `docs/skills.md`
- Config options, `/sgc` commands, sounds: `docs/config.md`
- Milestones done: `docs/progress.md`

When behavior changes, update the matching doc; keep `README.md` short.
