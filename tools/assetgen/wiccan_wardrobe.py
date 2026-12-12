"""Billy's everyday wardrobe, drawn on the same 2x player UV grid as his original suit."""
import math
from PIL import Image, ImageDraw, ImageOps
from vision import cube, ramp, save, surface

DIR = "entity/costume/wiccan/"
DENIM = ramp("182329 253039 35424c 485561 626f79 899395")
KNIT = ramp("151925 252a3a 394151 505b6a 78808a a0a7aa")
BLUE = ramp("172c43 24415f 315a7b 4c7793 7196a6 abc7cb")
INK = ramp("161b28 232638 343a50 4a5169 666d82 8b99a8")
SILVER = ramp("3b4658 5e7386 8598a4 acb9bd d3d7cd f1efe2")
WINE = ramp("3b1e34 60253c 853047 a23b4d c35663 ea8080")
NIGHT = ramp("11172a 1d2541 2e375b 424b73 687093 9ea4bc")
TEAL = ramp("193042 295067 36697b 528799 82b1b9 c2ded6")
BRASS = ramp("4d3840 705044 9e7354 c39c6b e5c58d fae9b7")


def stripe(im, face):
    d = ImageDraw.Draw(im)
    w,h = im.size
    for y in range(h):
        band = (y + 2) % 10
        p = BLUE if band < 5 else KNIT
        tone = 3 if face in ("front", "top") else 2
        if band in (0,5): tone -= 1
        d.line((0,y,w-1,y),fill=p[tone])
        for x in range((y//2)%3,w,4):
            d.point((x,y),fill=p[tone+1])


def stars(im, face, offset):
    w,h = im.size
    d = ImageDraw.Draw(im)
    # Fixed islands of stitchwork, with clean dark cloth around them.
    for x,y in [(2,3),(5,7),(3,13),(11,9),(13,4),(8,18),(14,21)]:
        x = (x + offset) % w
        if y >= h: continue
        d.point((x,y), fill=SILVER[3])
    if face in ("front","back") and w >= 12:
        d.line([(2,4),(5,8),(9,6),(12,11)], fill=TEAL[2])
        for x,y in [(2,4),(5,8),(9,6),(12,11)]:
            d.point((x,y), fill=BRASS[4])
        d.line((8,6,10,6),fill=SILVER[4])
        d.line((9,5,9,7),fill=SILVER[4])


def torso(im, face, form):
    w,h = im.size
    d = ImageDraw.Draw(im)
    front = face == "front"
    if form == "road":
        stripe(im,face)
        if face in ("bottom","top"): return
        d.rectangle((0,20,w-1,23), fill=KNIT[1])
        for x in range(1,w,3): d.line((x,20,x,23), fill=KNIT[2])
        if front:
            d.polygon([(3,0),(12,0),(9,3),(7,4),(5,2)], fill=KNIT[0])
            d.line([(4,1),(7,5),(9,6),(12,1)], fill=SILVER[3])
            for x,y in ((2,7),(10,16),(4,18)):
                d.line((x,y,x+3,y-1), fill=KNIT[0],width=2)
                d.line((x,y-1,x+1,y-1),fill=BLUE[4])
        return
    p = INK if form=="asgardian" else NIGHT
    surface(im,face,p)
    if face in ("bottom","top"): return
    if form=="asgardian":
        # Red shoulder wrap over a graphite cuirass, with steel ribs and a hammered belt.
        d.polygon([(0,0),(w-1,0),(w-1,4),(w//2,6),(0,4)],fill=WINE[3])
        d.line([(0,4),(w//2,6),(w-1,4)],fill=WINE[1])
        if front or face=="back":
            for side in (0,1):
                half = Image.new("RGBA",(8,24))
                g = ImageDraw.Draw(half)
                for y in (8,12,16):
                    g.line([(0,y-1),(2,y),(4,y),(5,y+1)],fill=SILVER[1],width=2)
                    g.line([(0,y-2),(2,y-1),(4,y-1)],fill=SILVER[3])
                im.alpha_composite(ImageOps.mirror(half) if side else half,(8*side,0))
        d.rectangle((0,19,w-1,22),fill=INK[0])
        d.line((0,19,w-1,19),fill=SILVER[2])
        if front:
            d.rectangle((6,19,9,22),outline=SILVER[4])
            d.point((8,20),fill=BLUE[4])
    else:
        stars(im,face,1 if front else 3)
        if front or face=="back":
            # Cerulean folded lapels frame a gold eclipse, below the silver crown.
            d.line([(0,1),(3,3),(5,9),(8,14),(11,9),(13,3),(15,1)],fill=TEAL[2],width=3)
            d.line([(0,1),(3,4),(5,10),(8,15),(11,10),(13,4),(15,1)],fill=TEAL[4])
            d.polygon([(7,1),(10,3),(8,7),(5,4)],fill=BRASS[3])
            d.polygon([(7,2),(9,3),(8,5),(6,4)],fill=NIGHT[1])
        d.polygon([(0,17),(w-1,15),(w-1,19),(0,22)],fill=WINE[3])
        d.line((0,21,w-1,18),fill=WINE[4])


def arm(im,face,form):
    w,h = im.size
    d = ImageDraw.Draw(im)
    if form=="road":
        stripe(im,face)
        if face=="top": return
        if face=="bottom":
            d.rectangle((0,0,w-1,h-1),fill=(0,0,0,0))
            return
        d.rectangle((0,18,w-1,21),fill=KNIT[1])
        for x in range(0,w,3): d.line((x,18,x,20),fill=KNIT[3])
        d.rectangle((0,22,w-1,23),fill=(0,0,0,0))
        return
    surface(im,face,INK if form=="asgardian" else NIGHT)
    if face in ("top","bottom"): return
    if form=="asgardian":
        for y in range(1,12,3):
            for x in range((y%2)*2-2,w,4):
                d.line([(x,y),(x+1,y+1),(x+2,y)],fill=SILVER[2])
                d.point((x,y),fill=SILVER[4])
        d.rectangle((0,13,w-1,20),fill=SILVER[2])
        for y in (13,16,19): d.line([(0,y),(w//2,y+1),(w-1,y)],fill=SILVER[4])
        d.rectangle((0,21,w-1,23),fill=INK[1])
    else:
        stars(im,face,2)
        d.polygon([(0,12),(w//2,15),(w-1,12),(w-1,22),(0,22)],fill=TEAL[2])
        for y in (13,17,20): d.line([(0,y),(w//2,y+2),(w-1,y)],fill=BRASS[3] if y==17 else TEAL[4])


def leg(im,face,form):
    w,h = im.size
    p = DENIM if form=="road" else INK if form=="asgardian" else NIGHT
    surface(im,face,p)
    if face in ("bottom","top"): return
    d = ImageDraw.Draw(im)
    if form=="road":
        d.line((w-2,2,w-2,16),fill=DENIM[1])
        if face=="front":
            d.line([(0,2),(2,4),(4,4)],fill=DENIM[4])
            for y in (9,11): d.line((1,y,w-2,y-1),fill=DENIM[4])
        if face=="back":
            d.line([(1,2),(w-2,2),(w-2,6),(w//2,7),(1,6),(1,2)],fill=DENIM[2])
        d.rectangle((0,16,w-1,22),fill=KNIT[1])
        for y in (17,19): d.line((2,y,w-2,y+1),fill=KNIT[4])
        d.line((0,22,w-1,22),fill=SILVER[2])
    elif form=="asgardian":
        d.polygon([(0,11),(w//2,8),(w-1,11),(w-1,22),(0,22)],fill=BLUE[2])
        for y in (10,15,19): d.line([(0,y+2),(w//2,y),(w-1,y+2)],fill=SILVER[3])
        d.line((w//2,12,w//2,20),fill=BLUE[4])
    else:
        stars(im,face,4)
        d.polygon([(0,14),(w-1,10),(w-1,22),(0,22)],fill=TEAL[1])
        d.line((0,14,w-1,10),fill=BRASS[4])
        d.line((1,18,w-2,15),fill=TEAL[3])
    d.line((0,23,w-1,23),fill=p[0])


def skin(form, slim):
    atlas = Image.new("RGBA",(128,128))
    cube(atlas,(16,16),(8,12,4),lambda im,f: torso(im,f,form))
    for uv in ((32,48),(40,16)):
        cube(atlas,uv,(3 if slim else 4,12,4),lambda im,f: arm(im,f,form))
    for uv in ((0,16),(16,48)):
        cube(atlas,uv,(4,12,4),lambda im,f: leg(im,f,form))
    save(atlas,DIR+form+("_slim" if slim else "")+".png")


def cloak(form):
    atlas = Image.new("RGBA",(128,128))
    for lining,x0 in ((False,2),(True,24)):
        im = Image.new("RGBA",(20,44))
        d = ImageDraw.Draw(im)
        p = (INK if lining else WINE) if form=="asgardian" else (NIGHT if lining else TEAL)
        for y in range(44):
            for x in range(20):
                band = (x + round(math.sin(y/12))) % 9
                d.point((x,y),fill=p[(2,2,3,3,4,3,3,2,2)[band]])
        if form=="asgardian":
            for y in (4,35):
                for x in range(-3,20,6):
                    d.line([(x,y+2),(x+3,y),(x+6,y+2),(x+3,y+4),(x,y+2)],fill=SILVER[3])
            d.line((1,0,1,42),fill=WINE[5] if not lining else SILVER[2])
            d.line((18,0,18,42),fill=WINE[5] if not lining else SILVER[2])
        else:
            # A mapped constellation on the lining; the same stars embroidered into a broad arc outside.
            points = [(3,8),(7,12),(13,10),(16,18),(10,23),(6,30),(12,35)]
            d.line(points, fill=TEAL[3] if lining else TEAL[1])
            for i,(x,y) in enumerate(points):
                d.point((x,y),fill=BRASS[5])
                if i%3==0:
                    d.line((x-1,y,x+1,y),fill=BRASS[4])
                    d.line((x,y-1,x,y+1),fill=SILVER[4])
            for x,y in [(5,5),(14,3),(3,19),(14,30),(8,40),(16,39)]: d.point((x,y),fill=SILVER[3])
            d.line([(0,36),(9,41),(19,36)],fill=BRASS[3])
        atlas.paste(im,(x0,2))
    save(atlas,DIR+form+"_cape.png")


def details():
    atlas = Image.new("RGBA",(128,128))
    mask = Image.new("RGBA",atlas.size)
    def island(uv,size,p,kind,threshold):
        def paint(im,f):
            w,h = im.size
            surface(im,f,p)
            d = ImageDraw.Draw(im)
            if kind=="book":
                if f in ("front","back"):
                    d.rectangle((0,0,w-1,h-1),outline=WINE[1])
                    d.line((1,1,1,h-2),fill=BRASS[3])
                    d.polygon([(4,2),(6,4),(4,7),(2,4)],outline=BRASS[4])
                elif f in ("left","top","bottom"): d.rectangle((0,0,w-1,h-1),fill=BRASS[4])
            elif kind=="disc" and f in ("front","back"):
                d.rectangle((0,0,w-1,h-1),fill=(0,0,0,0))
                d.polygon([(1,0),(w-2,0),(w-1,1),(w-1,h-2),(w-2,h-1),(1,h-1),(0,h-2),(0,1)],fill=SILVER[3])
                d.line([(0,2),(2,0),(4,0)],fill=SILVER[5])
                d.line([(2,2),(3,3),(2,4)],fill=BLUE[2])
            else:
                d.line([(0,0),(max(1,w//2),h//2),(w-1,h-1)],fill=p[4])
                d.line((0,h-1,w-1,h-1),fill=p[1])
        cube(atlas,uv,size,paint)
        def reveal(im,f):
            w,h = im.size
            for y in range(h):
                for x in range(w):
                    im.putpixel((x,y),(255,255,255,threshold - round(24*y/h) + ((x*5+y*3)%7)))
        cube(mask,uv,size,reveal)
    island((0,0),(4,5,1),WINE,"book",156)
    island((12,0),(1,2,1),SILVER,"charm",208)
    island((16,0),(3,3,1),SILVER,"disc",224)
    island((28,0),(4,3,2),WINE,"fold",228)
    island((42,0),(3,3,2),WINE,"knot",171)
    island((0,12),(3,7,1),WINE,"silk",145)
    island((10,12),(2,5,1),WINE,"ribbon",145)
    save(atlas,DIR+"details.png")
    save(mask,DIR+"details_reveal.png")


if __name__=="__main__":
    for form in ("road","asgardian","starfield"):
        for slim in (False,True): skin(form,slim)
        if form!="road": cloak(form)
    details()
