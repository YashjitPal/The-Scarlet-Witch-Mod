"""Pixel art and block models for the protection trial recording studio."""
import json
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw, ImageColor

resources = Path(__file__).resolve().parents[2] / "common/src/main/resources"
assets = resources / "assets/scarlet"
data = resources / "data/scarlet"
directions = ("north", "east", "south", "west")


def write(path, document):
    path.parent.mkdir(exist_ok=True, parents=True)
    path.write_text(json.dumps(document, indent=2) + "\n", encoding="utf-8")


def save(image, location):
    path = assets / "textures" / (location + ".png")
    path.parent.mkdir(exist_ok=True, parents=True)
    image.save(path)


def equipment(name, item_model=None, tall=False):
    write(assets / "items" / (name + ".json"), {"model": {"type": "minecraft:model",
          "model": item_model or "scarlet:block/" + name}})
    entry = {"type": "minecraft:item", "name": "scarlet:" + name}
    if tall:
        entry["condition"] = {"type": "minecraft:match_block", "blocks": "scarlet:" + name, "state": {"half": "lower"}}
    write(data / "loot_table/blocks" / (name + ".json"), {"type": "minecraft:block", "pools": [
          {"rolls": 1, "condition": {"type": "minecraft:survives_explosion"}, "entries": [entry]}]})


def tone(rgb, value):
    return tuple(max(0, min(255, round(c + value))) for c in rgb)


def finish(image, seed, amplitude=5):
    rng = random.Random(seed)
    for y in range(image.height):
        for x in range(image.width):
            pixel = image.getpixel((x, y))
            image.putpixel((x, y), tone(pixel[:3], rng.randint(-amplitude, amplitude)) + pixel[3:])


def moon_door():
    # Vanilla mirrors the same leaf at the second hinge. Draw the whole dial first to keep its centre true.
    name = "moon_dial_door"
    art = Image.new("RGB", (64,64), "#1e383d")
    d = ImageDraw.Draw(art)
    for x in (0,32):
        d.rectangle((x,0,x+31,63),outline="#44352d",width=2)
        d.rectangle((x+2,2,x+29,61),outline="#4e5550")
        d.rectangle((x+3,3,x+28,60),outline="#112a32")
    for r,c in [(29,"#112c32"),(28,"#656152"),(26,"#29464a"),(20,"#112f37"),(18,"#474e45"),(12,"#ae7543"),(11,"#2b2929")]:
        d.ellipse((31-r,31-r,32+r,32+r),outline=c)
    for y in range(64):
        for x in range(64):
            if math.hypot(x-31.5,y-31.5)<10.5:
                lit = (0.8-x/60-y/100)*83 + 10*math.sin((x+y)*.38)
                art.putpixel((x,y),tone((197,57,45),lit))
    for i in range(12):
        a=(i+.5)*math.tau/12
        cx,cy=round(31.5+23*math.cos(a)),round(31.5+23*math.sin(a))
        d.ellipse((cx-3,cy-3,cx+3,cy+3),fill="#b38852",outline="#1a2429")
        phase=(1-math.sin(a))/2
        for y in range(-2,3):
            for x in range(-2,3):
                if x*x+y*y <= 6:
                    art.putpixel((cx+x,cy+y),tone((255,215,150) if x+2 < phase*5+.3 else (165,52,39),-y*5))
    for x in (27,35):
        d.line((x,42,x,47),fill="#c09a67",width=2)
        d.point((x,42),fill="#ffe8ae")
    finish(art,12,5)
    for label,y in (("top",0),("bottom",32)):
        save(art.crop((0,y,32,y+32)), "block/moon_dial_" + label)
    save(art.resize((32,32),Image.Resampling.NEAREST), "item/" + name)
    write(assets/"models/item/moon_dial_door.json",{"parent":"minecraft:item/generated","textures":{"layer0":"scarlet:item/"+name}})
    states={}
    for direction,angle in zip(("east","south","west","north"),(0,90,180,270)):
        for half,part in (("lower","bottom"),("upper","top")):
            for hinge in ("left","right"):
                for opened in (False,True):
                    suffix = part+"_"+hinge+("_open" if opened else "")
                    model = name+"_"+suffix
                    if direction=="east":
                        write(assets/"models/block"/(model+".json"),{"parent":"minecraft:block/door_"+suffix,
                              "textures":{"top":"scarlet:block/moon_dial_top","bottom":"scarlet:block/moon_dial_bottom"}})
                    rotation=(angle+(90 if hinge=="left" else -90)*opened)%360
                    key=f"facing={direction},half={half},hinge={hinge},open={str(opened).lower()}"
                    states[key]={"model":"scarlet:block/"+model,"y":rotation}
    write(assets/"blockstates"/(name+".json"),{"variants":states})
    equipment(name,"scarlet:item/"+name,tall=True)


def box(bounds, material, emission=0):
    faces={side:{"texture":"#"+material} for side in (*directions,"up","down")}
    element={"from":bounds[:3],"to":bounds[3:],"faces":faces}
    if emission:
        element["light_emission"]=emission
    return element


def furnishing(name, textures, pieces):
    model={"parent":"minecraft:block/block","textures":textures | {"particle":next(iter(textures.values()))},"elements":pieces}
    write(assets/"models/block"/(name+".json"),model)
    write(assets/"blockstates"/(name+".json"),{"variants":{"facing="+face:{"model":"scarlet:block/"+name,"y":i*90}
          for i,face in enumerate(directions)}})
    equipment(name)


def glass():
    for name in ("ribbon_glass","jewel_glass"):
        ribbon=name=="ribbon_glass"
        height=96 if ribbon else 32
        im=Image.new("RGBA",(32,height))
        for y in range(height):
            for x in range(32):
                if name=="ribbon_glass":
                    wave=14+13.5*math.sin(math.tau*(y+.5)/96-.8)
                    dx=x-wave
                    if abs(dx)<3: color=(181,45,42,244)
                    elif abs(dx)<4.3: color=(95,44,39,255)
                    elif abs(dx+7)<1 or abs(dx-9)<1: color=(219,153,76,245)
                    elif dx<0: color=(255,197,103,222)
                    else: color=(255,224,151,201)
                else:
                    radius=math.hypot(x-15.5,y-15.5)
                    edge=abs(x-15.5)+abs(y-15.5)
                    if radius<5: color=(245,129,53,236)
                    elif radius<8: color=(146,50,49,240)
                    elif radius<9.5 or abs(edge-22)<1.1: color=(98,66,48,245)
                    elif edge<22: color=(245,194,119,164)
                    elif edge<24: color=(197,143,71,235)
                    else: color=((64,130,120,190) if (x<16)==(y<16) else (148,79,107,196))
                shimmer=3*math.sin(x*1.4+y*.18)+4*math.cos(y*.7-x*.48)
                im.putpixel((x,y),tone(color[:3],shimmer)+color[3:])
        d=ImageDraw.Draw(im)
        if ribbon:
            for x,y in [(5,9),(7,14),(4,17),(17,28),(15,33),(6,65),(24,77),(23,82),(26,80)]:
                d.ellipse((x-1,y-1,x+1,y+1),fill=(139,57,49,250))
        else:
            d.arc((9,9,22,22),200,260,fill=(255,210,127,235),width=2)
        pieces=[box([0,0,7,16,16,9],"glass",10 if ribbon else 5)]
        for side in ("north","south"):
            pieces[0]["faces"][side]["uv"]=[0,0,16,16]
        pieces[0]["faces"]["south"]["uv"]=[16,0,0,16]
        rails=[[0,0,6.5,.5,16,9.5],[15.5,0,6.5,16,16,9.5]]
        if not ribbon:
            rails.extend([[.5,0,6.5,15.5,.5,9.5],[.5,15.5,6.5,15.5,16,9.5]])
        for dims in rails:
            pieces.append(box(dims,"brass"))
        textures={"brass":"scarlet:block/decor/brass","glass":{"sprite":"scarlet:block/"+name,"force_translucent":True}}
        if ribbon:
            states={}
            for section in range(3):
                top=(2-section)*32
                tile=name if section==0 else name+"_"+str(section)
                save(im.crop((0,top,32,top+32)),"block/"+tile)
                write(assets/"models/block"/(tile+".json"),{"parent":"minecraft:block/block","textures":textures |
                      {"particle":"scarlet:block/"+tile,"glass":{"sprite":"scarlet:block/"+tile,"force_translucent":True}},"elements":pieces})
                for i,face in enumerate(directions):
                    states[f"facing={face},section={section}"]={"model":"scarlet:block/"+tile,"y":90*i}
            write(assets/"blockstates"/(name+".json"),{"variants":states})
            equipment(name)
        else:
            save(im,"block/"+name)
            furnishing(name,textures,pieces)


def furniture():
    material=lambda name: "scarlet:block/decor/"+name
    globe=Image.new("RGB",(16,16))
    for y in range(16):
        for x in range(16):
            v=1-min(1,math.hypot((x-6)/14,(y-5)/14))
            globe.putpixel((x,y),(255,round(173+74*v),round(103+108*v)))
    save(globe,"block/opal_globe")
    lamp=[box(b,"brass") for b in ([6.5,15,6.5,9.5,16,9.5],[7.5,7,7.5,8.5,15,8.5],
          [3.5,11,7.5,13,12,8.5],[3,10,5,4,12,8],[12,8,8,13,12,11],[7.5,7,3.5,8.5,8,8])]
    # Each opal shade has stepped corners on all three axes and a small brass socket.
    for cx,cy,cz in [(3.5,7.8,5.5),(12.5,6,11),(8,3.7,3.5)]:
        lamp.append(box([cx-1,cy+2,cz-1,cx+1,cy+3.4,cz+1],"brass"))
        for w,h,depth in [(2.8,1.65,1.65),(1.65,2.8,1.65),(1.65,1.65,2.8),(2.25,2.25,2.25)]:
            lamp.append(box([cx-w,cy-h,cz-depth,cx+w,cy+h,cz+depth],"globe",13))
    furnishing("globe_pendant",{"brass":material("brass"),"globe":"scarlet:block/opal_globe"},lamp)
    parts=[]
    for x in (2,12):
        for z in (3,12):
            parts.extend([box([x,0,z,x+1.7,1,z+1.7],"brass"),box([x,1,z,x+1.7,4,z+1.7],"wood")])
    for dims,mat in [([.8,3,1,15.2,4.5,15],"wood"),([1,4,2,15,5,14],"welt"),([1,5,1.5,15,7,13.5],"velvet"),
                     ([1,7,11.8,15,12.5,15],"velvet"),([2,12.5,12.3,14,13.5,15],"welt"),
                     ([0,5,3,2.5,9,13],"velvet"),([13.5,5,3,16,9,13],"velvet")]:
        parts.append(box(dims,mat))
    for x in (4,8,12):
        parts.append(box([x,9.5,11.6,x+.5,10,11.9],"welt"))
    furnishing("studio_lounge_chair",{"wood":material("walnut"),"velvet":material("fabric_red"),"welt":material("corduroy_rust"),"brass":material("brass")},parts)
    table=[box(bounds,mat) for bounds,mat in [
        ([4,0,5,12,1,11],"wood"),([6.5,1,6.5,9.5,5.5,9.5],"brass"),([2,5.5,2,14,6.5,14],"wood"),
        ([1,5.5,3,15,6.5,13],"wood"),([2,6.5,2.5,14,7,13.5],"brass"),([1.5,6.5,3.5,14.5,7,12.5],"brass"),
        ([2,7,3,14,7.4,13],"top"),([1.7,7,4,14.3,7.4,12],"top")]]
    furnishing("studio_cocktail_table",{"wood":material("walnut"),"brass":material("brass"),"top":material("teak")},table)


def fieldstone():
    # Wrapped Voronoi cells give the stonework continuous bedding and irregular mortared joints.
    rng=random.Random(74)
    palette=["#ad8470","#957159","#b89979","#c09a79","#a58366","#b18b6a","#a47666"]
    variants=[]
    for v in range(3):
        im=Image.new("RGB",(32,32))
        seeds=[((col*11+5+row*4+rng.randint(-3,3))%32,(row*8+4+rng.randint(-2,2))%32,
                ImageColor.getrgb(rng.choice(palette))) for row in range(4) for col in range(3)]
        def cell(x,y):
            return min(range(len(seeds)),key=lambda i:sum((((a-b+16)%32)-16)**2*w for a,b,w in
                       ((x,seeds[i][0],.7),(y,seeds[i][1],1.2))))
        for y in range(32):
            for x in range(32):
                i=cell(x,y)
                c=seeds[i][2]
                if cell(x,y+1)!=i or cell(x+1,y)!=i: c=(86,66,58)
                elif cell(x,y-1)!=i or cell(x-1,y)!=i: c=tone(c,17)
                else: c=tone(c,5*math.sin(.6*x+.7*y)+5*math.cos(.35*y-.45*x))
                im.putpixel((x,y),tone(c,rng.randint(-5,5)))
        name="studio_fieldstone"+str(v)
        save(im,"block/"+name)
        write(assets/"models/block"/(name+".json"),{"parent":"minecraft:block/cube_all","textures":{"all":"scarlet:block/"+name}})
        variants.append({"model":"scarlet:block/"+name})
    write(assets/"blockstates/studio_fieldstone.json",{"variants":{"":variants}})
    equipment("studio_fieldstone","scarlet:block/studio_fieldstone0")


def gallery():
    works=("the_summons","the_singer","the_binding","the_watchfire")
    for n,name in enumerate(works):
        rng=random.Random(189+n)
        im=Image.new("RGB",(64,96))
        d=ImageDraw.Draw(im)
        # Broken brush marks in a warm ground, with a different source of light in each panel.
        for y in range(96):
            for x in range(64):
                light=1-min(1,math.hypot((x-(17+10*n))/48,(y-31)/65))
                base=(91+94*light,37+66*light,47+28*light)
                im.putpixel((x,y),tone(base,6*math.sin(.13*x+y*.09)+3*math.sin(y*.22-x*.3)))
        for _ in range(440):
            x,y=rng.randrange(64),rng.randrange(96)
            d.line((x,y,x+rng.choice((-2,-1,1,3)),y+rng.randrange(2,7)),fill=tone(im.getpixel((x,y)),rng.randint(-11,13)))
        def poly(color,*pts):
            d.polygon(pts,fill=color)
        night="#33252f"; wine="#743637"; rust="#aa513e"; gold="#dfa364"; ochre="#be7949"; ivory="#f5c48c"
        # A thin gilded arch, a dark horizon and tall sprays at the foot of each canvas.
        d.arc((5,7,58,84),183,357,fill=ochre,width=1)
        poly("#704046",(1,71),(14,54),(24,65),(43,53),(62,63),(63,94),(1,94))
        if n==0:  # A robed attendant raises a shallow brazier into a column of curling smoke.
            for r in range(3):
                path=[(int(33+math.sin(y*.17+r*.7)*(3+y*.09)+r*2),42-y) for y in range(35)]
                d.line(path,fill=[ochre,gold,"#a65846"][r],width=1)
            d.ellipse((9,30,34,56),outline=gold,width=2)
            poly(night,(13,50),(13,39),(18,34),(23,34),(27,39),(25,51),(29,60),(28,69),(33,85),(6,85),(12,66))
            poly(ochre,(19,38),(23,39),(24,42),(27,44),(24,45),(23,49),(19,47))
            poly(wine,(15,50),(20,49),(24,56),(29,64),(34,82),(12,84),(18,69))
            poly(rust,(14,52),(19,50),(22,60),(37,47),(40,48),(23,67),(18,64))
            d.line([(18,52),(22,61),(37,48)],fill=gold,width=2)
            poly(gold,(32,44),(49,44),(46,48),(39,51),(35,48))
            d.line((40,49,40,54,45,54),fill=ivory)
        elif n==1:  # A singer in profile inside the flare of a setting sun.
            d.ellipse((17,13,49,45),fill="#da9458",outline=ivory)
            poly(night,(13,83),(17,63),(15,54),(21,41),(19,35),(20,27),(25,23),(32,22),(37,26),(36,33),
                 (39,36),(35,38),(33,43),(35,46),(39,49),(46,44),(49,42),(50,44),(41,55),(34,56),(32,62),(46,83))
            poly("#cb8758",(28,27),(33,27),(34,31),(38,35),(34,36),(33,40),(29,39),(26,35))
            d.line((33,31,35,32), fill=night)
            poly(wine,(25,42),(30,44),(29,53),(33,64),(42,81),(17,82),(23,63),(20,54))
            poly(rust,(22,51),(25,45),(29,47),(28,53),(38,61),(48,57),(47,61),(38,66))
            d.line([(24,46),(27,55),(38,62),(47,59)],fill=gold)
            d.line((47,40,50,78),fill=night,width=2)
            d.ellipse((43,38,49,42),fill=ochre,outline=night)
            for dx in (1,5,10): d.line((23+dx,62,16+2*dx,81),fill="#ae6149")
        elif n==2:  # Two figures face each other across a knotted golden thread.
            d.ellipse((11,15,50,54),outline=gold,width=2)
            d.ellipse((15,19,46,50),outline=ochre)
            for flip in (False,True):
                def points(coords):
                    return [(63-x if flip else x,y+(3 if flip else 0)) for x,y in coords]
                d.polygon(points([(4,84),(13,60),(12,53),(15,45),(14,39),(16,34),(21,32),(25,35),(24,40),(27,43),
                                  (24,45),(23,50),(26,54),(30,52),(34,47),(36,49),(29,59),(24,61),(26,77),(28,84)]),
                          fill=wine if flip else night)
                d.polygon(points([(19,36),(23,37),(23,40),(26,43),(22,44),(21,47),(19,44)]),fill=gold)
                d.line(points([(19,50),(17,57),(20,63),(11,81)]),fill=rust,width=2)
                d.line(points([(24,54),(29,56),(34,50)]),fill=ochre,width=2)
            d.arc((22,42,38,56),20,315,fill=ivory)
            d.arc((29,46,42,58),160,452,fill=gold)
        else:  # A kneeling watcher shelters a flame against a dark ridge.
            d.arc((10,9,48,48),50,282,fill=gold,width=2)
            poly(night,(6,71),(12,62),(17,60),(17,52),(20,47),(26,46),(31,50),(32,54),(29,58),
                 (31,62),(38,65),(41,63),(44,65),(38,70),(30,69),(26,67),(25,74),(35,79),(35,83),(10,83),(7,80))
            poly(ochre,(23,50),(28,50),(28,54),(32,55),(28,57),(24,56))
            poly(wine,(18,59),(23,57),(27,60),(24,67),(22,73),(30,79),(14,79))
            d.line([(18,60),(21,62),(19,72),(13,78)],fill=gold,width=2)
            poly(rust,(35,79),(39,70),(36,57),(41,61),(43,50),(47,43),(46,57),(51,52),(50,64),(54,61),(50,74),(44,80))
            poly(gold,(41,76),(40,70),(43,72),(45,57),(46,66),(49,62),(47,72))
            d.line((37,80,51,76),fill=night,width=3)
        for _ in range(52):
            x=rng.randrange(5,60); y=rng.randrange(77,91)
            d.line((x,y,x+rng.choice((-3,1,2)),y-rng.randrange(1,6)),fill=rng.choice((wine,"#59323a",ochre)))
        for inset,color in enumerate(("#30222a","#845338","#bf8653","#513234","#251c25")):
            d.rectangle((inset,inset,63-inset,95-inset),outline=color)
        finish(im,39+n,5)
        save(im,"painting/"+name)
        write(data/"painting_variant"/(name+".json"),{"asset_id":"scarlet:"+name,"width":2,"height":3,
              "title":{"translate":"painting.scarlet."+name+".title","color":"yellow"}})
    write(resources/"data/minecraft/tags/painting_variant/placeable.json",{"values":["scarlet:"+k for k in works]})


if __name__=="__main__":
    moon_door()
    glass()
    furniture()
    fieldstone()
    gallery()
