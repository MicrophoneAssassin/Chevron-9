"""
Generates Abydos worldgen JSON from the vanilla 1.21.1 templates.

Usage: python tools/gen_abydos_worldgen.py <vanilla data/minecraft dir> <mod src/main/resources dir>

The vanilla folder comes from the client-extra jar in build/moddev/artifacts:
  jar xf neoforge-*-client-extra-*.jar data/minecraft/worldgen/noise_settings/overworld.json \
      data/minecraft/worldgen/biome/desert.json data/minecraft/dimension_type/overworld.json
"""
import json
import os
import sys

vanilla, res = sys.argv[1], sys.argv[2]
data = os.path.join(res, "data", "sgcommand")


def load(*parts):
    with open(os.path.join(vanilla, *parts), encoding="utf-8") as f:
        return json.load(f)


def save(obj, *parts):
    path = os.path.join(data, *parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


def block(name):
    return {"type": "minecraft:block", "result_state": {"Name": name}}


def stone_depth(surface, add_surface_depth, secondary):
    return {"type": "minecraft:stone_depth", "offset": 0, "surface_type": surface,
            "add_surface_depth": add_surface_depth, "secondary_depth_range": secondary}


# ---------------------------------------------------------------- noise settings
# Overworld terrain shape, but with no water anywhere: old ocean basins become dry canyons.
noise = load("worldgen", "noise_settings", "overworld.json")
noise["default_fluid"] = {"Name": "minecraft:air"}
noise["aquifers_enabled"] = False
noise["ore_veins_enabled"] = False
noise["surface_rule"] = {
    "type": "minecraft:sequence",
    "sequence": [
        {"type": "minecraft:condition",
         "if_true": {"type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_floor",
                     "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 5}},
         "then_run": block("minecraft:bedrock")},
        {"type": "minecraft:condition",
         "if_true": {"type": "minecraft:above_preliminary_surface"},
         "then_run": {"type": "minecraft:sequence", "sequence": [
             {"type": "minecraft:condition", "if_true": stone_depth("floor", True, 0), "then_run": block("minecraft:sand")},
             {"type": "minecraft:condition", "if_true": stone_depth("floor", True, 6), "then_run": block("minecraft:sandstone")},
             {"type": "minecraft:condition", "if_true": stone_depth("ceiling", False, 0), "then_run": block("minecraft:sandstone")},
         ]}},
    ],
}
save(noise, "worldgen", "noise_settings", "abydos.json")

# ---------------------------------------------------------------- biome
biome = load("worldgen", "biome", "desert.json")
biome["effects"]["sky_color"] = 0xD9B98A
biome["effects"]["fog_color"] = 0xE8D0A8
drop = {"minecraft:spring_water", "minecraft:flower_default", "minecraft:patch_pumpkin",
        "minecraft:patch_sugar_cane_desert", "minecraft:brown_mushroom_normal", "minecraft:red_mushroom_normal",
        "minecraft:desert_well", "minecraft:patch_grass_badlands"}
biome["features"] = [[f for f in step if f not in drop] for step in biome["features"]]
biome["features"][6].append("sgcommand:ore_naquadah")
biome["features"][6].append("sgcommand:ore_naquadah_buried")
keep_monsters = {"minecraft:husk", "minecraft:spider", "minecraft:skeleton", "minecraft:creeper"}
biome["spawners"]["monster"] = [s for s in biome["spawners"]["monster"] if s["type"] in keep_monsters]
biome["spawners"]["creature"].append({"type": "minecraft:camel", "maxCount": 2, "minCount": 1, "weight": 2})
biome["spawners"]["underground_water_creature"] = []
save(biome, "worldgen", "biome", "abydos_desert.json")

# ---------------------------------------------------------------- dimension type + dimension
dim_type = load("dimension_type", "overworld.json")
dim_type["has_raids"] = False
save(dim_type, "dimension_type", "abydos.json")

save({
    "type": "sgcommand:abydos",
    "generator": {
        "type": "minecraft:noise",
        "settings": "sgcommand:abydos",
        "biome_source": {"type": "minecraft:fixed", "biome": "sgcommand:abydos_desert"},
    },
}, "dimension", "abydos.json")

# ---------------------------------------------------------------- naquadah ore
save({
    "type": "minecraft:ore",
    "config": {
        "discard_chance_on_air_exposure": 0.0,
        "size": 7,
        "targets": [
            {"state": {"Name": "sgcommand:naquadah_ore"},
             "target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:stone_ore_replaceables"}},
            {"state": {"Name": "sgcommand:sandstone_naquadah_ore"},
             "target": {"predicate_type": "minecraft:block_match", "block": "minecraft:sandstone"}},
        ],
    },
}, "worldgen", "configured_feature", "ore_naquadah.json")

save({
    "type": "minecraft:ore",
    "config": {
        "discard_chance_on_air_exposure": 1.0,
        "size": 12,
        "targets": [
            {"state": {"Name": "sgcommand:naquadah_ore"},
             "target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:stone_ore_replaceables"}},
        ],
    },
}, "worldgen", "configured_feature", "ore_naquadah_large.json")


def placed(feature, count, lo, hi, shape):
    return {
        "feature": feature,
        "placement": [
            {"type": "minecraft:count", "count": count},
            {"type": "minecraft:in_square"},
            {"type": "minecraft:height_range",
             "height": {"type": shape, "min_inclusive": {"absolute": lo}, "max_inclusive": {"absolute": hi}}},
            {"type": "minecraft:biome"},
        ],
    }


# Common veins from deep underground up into the sandstone; rarer big veins deep down.
save(placed("sgcommand:ore_naquadah", 12, -32, 90, "minecraft:trapezoid"), "worldgen", "placed_feature", "ore_naquadah.json")
save(placed("sgcommand:ore_naquadah_large", 3, -64, 0, "minecraft:uniform"), "worldgen", "placed_feature", "ore_naquadah_buried.json")

print("wrote Abydos worldgen to", data)
