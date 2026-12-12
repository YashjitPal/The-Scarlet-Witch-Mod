"""Original pixel tiles and block models for the Witches' Road woodland."""
import json
import math
import random
from pathlib import Path
from PIL import Image, ImageDraw

assets = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/scarlet"


def write(folder, name, data):
    (assets / folder / (name + ".json")).write_text(json.dumps(data, indent=2) + "\n")


def save(name, image):
    image.save(assets / "textures/block" / (name + ".png"))


def leaf_tile(name, palette, density, seed):
    rng = random.Random(seed)
    tile = Image.new("RGB", (32, 32), palette[0])
    draw = ImageDraw.Draw(tile)
    for y in range(32):
        for x in range(32):
            draw.point((x,y), fill=rng.choice(palette[:3]))
    for _ in range(density):
        x, y = rng.randrange(32), rng.randrange(32)
        dx, dy = rng.choice([(4,1),(3,-2),(1,4),(-2,3),(3,2)])
        bright = rng.choice(palette[3:])
        for ox in (-32,0,32):
            for oy in (-32,0,32):
                a,b=x+ox,y+oy
                draw.line((a+1,b+1,a+dx+1,b+dy+1), fill=palette[0], width=2)
                draw.line((a,b,a+dx,b+dy), fill=bright, width=2)
                draw.point((a+dx//2+1,b+dy//2),fill=bright)
                draw.point((a+dx,b+dy),fill=palette[-1])
    save(name,tile)


ground = {
    "road_indigo_leaves": (["#24254a","#2b3268","#383c83","#394eaa","#4163c8","#666ed6","#795aaa","#8090db"],74),
    "road_ember_leaves": (["#31252b","#423037","#55353a","#784743","#965344","#a56a4a","#755065","#bb8257"],95),
    "road_forest_soil": (["#211f29","#292831","#332d34","#3a3540","#48404a","#42414c","#514650"],43),
    "road_canopy": (["#191d2a","#202332","#252b3b","#303648","#343b50","#3b3a4f","#40485b"],73),
    "road_violet_leaves": (["#291c38","#382545","#492b5e","#663581","#8746a4","#a366bb","#744881","#c38cd0"],88),
}
for seed,(name,(palette,count)) in enumerate(ground.items(),91):
    leaf_tile(name,palette,count,seed)
    texture="scarlet:block/"+name
    textures={"all":texture} if name=="road_canopy" else {"top":texture,"bottom":"scarlet:block/road_forest_soil","side":"scarlet:block/road_forest_soil"}
    write("models/block",name,{"parent":"minecraft:block/"+("cube_all" if "all" in textures else "cube_bottom_top"),"textures":textures})
    write("blockstates",name,{"variants":{"":[{"model":texture,"y":rot} for rot in (0,90,180,270)]}})

rng=random.Random(1648)
tile=Image.new("RGB",(32,32))
cracks=[rng.randrange(12,30) for _ in range(32)]
for y in range(32):
    for x in range(32):
        drift=round(1.2*math.sin(y*math.tau/32)+0.7*math.sin(y*math.tau/32+x*.38))
        tone=cracks[(x+drift)%32]+rng.randint(-4,4)
        tile.putpixel((x,y),(30+tone,30+tone,41+tone))
save("road_elm",tile)
for y in range(32):
    for x in range(32):
        r=math.hypot((x-14)*1.03,y-17)
        tone=round(7*math.sin(r*2+.6*math.sin(y*.4))+rng.randint(-3,3))
        base=(96,76,72) if max(abs(x-15.5),abs(y-15.5))<13.7 else (46,40,47)
        tile.putpixel((x,y),tuple(c+tone for c in base))
save("road_elm_end",tile)
# Northwest quarter of a single cut surface. The other quarters rotate around the pith.
for y in range(32):
    for x in range(32):
        radius=math.hypot(x-32,y-32)
        angle=math.atan2(32-y,32-x)
        ring=radius+1.1*math.sin(4*angle)*math.sin(radius*.22)
        base=(32,31,43) if radius+1.5*math.sin(4*angle)>31 else (99,86,94)
        tone=round(10*math.sin(ring*1.4)+rng.randint(-4,4))
        if abs(angle-.5)<.025 and radius>16: tone-=21
        tile.putpixel((x,y),tuple(c+tone for c in base))
save("road_stump_cut",tile)
stump_boxes=[([0,0,6],[16,14,16]),([3,0,2],[16,14,6]),([7,0,0],[16,14,2])]
write("models/block","road_stump",{"textures":{"particle":"scarlet:block/road_elm","bark":"scarlet:block/road_elm","cut":"scarlet:block/road_stump_cut"},
      "elements":[{"from":lo,"to":hi,"faces":{face:{"texture":"#cut" if face=="up" else "#bark"} for face in ("up","down","north","south","east","west")}} for lo,hi in stump_boxes]})
write("blockstates","road_stump",{"variants":{"facing="+face:{"model":"scarlet:block/road_stump","y":i*90}
                                             for i,face in enumerate(("north","east","south","west"))}})
write("models/block","road_elm",{"parent":"minecraft:block/cube_column","textures":{"end":"scarlet:block/road_elm_end","side":"scarlet:block/road_elm"}})
write("blockstates","road_elm",{"variants":{"axis="+axis:dict({"model":"scarlet:block/road_elm"},**rotation)
                                         for axis,rotation in (("y",{}),("x",{"x":90,"y":90}),("z",{"x":90}))}})
boxes=[([3,0,9],[13,6,16]),([4,4,5],[12,11,13]),([5,9,0],[11,16,8]),
       ([10,7,6],[14,10,10]),([12,9,5],[15,13,8])]
limb=[([3,3,9],[13,12,16]),([5,5,3],[12,12,11]),([6,8,0],[10,13,5]),
      ([2,9,5],[7,12,9]),([0,11,3],[4,14,7])]
for name, joints in (("road_bough",boxes),("road_limb",limb)):
    write("models/block",name,{"textures":{"particle":"scarlet:block/road_elm","bark":"scarlet:block/road_elm"},
          "elements":[{"from":lo,"to":hi,"faces":{face:{"texture":"#bark"} for face in ("up","down","north","south","west","east")}} for lo,hi in joints]})
write("blockstates","road_bough",{"variants":{f"facing={face},limb={flag}":{"model":"scarlet:block/"+name,"y":i*90}
                                             for i,face in enumerate(("north","east","south","west"))
                                             for flag,name in (("false","road_bough"),("true","road_limb"))}})

fern=Image.new("RGBA",(32,32))
draw=ImageDraw.Draw(fern)
for dx,dy in ((-13,11),(-9,17),(-4,23),(4,17),(10,20),(14,10)):
    for k in range(2,15):
        t=k/15; x=16+round(t*dx); y=31-round(t*dy+3*math.sin(t*math.pi))
        spread=max(1,round(3*math.sin(t*math.pi)))
        draw.line((x,y,x+spread,y-2), fill="#566180")
        draw.line((x,y,x-spread,y-1), fill="#404964")
        draw.point((x,y), fill="#68708c")
save("road_fern",fern)
write("models/block","road_fern",{"parent":"minecraft:block/cross","textures":{"cross":"scarlet:block/road_fern"}})
write("blockstates","road_fern",{"variants":{"":{"model":"scarlet:block/road_fern"}}})
