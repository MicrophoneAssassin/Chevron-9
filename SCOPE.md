# Stargate Mod: Scope

**Target:** NeoForge 1.21.1 · Java 21 · mod id `sgcommand` (working name)
**Status:** Scoping. No code yet.

## 1. The pitch

You join Stargate Command. The SGC under Cheyenne Mountain is your home base: you dial out
to alien worlds, bring back naquadah, artifacts and alien tech, and grow as a member of an SG
team through an RPG skill system. Each world is harder than the one before and drops better
gear. The base improves as you bring things home.

**Core loop:** gear up at the SGC → dial a world → explore, fight, loot → dial home →
spend loot and skill points → unlock new gate addresses → repeat.

---

## 2. Pillars

### Pillar A: Cheyenne Mountain (home base)

| Feature | v1 | Notes |
|---|---|---|
| SGC structure | ✅ | One hand-built structure (NBT templates). It is placed in a separate "SGC" dimension so it never fights with terrain generation, and the player spawns there or can reach it from the overworld. |
| Gate room + control room | ✅ | A working Stargate, a dialing computer and a blast-door iris. |
| Infirmary | ✅ | A healing bed block: fast regen, clears alien status effects. |
| Armory | ✅ | A requisition terminal where you trade naquadah/intel for Earth gear. |
| Research lab | ✅ | Turns alien artifacts into unlocks (new addresses, gear recipes, skill tomes). |
| Living quarters | ✅ | A bed and storage, and it sets your respawn point. |
| NPC personnel | ⏳ v2 | Generic SGC staff (technicians, airmen) who walk around. No named characters. |
| Base upgrades | ⏳ v2 | Lab and armory tiers you unlock with research. |

### Pillar B: The gate network and worlds

**Gate tech (v1):**
- **Stargate**: a multiblock ring with an animated chevron lock, the "kawoosh" opening, and an
  event horizon you walk through. It renders with a custom block-entity renderer.
- **DHD**: a pedestal with a dialing screen of 39 glyphs. You enter 7 glyphs to dial.
- **Addresses**: each world has a fixed address. You learn addresses from *cartouches*
  (found in ruins) or from research in the lab. The dial screen only lets you dial addresses you know.
- **Rules**: travel goes one way, outgoing only, while the wormhole is open (38 minutes is too
  long for gameplay, so the default is a configurable 2 minutes). The SGC iris blocks hostile mobs
  coming through.
- **Naquadah**: a new ore found only off-world. It is the main progression material.

**Launch worlds (v1 = 4, v2 = +3):**

| # | World | Biome feel | Threat | Key loot | Tier |
|---|---|---|---|---|---|
| 1 | **Abydos** | Desert, pyramid, mining town | Low: Jaffa patrols | Naquadah, cartouche (unlocks #2) | 1 |
| 2 | **Chulak** | Temperate forest, Jaffa camp | Medium: Jaffa warriors, Serpent Guard | Staff weapons, Jaffa armor | 2 |
| 3 | **Ice world (P3X-series)** | Frozen tundra, buried Ancient outpost | Cold damage, Unas | Ancient artifacts, cold gear | 2 |
| 4 | **Goa'uld mothership world** | Volcanic, ha'tak ship structure | High: Goa'uld boss | Hand device, ribbon tech | 3 |
| 5 | *v2* Ancient city world | Ocean, outpost | Replicator-style swarm | Ancient tech tier | 4 |
| 6 | *v2* Asgard world | Floating islands | Puzzles over combat | Asgard beam/shield | 4 |
| 7 | *v2* Random "P-numbers" | Procedurally picked biome and structure | Mixed | Endless replay value | — |

Each world is a **datapack dimension** (biome, noise and structure JSON) plus a handful of
custom structures. That keeps adding new worlds mostly data work instead of code.

### Pillar C: RPG skill system

Skills **level by use** (as in RuneScape) and each level gives **perk points** that you spend in a
small tree per skill. Data lives on the player as a NeoForge *data attachment* and is synced to
the client.

| Skill | Levels up from | Example perks |
|---|---|---|
| **Marksmanship** | Hits with firearms and energy weapons | Faster reload, less recoil, headshot crits |
| **Close Combat** | Melee kills, blocking | Staff-weapon melee bonus, knockback resistance |
| **Survival** | Taking environmental damage, eating, healing | Cold/heat resistance, bigger natural regen |
| **Engineering** | Crafting tech items, repairing gear, using the DHD | Cheaper crafting, gear durability, faster dialing |
| **Xenoarchaeology** | Reading cartouches, looting ruins, researching | Better artifact drops, hidden addresses, glyph hints |
| **Leadership** *(v2)* | Party play | Aura buffs for nearby teammates |

- **Level cap** 50 per skill (configurable), with an XP curve set in config.
- **Skill screen**: a key-bound GUI showing levels, XP bars and the perk tree.
- **Gating**: some gear needs a skill level (for example, Ancient tech needs Xenoarch 30).
  The *ATA gene* is a rare perk that unlocks Ancient tech without the level requirement.
- **Optional class presets** (Soldier / Scientist / Archaeologist / Jaffa) that only give
  starting XP. They do not lock anything.

### Pillar D: Gear

Four **factions = four tiers**, each with weapons, armor and utility items:

| Tier | Faction | Weapons | Armor | Utility |
|---|---|---|---|---|
| 1 | **Earth / SGC** | Pistol, P90-style SMG, C4 | BDU + tactical vest | GDO (remote iris code), MALP (probe drone, v2), radio |
| 2 | **Jaffa / Goa'uld** | Staff weapon (melee + ranged), zat gun (stun → kill on second shot) | Jaffa armor set, Serpent Guard helmet | Healing sarcophagus (v2), ring transporter |
| 3 | **Goa'uld elite** | Hand device (kara kesh) | Goa'uld personal shield | Ribbon device knockback |
| 4 *(v2)* | **Ancient / Asgard** | Drone weapon, Asgard beam | Personal shield (ZPM powered) | ZPM power cell, Ancient healing device |

- **Guns** use ammo items and reload, and fire with hitscan (no bullet entity). Energy weapons use
  a charge bar instead of ammo.
- **Armor sets** give a set bonus (for example, the full Jaffa set gives a staff damage bonus).
- **Attachments** (scope, suppressor) are a v2 stretch goal.

---

## 3. Technical architecture

| System | Approach |
|---|---|
| Dimensions | Datapack JSON under `data/sgcommand/dimension/` with custom biomes and noise settings |
| Structures | NBT templates built in-game with structure blocks, using jigsaw for bigger sites (SGC, pyramid, ha'tak) |
| Stargate | Multiblock controller block entity, BER for the ring and event horizon, a server-side state machine (IDLE → DIALING → OPEN → CLOSING) |
| Teleport | `Entity.changeDimension` with a `DimensionTransition`, landing at the destination gate (or a generated one) |
| Gate registry | A `SavedData` on the overworld that maps address → dimension + gate position |
| Skills | `AttachmentType<PlayerSkills>` + codec, a sync payload, event hooks (damage, kill, craft, break) that award XP |
| Gear stats | Data components (1.21) for charge, ammo and attachments; `AttributeModifier`s for perks |
| GUIs | DHD dial screen, skill screen, requisition terminal, research lab (menu + screen) |
| Animation | Plain BER and keyframes for the gate. Add GeckoLib only if the mobs or weapons need it |
| Config | `ModConfigSpec`: wormhole duration, XP rates, level cap, iris behavior |
| Multiplayer | Server-authoritative from day one. Skills and gate state sync through custom payloads |

**Assets:** all models, textures and sounds are original, drawn in Blockbench and similar tools.
None are taken from the show or other mods.

---

## 4. Milestones

| M | Deliverable | Rough size |
|---|---|---|
| **M0** | Install Java 21. Set up the NeoForge MDK in `runClient`. Mod id, registries, creative tab | Small |
| **M1** | Stargate + DHD blocks, dial screen, wormhole, teleport between two gates in the overworld | **Large** (the hardest part) |
| **M2** | Abydos dimension + pyramid structure + naquadah ore, gate auto-generated on arrival | Medium |
| **M3** | SGC dimension + base structure, spawn/respawn there, iris, infirmary | Medium |
| **M4** | Skill system: data, XP hooks, skill screen, first 5 skills with 3–4 perks each | Medium–Large |
| **M5** | Tier 1–2 gear: Earth guns, staff weapon, zat, Jaffa armor; hostile Jaffa mob | Large |
| **M6** | Chulak + ice world + Goa'uld world, research lab, address unlock progression | Large |
| **M7** | Polish: sounds, advancements, balance pass, config, modpack testing | Medium |

The game is playable end to end at M5. M1 is where most of the technical risk sits.

## 5. Explicitly out of scope (v1)

- Ships (puddle jumpers, gliders, ha'tak flight)
- Named characters from the show as NPCs or bosses
- Atlantis / Pegasus galaxy and the 8-chevron intergalactic dialing
- Compatibility with other Stargate mods' gate networks
- Story or questline (advancements are the only guided progression)

## 6. Risks

- **Gate rendering and multiblock**: an animated, 5×5-plus ring with a translucent horizon is the
  hardest rendering work in the mod. Prototype it first, in M1.
- **Cross-dimension teleport edge cases**: mounts, leashed mobs, items in transit, chunk loading at the
  destination gate.
- **Scope creep**: four content-heavy pillars. Stick to the v1 columns above.
- **IP**: *Stargate* belongs to MGM/Amazon. Fan mods with original assets are common and generally
  tolerated, but don't use official logos, music or sound clips, and don't monetize it.
- **Existing mods**: *Stargate Journey* already does gates and dialing for NeoForge/Forge. We
  considered building an addon on top of it, but decided to build our own gates (see §7).

## 7. Open decisions

1. ~~**Standalone vs. Stargate Journey addon**~~ **Decided (2026-12-06): standalone.** We
   build our own Stargate, DHD and gate network (M1) and don't depend on another Stargate mod.
2. ~~**SGC location**~~ **Decided (2026-12-06): its own dimension.** The SGC is a separate
   dimension that gates dial into, not a structure inside an overworld mountain.
3. ~~**Skill style**~~ **Decided (2026-12-06): level by use.** Each skill levels from doing it,
   and its levels give perk points for that skill's own perks.
4. ~~**Combat feel**~~ **Decided (2026-12-06): hitscan.** Guns and energy weapons hit instantly
   along the aim line, with tracer particles. Ammo and reloads still apply.
5. **Single-player first or multiplayer first**: this affects how much sync and party work goes into v1.
