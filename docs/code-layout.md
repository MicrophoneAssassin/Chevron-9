# Code layout

[Back to the README](../README.md)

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
