"""Original block-scale instruments and animated vinyl for the fire trial."""
import json
import math
from pathlib import Path
from PIL import Image, ImageDraw

root = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/scarlet"
def write(path, data):
    (root / path).write_text(json.dumps(data, indent=1) + "\n")

palette = {"wood":"stripped_dark_oak_log", "black":"black_concrete", "ivory":"quartz_block_top",
           "metal":"polished_andesite", "gold":"gold_block", "wine":"red_terracotta", "amber":"yellow_terracotta"}
textures = {k:"minecraft:block/"+v for k,v in palette.items()}
textures["vinyl"]="scarlet:block/studio_vinyl"
textures["particle"]=textures["wood"]
shapes = {}
def model(name, pieces):
    elements=[]
    for x,y,z,X,Y,Z,material in pieces:
        faces={direction:{"texture":"#"+material} for direction in ["up","down","north","south","west","east"]}
        if material=="vinyl": faces["up"]["uv"]=[0,0,16,16]
        elements.append({"from":[x,y,z],"to":[X,Y,Z],"faces":faces})
    write("models/block/studio_"+name+".json",{"textures":textures,"elements":elements})
    shapes["part="+name]={"model":"scarlet:block/studio_"+name}

frames=Image.new("RGB",(32,256))
for frame in range(8):
    tile=Image.new("RGB",(32,32),"#583923")
    ink=ImageDraw.Draw(tile)
    for r in range(15,2,-1):
        c=("#26232c","#16151b","#323037")[r%3]
        ink.ellipse((16-r,16-r,16+r,16+r),fill=c)
    ink.ellipse((11,11,21,21),fill="#bb422c")
    angle=frame*-math.pi/4
    for radius in (8,10,13):
        ink.arc((16-radius,16-radius,16+radius,16+radius),frame*-45,frame*-45+35,fill="#635561")
    ink.point((16+round(3*math.cos(angle)),16+round(3*math.sin(angle))),fill="#f4ca79")
    ink.point((16,16),fill="#e5d8b8")
    frames.paste(tile,(0,32*frame))
frames.save(root/"textures/block/studio_vinyl.png")
write("textures/block/studio_vinyl.png.mcmeta",{"animation":{"frametime":2}})
model("record",[(0,0,0,16,3,16,"wood"),(1,3,1,14,3.7,14,"vinyl"),(13,3,12,15,5,14,"metal"),
                (13,4.6,5,14,5.3,13,"metal"),(11,4,4,14,5,6,"ivory"),(2,3,14,5,4,15,"amber")])
model("chalk",[(2,0,2,14,.35,3,"ivory"),(2,0,13,14,.35,14,"ivory"),(2,0,3,3,.35,13,"ivory"),
               (13,0,3,14,.35,13,"ivory"),(6,0,6,8,1,12,"ivory"),(9,0,6,12,1,7,"amber")])
drums=[(1,1,3,11,10,13,"wine"),(.8,2,4,1.2,9,12,"ivory"),(1,0,3,2,2,4,"metal"),(10,0,12,11,2,13,"metal")]
for x,z in [(6,0),(8,7),(12,11)]:
    drums.extend([(x,8,z,x+4,11,z+4,"wine"),(x,11,z,x+4,11.6,z+4,"ivory")])
for x,z in [(2,2),(13,6)]:
    drums.extend([(x,0,z,x+.5,14,z+.5,"metal"),(x-2,14,z-2,x+2.5,14.6,z+2.5,"gold")])
model("drums",drums)
model("bass",[(3,0,3,13,1,10,"black"),(5,1,4,11,3,8,"metal"),(4,3,4,12,8,8,"wine"),
              (5,8,4,10,11,8,"wine"),(9,8,4,11,12,8,"wine"),(7,8,4.4,8.8,20,6.4,"wood"),
              (6.8,19,4.2,9.5,22,6.6,"amber"),(6.8,4,3.8,9,6,4.1,"ivory"),
              (7.2,5,3.7,7.55,20,4.5,"metal"),(8.1,5,3.7,8.45,20,4.5,"metal")])
piano=[(0,8,0,16,11,12,"black"),(2,8,12,16,11,16,"black"),(6,8,16,16,11,19,"black"),
       (1,0,2,3,8,4,"wood"),(13,0,2,15,8,4,"wood"),(11,0,14,13,8,16,"wood"),
       (1,11,6,15,11.5,12,"gold"),(0,14,6,16,15,13,"black"),(5,14,13,16,15,18,"black"),
       (13,11,8,14,14,9,"gold")]
for key in range(12):
    left=.5+key*1.25
    piano.append((left,10.8,0,left+1.15,11.5,4,"ivory"))
    if key%7 in (0,1,3,4,5): piano.append((left+.85,11.5,1.8,left+1.44,12,4,"black"))
model("piano",piano)
shapes["part=piano,open=false"]=shapes.pop("part=piano")
# A narrow violet rim leaves the shaft behind the keys visible.
open_piano=[p for p in piano if p[1]<8 or p[2]<4 and p[1]>=10]
open_piano.extend([(0,8,0,16,11,3,"black"),(0,5,3,1,11,15,"black"),
                   (14,5,3,16,24,14,"black"),(14,6,14,16,19,17,"black"),
                   (13.8,10,4,14.1,23,5,"gold"),(1,5,3,2,5.5,14,"violet")])
textures["violet"]="minecraft:block/budding_amethyst"
model("piano_open",open_piano)
shapes["part=piano,open=true"]=shapes.pop("part=piano_open")
del textures["violet"]
moon=[(1,0,0,16,16,16,"wood")]
for y,lo,hi in [(2,7,10),(3,5,11),(4,7,12),(5,8,13),(6,9,14),(7,9,14),(8,9,14),(9,8,13),(10,7,12),(11,5,11),(12,7,10)]:
    moon.append((.6,y,lo,1.1,y+1,hi,"gold"))
model("moon",moon)
write("blockstates/protection_studio.json",{"variants":shapes})
