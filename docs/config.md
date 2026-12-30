# Config, commands and sounds

## Config

`config/sgcommand-common.toml`, also editable in game under Mods > Stargate Command > Config:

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

## Operator commands

| Command | What it does |
|---|---|
| `/sgc rebuild` | Tears the SGC down and builds it again from the current code (anything placed inside is cleared) |
| `/sgc tp` | Takes you to the SGC spawn point |
| `/sgc skills xp <skill> <amount>` | Gives you skill XP, for testing |
| `/sgc skills reset` | Clears your skill XP and perks |
| `/sgc addresses unlock <planet\|all>` | Adds planets to the address book |
| `/sgc addresses reset` | Forgets every found address (the SGC and P3X-118 stay) |

## Sounds

Every sound has its own event under `sgcommand:` (for example `sgcommand:gate.open`) with a subtitle. For now `assets/sgcommand/sounds.json` points each one at a retuned vanilla sound, so a resource pack can swap in new audio without any code changes.
