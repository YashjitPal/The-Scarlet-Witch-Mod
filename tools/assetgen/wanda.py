"""Wanda's wardrobe. The skin and accessory atlases use two texels per model unit."""
import math
from PIL import Image, ImageDraw, ImageOps
from vision import cube, ramp, save


DIRECTORY = "entity/costume/wanda/"
LEATHER = ramp("301923 512332 713041 933d4b ad5260 cd7175")
KNIT = ramp("171920 252631 353542 484653 64606b 89818a")
SILVER = ramp("38333c 61555c 837780 aa9fa2 d2c8be f2e2ca")
SATIN = ramp("571832 8a2042 b52b4d d83e55 ef5c67 ff9285")
ROSE = ramp("6e3c55 985773 b6778b d995a6 eaaeb7 f5c7c6")
GOLD = ramp("55302c 86503a b8794e d49b61 f4c779 ffe6a3")
OXBLOOD = ramp("201923 39202d 582433 782e3c 9d4048 bf5a58")
ONYX = ramp("151720 242330 34313e 48404b 60525b 837078")
HAIR = {
    "scarlet": ramp("351e25 562a2b 763b32 954c39 b66744 d18b60"),
    "sokovia": ramp("211921 37232b 523039 70423f 8d584b af7860"),
    "halloween": ramp("4c282a 784039 9e513b bd6c46 dc905c efb27a"),
    "wundagore": ramp("3b2024 5e2c29 873c2f a64f35 c46a40 e18d5a"),
}


def ground(im, face, palette, textile=False):
    w, h = im.size
    tone = {"left": 2, "right": 2, "front": 3, "back": 2, "top": 4, "bottom": 1}[face]
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, w-1, h-1), fill=palette[tone])
    d.line((w-1, 0, w-1, h-1), fill=palette[max(tone-1, 0)])
    if textile:
        for y in range(2, h, 5):
            for x in range(1 + y//5 % 3, w-1, 5):
                d.point((x, y), fill=palette[max(tone-1, 0)])
    return d


def body(im, face, form):
    coat, retro = form == "sokovia", form == "halloween"
    p = LEATHER if coat else SATIN if retro else OXBLOOD
    d = ground(im, face, p)
    w, h = im.size
    if face in ("top", "bottom"):
        d.line((0, h-1, w-1, h-1), fill=p[0])
        return
    front = face == "front"
    if coat:
        if front:
            d.polygon([(2,0),(13,0),(11,6),(12,23),(3,23),(4,6)], fill=KNIT[2])
            d.polygon([(4,0),(11,0),(10,4),(7,6),(5,4)], fill=(0,0,0,0))
            # Two fine necklaces, one oxidized chain and a longer pointed pendant.
            d.line([(5,3),(7,5),(9,5),(11,3)], fill=SILVER[2])
            d.line([(4,4),(6,8),(8,10),(11,5)], fill=SILVER[3])
            d.point((8,11), fill=SILVER[5])
            for x in (2,12):
                d.line([(x,6),(x+1,12),(x,23)], fill=LEATHER[1], width=2)
                for y in range(12,23,3):
                    d.point((x+1,y), fill=SILVER[3])
            d.line((4,20,11,20), fill=KNIT[0], width=2)
            d.rectangle((7,20,9,21), outline=SILVER[3])
        else:
            d.line([(0,4),(w//2,7),(w-1,4)], fill=p[1], width=2)
            d.line([(0,4),(w//2,6),(w-1,4)], fill=p[4])
            for x in (2,w-3):
                d.line([(x,8),(w//2 + (x-w//2)//2,15),(x,22)], fill=p[1])
    elif retro:
        if front:
            # Satin sweetheart bodice over a rose-colored dance leotard.
            d.polygon([(0,0),(15,0),(15,4),(12,3),(8,7),(4,3),(0,4)], fill=ROSE[4])
            d.line([(1,5),(4,3),(8,7),(12,3),(14,4)], fill=SATIN[5])
            for x in (2,12):
                d.line([(x,8),(x+1,12),(x,16)], fill=SATIN[4], width=2)
        else:
            d.line([(0,4),(w//2,7),(w-1,4)], fill=p[2])
        # Piped waist curves down to the little diamond fastening.
        d.line([(0,16),(w//2,19),(w-1,16)], fill=SATIN[0], width=3)
        d.line([(0,16),(w//2,18),(w-1,16)], fill=SATIN[5])
        if front:
            d.polygon([(8,16),(10,18),(8,20),(6,18)], fill=GOLD[3])
            d.point((8,17), fill=GOLD[5])
    else:
        if front or face == "back":
            # Mirrored, thorn-like channels surround a narrow central red spine.
            half = Image.new("RGBA", (8,24))
            g = ImageDraw.Draw(half)
            g.polygon([(0,0),(7,0),(7,5),(5,3),(3,2),(4,5),(1,3)], fill=ONYX[2])
            for y, length in ((3,5),(7,7),(12,6),(17,5)):
                g.line([(0,y),(2,y+2),(length-1,y+2),(length,y+4)], fill=OXBLOOD[0], width=2)
                g.line([(0,y-1),(2,y+1),(length-1,y+1),(length,y+3)], fill=OXBLOOD[4])
            g.line([(0,16),(3,19),(6,20),(7,23)], fill=ONYX[0], width=3)
            g.line([(0,16),(3,18),(6,19),(7,21)], fill=ONYX[4])
            im.alpha_composite(half, (0,0))
            im.alpha_composite(ImageOps.mirror(half), (8,0))
        else:
            d.line([(0,3),(w-1,6),(2,11),(w-1,15),(1,19)], fill=ONYX[1], width=2)


def arm(im, face, form):
    w,h = im.size
    coat, retro = form == "sokovia", form == "halloween"
    p = LEATHER if coat else ROSE if retro else ONYX
    d = ground(im,face,p)
    if face == "top": return
    if face == "bottom":
        d.rectangle((0,0,w-1,h-1), fill=(0,0,0,0) if coat else SATIN[2] if retro else ONYX[1])
        return
    if coat:
        d.line([(0,3),(w//2,4),(w-1,3)], fill=p[1])
        for y in (8,10,12):
            d.line([(1,y),(w-2,y+1)], fill=p[2])
        d.rectangle((0,15,w-1,22), fill=KNIT[1])
        d.line((0,15,w-1,15), fill=p[5])
        d.line((0,19,w-1,18), fill=KNIT[4])
        d.rectangle((0,23,w-1,23), fill=(0,0,0,0))
        if face == "front": d.point((w-2,16), fill=SILVER[4])
    elif retro:
        d.polygon([(0,6),(w//2,8),(w-1,6),(w-1,23),(0,23)], fill=SATIN[3])
        d.line([(0,6),(w//2,8),(w-1,6)], fill=SATIN[5])
        d.line([(1,11),(2,14),(1,19)], fill=SATIN[4])
        d.line((0,20,w-1,19), fill=SATIN[2])
    else:
        d.polygon([(0,0),(w-1,0),(w-1,5),(w//2,8),(0,6)], fill=OXBLOOD[3])
        for y in (4,9,13,17):
            d.line([(0,y),(w//2,y+2),(w-1,y)], fill=OXBLOOD[4] if y<8 else ONYX[4])
        d.rectangle((0,21,w-1,23), fill=ONYX[0])


def leg(im, face, form):
    w,h = im.size
    coat, retro = form == "sokovia", form == "halloween"
    p = KNIT if coat else ROSE if retro else ONYX
    d = ground(im,face,p,textile=coat)
    if face in ("top","bottom"): return
    boot = KNIT if coat else SATIN if retro else ONYX
    top = 9 if retro else 11
    d.polygon([(0,top+3),(w//2,top),(w-1,top+2),(w-1,23),(0,23)], fill=boot[2])
    d.line([(0,top+2),(w//2,top),(w-1,top+2)], fill=boot[4])
    if retro:
        d.polygon([(0,0),(w-1,0),(w-1,3),(w//2,2),(0,1)], fill=SATIN[2])
        d.line([(w//2,top+2),(2,top+6),(2,20)], fill=boot[4])
    elif coat:
        for y in (15,19):
            d.line((0,y+1,w-1,y-1), fill=KNIT[0], width=2)
            if face in ("left","right"):
                d.rectangle((2,y-1,4,y+1), outline=SILVER[3])
    else:
        for y in (4,11,16):
            d.line([(1,y),(w//2,y+3),(w-1,y+1)], fill=OXBLOOD[2])
    d.line((0,22,w-1,22), fill=boot[0])


def skin(form, slim):
    atlas = Image.new("RGBA",(128,128))
    cube(atlas,(16,16),(8,12,4),lambda im,f: body(im,f,form))
    for uv in ((40,16),(32,48)):
        cube(atlas,uv,(3 if slim else 4,12,4),lambda im,f: arm(im,f,form))
    for uv in ((0,16),(16,48)):
        cube(atlas,uv,(4,12,4),lambda im,f: leg(im,f,form))
    save(atlas,DIRECTORY + form + ("_slim" if slim else "") + ".png")


def hair(im, face, palette, cap=False):
    w,h = im.size
    for y in range(h):
        for x in range(w):
            if cap:
                if face == "bottom": continue
                if face == "front" and y >= (2 + abs(x - w//2)//3): continue
                if face in ("left","right") and y > h-4 and 4 < x < 11: continue
            # Broad changing bands of auburn and one short glint per lock.
            curve = int(1.75 * math.sin(y * 0.31 + (1.5 if face=="back" else 0)))
            phase = (x + curve + (y//6 if cap else 0)) % 7
            tone = (1,2,3,4,3,2,2)[phase]
            if face == "bottom": tone = max(0,tone-2)
            if face == "top": tone = min(5,tone+1)
            if y > h-3: tone = max(1,tone-1)
            if phase == 3 and y in (2,3): tone = 5
            im.putpixel((x,y),palette[tone])


def details(form, mask):
    atlas = Image.new("RGBA",(128,128))
    p = HAIR[form]
    # PIL's per-pixel setter expects integer tuples.
    from PIL import ImageColor
    strands = [ImageColor.getrgb(c) + (255,) for c in p]
    def box(uv, size, painter, top, bottom):
        cube(atlas,uv,size,painter)
        def threshold(im,face):
            w,h = im.size
            for y in range(h):
                t = 0 if face == "top" else 1 if face == "bottom" else (y+0.5)/h
                for x in range(w):
                    noise = ((x*11+y*7)%9)-4
                    im.putpixel((x,y),(255,255,255,round(top+(bottom-top)*t)+noise))
        cube(mask,uv,size,threshold)
    for uv,size in [((0,0),(8,8,8)),((32,0),(3,4,3)),((44,0),(2,4,2)),((52,0),(3,3,2))]:
        box(uv,size,lambda im,f,cap=uv==(0,0): hair(im,f,strands,cap),236,205)
    coat = form == "sokovia"
    cloth = LEATHER if coat else SATIN if form=="halloween" else OXBLOOD
    def panel(im,face):
        w,h = im.size
        d = ground(im,face,cloth)
        if face not in ("front","back"): return
        d.line([(1,0),(2,h//2),(1,h-1)], fill=cloth[1], width=2)
        d.line((w-2,1,w-2,h-2), fill=cloth[4])
        if coat:
            d.line((0,h-2,w-1,h-2),fill=cloth[1])
            for x in range(1,w-1,3): d.point((x,h-2), fill=cloth[3])
        else:
            d.line([(0,h-5),(w//2,h-3),(w-1,h-6)],fill=ONYX[1],width=2)
            d.line([(0,h-6),(w//2,h-4),(w-1,h-7)],fill=cloth[4])
            for x in range(w):
                for y in range(h-min(3,abs(x-w//2)),h):
                    im.putpixel((x,y),(0,0,0,0))
    def raised(im,face):
        w,h = im.size
        d = ground(im,face,cloth)
        if face == "front":
            d.line([(0,0),(w-1,h//3),(1,h-1)],fill=cloth[1],width=2)
            d.line([(0,0),(w-2,h//3),(0,h-1)],fill=cloth[5])
    def clasp(im,face):
        w,h = im.size
        d = ground(im,face,GOLD)
        d.rectangle((0,0,w-1,h-1),outline=GOLD[1])
        d.point((1,1),fill=GOLD[5])
    box((0,18),(2,5,1),raised,222,163)
    box((10,20),(4,8,1),panel,133,59)
    box((22,20),(4,4,1),panel,62,24)
    box((32,20),(1,7,4),panel,133,66)
    box((42,20),(3,3,1),raised,229,210)
    box((52,18),(2,2,1),clasp,221,209)
    box((0,35),(3,2,5),raised,228,207)
    save(atlas,DIRECTORY + form + "_details.png")


def cape():
    tex = Image.new("RGBA",(128,128))
    for lining,x0 in ((False,2),(True,24)):
        p = ROSE if lining else SATIN
        for y in range(44):
            for x in range(20):
                if y >= 41 + round(2 * math.cos((x-1)*0.72)): continue
                phase = (x + round(math.sin(y/12))) % 9
                tone = (2,2,3,3,4,4,3,3,2)[phase]
                if x in (0,19) or y>38: tone = min(5,tone+1)
                ImageDraw.Draw(tex).point((x0+x,y+2), fill=p[tone])
    save(tex,DIRECTORY + "halloween_cape.png")


if __name__ == "__main__":
    mask = Image.new("RGBA",(128,128))
    for form in HAIR:
        details(form,mask)
        if form != "scarlet":
            for slim in (False,True): skin(form,slim)
    save(mask,DIRECTORY + "details_reveal.png")
    cape()
