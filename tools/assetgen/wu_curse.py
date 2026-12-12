"""Skin, streaming hair and fingered wing membranes of the Wu family curse."""
from pathlib import Path
import math
import random
from PIL import Image, ImageDraw

rng = random.Random(901)
skin = Image.new("RGBA", (128,128), (71,44,45,255))
d = ImageDraw.Draw(skin)
for y in range(64):
    for x in range(128):
        ridge=math.sin(x*.68+y*.16)*6 + math.cos(y*.76-x*.42)*5 + rng.randint(-7,7)
        skin.putpixel((x,y),tuple(int(c+ridge) for c in (99,64,58))+(255,))

# The front of the skull occupies eight pixels between the dark side planes.
d.rectangle((7,7,14,14), fill="#b38270")
d.polygon([(7,7),(14,7),(13,9),(10,8),(8,10)], fill="#3d2a30")
d.line([(7,10),(9,9),(10,10)], fill="#37282c")
d.line([(11,10),(13,9),(14,10)], fill="#37282c")
for x in (8,12):
    d.point((x,10),fill="#ffe1a1")
    d.point((x+1,10),fill="#662e25")
    d.point((x,12),fill="#b28267")
d.line((9,13,12,13),fill="#49242c")
d.point((10,13),fill="#ccac88")
d.line((83,3,87,3),fill="#39242c")
d.line((83,4,87,4),fill="#c3a187")
for y in range(17,49):
    for x in range(31):
        wave=math.sin(x*1.8 + math.sin(y*.18)*.8)
        k=int(wave*10 + rng.randint(-3,3))
        skin.putpixel((x,y),(39+k,28+k,33+k,255))
for y in (9,11,13):
    d.line([(39,y),(41,y+1),(43,y+1)],fill="#b88064")
    d.line([(44,y+1),(47,y)],fill="#49313a")

# Both faces of the thin box share the silhouette, including the scallops between the spars.
wing=Image.new("RGBA",(25,25))
w=ImageDraw.Draw(wing)
w.polygon([(0,12),(7,9),(15,5),(24,0),(23,5),(22,10),(23,14),(24,17),
           (21,16),(18,16),(16,17),(16,20),(13,18),(10,18),(9,20),(8,23),
           (6,20),(4,20),(3,24),(1,21)],fill="#b78c71")
for y in range(25):
    for x in range(25):
        if wing.getpixel((x,y))[3]:
            shade=int(8*math.sin(.6*x+.36*y)+8*math.cos(.26*x-.38*y)+rng.randrange(-8,8))
            wing.putpixel((x,y),(200+shade,159+shade,130+shade,255))
for end,bend in [((24,0),(11,8)),((24,17),(11,12)),((16,20),(9,14)),((8,23),(5,16)),((3,24),(2,17))]:
    w.line([(0,12),bend,end],fill="#5a4243",width=2)
    w.line([(1,12),(bend[0],bend[1]-1),end],fill="#8e6b58")
# Cube UVs run in opposite directions on its front and back.
skin.paste((0,0,0,0),(0,64,54,93))
skin.paste(wing,(1,65))
skin.paste(wing.transpose(Image.Transpose.FLIP_LEFT_RIGHT),(27,65))
dest=Path(__file__).resolve().parents[2]/"common/src/main/resources/assets/scarlet/textures/entity/wu_curse.png"
skin.save(dest)
