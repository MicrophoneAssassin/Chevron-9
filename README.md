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
  SGConfig.java           common config (gate, SGC, skills, planets, combat, research)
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
- [x] **M6** More worlds + research: Chulak, the ice world P3X-421, Netu with a Goa'uld boss, research lab, address unlocks, tier 3 gear
- [x] **M7** Polish: named sounds with subtitles, an advancement tree, more config options (modpack testing still to do)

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
- **Armory:** two ammo lockers (filled once, the first time they're opened), mannequins in SGC and Jaffa armor, a crafting table, smithing table, anvil and grindstone, and a firing range with targets.
- **Research lab:** two research stations, a supply chest with naquadah to run them, bookshelves, a lectern and a cartography table.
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

## Worlds and research (M6)

### Finding addresses

The SGC and P3X-118 are in every DHD's address book from the start. Other planets show up once someone in the world finds their address, and then they show up for **everyone**. You can still dial any planet by typing its six glyphs on the DHD; reaching a planet that way adds it to the book too.

| Planet | How you find the address |
|---|---|
| **Abydos** | The **Abydos Cartouche** in the Jaffa camp chest on P3X-118 (Jaffa there also drop it sometimes) |
| **Chulak** | The **Chulak Cartouche** in the offering chest beside the gate in the Abydos pyramid (Jaffa on Abydos also drop it sometimes) |
| **P3X-421** (ice world) | Research the **Goa'uld Tablet** from the temple altar on Chulak |
| **Netu** | Research the **Ancient Data Crystal** from the buried outpost on P3X-421 |

Right-click a cartouche to read it. Tablets and crystals go in the research lab.

### Research Lab

Craft it from glass, a book, iron, a naquadah ingot and redstone. Put an artifact in the top slot and a naquadah ingot (power) in the bottom one, and the study takes 10 seconds:

| Artifact | Result |
|---|---|
| Goa'uld Tablet | P3X-421's address |
| Ancient Data Crystal | Netu's address |
| Ancient Relic | **Ancient Tome**: right-click for 250 XP in your weakest skill |
| Goa'uld Technology | **Goa'uld Personal Shield** |
| Cartouches | The address on them (same as reading them) |

Whoever last opened the lab gets 80 Xenoarchaeology XP per study.

### The worlds

- **Chulak** (tier 2): temperate forest. A road leads south from the gate to an open temple of Apophis, with Jaffa tents either side. Jaffa and **Serpent Guards** (full armor, tougher, faster staff fire) guard it. The altar chest holds the Goa'uld Tablet.
- **P3X-421** (tier 2): frozen tundra. **It's cold:** without two pieces of cold-weather gear (or full leather) you slowly freeze and then take damage. Standing near a campfire, fire, lava or magma keeps you warm, and there's a campfire by the gate. **Unas** (big, tough, melee) roam the snow. A stairwell east of the gate leads down to a buried Ancient outpost whose chest holds the Ancient Data Crystal, relics and cold-weather gear. Craft the **Parka** set from white wool and leather.
- **Netu** (tier 3): volcanic blackstone and basalt with lava pools. A ha'tak has landed south of the gate. Inside its pyramid sits a **Goa'uld System Lord** (boss bar, 160 health). His personal shield lets only about a third of bullet and energy damage through, so get close. Up close he throws you back with his hand device, and at half health he calls two Serpent Guards. He drops the **Hand Device** and Goa'uld Technology. Treasury chests flank the throne. A new Goa'uld takes the throne if you return 20 minutes after the last one fell.

### Tier 3 gear

| Item | What it does |
|---|---|
| **Goa'uld Hand Device** | Right-click: a wave of force (7 blocks, cone) that hurts and throws back everything in front of you. 1.5 s cooldown. Repair with naquadah. |
| **Goa'uld Personal Shield** | Hold in either hand: stops bullets, staff blasts, zat fire, arrows and other projectiles completely, wearing down with each hit. Melee gets through. |

### Test commands

- `/sgc addresses unlock <planet|all>`: add planets to the address book
- `/sgc addresses reset`: forget every found address (the SGC and P3X-118 stay)

## Polish (M7)

### Advancements

A **Stargate Command** tab in the advancements screen is the only guide through the mod. It follows the address trail (P3X-118 → Abydos → Chulak → P3X-421 → Netu → the Goa'uld), plus branches for naquadah and the research lab, enemies defeated, and skill levels and perks.

### Sounds

Every sound has its own event under `sgcommand:` (for example `sgcommand:gate.open`) with a subtitle. For now `assets/sgcommand/sounds.json` points each one at a retuned vanilla sound, so a resource pack can swap in new audio without any code changes.

### Config

`config/sgcommand-common.toml`:

| Section | Option | Default | What it does |
|---|---|---|---|
| stargate | `wormholeDurationSeconds` | 120 | How long an outgoing wormhole stays open |
| stargate | `irisBlocksMobs` | true | A closed iris destroys mobs and items |
| sgc | `spawnNewPlayersAtSgc` | true | New players start in the SGC |
| sgc | `respawnAtSgc` | true | Players without a bed respawn in the SGC |
| skills | `skillLevelCap` | 50 | Maximum skill level |
| skills | `skillXpMultiplier` | 1.0 | Multiplier on skill XP |
| planets | `coldExposure` | true | Freezing on P3X-421 |
| planets | `coldDamage` | 1.0 | Damage every 2 s when fully frozen |
| planets | `garrisonReturnMinutes` | 3 | Time before new enemies can arrive on Chulak and P3X-421 |
| planets | `bossReturnMinutes` | 20 | Time before a new Goa'uld takes the throne on Netu |
| combat | `enemyDamageMultiplier` | 1.0 | Multiplier on all damage from this mod's enemies |
| research | `researchSeconds` | 10 | How long the research lab takes per artifact |
