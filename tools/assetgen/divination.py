"""Pixel illustrations, reading-room props and storybook clothes for the fourth trial."""
from pathlib import Path
import json
from PIL import Image, ImageDraw, ImageOps
from coastal_wardrobe import cloth, tint

ASSETS = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/scarlet"
MODELS = ASSETS / "models/block"
TEXTURES = ASSETS / "textures/block"
variants = {}
gold, ivory, blue, ink, ruby = "#d6ae64", "#f3e0b0", "#558197", "#292332", "#b85655"


def card(name):
    art = Image.new("RGB", (24, 36), ink)
    d = ImageDraw.Draw(art)
    d.rectangle((0, 0, 23, 35), outline=gold)
    d.rectangle((2, 2, 21, 33), outline="#80634d")
    for x in (3, 20):
        for y in (4, 31):
            d.point((x, y), ivory)
    if name == "queen":
        d.polygon([(6, 13), (7, 18), (16, 18), (18, 12), (15, 14), (12, 10), (9, 14)], fill=gold)
        d.rectangle((7, 20, 16, 22), fill=ivory)
        d.polygon([(7, 23), (17, 23), (13, 27), (11, 27)], fill=gold)
        d.line((12, 27, 12, 29), fill=ivory); d.line((9, 30, 15, 30), fill=gold)
    elif name == "pentacles":
        for x, y in ((12, 10), (7, 23), (17, 23)):
            d.ellipse((x-4, y-4, x+4, y+4), outline=gold)
            d.line([(x, y-3), (x+2, y+2), (x-3, y-1), (x+3, y-1), (x-2, y+2), (x, y-3)], fill=ivory)
    elif name == "knight":
        d.polygon([(5, 27), (7, 19), (13, 12), (13, 8), (16, 11), (19, 17),
                   (17, 20), (12, 17), (10, 25), (15, 28)], fill=ivory)
        d.line((5, 27, 18, 6), fill=ruby, width=2); d.point((16, 15), ink)
    elif name == "priestess":
        for x in (5, 18):
            d.rectangle((x-1, 9, x+1, 26), fill=gold)
        d.polygon([(8, 27), (10, 17), (14, 17), (16, 27)], fill=blue)
        d.ellipse((10, 12, 14, 17), fill=ivory); d.arc((8, 6, 16, 14), 0, 180, fill=gold, width=2)
        d.rectangle((10, 23, 14, 25), fill=ivory)
    elif name == "swords":
        d.polygon([(5, 16), (7, 13), (11, 14), (13, 16), (16, 13), (19, 15), (19, 19), (12, 26), (5, 20)], fill=ruby)
        for x in (6, 12, 18):
            d.line((x, 9, 12+(12-x)//2, 27), fill=ivory)
            d.line((x-2, 11, x+2, 11), fill=gold)
    elif name in ("tower", "reversed"):
        d.polygon([(7, 28), (8, 14), (6, 14), (6, 10), (9, 10), (9, 12),
                   (12, 12), (12, 9), (15, 9), (15, 12), (18, 12), (16, 28)], fill=blue)
        d.line([(18, 4), (12, 14), (15, 14), (10, 23)], fill=gold, width=2)
        d.rectangle((10, 23, 12, 28), fill=ink)
        if name=="reversed": art=art.transpose(Image.Transpose.ROTATE_180)
    elif name == "death":
        d.polygon([(4, 28), (7, 13), (10, 8), (14, 7), (18, 13), (20, 28)], fill="#514758")
        d.ellipse((8, 12, 16, 20), fill=ivory); d.rectangle((10, 19, 14, 22), fill=ivory)
        d.rectangle((9, 16, 11, 17), fill=ink); d.rectangle((14, 16, 15, 17), fill=ink)
        d.line((5, 30, 13, 24), fill=gold); d.ellipse((12, 22, 16, 26), fill=ruby)
    else:
        for r in (8, 5, 2):
            d.line([(12, 17-r), (12+r, 17), (12, 17+r), (12-r, 17), (12, 17-r)], fill=gold)
    # Keep a square source texture. The top face maps it back onto a portrait card.
    art.resize((32, 32), Image.Resampling.NEAREST).save(TEXTURES / ("tarot_"+name+".png"))


def cube(a,b,texture,top=None):
    faces={face:{"texture":"#"+texture} for face in ("north","south","west","east","up","down")}
    if top: faces["up"]={"texture":"#"+top,"uv":[0,0,16,16]}
    return {"from":a,"to":b,"faces":faces}


def model(name, parts, extras=None):
    textures={"particle":"minecraft:block/polished_blackstone","wood":"minecraft:block/dark_oak_planks",
              "gold":"minecraft:block/raw_gold_block","iron":"minecraft:block/polished_andesite",
              "edge":"minecraft:block/iron_block","dark":"minecraft:block/polished_blackstone",
              "red":"minecraft:block/red_wool","violet":"minecraft:block/purple_wool",
              "book":"minecraft:block/bookshelf","page":"minecraft:block/sandstone_top",
              "shadow":"minecraft:block/black_wool"}
    if extras: textures.update(extras)
    ident="divination_"+name
    (MODELS/(ident+".json")).write_text(json.dumps({"textures":textures,"elements":parts},separators=(",",":"))+"\n")
    variants["part="+name]={"model":"scarlet:block/"+ident}


for key in ("deck","space","queen","pentacles","knight","priestess","swords","tower","reversed","death"):
    face="back" if key in ("deck","space") else key
    card(face)
    h=2.5 if key=="deck" else .35
    model(key,[cube([3,0,1],[13,h,15],"page","face")],{"face":"scarlet:block/tarot_"+face})

for seat in ("reader","visitor"):
    trim="gold" if seat=="reader" else "iron"
    parts=[cube([2,6,2],[14,8,14],"wood"),cube([3,8,3],[13,9,13],"red" if seat=="reader" else "violet")]
    for x in (2,12):
        for z in (2,12): parts.append(cube([x,0,z],[x+2,7,z+2],"wood"))
        parts.extend([cube([x,7,12],[x+2,22,14],"wood"),cube([x,20,12],[x+2,23,14],trim),
                      cube([x,11,4],[x+2,12,13],trim)])
    parts.extend([cube([3,16,12],[13,20,14],"wood"),cube([5,20,12],[11,22,14],trim)])
    if seat=="reader":
        for e in parts:
            x,y,z=e["from"]; X,Y,Z=e["to"]
            e["from"],e["to"]=[z,y,16-X],[Z,Y,16-x]
    else:
        for e in parts:
            x,y,z=e["from"]; X,Y,Z=e["to"]
            e["from"],e["to"]=[16-Z,y,x],[16-z,Y,X]
    model(seat,parts)

parts=[cube([7,1,7],[9,11,9],"edge"),cube([7.5,0,7.5],[8.5,1,8.5],"edge"),
       cube([4.5,11,6.8],[11.5,12.3,9.2],"gold"),cube([7.3,12.3,7.3],[8.7,15.4,8.7],"dark"),
       cube([6.8,15,6.8],[9.2,16,9.2],"gold")]
model("blade",parts); model("embedded",parts)
model("memory",[cube([2,0,2],[14,1,14],"red"),cube([2.5,1,3],[7.6,2.6,13],"page"),cube([8,1,3],[13.5,2.6,13],"page"),
                *[cube([4,y,z],[7,y+.15,z+.36],"wood") for y in [2.6] for z in [5,7,9,11]]])
for head in (False,True):
    pieces=[cube([0,0,3],[16,16,13],"dark"),cube([1,0,2],[15,16,4],"iron"),
            cube([7.6,0,1.8],[8.4,16,2.1],"dark")]
    for y in (2,12): pieces.append(cube([0,y,1.6],[16,y+1,2.6],"edge"))
    if head:
        pieces.extend([cube([4,6,1],[12,14,3],"edge"),cube([5,9,.8],[7,10,1.1],"dark"),cube([9,9,.8],[11,10,1.1],"dark"),
                       cube([7,6,.5],[9,10,1.6],"iron")])
    model("maiden_head" if head else "maiden",pieces)
    model("open_head" if head else "open",[cube([0,0,0],[2,16,16],"iron"),
          *[cube([2,y,z],[3.5,y+1,z+1],"edge") for y in (3,10) for z in (3,10)]])
model("shelf",[cube([0,0,0],[16,16,16],"book")])
model("shelf_open",[cube([0,0,0],[16,16,2],"book")])
model("shadow",[cube([4,0,5],[12,15,11],"shadow"),cube([5,15,5],[11,22,11],"shadow"),
                cube([6,17,4.8],[10,19,5],"dark"),cube([3,0,4],[13,4,12],"shadow")])
variants["part=mire"]={"model":"minecraft:block/mud"}
from earth_chamber import chamber_art
chamber_art(model, cube, ASSETS)
for part,half in (("sealed_door","bottom"),("sealed_door_top","top")):
    variants["part="+part]={"model":"minecraft:block/dark_oak_door_"+half+"_left","y":90}
variants["part=return_hatch"]={"model":"minecraft:block/iron_trapdoor_top"}
variants["part=return_hatch_open"]={"model":"minecraft:block/iron_trapdoor_open"}
(ASSETS/"blockstates/divination_chamber.json").write_text(json.dumps({"variants":variants},indent=2)+"\n")

for name,base,accent,lining,trim in (("glinda","a6bed1","e4d9c7","8da8c2","d4b5e2"),
                                     ("maleficent","2a2633","53495c","875a9b","8bba98"),
                                     ("wicked","35313a","5d4b47","575d50","c49d5c"),
                                     ("hag","42404a","b8b0a5","655b63","815e44")):
    dest=ASSETS/"textures/entity/costume/coastal"
    atlas=Image.new("RGB",(64,96))
    for band,shade in enumerate((base,accent,lining,trim)):
        swatch=cloth(64,24,shade)
        detail=ImageDraw.Draw(swatch)
        if band==3:
            for y in range(0,24,5):
                detail.line((0,y,63,y),fill=tint(shade,-17))
                detail.line((1,y+1,63,y+1),fill=tint(shade,18))
        elif name=="glinda":
            for x in range(2,64,7):
                for y in range(2,22,9):
                    u=x+(y%3)
                    detail.line((u-1,y,u+1,y),fill=tint(shade,24))
                    detail.line((u,y-1,u,y+2),fill=tint(shade,19))
            if band==2:
                for x in range(-3,64,6):
                    detail.line([(x,5),(x+3,8),(x+6,5)],fill="#e5e0d0")
        elif name=="maleficent":
            for y in range(2,24,4):
                detail.line([(0,y),(15,y-1),(32,y+1),(48,y),(63,y-1)],fill=tint(shade,13))
        elif name=="hag" and band==2:
            for y in range(2,24,5):
                for x in range(y%3,64,6):
                    detail.line([(x,y),(x+2,y+1),(x+3,y)],fill=tint(shade,23))
        else:
            for x in range(2,64,6):
                detail.line([(x,0),(x+1,10),(x-1,23)],fill=tint(shade,-10))
        atlas.paste(swatch,(0,band*24))
    atlas.save(dest/(name+"_details.png"))
    for slim in (False,True):
        canvas=Image.new("RGBA",(128,128))
        canvas.paste(cloth(48,32,base),(32,32))
        for x,y in ((0,32),(32,96)):
            canvas.paste(cloth(32,32,base),(x,y))
        for x,y in ((80,32),(64,96)):
            canvas.paste(cloth(28 if slim else 32,29,base),(x,y))
        pen=ImageDraw.Draw(canvas)
        pen.line([(40,40),(47,48),(55,40)],fill="#"+accent,width=2)
        pen.line((32,55,79,55), fill="#"+accent,width=2)
        for y in range(48,55,2): pen.point((48,y),fill="#"+accent)
        if name=="maleficent":
            for side in (-1,1):
                pen.polygon([(48+side*7,40),(48+side*2,43),(48,53)],fill="#"+lining)
                pen.line((48+side*7,40,48,53),fill=tint(lining,23))
        elif name=="wicked":
            for y in (44,47,50,53):
                pen.rectangle((48,y,49,y+1),fill="#777766")
            for x in (42,54): pen.line((x,42,x+(-1 if x<48 else 1),54),fill="#3e3c3c")
        elif name=="hag":
            pen.polygon([(40,40),(55,40),(48,53)],fill="#514a50")
            for y in range(42,50,2): pen.line((42,y,52,y+1),fill="#302e32")
            pen.line((36,58,58,48),fill="#756455",width=2)
        for x,y in ((0,32),(32,96)):
            for dx in (4,9,14,20,25):
                pen.line((x+dx,y+9,x+dx-2,y+27),fill=tint(base,-16))
            pen.line((x,y+27,x+31,y+27),fill="#"+accent)
        if name=="glinda":
            for x,y in ((42,44),(50,51),(54,46),(6,48),(39,116)):
                pen.line((x-1,y,x+1,y),fill="#fff1d7"); pen.line((x,y-1,x,y+1),fill="#fff1d7")
        canvas.save(dest/(name+("_slim" if slim else "")+".png"))
