"""Pixel materials and block models for the coastal potions trial."""
import json
from pathlib import Path
from random import Random
from PIL import Image, ImageDraw

assets = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/scarlet"
palette = {"oak":"815537", "trim":"b38a54", "brass":"c4a061", "porcelain":"e8e5db",
           "bottle":"28372f", "wine":"78324a", "paper":"e3ceae", "crystal":"b7d4d6",
           "steel":"829395", "dark":"383c42", "honey":"d28e32", "seed":"bca55a",
           "jelly":"d19aa5", "oil":"80513a", "water":"65909c", "blue":"46d2ee"}
atlas = Image.new("RGB", (64,64))
draw = ImageDraw.Draw(atlas)
uv = {}
rng = Random(693)
for index,(name,hexcolor) in enumerate(palette.items()):
    left,top = index%4*16,index//4*16
    rgb = bytes.fromhex(hexcolor)
    for y in range(16):
        for x in range(16):
            grain = rng.choice((-6,-2,0,0,0,3,6)) + (5 if x%5==1 and name in ("oak","brass","steel") else 0)
            draw.point((left+x,top+y),tuple(max(0,min(255,v+grain)) for v in rgb))
    uv[name] = [left/4,top/4,(left+16)/4,(top+16)/4]
atlas.save(assets/"textures/block/water_trial.png")
variants = {}
def model(name, parts):
    def element(part):
        x,y,z,X,Y,Z,color = part
        return {"from":[x,y,z],"to":[X,Y,Z],"faces":{s:{"uv":uv[color],"texture":"#tile"}
               for s in ("down","up","north","south","west","east")}}
    path = "trial_"+name
    data = {"textures":{"particle":"scarlet:block/water_trial","tile":"scarlet:block/water_trial"},
            "elements":[element(p) for p in parts]}
    (assets/"models/block"/(path+".json")).write_text(json.dumps(data,indent=1)+"\n")
    variants["fixture="+name]={"model":"scarlet:block/"+path}

door=[(0,0,5,16,16,10,"oak"),(0,0,4,1,16,5,"trim"),(15,0,4,16,16,5,"trim")]
model("moon",door+[(2,2,4,14,3,5,"trim"),(2,13,4,14,14,5,"trim"),(2,3,4,3,13,5,"trim"),
                   (13,3,4,14,13,5,"trim"),(12,10,3,14,12,5,"brass")])
model("moon_top",door+[(4,5,4,12,11,5,"brass"),(5,4,4,11,12,5,"brass"),(6,3,4,10,13,5,"brass"),
                       (5,6,3,11,10,4,"paper"),(6,5,3,10,11,4,"paper"),(1,7,3,3,9,5,"brass"),
                       (13,7,3,15,9,5,"brass")])
for leaf in ("moon","moon_top"):
    closed=json.loads((assets/"models/block"/("trial_"+leaf+".json")).read_text())
    for element in closed["elements"]:
        x,y,z=element["from"]
        X,Y,Z=element["to"]
        element["from"]=[(10-Z)*.4,y,x]
        element["to"]=[(10-z)*.4,Y,X]
        element["faces"]={ {"north":"east","east":"south","south":"west","west":"north"}.get(k,k):v
                           for k,v in element["faces"].items()}
    name=leaf+"_open"
    (assets/"models/block"/("trial_"+name+".json")).write_text(json.dumps(closed,indent=1)+"\n")
    variants["fixture="+name]={"model":"scarlet:block/trial_"+name}
model("invitation",[(2,0,3,14,.8,13,"paper"),(3,.8,4,13,1,4.5,"brass"),
                    (4,1,6,12,1.15,6.5,"oak"),(5,1,8,11,1.15,8.5,"oak"),(6,1,10,10,1.15,10.5,"oak")])
wine=[(6,0,8,10,8,12,"bottle"),(6.5,8,8.5,9.5,9.5,11.5,"bottle"),(7,9,9,9,13,11,"bottle"),
      (7,12,9,9,14,11,"wine"),(6,2.4,7.9,10,6.5,8,"paper"),(7,3.4,7.8,9,4.2,7.9,"wine")]
for x,z in [(3,5),(12,5)]:
    wine += [(x-1.5,0,z-1.5,x+1.5,.5,z+1.5,"crystal"),(x-.35,.5,z-.35,x+.35,3.8,z+.35,"crystal"),
             (x-1.3,3.5,z-1.3,x+1.3,4.3,z+1.3,"crystal"),(x-1.7,4.2,z-1.7,x+1.7,5.5,z+1.7,"wine")]
    for a,b,c,d in [(-1.8,-1.8,-1.45,1.8),(1.45,-1.8,1.8,1.8),(-1.8,-1.8,1.8,-1.45),(-1.8,1.45,1.8,1.8)]:
        wine.append((x+a,7.15,z+b,x+c,7.4,z+d,"crystal"))
    for a,b in [(-1.8,-1.8),(1.45,1.45)]:
        wine.append((x+a,5.5,z+b,x+a+.3,7.2,z+b+.3,"crystal"))
model("wine",wine)
for name,color,width,cap in [("honey","honey",5,"brass"),("seed","seed",3.5,"oak"),("jelly","jelly",6,"paper"),
                             ("oil","oil",3,"dark"),("vial","wine",2,"crystal")]:
    l,r=8-width/2,8+width/2
    model(name,[(l,0,l,r,5,r,color),(l+.4,5,l+.4,r-.4,6,r-.4,"crystal"),
                (l,6,l,r,7.3,r,cap),(l,1.5,l-.1,r,3.8,l,"paper")])
for name,fluid in [("sink","water"),("antidote","blue")]:
    model(name,[(0,0,0,16,11,16,"porcelain"),(2,11,2,14,12.5,14,fluid),
                (0,11,0,16,15,2,"porcelain"),(0,11,14,16,15,16,"porcelain"),
                (0,11,2,2,15,14,"porcelain"),(14,11,2,16,15,14,"porcelain"),
                (11,15,14,12.3,21,15.3,"brass"),(11,20,10,12.3,21,15,"brass"),(11,18,10,12.3,20,11,"brass")])
model("oven",[(0,0,0,16,16,16,"steel"),(1,2,-.1,15,11,0,"dark"),(3,4,-.2,13,9,-.1,"bottle"),
              (1,11,-1,15,12,0,"steel"),(2,14,-.4,4,15,0,"dark"),(6,14,-.4,8,15,0,"dark"),(11,14,-.4,14,15,0,"blue")])
rails=[(0,0,0,1,16,16,"steel"),(15,0,0,16,16,16,"steel")]
model("oven_open",rails+[(1,0,0,15,.35,15,"steel"),(2,.35,2,14,.45,12,"dark"),(4,.45,4,12,.55,10,"bottle")])
model("oven_hood",rails+[(1,15,0,15,16,16,"steel"),(3,15.2,-.12,5,15.8,0,"dark"),(10,15.2,-.12,13,15.8,0,"blue")])
(assets/"blockstates/water_trial.json").write_text(json.dumps({"variants":variants},indent=2)+"\n")
