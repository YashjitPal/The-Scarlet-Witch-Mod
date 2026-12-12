"""Draw the Road keepsake at Minecraft's native compass resolution."""
import json
import math
from pathlib import Path
from PIL import Image, ImageDraw

assets = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/scarlet"
entries = []
for frame in range(32):
    angle = math.tau * frame / 32
    icon = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(icon)
    draw.polygon([(1,5),(4,2),(10,2),(14,5),(15,7),(14,11),(11,13),(5,14),(1,11),(0,8)],fill="#372b3e")
    draw.polygon([(1,6),(4,3),(10,3),(14,6),(14,9),(11,12),(5,13),(1,10)],fill="#a57547")
    draw.line([(1,6),(4,3),(10,3),(13,5)],fill="#f0ce84")
    draw.polygon([(2,6),(5,4),(10,4),(13,6),(13,9),(10,11),(5,12),(2,9)],fill="#313047")
    draw.line([(3,8),(5,10),(10,10),(12,8)],fill="#5a5266")
    # A pressed dandelion sits below the glass, away from the moving needle.
    draw.line([(11,9),(10,11),(9,12)],fill="#84955b")
    draw.line([(10,9),(12,9)],fill="#ebb43d")
    draw.point((11,8),fill="#ffdd6c")
    draw.point((11,10),fill="#d79847")
    dx, dy = -math.sin(angle)*4.5, math.cos(angle)*3
    draw.line([(round(7-dx*.8),round(7-dy*.8)),(7,7)],fill="#b5a3cd")
    draw.line([(7,7),(round(7+dx),round(7+dy))],fill="#ffe9a0")
    draw.point((7,7),fill="#bd894c")
    name = f"dandelion_compass_{frame:02}"
    icon.save(assets/"textures/item"/(name+".png"))
    model = {"parent":"minecraft:item/generated","textures":{"layer0":"scarlet:item/"+name}}
    (assets/"models/item"/(name+".json")).write_text(json.dumps(model)+"\n",encoding="utf8")
    index = (frame+16)%32
    entries.append({"threshold":max(0,index-.5),"model":{"type":"minecraft:model","model":"scarlet:item/"+name}})
entries.sort(key=lambda e:e["threshold"])
entries.append({"threshold":31.5,"model":entries[0]["model"]})
item = {"model":{"type":"minecraft:range_dispatch","property":"minecraft:compass","target":"lodestone","scale":32,"entries":entries}}
(assets/"items/dandelion_compass.json").write_text(json.dumps(item,indent=2)+"\n",encoding="utf8")
