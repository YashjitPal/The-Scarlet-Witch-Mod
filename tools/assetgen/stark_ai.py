"""Paint the Mindspace household's player skins and costume cuboid UVs."""
from pathlib import Path
import random
from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/scarlet/textures/entity/mindspace"

# Skin, complexion shadow, hair, hair light, iris, cloth, lapel/seam,
# trousers, undershirt, boots, raised accessory, hardware, third material.
SWATCHES = {
    "jarvis": "d7ac91 b78770 352c29 57453b 526456 303c42 47545a 394349 e5e1cf 282729 252b30 939ca0 4b5362",
    "friday": "deb292 bd8875 71452f 9c6443 505746 645043 856e55 685747 e9dfca 473832 7b492f 523c2d b49a74",
    "edith":  "d7a98b b68170 352a29 54403a 54463b 343a44 535665 383d46 e5d5af 382e2c 943f32 c0ab81 526d79",
    "dum_e":  "c39979 a57a63 51463d 76695b 68664b 526876 6e828b 465c6b c3bca5 493c33 614a39 a2a9a3 7a6453",
    "u":      "c6997c ab7964 322e2d 4c413b 51483d 495e72 667d8d 41566a bdbbaa 443b34 5d483a b8b7a6 7e6754",
    "ultron": "d5af92 b98876 969189 bbb7ab 657070 343637 4f4945 44413f a4a4a0 353130 353135 d8d2c1 78443d",
}

FACES = {
    "jarvis": ["hhHHHHhh","hsSSSSSh","sSSSSSSs","shhSShhs","sWiSSiWs","sSSSsSSs","SssmmssS","sSSSSSSs"],
    "friday": ["HhHhhHhH","HHhssHhh","HhSSSShH","HhsSSshH","HWiSSiWH","hSSsSSSh","hsSmmSsh","HhsSSshH"],
    "edith":  ["HHHhhHHH","HhhSsHhH","HhSSSShH","HhsSSshH","sWiSSiWs","sSSssSSs","sSSmmSSs","hsSSSSsh"],
    "dum_e":  ["hHHhhhHH","hsSSSSsh","sSSSSSSs","shhSShhs","hWiSSiWh","hhSssShh","HhhmmhhH","HHHhhHHH"],
    "u":      ["HhhHHhhH","hHHhHhhh","hhsSSSsh","hhsSShhs","sWiSSiWs","sSSssSSs","sSsmmSSs","ssSSSSss"],
    "ultron": ["HhhhHHhh","hhSSSShh","hSSSSSSh","shhSShhs","sWiSSiWs","hsSSSSsh","HhHHHHhH","hhHhhHhh"],
}

# Front of the coat. Trim and fastenings stay on the eight-texel player scale.
BODICES = {
    "jarvis": ["ccwAAwcc","cdwAAwdc","cdcwAwlc","ccdcwllc","cdcdlllc","ccllclwc","cdllklcc","cdllldcc","ccllklcc","ccdllldc","cdcllcdc","ccddldcc"],
    "friday": ["ccAAAAcc","clwAAwlc","clswAwlc","ccdwwlcc","cclslccc","cclklclc","clcllccc","ddAAAAld","AAtkkttA","ccldclcc","clcdcllc","cdcdccdc"],
    "edith":  ["cAwAAwAc","cAwttwAc","dAwwwwAd","dAcwtcAd","ckAltAkc","cAAlcAAc","cAlddlAc","clAcdAlc","cltAAtlc","AAtkktAA","ccdcclcc","cdlccldc"],
    "dum_e":  ["cclwwlcc","cclwwlcc","clcllclc","llldltkk","clldlclc","ccccdccc","lccldlcc","cccddccc","dddkdddd","clcdlccc","cllclclc","cccdlccc"],
    "u":      ["cclwwlcc","cclwllcc","clldlclc","lkkdllll","clcdlclc","cccdlccc","lccdlclc","cccdlccc","dddkdddd","clldlccc","cclcllcc","cccdlccc"],
    "ultron": ["ddlwAldd","dtlwwltd","dtlwAltd","dtlcwltd","dAlcclAd","dAlcclAd","dtlckltd","dAlccltd","dtlcklAd","dAlcclAd","dtlckltd","dllcclld"],
}

def shade(color, amount):
    return tuple(max(0, min(255, n + amount)) for n in color)

def paint(who):
    colors = dict(zip("SsHhiclpwbAkt", [tuple(bytes.fromhex(v)) for v in SWATCHES[who].split()], strict=True))
    colors.update(d=shade(colors["c"], -15), m=shade(colors["s"], -17),
                  W=(234,225,205))
    im = Image.new("RGBA", (128,64))
    d = ImageDraw.Draw(im)

    def band(x, y, width, height, color):
        d.rectangle((x,y,x+width-1,y+height-1), fill=color)

    def stamp(x, y, pattern):
        for j, row in enumerate(pattern):
            for i, key in enumerate(row):
                im.putpixel((x+i,y+j), (*colors[key],255))

    def cube(u, v, w, h, depth, color):
        # Top, underside, right, front, left and back islands of a vanilla cuboid.
        band(u+depth,v,w,depth,shade(color,7))
        band(u+depth+w,v,w,depth,shade(color,-13))
        x=u
        for width,light in [(depth,-5),(w,0),(depth,-8),(w,-3)]:
            band(x,v+depth,width,h,shade(color,light))
            x+=width

    # Swept crown with a visible part and two-tone hair around the temples and nape.
    cube(0,0,8,8,8,colors["H"])
    for j in range(7):
        start=9+((j//3 + (who=="friday"))%3)
        d.line((start,j,start+2,j),fill=colors["h"])
    for x in (0,16,24):
        back=x==24
        for i in range(8):
            if (i//2)%2==0:
                band(x+i,10+(i%2),1,3 if back else 2,colors["h"])
        if not back:
            # x=7 borders the face on its right; x=16 borders it on its left.
            inner=x+5 if x==0 else x
            band(inner,12,3,4,colors["s"])
            band(inner+1,12,2,2,colors["S"])
            if who in ("friday","edith","ultron"):
                band(inner+(2 if x==0 else 0),12,1,4,colors["h"])
        elif who not in ("friday","edith","ultron"):
            band(x+2,15,4,1,colors["s"])
    stamp(8,8,FACES[who])

    cube(16,16,8,12,4,colors["c"])
    stamp(20,20,BODICES[who])
    for x in (16,28,32):
        w=8 if x==32 else 4
        band(x,21,w,1,shade(colors["c"],6))
        band(x+1,25,1,4,shade(colors["c"],-8))
        band(x+w-2,28,1,4,colors["d"])
        if who in ("friday","edith","dum_e","u"):
            band(x,28,w,1,colors["A"] if who=="friday" else colors["d"])
        if who=="edith" and x==32:
            d.line((33,20,38,27),fill=colors["A"])
            d.line((38,20,33,27),fill=colors["A"])
    for u,v in ((40,16),(32,48)):
        cube(u,v,4,12,4,colors["c"])
        for x in range(u,u+16,4):
            band(x,v+5,3,1,shade(colors["c"],7))
            band(x+1,v+9,2,1,shade(colors["c"],-9))
            band(x,v+12,4,1,colors["w"] if who=="jarvis" else colors["l"])
            band(x,v+13,4,3,colors["S"])
            band(x,v+15,1,1,colors["s"])
        band(u+8,v,4,4,colors["s"])
        if who=="edith":
            band(u+1,v+7,2,2,colors["k"])
            band(u+1,v+8,1,1,colors["A"])
    for u,v in ((0,16),(16,48)):
        cube(u,v,4,12,4,colors["p"])
        for x in range(u,u+16,4):
            band(x,v+5,1,5,shade(colors["p"],-7))
            band(x+2,v+8,1,2,shade(colors["p"],7))
            band(x+1,v+11,2,1,shade(colors["p"],-8))
            band(x,v+13,4,3,colors["b"])
            band(x+1,v+14,2,1,shade(colors["b"],9))
            band(x,v+15,4,1,shade(colors["b"],-10))
        band(u+8,v,4,4,colors["b"])

    # Separate atlas swatches for the raised costume pieces. Their UV islands
    # reuse each swatch at different scales, so the grain has no directional seam.
    rng=random.Random(who)
    for x,y,width,height,key in [(64,0,36,20,"A"),(64,20,36,24,"k"),(100,0,28,20,"t"),
                                 (100,30,26,20,"H"),(64,44,36,20,"w")]:
        band(x,y,width,height,colors[key])
        for _ in range(width*height//6):
            i,j=rng.randrange(width-1),rng.randrange(height)
            band(x+i,y+j,2,1,shade(colors[key],rng.choice((-9,-5,5,9))))
    if who=="ultron":
        # Vertical tufts along the jaw and softer folds on the hat band.
        for x in (65,67,70,73):
            d.line((x,22,x,24),fill=shade(colors["k"],-18))
        band(64,10,36,1,shade(colors["A"],-13))
        band(100,30,20,12,(91,74,51))
    if who=="edith":
        band(100,0,6,1,shade(colors["t"],32))
        for x in range(64,92,4):
            band(x,47,1,1,(126,87,70))
            band(x+1,48,1,1,(159,122,90))
    return im

if __name__=="__main__":
    OUT.mkdir(parents=True,exist_ok=True)
    for identity in SWATCHES:
        paint(identity).save(OUT / (identity+".png"))
