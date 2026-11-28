"""Static asset checks; run with python tools/test_resources.py. No Minecraft client required."""
import json
from pathlib import Path
import struct
import unittest
import zlib

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
NAMES = ["clock_ticker", "wrench", "creative_clock_ticker", "creative_accelerator", "protection_module", "target_link", "advanced_target_link", "temporal_controller", "expansion_matrix", "range_extender", "speed_booster", "creative_speed_booster", "fuel_generator", "efficiency_upgrade"] + [f"tier_{tier}_accelerator" for tier in range(1, 6)]


class ArtTests(unittest.TestCase):
    def test_generator_has_recipe_model_loot_and_translations(self):
        for lang in ("fr_fr", "en_us"):
            text = json.loads((ROOT / f"assets/temporal/lang/{lang}.json").read_text(encoding="utf-8"))
            self.assertIn("block.temporal.fuel_generator", text)
            for key in ("power_0", "power_1", "power_2", "rf_required", "burn_remaining"):
                self.assertIn("screen.temporal." + key, text)
        recipe = json.loads((ROOT / "data/temporal/recipe/fuel_generator.json").read_text())
        self.assertEqual("temporal:fuel_generator", recipe["result"]["id"])
        for path in ("assets/temporal/blockstates/fuel_generator.json", "assets/temporal/models/block/fuel_generator.json",
                     "data/temporal/loot_table/blocks/fuel_generator.json"):
            self.assertTrue((ROOT / path).exists(), path)
        for tag in ("mineable/pickaxe", "needs_stone_tool"):
            self.assertIn("temporal:fuel_generator", json.loads((ROOT / f"data/minecraft/tags/block/{tag}.json").read_text())["values"])

    def test_controller_upgrades_are_named_craftable_and_distinct(self):
        assets = ROOT / "assets/temporal"
        for name, label in (("expansion_matrix", "Expansion Matrix"), ("range_extender", "Range Extender"), ("speed_booster", "Speed Booster")):
            for language in ("fr_fr", "en_us"):
                text = json.loads((assets / f"lang/{language}.json").read_text(encoding="utf-8"))
                self.assertEqual(label, text[f"item.temporal.{name}"])
            recipe = json.loads((ROOT / f"data/temporal/recipe/{name}.json").read_text())
            self.assertEqual(f"temporal:{name}", recipe["result"]["id"])
        self.assertNotEqual((assets / "textures/item/expansion_matrix.png").read_bytes(),
                            (assets / "textures/item/range_extender.png").read_bytes())

    def test_efficiency_upgrade_is_craftable_named_and_visually_distinct(self):
        assets = ROOT / "assets/temporal"
        recipe = json.loads((ROOT / "data/temporal/recipe/efficiency_upgrade.json").read_text())
        self.assertEqual("temporal:efficiency_upgrade", recipe["result"]["id"])
        self.assertEqual("minecraft:quartz", recipe["key"]["C"])
        for language in ("fr_fr", "en_us"):
            text = json.loads((assets / f"lang/{language}.json").read_text(encoding="utf-8"))
            self.assertIn("item.temporal.efficiency_upgrade", text)
            self.assertIn("25", text["tooltip.temporal.efficiency"])
        for other in ("speed_booster", "range_extender", "expansion_matrix", "creative_speed_booster"):
            self.assertNotEqual((assets / "textures/item/efficiency_upgrade.png").read_bytes(),
                                (assets / f"textures/item/{other}.png").read_bytes())

    def test_creative_speed_booster_is_recipe_free_and_distinct(self):
        assets = ROOT / "assets/temporal"
        for language in ("fr_fr", "en_us"):
            text = json.loads((assets / f"lang/{language}.json").read_text(encoding="utf-8"))
            self.assertEqual("Creative Speed Booster", text["item.temporal.creative_speed_booster"])
        self.assertFalse((ROOT / "data/temporal/recipe/creative_speed_booster.json").exists())
        self.assertNotEqual((assets / "textures/item/speed_booster.png").read_bytes(),
                            (assets / "textures/item/creative_speed_booster.png").read_bytes())

    def test_advanced_link_is_named_craftable_and_visually_distinct(self):
        assets = ROOT / "assets/temporal"
        for language in ("fr_fr", "en_us"):
            text = json.loads((assets / f"lang/{language}.json").read_text(encoding="utf-8"))
            self.assertEqual("Advanced Target Link", text["item.temporal.advanced_target_link"])
            self.assertIn("18", text["message.temporal.area_oversized"])
        recipe = json.loads((ROOT / "data/temporal/recipe/advanced_target_link.json").read_text())
        self.assertEqual("temporal:advanced_target_link", recipe["result"]["id"])
        self.assertIn("temporal:target_link", recipe["key"].values())
        self.assertNotEqual((assets / "textures/item/target_link.png").read_bytes(),
                            (assets / "textures/item/advanced_target_link.png").read_bytes())

    def test_protector_is_the_approved_static_beveled_emitter(self):
        assets = ROOT / "assets/temporal"
        base = json.loads((assets / "models/block/temporal_protector.json").read_text())
        item = json.loads((assets / "models/item/temporal_protector.json").read_text())
        shield = json.loads((assets / "models/item/protection_module.json").read_text())
        definition = json.loads((assets / "items/temporal_protector.json").read_text())
        self.assertEqual("neoforge:obj", base["loader"])
        self.assertEqual("temporal:block/temporal_protector", item["parent"])
        self.assertFalse(base["automatic_culling"])
        obj = (assets / "models/block/temporal_protector.obj").read_text()
        points = [list(map(float, line.split()[1:])) for line in obj.splitlines() if line.startswith("v ")]
        self.assertTrue(all(0 <= n <= 1 for p in points for n in p))
        self.assertAlmostEqual(1.276 / 16, max(p[1] for p in points))
        self.assertIn("mtllib temporal_protector.mtl", obj)
        self.assertTrue((assets / "models/block/temporal_protector.mtl").is_file())
        states = json.loads((assets / "blockstates/temporal_protector.json").read_text())["variants"]
        self.assertEqual({f"facing={d}" for d in ("up", "down", "north", "south", "east", "west")}, set(states))
        self.assertEqual("temporal:item/temporal_protector", definition["model"]["model"])
        self.assertLessEqual(max(p["to"][2] for p in shield["elements"])
                             - min(p["from"][2] for p in shield["elements"]), 1)
        self.assertNotIn("preview_orbit", json.dumps(base))
        self.assertNotIn("preview_orbit", json.dumps(item))

    def test_all_items_have_real_models_and_existing_textures(self):
        for name in NAMES:
            with self.subTest(item=name):
                definition = json.loads((ROOT / f"assets/temporal/items/{name}.json").read_text())
                self.assertEqual(f"temporal:item/{name}", definition["model"]["model"])
                model = json.loads((ROOT / f"assets/temporal/models/item/{name}.json").read_text())
                self.assertIn("thirdperson_lefthand", model["display"])
                if name in ("temporal_controller", "fuel_generator"):
                    self.assertEqual(f"temporal:block/{name}", model["parent"])
                    continue
                self.assertGreaterEqual(len(model["elements"]), 1)
                self.assertNotIn("parent", model)
                for element in model["elements"]:
                    self.assertTrue(all(0 <= a < b <= 16 for a, b in zip(element["from"], element["to"])))
                    self.assertEqual(set(element["faces"]), {"south", "north", "east", "west", "up", "down"})
                    for face in element["faces"].values():
                        self.assertTrue(all(0 <= value <= 16 for value in face["uv"]))
                        self.assertEqual("#body", face["texture"])

    def test_rgba_atlases_have_valid_crc_and_size(self):
        for name in NAMES:
            with self.subTest(item=name):
                data = (ROOT / f"assets/temporal/textures/item/{name}.png").read_bytes()
                self.assertEqual(b"\x89PNG\r\n\x1a\n", data[:8])
                cursor = 8
                compressed = b""
                while cursor < len(data):
                    length = struct.unpack(">I", data[cursor:cursor+4])[0]
                    kind = data[cursor+4:cursor+8]
                    body = data[cursor+8:cursor+8+length]
                    crc = struct.unpack(">I", data[cursor+8+length:cursor+12+length])[0]
                    self.assertEqual(zlib.crc32(kind+body), crc)
                    if kind == b"IHDR": self.assertEqual((64,64,8,6,0,0,0), struct.unpack(">IIBBBBB", body))
                    if kind == b"IDAT": compressed += body
                    cursor += 12+length
                self.assertEqual(64*(1+64*4), len(zlib.decompress(compressed)))

    def test_tiers_share_centered_bodies_but_have_distinct_textures(self):
        textures = set()
        for tier in range(1, 6):
            name = f"tier_{tier}_accelerator"
            model = json.loads((ROOT / f"assets/temporal/models/item/{name}.json").read_text())
            self.assertAlmostEqual(8, (min(p["from"][0] for p in model["elements"]) + max(p["to"][0] for p in model["elements"])) / 2)
            textures.add((ROOT / f"assets/temporal/textures/item/{name}.png").read_bytes())
        self.assertEqual(5, len(textures))

    def test_modules_are_one_pixel_deep_and_tier_marks_are_centered(self):
        for tier in range(1, 6):
            model = json.loads((ROOT / f"assets/temporal/models/item/tier_{tier}_accelerator.json").read_text())
            parts = model["elements"]
            self.assertLessEqual(max(p["to"][2] for p in parts) - min(p["from"][2] for p in parts), 1)
            image = json.loads((ROOT.parents[2] / "tools/art/approved-0.12.json").read_text())["sprites"][f"tier_{tier}_accelerator"]
            marks = [p for p in parts if p["from"][1] == 12.5 and p["to"][1] == 13
                     and image[6][round(p["from"][0]*2)] not in ("#243944", "#728e9c")]
            self.assertEqual(tier, len(marks))
            self.assertAlmostEqual(8, (min(p["from"][0] for p in marks) + max(p["to"][0] for p in marks)) / 2)

    def test_clock_display_size_is_reduced_in_every_context(self):
        model = json.loads((ROOT / "assets/temporal/models/item/clock_ticker.json").read_text())
        expected = {"gui": .7125, "ground": .375, "fixed": .75,
                    "thirdperson_righthand": .4875, "thirdperson_lefthand": .4875,
                    "firstperson_righthand": .6, "firstperson_lefthand": .6}
        for context, scale in expected.items():
            self.assertEqual([scale] * 3, model["display"][context]["scale"])

    def test_all_six_modules_display_at_seventy_five_percent(self):
        expected = {"gui": .7125, "ground": .375, "fixed": .75,
                    "thirdperson_righthand": .4875, "thirdperson_lefthand": .4875,
                    "firstperson_righthand": .6, "firstperson_lefthand": .6}
        for name in NAMES:
            if not name.endswith("accelerator"):
                continue
            model = json.loads((ROOT / f"assets/temporal/models/item/{name}.json").read_text())
            for context, scale in expected.items():
                with self.subTest(item=name, context=context):
                    self.assertEqual([scale] * 3, model["display"][context]["scale"])

    def test_clock_is_two_pixels_deep(self):
        model = json.loads((ROOT / "assets/temporal/models/item/clock_ticker.json").read_text())
        parts = model["elements"]
        self.assertEqual(2, max(p["to"][2] for p in parts) - min(p["from"][2] for p in parts))

    def test_creative_items_have_no_crafting_recipe(self):
        for name in ("creative_clock_ticker", "creative_accelerator"):
            self.assertFalse((ROOT / f"data/temporal/recipe/{name}.json").exists())
        for path in (ROOT / "data/temporal/recipe").glob("*.json"):
            result = json.loads(path.read_text()).get("result", {}).get("id")
            self.assertNotIn(result, {"temporal:creative_clock_ticker", "temporal:creative_accelerator"})

    def test_protector_has_block_model_loot_and_stone_pickaxe_tags(self):
        for tag in ("mineable/pickaxe", "needs_stone_tool"):
            data = json.loads((ROOT / f"data/minecraft/tags/block/{tag}.json").read_text())
            self.assertIn("temporal:temporal_protector", data["values"])
            self.assertFalse(data["replace"])
        definition = json.loads((ROOT / "assets/temporal/items/temporal_protector.json").read_text())
        self.assertEqual("temporal:item/temporal_protector", definition["model"]["model"])
        block = json.loads((ROOT / "assets/temporal/models/block/temporal_protector.json").read_text())
        self.assertEqual("minecraft:block/block", block["parent"])
        self.assertTrue((ROOT / "assets/temporal/textures/block/temporal_protector.png").is_file())
        loot = json.loads((ROOT / "data/temporal/loot_table/blocks/temporal_protector.json").read_text())
        self.assertEqual("temporal:temporal_protector", loot["pools"][0]["entries"][0]["name"])
        for name in ("protection_module", "temporal_protector"):
            recipe = json.loads((ROOT / f"data/temporal/recipe/{name}.json").read_text())
            self.assertEqual(f"temporal:{name}", recipe["result"]["id"])

    def test_wrench_has_directional_machine_models_and_bilingual_instructions(self):
        tag = json.loads((ROOT / "data/c/tags/item/tools/wrench.json").read_text())
        self.assertIn("temporal:wrench", tag["values"])
        self.assertFalse(tag["replace"])
        for name in ("temporal_controller", "fuel_generator"):
            state = json.loads((ROOT / f"assets/temporal/blockstates/{name}.json").read_text())["variants"]
            self.assertEqual({f"facing={face}" for face in ("north", "east", "south", "west")}, set(state))
            self.assertEqual({0, 90, 180, 270}, {value["y"] for value in state.values()})
            for value in state.values():
                self.assertEqual(f"temporal:block/{name}", value["model"])
        for language in ("fr_fr", "en_us"):
            text = json.loads((ROOT / f"assets/temporal/lang/{language}.json").read_text(encoding="utf-8"))
            for hint in ("rotate", "dismantle", "modules", "energy"):
                self.assertTrue(text[f"tooltip.temporal.wrench_{hint}"])

    def test_controller_block_and_binding_assets_are_complete(self):
        block = json.loads((ROOT / "assets/temporal/models/block/temporal_controller.json").read_text())
        self.assertEqual(1, len(block["elements"]))
        self.assertEqual([0, 0, 0], block["elements"][0]["from"])
        self.assertEqual([16, 16, 16], block["elements"][0]["to"])
        state = json.loads((ROOT / "assets/temporal/blockstates/temporal_controller.json").read_text())
        self.assertEqual("temporal:block/temporal_controller", state["variants"]["facing=north"]["model"])
        self.assertTrue((ROOT / "assets/temporal/textures/block/temporal_controller.png").is_file())
        loot = json.loads((ROOT / "data/temporal/loot_table/blocks/temporal_controller.json").read_text())
        self.assertEqual("temporal:temporal_controller", loot["pools"][0]["entries"][0]["name"])
        for tag in ("mineable/pickaxe", "needs_stone_tool"):
            data = json.loads((ROOT / f"data/minecraft/tags/block/{tag}.json").read_text())
            self.assertIn("temporal:temporal_controller", data["values"])
        for name in ("target_link", "temporal_controller"):
            recipe = json.loads((ROOT / f"data/temporal/recipe/{name}.json").read_text())
            self.assertEqual(f"temporal:{name}", recipe["result"]["id"])
        for language in ("fr_fr", "en_us"):
            text = json.loads((ROOT / f"assets/temporal/lang/{language}.json").read_text(encoding="utf-8"))
            for i in range(6): self.assertTrue(text[f"screen.temporal.controller_status_{i}"])
            self.assertTrue(text["block.temporal.temporal_controller"])
            self.assertTrue(text["item.temporal.target_link"])

    def test_approved_sprites_are_exported_pixel_exact_and_modules_have_no_feet(self):
        art = json.loads((ROOT.parents[2] / "tools/art/approved-0.12.json").read_text())
        for name, image in art["sprites"].items():
            raw = (ROOT / f"assets/temporal/textures/item/{name}.png").read_bytes()
            data = b""; at = 8
            while at < len(raw):
                n = struct.unpack(">I", raw[at:at+4])[0]
                if raw[at+4:at+8] == b"IDAT": data += raw[at+8:at+8+n]
                at += n + 12
            decoded = zlib.decompress(data); size = len(image)
            for y in range(64):
                self.assertEqual(0, decoded[y*257])
                for x in range(64):
                    color = image[y*size//64][x*size//64]
                    expected = bytes.fromhex(color[1:]) + b"\xff" if color else b"\0\0\0\0"
                    self.assertEqual(expected, decoded[y*257+1+x*4:y*257+5+x*4], (name,x,y))
            if name.endswith("accelerator"):
                points = [(x,y) for y,row in enumerate(image) for x,c in enumerate(row) if c]
                self.assertEqual(31, min(x for x,y in points)+max(x for x,y in points))
                self.assertEqual(31, min(y for x,y in points)+max(y for x,y in points))
                self.assertTrue(all(c is None for row in image[29:] for c in row))
                self.assertTrue(all(image[y][x] == image[y][31-x] for y in range(8,24) for x in range(8,24)))

    def test_target_invalidation_mixin_is_packaged_and_required(self):
        config = json.loads((ROOT / "temporal.mixins.json").read_text())
        self.assertTrue(config["required"])
        self.assertIn("LinkedTargetMutationMixin", config["mixins"])
        metadata = (ROOT.parent / "templates/META-INF/neoforge.mods.toml").read_text()
        self.assertIn('config="temporal.mixins.json"', metadata.replace(" ", ""))

    def test_upgrade_recipes_still_require_four_previous_tiers(self):
        for tier in range(2, 6):
            recipe = json.loads((ROOT / f"data/temporal/recipe/tier_{tier}_accelerator.json").read_text())
            self.assertEqual(f"temporal:tier_{tier-1}_accelerator", recipe["key"]["R"])
            self.assertEqual(4, "".join(recipe["pattern"]).count("R"))


if __name__ == "__main__": unittest.main()
