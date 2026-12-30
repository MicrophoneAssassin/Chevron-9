# Stargate Command

A Stargate-themed Minecraft mod for **NeoForge 1.21.1**. You run missions out of the SGC in
Cheyenne Mountain, dial alien worlds, level RPG skills, and collect gear from alien and Earth factions.

## Requirements

- Java 21 (for example Eclipse Temurin 21)
- Minecraft 1.21.1 and NeoForge: the Gradle build fetches both for you

## Run it

From this folder, in PowerShell on Windows:

```powershell
.\gradlew.bat runClient
```

On macOS or Linux:

```bash
sh ./gradlew runClient
```

This opens a dev copy of Minecraft with the mod loaded. To make a mod jar, use `build` in place of
`runClient`; the jar lands in `build/libs/`.

## First steps in game

1. A brand-new player starts in the SGC with a pistol, ammo, SGC armor and bread.
2. Go to the control room and right-click the **Dial Home Device** (DHD).
3. Click **P3X-118** in the address book and press **DIAL**.
4. Stand clear while the wormhole forms, then walk through and clear the Jaffa camp.

Press **K** for your skills. The **Stargate Command** advancements tab shows where to go next.

## Guides

| Guide | What's in it |
|---|---|
| [Gates and the SGC](docs/gates-and-sgc.md) | Building a Stargate, dialing, the iris, the base |
| [Worlds and research](docs/worlds.md) | Missions, planets, finding addresses, the research lab |
| [Gear and enemies](docs/gear.md) | Weapons, armor, tier 3 gear, who you fight |
| [Skills](docs/skills.md) | The 5 skills and their perks |
| [Config and commands](docs/config.md) | Settings, operator commands, sounds |
| [Progress](docs/progress.md) | Milestones done so far |
| [Scope](SCOPE.md) | Design and plans for v2 |

For code layout, tests and gotchas, see [CLAUDE.md](CLAUDE.md).

Template build files come from the NeoForge MDK (see [TEMPLATE_LICENSE.txt](TEMPLATE_LICENSE.txt)).
