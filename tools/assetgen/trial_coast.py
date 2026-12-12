"""The sky is painted into the distant boundary of the pocket and lit independently of the world clock."""
import json
import random
from pathlib import Path
from PIL import Image

assets = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/scarlet"
def write(path, value):
    (assets / (path + ".json")).write_text(json.dumps(value, separators=(",",":"))+"\n")

# The atlas runs from the ember-colored overhead to a pale horizon and sun.
stops = [(0,(146,91,87)),(8,(191,117,82)),(15,(221,152,88)),(23,(244,193,116)),
         (28,(255,218,143)),(30,(255,232,168)),(31,(255,247,207))]
atlas = Image.new("RGB",(128,64))
variants = {}
for tone in range(32):
    hi = next(i for i,(n,_) in enumerate(stops) if n>=tone)
    a,c = stops[max(0,hi-1)]
    b,d = stops[hi]
    color = tuple(round(p+(q-p)*(tone-a)/max(1,b-a)) for p,q in zip(c,d))
    x,y=tone%8,tone//8
    atlas.paste(color,(16*x,16*y,16*x+16,16*y+16))
    uv=[x*2+.5,y*4+1,x*2+1.5,y*4+3]
    name=f"scarlet:block/coast_sky_{tone}"
    write(f"models/block/coast_sky_{tone}",{"ambientocclusion":False,"textures":{"particle":"scarlet:block/coast_palette"},
          "elements":[{"from":[0,0,0],"to":[16,16,16],"shade":False,"light_emission":15,
          "faces":{f:{"uv":uv,"texture":"#particle","cullface":f} for f in ("west","east","south","north","down","up")}}]})
    variants[f"tone={tone}"]={"model":name}
atlas.save(assets/"textures/block/coast_palette.png")
write("blockstates/coast_sky",{"variants":variants})
tile=Image.new("RGB",(32,32))
rng=random.Random(420)
for y in range(32):
    for x in range(32):
        v=rng.choice([-12,-6,-3,-2,0,1,2,4,7,10])
        tile.putpixel((x,y),(209+v,181+v,140+v))
tile.save(assets/"textures/block/dune_sand.png")
write("models/block/dune_sand",{"parent":"minecraft:block/cube_all","textures":{"all":"scarlet:block/dune_sand"}})
write("blockstates/dune_sand",{"variants":{"":[{"model":"scarlet:block/dune_sand","y":r} for r in (0,90,180,270)]}})
