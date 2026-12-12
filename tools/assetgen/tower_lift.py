"""Pixel surfaces for the tower lift's joinery, etched brass and opal glass."""
from pathlib import Path
from random import Random
from PIL import Image, ImageDraw


atlas = Image.new("RGB", (256, 256), "#392f30")
ink, bronze, gold, glint = "#302627", "#875d48", "#c69b62", "#ecd19a"
teal, jade, ivory = "#153e40", "#47726a", "#e3d8ae"
rng = Random(618)


def walnut(size):
    image = Image.new("RGB", size, "#633d34")
    draw = ImageDraw.Draw(image)
    for x in range(size[0]):
        y = 0
        while y < size[1]:
            end = y + rng.randint(4, 23)
            draw.line((x,y,x,end), fill=rng.choice(("#784b3d","#704537","#694032","#6d4439")))
            y = end + 1
    return image


def edge(draw, area, colors):
    x, y, r, b = area
    for color in colors:
        draw.rectangle((x, y, r, b), outline=color)
        x, y, r, b = x+1, y+1, r-1, b-1


back = walnut((128,80))
d = ImageDraw.Draw(back)
edge(d, (0,0,127,79), [ink, bronze, ink])
for x in (5, 21, 89, 105):
    edge(d, (x,5,x+16,73), [ink,bronze])
    d.line((x+3,69,x+3,22,x+12,13,x+12,8), fill=gold)
for sign in (-1,1):
    for i in range(3):
        d.line([(64+sign*7,18+i*2),(64+sign*(17+i*2),8),(64+sign*35,8),(64+sign*40,3)], fill=gold)
    for i in range(4):
        d.line([(64+sign*(4+i*3),76),(64+sign*(4+i*3),70),(64+sign*(18+i*3),56)], fill=bronze)
atlas.paste(back,(0,0))

panel = walnut((36,56))
d = ImageDraw.Draw(panel)
edge(d,(0,0,35,55),[bronze,ink,gold,ink])
d.rectangle((6,5,29,50),fill=teal,outline=bronze)
for x in range(8,29,4):
    d.line((x,7,x,48),fill="#254b49")
for r,c in [(13,gold),(10,bronze),(5,jade)]:
    d.line([(18,28-r),(18+r//2,28),(18,28+r),(18-r//2,28),(18,28-r)],fill=c)
atlas.paste(panel,(128,0))

door = walnut((40,76))
d = ImageDraw.Draw(door)
edge(d,(0,0,39,75),[ink,bronze,gold,bronze])
d.rectangle((6,7,33,46),fill="#223f41",outline=gold)
for x in range(8,33,3):
    d.line((x,9,x,44),fill=jade)
for y in range(18,42,9):
    d.line((7,y+2,19,y-10,32,y+3),fill="#a9c1a9")
edge(d,(6,50,33,69),[ink,bronze])
d.line((8,66,20,54,31,66),fill=gold)
atlas.paste(door,(164,0))

rug = Image.new("RGB",(96,112),teal)
d = ImageDraw.Draw(rug)
for y in range(0,112,4):
    for x in range(y%8,96,8): d.point((x,y),fill=jade)
edge(d,(0,0,95,111),[ink,bronze,gold,teal,teal,bronze])
for sign in (-1,1):
    for i in range(3):
        a=8+i*4
        d.line([(a,56+sign*39),(a,56+sign*(32-i*4)),(18+i*4,56+sign*(22-i*4))],fill=gold)
        d.line([(95-a,56+sign*39),(95-a,56+sign*(32-i*4)),(77-i*4,56+sign*(22-i*4))],fill=gold)
for r,c in [(23,bronze),(20,gold),(15,jade),(6,gold)]:
    d.line([(48,56-r),(48+r,56),(48,56+r),(48-r,56),(48,56-r)],fill=c)
atlas.paste(rug,(0,82))

lamp = Image.new("RGB",(64,80),ivory)
d = ImageDraw.Draw(lamp)
edge(d,(0,0,63,79),[bronze,gold,"#f5ecce"])
for x in (5,31,58): d.line((x,3,x,76),fill=gold)
for y in (12,66):
    d.line((4,y,15,y,21,y+(5 if y==12 else -5),42,y+(5 if y==12 else -5),48,y,59,y),fill=bronze)
atlas.paste(lamp,(98,82))

def fixture(size,fill):
    im=Image.new("RGB",size,fill)
    d=ImageDraw.Draw(im)
    w,h=size
    edge(d,(0,0,w-1,h-1),[ink,gold,bronze])
    return im

plate=fixture((100,22),"#304847")
d=ImageDraw.Draw(plate)
for x in (5,94):
    for y in (5,16): d.line((x-1,y+1,x+1,y-1),fill=gold)
atlas.paste(plate,(0,196))
display=fixture((64,18),"#192f32")
d=ImageDraw.Draw(display)
for x in (6,51):
    for y in (5,8,11): d.line((x,y,x+6,y),fill=jade)
atlas.paste(display,(102,196))
for i,palette in enumerate((("#8c7965","#c5b297"),("#c19c59","#f4dfa3"))):
    button=Image.new("RGB",(18,16),palette[1])
    edge(ImageDraw.Draw(button),(0,0,17,15),[ink,palette[0],palette[1]])
    atlas.paste(button,(170+20*i,196))

dest=Path(__file__).resolve().parents[2]/"common/src/main/resources/assets/scarlet/textures/entity/tower_lift.png"
atlas.save(dest)
