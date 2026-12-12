"""Paint Tommy's alternate uniforms and the shared collar, track guard and satchel atlas."""
from PIL import Image, ImageDraw, ImageOps
from vision import ROOT, cube, ramp, save, surface

DIR = "entity/costume/speed/"
PINE = ramp("142d31 24433f 28594b 36745b 639473 a2bd88")
CREAM = ramp("5e645e 8c9081 b4b5a0 dcd9ba eeebcf fff6da")
GOLD = ramp("705135 986e40 ba8a4f e5bc71 f9d990 fff0be")
ICE = ramp("4a677f 677e96 89a2b6 b0c9d2 d1e5e7 f5faf0")
NAVY = ramp("18222e 243341 314858 426475 67838a 95afb0")
FLARE = ramp("8c3f32 b85638 d96e43 ef914f f9b46e ffdb99")
PLUM = ramp("292334 413146 573e55 72556c 936e82 b38f9f")
CANVAS = ramp("49372d 6a4a35 896542 af8959 cfaa78 e2c498")
ASPHALT = ramp("17232b 27333c 34434b 455760 63757c 90a0a0")


def torso(im, face, form):
    w,h = im.size
    p = {"relay":PINE, "silverline":ICE, "courier":PLUM}[form]
    surface(im,face,p)
    d = ImageDraw.Draw(im)
    if face == "top":
        d.rectangle((4,1,11,6), fill=ASPHALT[1])
        return
    if face == "bottom": return
    front = face == "front"
    if form == "relay":
        # Rib-knit waist and pocket welts wrap around the wool jacket.
        d.rectangle((0,19,w-1,23),fill=PINE[1])
        for y,c in [(20,CREAM[3]),(22,PINE[4])]: d.line((0,y,w-1,y),fill=c)
        if front:
            d.line((7,0,7,19),fill=PINE[0],width=2)
            for y in (4,8,12,16): d.point((8,y),fill=GOLD[4])
            for x in (1,11):
                d.line((x,15,x+3,12 if x==1 else 17),fill=PINE[1],width=2)
            # Chenille W on the breast.
            d.line([(10,4),(11,8),(12,6),(13,8),(14,4)],fill=GOLD[4])
        elif face == "back":
            # Stitched relay lane number 07.
            d.rectangle((2,6,6,13),outline=CREAM[4],width=2)
            d.line([(9,6),(14,6),(10,13)],fill=CREAM[4],width=2)
            d.line((5,16,11,16),fill=GOLD[3])
    elif form == "silverline":
        if front or face == "back":
            d.polygon([(0,0),(4,0),(11,7),(8,10),(15,17),(15,23),(11,23),(3,13),(6,10),(0,5)],fill=NAVY[1])
            d.line([(0,2),(8,8),(5,11),(14,20)],fill=FLARE[3],width=2)
            d.line([(0,5),(5,9),(3,11)],fill=ICE[5])
            for y in (13,16,19): d.line((0,y,3,y+1),fill=ICE[1])
            if front:
                d.polygon([(10,1),(14,1),(13,5),(10,5)],fill=NAVY[2])
                d.line((11,2,12,2),fill=ICE[5])
        else:
            d.polygon([(0,3),(w-1,8),(w-1,23),(2,23)],fill=NAVY[2])
            for y in (10,13,16): d.line((2,y,5,y+2),fill=NAVY[4])
    else:
        d.rectangle((0,18,w-1,23),fill=PLUM[1])
        if front or face == "back":
            d.line((7,0,7,19), fill=ASPHALT[0])
            if front:
                d.rectangle((1,8,5,12),fill=PLUM[2])
                d.line((1,8,5,8),fill=PLUM[4])
                d.line((10,15,14,13),fill=ASPHALT[1],width=2)
            # Wide shoulder webbing, selvedge and an adjuster sit above the zip.
            strap = Image.new("RGBA",(w,h))
            s = ImageDraw.Draw(strap)
            s.line([(1,0),(6,6),(10,11),(15,18)],fill=CANVAS[0],width=5)
            s.line([(1,0),(6,6),(10,11),(15,18)],fill=CANVAS[3],width=3)
            for x,y in [(2,1),(4,4),(7,8),(13,16)]: s.point((x,y),fill=CANVAS[5])
            s.line((7,10,11,7),fill=ASPHALT[0],width=3)
            s.line((7,9,10,7),fill=ICE[3])
            im.alpha_composite(strap if front else ImageOps.mirror(strap))
        else:
            d.line((1,6,1,17),fill=PLUM[1])


def arm(im,face,form,right):
    w,h = im.size
    p = {"relay":CREAM,"silverline":NAVY,"courier":PLUM}[form]
    surface(im,face,p)
    d = ImageDraw.Draw(im)
    if face == "bottom":
        d.rectangle((0,0,w-1,h-1),fill=ASPHALT[1])
        return
    if face == "top": return
    if form == "relay":
        for y,c in [(3,PINE[2]),(5,GOLD[3]),(12,CREAM[2])]: d.line((0,y,w-1,y),fill=c)
        d.rectangle((0,17,w-1,20),fill=PINE[2])
        d.line((0,18,w-1,18),fill=CREAM[3])
        d.rectangle((0,21,w-1,23),fill=ASPHALT[2])
    elif form == "silverline":
        d.polygon([(0,0),(w-1,0),(w-1,5),(1,10),(0,10)],fill=ICE[3])
        d.line((0,9,w-1,4),fill=FLARE[3])
        for y in (12,15,18):
            d.line((0,y+1,w-2,y-1),fill=NAVY[4])
        d.line((0,20,w-1,20),fill=ICE[3])
    else:
        for y in (4,7): d.line((0,y,w-1,y+1),fill=PLUM[2])
        if right and face=="front":
            d.rectangle((1,4,w-2,8),fill=FLARE[2])
            d.line((2,7,w-3,5),fill=CREAM[4])
        d.rectangle((0,13,w-1,17),fill=PLUM[1])
        d.line((0,14,w-1,14),fill=PLUM[4])
        d.rectangle((0,18,w-1,23),fill=ASPHALT[1])
        if face=="front": d.line((1,19,w-2,20),fill=ASPHALT[4])


def leg(im,face,form):
    w,h = im.size
    p = {"relay":ASPHALT,"silverline":NAVY,"courier":ASPHALT}[form]
    surface(im,face,p)
    d = ImageDraw.Draw(im)
    shoe = {"relay":CREAM,"silverline":ICE,"courier":CANVAS}[form]
    if face == "bottom":
        d.rectangle((0,0,w-1,h-1),fill=ASPHALT[1])
        for y in range(1,h,3): d.line((1,y,w-2,y),fill=ASPHALT[3])
        return
    if face == "top": return
    if form == "relay":
        if face in ("left","right"):
            d.line((2,0,2,15),fill=PINE[4],width=2)
            d.line((4,0,4,15),fill=CREAM[3])
    elif form == "silverline":
        d.polygon([(0,0),(w-1,0),(w-1,4),(2,9),(0,8)],fill=ICE[2])
        d.line((0,12,w-1,6),fill=FLARE[3])
        d.line((1,15,w-1,10),fill=NAVY[4])
    else:
        if face in ("left","right"):
            d.rectangle((1,4,w-2,11),fill=ASPHALT[3],outline=ASPHALT[1])
            d.line((1,6,w-2,6),fill=ASPHALT[4])
            d.point((w//2,7),fill=CANVAS[4])
    d.polygon([(0,18),(2,16),(w-1,17),(w-1,23),(0,23)],fill=shoe[3])
    if face == "front":
        for y in (18,20): d.line((2,y,w-3,y-1),fill=shoe[1])
    elif face in ("left","right"):
        d.line((0,21,w-2,18),fill=FLARE[3] if form=="silverline" else PINE[2] if form=="relay" else CANVAS[1],width=2)
    d.line((0,22,w-1,22),fill=shoe[4])
    d.line((0,23,w-1,23),fill=ASPHALT[0])


def skin(form,slim):
    atlas = Image.new("RGBA",(128,128))
    # The original head islands include both the transparent hairline and the three quiff cubes.
    with Image.open(ROOT/"entity/costume/speed.png") as original:
        atlas.paste(original.crop((0,0,64,16)).resize((128,32),Image.Resampling.NEAREST))
    cube(atlas,(16,16),(8,12,4),lambda im,f: torso(im,f,form))
    for right,uv in [(True,(40,16)),(False,(32,48))]:
        cube(atlas,uv,(3 if slim else 4,12,4),lambda im,f: arm(im,f,form,right))
    for uv in ((0,16),(16,48)):
        cube(atlas,uv,(4,12,4),lambda im,f: leg(im,f,form))
    save(atlas,DIR+form+("_slim" if slim else "")+".png")


def gear():
    atlas = Image.new("RGBA",(128,128))
    def paint(p,kind):
        def face(im,f):
            w,h = im.size
            surface(im,f,p)
            d = ImageDraw.Draw(im)
            if f in ("top","bottom"): return
            if kind=="knit":
                d.line((0,1,w-1,1),fill=CREAM[4])
                d.line((0,h-1,w-1,h-1),fill=GOLD[3])
            elif kind=="guard":
                for y in range(2,h,4):
                    d.line((0,y,w-1,y+1),fill=NAVY[1])
                    d.line((0,y+1,w-1,y+2),fill=ICE[3])
                d.point((w//2,1),fill=FLARE[4])
            elif kind=="bag":
                d.rectangle((0,0,w-1,h-1),outline=CANVAS[1])
                for x in range(1,w-1,3): d.point((x,h-2),fill=CANVAS[4])
            else:
                d.rectangle((0,0,w-1,h-1),outline=ICE[1])
                d.line((1,0,w-1,0),fill=ICE[5])
        return face
    for uv,size,p,kind in [
        ((0,0),(6,2,1),PINE,"knit"),((16,0),(2,3,1),PINE,"knit"),
        ((0,10),(3,7,1),NAVY,"guard"),((12,10),(2,5,1),NAVY,"guard"),
        ((0,24),(7,5,3),CANVAS,"bag"),((24,24),(7,3,1),CANVAS,"bag"),
        ((42,24),(2,2,1),ASPHALT,"buckle")
    ]: cube(atlas,uv,size,paint(p,kind))
    save(atlas,DIR+"gear.png")


if __name__=="__main__":
    for form in ("relay","silverline","courier"):
        for slim in (False,True): skin(form,slim)
    gear()
