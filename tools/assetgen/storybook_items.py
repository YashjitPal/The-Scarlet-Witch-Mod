"""Inventory art and Survival recipes for the four castle costumes."""
from pathlib import Path
import json
from PIL import Image, ImageDraw

RES = Path(__file__).resolve().parents[2] / "common/src/main/resources"
ASSETS = RES / "assets/scarlet"
DATA = RES / "data/scarlet"


def write_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + "\n", encoding="utf-8")


def icon(role):
    image = Image.new("RGBA", (32, 32))
    d = ImageDraw.Draw(image)
    if role == "glinda":
        d.polygon([(8,11),(6,3),(11,6),(12,2),(16,5),(20,1),(21,6),(26,3),(23,11)],
                  fill="#c2cad8", outline="#626c88")
        d.line([(8,5),(11,9),(13,5),(16,9),(20,4),(21,9),(24,6)], fill="#fff1cd")
        d.rectangle((10,9,22,10), fill="#e5d9b6")
        d.point((16,9), fill="#a581b8")
        d.polygon([(10,12),(12,11),(16,14),(20,11),(22,12),(25,16),(23,18),(21,17),
                   (20,20),(26,27),(25,29),(20,30),(9,30),(5,28),(11,20),(10,17),(8,18),(6,16)],
                  fill="#a8c6d7", outline="#546485")
        d.polygon([(13,19),(18,19),(21,28),(11,29)], fill="#d4e1e7")
        d.line([(8,27),(12,28),(19,28),(24,26)], fill="#f2e5bf")
        for x,y in [(10,15),(19,14),(14,24),(21,26)]:
            d.line((x-1,y,x+1,y), fill="#fff1da")
            d.point((x,y-1), fill="#fff1da")
    elif role == "maleficent":
        d.polygon([(10,16),(9,12),(5,9),(4,5),(6,1),(7,6),(10,8),(12,8),(13,12),
                   (18,12),(20,8),(24,7),(25,4),(24,1),(28,4),(28,8),(25,12),(22,15),(22,18)],
                  fill="#353044", outline="#191722")
        d.line([(6,5),(7,8),(10,10)], fill="#908199")
        d.line([(22,10),(25,8),(26,6)], fill="#918299")
        d.polygon([(4,14),(11,17),(15,20),(20,16),(27,13),(24,21),(27,29),(21,28),(17,31),
                   (12,28),(5,30),(8,21)], fill="#312739", outline="#17151e")
        d.polygon([(5,15),(13,19),(15,25),(10,21)], fill="#9865ac")
        d.polygon([(26,15),(19,20),(16,25),(22,20)], fill="#764689")
        d.rectangle((15,22,17,24), fill="#88b296")
        d.line((10,23,8,27), fill="#655472")
    elif role == "wicked":
        d.polygon([(5,17),(10,14),(13,8),(16,5),(20,4),(25,1),(22,6),(18,9),(20,13),(27,13),
                   (30,15),(25,17),(12,19),(3,19)], fill="#3c3840", outline="#181720")
        d.line([(11,14),(16,14),(20,12)], fill="#786255", width=2)
        d.rectangle((14,13,17,15), outline="#d6ac61")
        d.line([(5,17),(14,17),(24,15)], fill="#716672")
        d.polygon([(10,20),(14,18),(18,19),(22,17),(24,20),(22,24),(25,28),(18,30),
                   (15,27),(10,31),(6,29),(10,24),(7,23)], fill="#403b43", outline="#222029")
        d.line([(11,20),(15,24),(18,19)], fill="#798074")
        d.line((15,25,13,29), fill="#81707e")
        d.point((16,23), fill="#e1bf80")
    else:
        d.polygon([(7,15),(8,9),(13,4),(21,2),(24,4),(21,7),(24,12),(23,18),(27,24),
                   (25,29),(22,27),(19,30),(16,28),(11,30),(8,27),(4,28),(6,21)],
                  fill="#474048", outline="#25222a")
        d.polygon([(10,14),(12,9),(17,7),(21,11),(20,18),(12,19)], fill="#232229")
        d.line([(9,14),(12,8),(18,6),(21,9)], fill="#978591")
        d.line([(11,13),(10,19),(12,22)], fill="#c1b6a8", width=2)
        d.line([(20,12),(21,16),(19,20)], fill="#d9ccba")
        d.line([(8,18),(15,22),(23,17)], fill="#797079", width=2)
        d.line((10,26,22,19), fill="#ad8457")
        d.rectangle((17,23,23,27), fill="#755139", outline="#3e312e")
        d.rectangle((19,22,21,24), fill="#af5049")
    return image


for role, (wool, detail) in {
    "glinda": ("light_blue_wool", "amethyst_shard"),
    "maleficent": ("purple_wool", "obsidian"),
    "wicked": ("black_wool", "gold_nugget"),
    "hag": ("gray_wool", "apple"),
}.items():
    name = role + "_costume"
    ident = "scarlet:" + name
    icon(role).save(ASSETS / "textures/item" / (name + ".png"))
    write_json(ASSETS / "items" / (name + ".json"),
               {"model": {"type": "minecraft:model", "model": "scarlet:item/" + name}})
    write_json(ASSETS / "models/item" / (name + ".json"),
               {"parent": "minecraft:item/generated", "textures": {"layer0": "scarlet:item/" + name}})
    write_json(DATA / "recipe" / (name + ".json"), {
        "type": "minecraft:crafting_shapeless", "category": "equipment",
        "ingredients": ["minecraft:" + material for material in ("leather", "string", wool, detail)],
        "result": {"id": ident},
    })
    write_json(DATA / "advancement/recipes/equipment" / (name + ".json"), {
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_wool": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": "minecraft:" + wool}]}},
            "has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipes": ident}},
        },
        "requirements": [["has_wool", "has_the_recipe"]],
        "rewards": {"recipes": [ident]},
    })
