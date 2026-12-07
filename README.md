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
- [x] **M2** Abydos dimension: dry desert planet, naquadah ore, pyramid gate site built on first dial
- [x] **M3** SGC base: its own dimension, base built in code, spawn/respawn there, iris, infirmary, surface elevator
- [x] **M4** Skill system: 5 skills that level by use, 3 perks each, skill screen (K)
- [x] **M5** Tier 1–2 gear: hitscan guns, staff weapon, zat, SGC and Jaffa armor, GDO, C4, hostile Jaffa on Abydos
- [ ] **M6** More worlds + research
- [ ] **M7** Polish

## How to use a Stargate (M1)

1. Place a **Stargate**. It needs a clear 7×7 area and faces you. The bottom block is the controller, and the rest of the ring fills in automatically. Breaking any part breaks the whole gate.
2. Place a **Dial Home Device** within 16 blocks of the gate and right-click it.
3. Enter 6 glyphs (or click an entry in the address book), then press **DIAL**. Chevrons lock one at a time, and the 7th (the point of origin) is added automatically.
4. **Stand clear when the wormhole forms.** The kawoosh vaporises anything in front of the gate.
5. Walk through. The bottom ring block is one block high, so jump onto it. Travel is one-way, from the dialing gate to the receiving gate.
6. The wormhole closes after the configured time, or when you press **Shut Down** on the dialing side.

Template build files come from the NeoForge MDK (see `TEMPLATE_LICENSE.txt`).

## Stargate Command (M3)

- The SGC is its own dimension: solid rock with the base carved into it. It is built the first time anyone needs it.
- **Address:** 28-26-5-36-11-29 (it's in every DHD's address book as *Stargate Command*).
- **Spawning:** brand-new players start in the SGC, and anyone without a bed or respawn anchor respawns there. Players who were already in the world keep their place. Both can be turned off in the config.
- **Gate room and control room:** the gate has an iris. The control room above the window has the DHD and the **Iris Control** panel (right-click to open/close). A closed iris bounces players and pets back and destroys anything else that comes through (config `irisBlocksMobs`).
- **Iris on other gates:** craft an **Iris** and use it on any part of a gate's ring, then place an **Iris Control** within 16 blocks.
- **Infirmary:** right-click an **Infirmary Bed** to clear harmful effects and regenerate fast.
- **Quarters:** sleeping in (or right-clicking) a bunk sets your respawn point in the SGC.
- **Operator commands:** `/sgc rebuild` tears the base down and builds it again from the current code (anything placed inside is cleared). `/sgc tp` takes you to the SGC spawn point.
- **Cheyenne Mountain Elevator:** the panel at the end of the corridor takes you up to Earth (back to where you came down, or the world spawn). A craftable one on Earth takes you down to the SGC.

## Skills (M4)

Press **K** to open the skill screen. Each skill levels up from doing it (cap 50, configurable). Every 6 levels gives a perk point for that skill. Each perk has 3 ranks, needing skill level 6, 18 and 30.

| Skill | Levels up from | Perks |
|---|---|---|
| Marksmanship | ranged hits and kills | Steady Aim (+ranged damage), Headhunter (+damage on head hits), Recovery (arrows back) |
| Close Combat | melee hits and kills, shield blocks | Brawler (+melee damage), Iron Stance (+knockback resistance), Second Wind (heal on melee kill) |
| Survival | environmental damage taken, healing, eating | Thick Skin (-environmental damage), Hardy (+max health), Forager (+hunger from food) |
| Engineering | dialing, crafting, smelting | Quick Dial (faster chevrons), Efficient Smelting (bonus items), Field Repair (held item repairs itself) |
| Xenoarchaeology | naquadah ore, loot chests, first visits to planets, gate trips | Prospector (extra naquadah), Scholar (+XP in every skill), Relic Hunter (+luck) |

Skills and perks survive death. Operator commands for testing: `/sgc skills xp <skill> <amount>` and `/sgc skills reset`.

## Gear (M5)

Weapons are hitscan: a shot hits instantly where you aim, and a line of particles shows its path. All of them count as ranged for Marksmanship.

| Item | How it works |
|---|---|
| **M9 Pistol** | Use to fire (semi-auto). Uses **9mm Rounds**; reloads itself when empty, or sneak + use to top up. |
| **P90** | Hold use for automatic fire. Uses **5.7mm Rounds**. |
| **Staff Weapon** | Heavy melee weapon. Use to fire a burning blast. Charge refills over time. A full set of Jaffa armor adds 20% blast damage. |
| **Zat'nik'tel** | One shot stuns (can barely move), a second shot while stunned kills. Charge refills over time. |
| **GDO** | Stand near a gate you dialed out from and use it: it opens the iris at the other end. |
| **C4 + Detonator** | Place C4 on any surface. Use the detonator on charges to link them (up to 8), use it in the air to set them all off (range 128). Sneak + use clears the links. C4 also goes off if another explosion hits it. |
| **SGC armor** | Tier 1: helmet, tactical vest, BDU trousers, combat boots (between chainmail and iron). |
| **Jaffa armor** | Tier 2: heavier than iron, with a little toughness. The rare **Serpent Guard Helmet** is the same tier. |

Goa'uld weapons (staff, zat) need **Marksmanship 5** (creative mode ignores this).

**Jaffa** patrol Abydos day and night in small groups. They wear a Jaffa helmet and chestplate, shoot staff blasts from range (their blasts don't set you on fire) and bash you up close. They drop raw naquadah, and rarely a zat or a piece of their gear.

## First mission: P3X-118

- **P3X-118** (address 3-18-22-9-34-14) is a wooded training world. It's the first planet in every DHD's address book.
- Its gate stands on a stone dais in a clearing. A Jaffa camp (three tents, a campfire and a supply chest) is about 18 blocks south of the gate, held by a squad of 3 Jaffa. More Jaffa spawn there naturally, day and night.
- If you arrive after the camp has been cleared (fewer than 2 Jaffa left), a new squad moves in, at most once every 3 minutes.
- Brand-new players who start in the SGC get a starter kit (M9 pistol, 48 rounds, a full set of SGC armor, bread) and a message telling them to dial P3X-118.
