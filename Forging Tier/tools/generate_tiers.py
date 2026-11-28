"""Generates the built-in tier files in data/forgingtier/forgingtier/tier/.

Every modded tier is harmless when its mod is absent: unknown item ids and empty tags are ignored, and a
tier with no resolved tool is dropped. Edit the TIERS table, then run: python tools/generate_tiers.py

Rank guide (pickaxe durability in brackets):
  wood 0 [59] < gold 50 [32] < stone 100 [131] < copper 200 [190] < iron 300 [250]
  < diamond 400 [1561] < netherite 500 [2031]
"""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "src/main/resources/data/forgingtier/forgingtier/tier"


def storage(*names):
    """'#c:storage_blocks/<name>' for each name."""
    return [f"#c:storage_blocks/{n}" for n in names]


# name: (rank, auto prefixes, material entries or None (= storage tags of the auto prefixes), extra tools)
TIERS = {
    # ---------------------------------------------------------------- vanilla ladder
    "wood": (0, ["wooden", "wood"], [], {}),          # starting tier only (no material)
    "leather": (0, ["leather"], [], {}),              # starting tier only (armor)
    "chainmail": (250, ["chainmail"], [], {}),        # starting tier only (armor, no storage block)
    "gold": (50, ["golden", "gold"], storage("gold"), {}),
    "stone": (100, ["stone"], storage("cobblestone") + ["*:compressed_cobblestone"], {}),
    "copper": (200, ["copper"], storage("copper"), {}),
    "iron": (300, ["iron"], storage("iron"), {}),
    "diamond": (400, ["diamond"], storage("diamond"), {}),
    "netherite": (500, ["netherite"], storage("netherite"), {}),

    # ---------------------------------------------------------------- common metals & alloys (c: tags)
    "flint": (60, ["flint"], storage("flint"), {}),
    "tin": (150, ["tin"], None, {}),
    "aluminum": (180, ["aluminum", "aluminium"], storage("aluminum", "aluminium"), {}),
    "zinc": (190, ["zinc"], None, {}),
    "lapis_lazuli": (210, ["lapis_lazuli", "lapis"], storage("lapis"), {}),
    "amethyst": (220, ["amethyst"], storage("amethyst") + ["minecraft:amethyst_block"], {}),
    "electrum": (230, ["electrum"], None, {}),
    "quartz": (235, ["quartz"], storage("quartz") + ["minecraft:quartz_block"], {}),
    "lead": (240, ["lead"], None, {}),
    "brass": (245, ["brass"], None, {}),
    "bronze": (250, ["bronze"], None, {}),
    "silver": (260, ["silver"], None, {}),
    "rose_gold": (270, ["rose_gold"], None, {}),
    "nickel": (275, ["nickel"], None, {}),
    "invar": (280, ["invar"], None, {}),
    "constantan": (285, ["constantan"], None, {}),
    "steel": (350, ["steel"], storage("steel"), {
        # Immersive Engineering names its tools the other way round
        "pickaxe": ["immersiveengineering:pickaxe_steel"], "shovel": ["immersiveengineering:shovel_steel"],
        "axe": ["immersiveengineering:axe_steel"], "hoe": ["immersiveengineering:hoe_steel"],
        "sword": ["immersiveengineering:sword_steel"]}),
    "uranium": (360, ["uranium"], None, {}),
    "titanium": (370, ["titanium"], None, {}),
    "peridot": (370, ["peridot"], None, {}),
    "platinum": (380, ["platinum"], None, {}),
    "emerald": (380, ["emerald"], storage("emerald"), {}),
    "ruby": (385, ["ruby"], None, {}),
    "sapphire": (385, ["sapphire"], None, {}),
    "tungsten": (390, ["tungsten"], None, {}),
    "cobalt": (410, ["cobalt"], None, {}),
    "obsidian": (420, ["obsidian"], ["#c:obsidians", "minecraft:obsidian"], {}),
    "mythril": (430, ["mythril", "mithril"], storage("mythril", "mithril"), {}),
    "orichalcum": (440, ["orichalcum"], None, {}),
    "palladium": (440, ["palladium"], None, {}),
    "adamantite": (470, ["adamantite", "adamantium"], storage("adamantite", "adamantium"), {}),
    "iridium": (470, ["iridium"], None, {}),

    # ---------------------------------------------------------------- Mekanism Tools
    "osmium": (320, ["osmium"], None, {}),
    "refined_glowstone": (360, ["refined_glowstone"], None, {}),
    "refined_obsidian": (450, ["refined_obsidian"], None, {}),

    # ---------------------------------------------------------------- Just Dire Things (ferricore → blazegold → celestigem → eclipse alloy)
    "ferricore": (320, ["ferricore"], storage("ferricore") + ["justdirethings:ferricore_block"], {}),
    "blazegold": (380, ["blazegold"], storage("blazegold") + ["justdirethings:blazegold_block"], {}),
    "celestigem": (420, ["celestigem"], storage("celestigem") + ["justdirethings:celestigem_block"], {}),
    "eclipsealloy": (550, ["eclipsealloy"], storage("eclipsealloy") + ["justdirethings:eclipsealloy_block"], {}),

    # ---------------------------------------------------------------- Botania ("_pick" handled by the pickaxe alias)
    "manasteel": (310, ["manasteel"], storage("manasteel") + ["botania:manasteel_block"], {}),
    "elementium": (330, ["elementium"], storage("elementium") + ["botania:elementium_block"], {}),
    "terrasteel": (450, ["terrasteel", "terra"], storage("terrasteel") + ["botania:terrasteel_block"], {}),

    # ---------------------------------------------------------------- The Twilight Forest
    "ironwood": (290, ["ironwood"], storage("ironwood") + ["twilightforest:ironwood_block"], {}),
    "steeleaf": (310, ["steeleaf"], storage("steeleaf") + ["twilightforest:steeleaf_block"], {}),
    "knightmetal": (410, ["knightmetal"], storage("knightmetal") + ["twilightforest:knightmetal_block"], {}),
    "fiery": (430, ["fiery"], storage("fiery") + ["twilightforest:fiery_block"], {}),

    # ---------------------------------------------------------------- The Aether
    "skyroot": (1, ["skyroot"], [], {}),
    "holystone": (101, ["holystone"], [], {}),
    "zanite": (320, ["zanite"], storage("zanite") + ["aether:block_of_zanite"], {}),
    "gravitite": (420, ["gravitite"], storage("gravitite") + ["aether:block_of_gravitite"], {}),

    # ---------------------------------------------------------------- The Undergarden
    "cloggrum": (300, ["cloggrum"], storage("cloggrum") + ["undergarden:cloggrum_block"], {}),
    "froststeel": (330, ["froststeel"], storage("froststeel") + ["undergarden:froststeel_block"], {}),
    "utherium": (420, ["utherium"], storage("utherium") + ["undergarden:utherium_block"], {}),
    "forgotten": (480, ["forgotten"], storage("forgotten_metal") + ["undergarden:forgotten_block"], {}),

    # ---------------------------------------------------------------- BetterEnd
    "thallasium": (260, ["thallasium"], storage("thallasium") + ["betterend:thallasium_block"], {}),
    "terminite": (420, ["terminite"], storage("terminite") + ["betterend:terminite_block"], {}),
    "aeternium": (520, ["aeternium"], storage("aeternium") + ["betterend:aeternium_block"], {}),

    # ---------------------------------------------------------------- Cyclic (also has copper/amethyst/emerald sets, covered above)
    "sandstone": (110, ["sandstone"], ["*:compressed_sandstone"], {}),
    "netherbrick": (120, ["netherbrick", "nether_brick"], ["minecraft:nether_bricks"], {}),
    # below Just Dire Things' eclipse alloy on purpose: JDT tools must not turn into plain Cyclic ones
    "crystallized_obsidian": (530, [], ["*:gem_obsidian_block"], {
        "pickaxe": ["cyclic:crystal_pickaxe"], "axe": ["cyclic:crystal_axe"], "shovel": ["cyclic:crystal_shovel"],
        "hoe": ["cyclic:crystal_hoe"], "sword": ["cyclic:crystal_sword"],
        "helmet": ["cyclic:crystal_helmet"], "chestplate": ["cyclic:crystal_chestplate"],
        "leggings": ["cyclic:crystal_leggings"], "boots": ["cyclic:crystal_boots"]}),

    # ---------------------------------------------------------------- beyond netherite
    "enderite": (600, ["enderite"], None, {}),
    "allthemodium": (700, ["allthemodium"], None, {}),
    "vibranium": (800, ["vibranium"], None, {}),
    "unobtainium": (900, ["unobtainium"], None, {}),
}


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for old in OUT.glob("*.json"):
        old.unlink()
    for name, (rank, auto, material, tools) in TIERS.items():
        data = {"rank": rank}
        if auto:
            data["auto"] = auto
        if material is None:
            material = storage(*auto)
        if material:
            data["material"] = material
        if tools:
            data["tools"] = tools
        (OUT / f"{name}.json").write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
    print(f"{len(TIERS)} tier files written to {OUT}")


if __name__ == "__main__":
    main()
