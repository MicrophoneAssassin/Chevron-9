# Stargate Command

A Stargate-themed Minecraft mod for **NeoForge 1.21.1**. You run missions out of the SGC in
Cheyenne Mountain, dial alien worlds, level RPG skills, and collect gear from four factions.

The design and milestones are in [SCOPE.md](SCOPE.md).

## Requirements

- Java 21 (Eclipse Temurin 21 is installed at `C:\Program Files\Eclipse Adoptium\`)

## Dev commands

Run these from this folder in PowerShell:

| Command | What it does |
|---|---|
| `.\gradlew.bat runClient` | Opens a dev copy of Minecraft with the mod loaded |
| `.\gradlew.bat runServer` | Starts a dev dedicated server |
| `.\gradlew.bat build` | Builds the mod jar into `build\libs\` |
| `.\gradlew.bat runGameTestServer` | Runs the automated GameTests (in `dev.sgcommand.test`) and exits |

If Gradle can't find Java, set it for the session first:
`$env:JAVA_HOME = (Get-ChildItem "C:\Program Files\Eclipse Adoptium" -Directory -Filter "jdk-21*")[0].FullName`

## Layout

```
src/main/java/dev/sgcommand/
  SGCommand.java          mod entry point
  SGCommandClient.java    client-only entry point (config screen)
  SGConfig.java           common config (wormhole duration, skill cap, XP rate)
  registry/               blocks, items, creative tab
src/main/resources/
  assets/sgcommand/       models, textures, lang
  data/                   loot tables, recipes, tags
```

## Progress

- [x] **M0** Project setup: mod id `sgcommand`, registries, creative tab, naquadah items and block
- [x] **M1** Stargate + DHD, dialing, wormhole travel. Server logic covered by GameTests; playtested on 2026-12-06

## How to use a Stargate (M1)

1. Place a **Stargate**. It needs a clear 7×7 area and faces you. The bottom block is the controller, and the rest of the ring fills in automatically. Breaking any part breaks the whole gate.
2. Place a **Dial Home Device** within 16 blocks of the gate and right-click it.
3. Enter 6 glyphs (or click an entry in the address book), then press **DIAL**. Chevrons lock one at a time, and the 7th (the point of origin) is added automatically.
4. **Stand clear when the wormhole forms.** The kawoosh vaporises anything in front of the gate.
5. Walk through. The bottom ring block is one block high, so jump onto it. Travel is one-way, from the dialing gate to the receiving gate.
6. The wormhole closes after the configured time, or when you press **Shut Down** on the dialing side.
- [~] **M2** Abydos dimension: dry desert planet, naquadah ore, pyramid gate site built on first dial. Code done; needs a playtest
- [ ] **M3** SGC base
- [ ] **M4** Skill system
- [ ] **M5** Tier 1–2 gear
- [ ] **M6** More worlds + research
- [ ] **M7** Polish

Template build files come from the NeoForge MDK (see `TEMPLATE_LICENSE.txt`).
