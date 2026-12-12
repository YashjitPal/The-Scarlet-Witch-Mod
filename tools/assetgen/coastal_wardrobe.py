"""Paint the first trial's clothes on wide and slim Minecraft player UVs."""
from pathlib import Path
from PIL import Image, ImageColor, ImageDraw


DEST = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/scarlet/textures/entity/costume/coastal"
# Outer garment, trousers and shoes, sampled under neutral light.
FABRIC = {
    "billy": ("e8decb", "a18c71", "b0a08a"),
    "agatha": ("855d44", "745843", "513f34"),
    "alice": ("e7a395", "94a2ac", "e0d6c8"),
    "jen": ("eee5d6", "e2d9c9", "c6af96"),
    "lilia": ("688ba4", "e1d9c9", "c3ad92"),
    "sharon": ("eee4d2", "d9b9a4", "c3a991"),
    "peacoat": ("364d68", "b6aba0", "60493b"),
    "botanical": ("89ac96", "85a58b", "a78a66"),
    "fern_wrap": ("467364", "497465", "7b6451"),
    "sailor": ("f3e6cd", "344f6b", "bda78d"),
    "lavender": ("af96be", "ab92b6", "b69e91"),
    "chambray": ("7498ac", "7494aa", "9e7e61"),
    "marigold": ("dab269", "d5ab60", "996a49"),
}
DRESSES = {"botanical","fern_wrap","lavender","chambray","marigold"}


def tint(color, amount):
    return tuple(max(0, min(255, c + amount)) for c in ImageColor.getrgb("#" + color))


def cloth(w, h, color):
    tile = Image.new("RGBA", (w, h))
    for y in range(h):
        for x in range(w):
            fold = (-8, -2, 2, 5, 3, 1, -1, -4)[(x + y // 10) % 8]
            tile.putpixel((x, y), (*tint(color, fold + (x + y) % 2 * 2), 255))
    return tile


def knit(tile, base, cable=False):
    pen = ImageDraw.Draw(tile)
    for x in range(1, tile.width, 5):
        for y in range(-3, tile.height, 6):
            if cable:
                pen.line([(x,y), (x+2,y+2), (x+2,y+3), (x,y+5)], fill=tint(base,-15))
                pen.line([(x+1,y), (x+3,y+2), (x+3,y+3), (x+1,y+5)], fill=tint(base,12))
            else:
                pen.line((x,y,x+1,y+2),fill=tint(base,13))


def scarf(tile, points, plaid):
    mask = Image.new("1", tile.size)
    ImageDraw.Draw(mask).polygon(points, fill=1)
    swatch = Image.new("RGBA",tile.size,"#efe3c8")
    pen = ImageDraw.Draw(swatch)
    if plaid:
        for x in range(0, tile.width, 7):
            pen.line((x,0,x,tile.height),fill="#a36964",width=2)
            pen.line((x+3,0,x+3,tile.height),fill="#c29561")
        for y in range(0,tile.height,6):
            pen.line((0,y,tile.width,y),fill="#8c6b67")
            pen.line((0,y+2,tile.width,y+2),fill="#cc957b")
    else:
        for y in range(-8,tile.height,5):
            pen.line((0,y,16,y+6),fill="#374d5d",width=2)
            pen.line((0,y+2,16,y+8),fill="#c29458")
    tile.paste(swatch,(0,0),mask)


def torso(name, front):
    base = FABRIC[name][0]
    tile = cloth(16,24,base)
    d = ImageDraw.Draw(tile)
    if name == "billy":
        knit(tile,base,True)
        for y in (20,23):
            d.line((0,y,15,y),fill="#74878a")
        if front:
            # Layer the binding around the shirt so the two stripes stay distinct in low light.
            for y,ink in ((0,"#596c76"),(-2,"#eee2cb"),(-4,"#596c76"),(-5,"#e7d9bf"),(-6,"#a2bbc9")):
                d.polygon([(1,y),(14,y),(14,y+3),(8,y+11),(7,y+11),(1,y+3)],fill=ink)
            d.line([(5,0),(7,2),(8,0),(10,2),(11,0)],fill="#687e8d")
        else:
            d.line([(1,0),(4,2),(11,2),(14,0)],fill="#76878a")
    elif name == "agatha":
        if front:
            d.polygon([(3,0),(12,0),(9,12),(7,20)],fill="#ede6d5")
            for y in (1,3): d.line((5,y,10,y),fill="#cfc6b4")
            for x,s in ((2,1),(13,-1)):
                d.polygon([(x,0),(x-s,5),(x+2*s,5),(x,7),(7,17)],fill="#a78060")
                d.line((x-1,17,x+2,17),fill="#604634")
            d.point((8,16),fill="#d7bd91")
            d.rectangle((12,3,13,4),fill="#dfc7a1")
        else: d.line((8,2,8,23),fill="#72513e")
    elif name == "alice":
        if front:
            d.polygon([(3,0),(12,0),(8,9)],fill="#f0e7da")
            d.line([(5,3),(7,5),(9,5),(11,3)],fill="#806b55")
            d.rectangle((7,5,8,6),fill="#ab763d")
            d.line((8,9,8,22),fill="#ca8279")
            for y in range(10,23,4): d.point((8,y),fill="#ffe1c9")
            d.line((1,9,4,9),fill="#cf877c")
            d.line((11,9,14,9),fill="#cf877c")
        else: d.line((0,5,15,5),fill="#ce8a80")
    elif name == "jen":
        knit(tile, base)
        d.line([(0,1),(4,4),(9,8),(15,10)],fill="#c5b7a3",width=2)
        d.line([(0,0),(4,3),(9,7),(15,9)],fill="#faf4e6")
        for y in (3,7,11): d.point((0,y),fill="#816b58")
    elif name == "lilia":
        knit(tile,base)
        if front:
            d.polygon([(4,0),(11,0),(13,23),(3,23)],fill="#f2e6cf")
            for x,s in ((4,-1),(11,1)):
                d.line((x,0,x+s,23),fill="#344d60",width=2)
                d.line((x+s,0,x+2*s,23),fill="#d9cdac")
            scarf(tile,[(3,0),(7,4),(12,0),(11,4),(8,6),(10,13),(8,12),(7,9),(5,12),(6,6),(3,3)],False)
        else: d.line((2,1,13,1),fill="#dfd6c0")
    elif name=="sharon":
        if front:
            scarf(tile,[(0,0),(5,0),(8,4),(13,0),(15,1),(11,6),(10,8),(13,8),(13,21),(9,20),(8,9),(4,6)],True)
            for x in range(9,14,2): d.line((x,20,x,22),fill="#658584")
        else: scarf(tile,[(0,0),(15,0),(13,5),(8,8),(3,5)],True)
    elif name=="peacoat":
        if front:
            d.polygon([(2,0),(13,0),(8,9)],fill="#d8c8ac")
            for x,s in ((2,1),(13,-1)):
                d.polygon([(x,0),(x-s,5),(x+2*s,6),(x,8),(8,13)],fill="#61758a")
                for y in (11,15,19): d.rectangle((x+s,y,x+s+1,y+1),fill="#cda975")
                d.line((x,20,x+2*s,18),fill="#213751")
        else: d.line((8,4,8,21),fill="#263e57")
    elif name=="sailor":
        for y in range(6,21,4): d.rectangle((0,y,15,y+1),fill="#436079")
        if front: d.line([(3,0),(7,4),(8,4),(12,0)],fill="#ad654e",width=2)
        else: d.rectangle((3,0,12,3),fill="#48677d")
    elif name=="chambray":
        if front:
            d.line((8,0,8,23),fill="#537789")
            for y in range(2,24,4): d.point((8,y),fill="#e8d8b8")
            for x in (2,11): d.line([(x,7),(x,10),(x+2,11),(x+2,7),(x,7)],fill="#456b81")
            d.line([(3,0),(5,4),(8,1),(11,4),(13,0)],fill="#b5c7ca")
        d.rectangle((0,16,15,17),fill="#9a7054")
    elif name in ("fern_wrap","lavender"):
        if front:
            d.line([(2,0),(7,6),(13,12),(15,12)],fill=tint(base,-28),width=2)
            d.line([(3,0),(8,6),(14,11)],fill=tint(base,33))
        sash="#c6d5b7" if name=="fern_wrap" else "#e7cebf"
        d.rectangle((0,15,15,16),fill=sash)
        if front: d.line([(13,15),(11,19),(13,21)],fill=sash,width=2)
    elif name in ("botanical","marigold"):
        for x,y in ((2,4),(10,1),(6,12),(12,17),(1,21)):
            if name=="botanical":
                d.line((x,y+4,x+2,y),fill="#436e5e")
                d.line((x+1,y+1,x-1,y),fill="#668569",width=2)
            else:
                d.line((x-1,y,x+1,y),fill="#faf0c7")
                d.line((x,y-1,x,y+1),fill="#faf0c7")
                d.point((x,y),fill="#aa7245")
        if front: d.line([(3,0),(5,3),(10,3),(12,0)],fill=tint(base,-26))
        d.line((0,16,15,16),fill=tint(base,-25),width=2)
    return tile


def build(name, slim):
    coat, pants, shoes = FABRIC[name]
    skin = Image.new("RGBA",(128,128))
    skin.paste(cloth(48,32,coat),(32,32))
    skin.paste(torso(name,True),(40,40))
    skin.paste(torso(name,False),(64,40))
    w = 6 if slim else 8
    length = 8 if name=="marigold" else 15 if name in ("alice","sharon","lilia","botanical","lavender","chambray") else 21
    for x,y in ((80,32),(64,96)):
        skin.paste(cloth(w,8,coat),(x+8,y))
        arm=cloth(2*w+16,length,coat)
        if name in ("billy","lilia","jen"): knit(arm,coat,name=="billy")
        pen=ImageDraw.Draw(arm)
        pen.line((0,length-3,arm.width,length-3),fill=tint(coat,-18))
        pen.line((0,length-2,arm.width,length-2),fill=tint(coat,12))
        if name=="billy": pen.line((0,length-1,arm.width,length-1),fill="#74878a")
        if name=="sailor":
            for stripe in range(6,length-2,4): pen.rectangle((0,stripe,arm.width,stripe+1),fill="#436079")
        skin.paste(arm,(x,y+8))
    for x,y in ((0,32),(32,96)):
        leg=cloth(32,24,pants)
        d=ImageDraw.Draw(leg)
        d.line((9,2,9,17),fill=tint(pants,-13))
        d.line((8,4,11,1),fill=tint(pants,-19))
        d.line((8,19,15,19),fill=tint(pants,9))
        if name in DRESSES:
            for pleat in range(2,32,5): d.line((pleat,0,pleat-1,14),fill=tint(pants,-19))
            d.rectangle((0,15,31,16),fill=tint(pants,-23))
            d.rectangle((0,17,31,20),fill="#ded4bf")
        d.rectangle((0,21,31,23),fill="#"+shoes)
        d.line((0,23,31,23),fill=tint(shoes,-28))
        skin.paste(cloth(16,8,pants),(x+8,y))
        skin.paste(leg,(x,y+8))
        ImageDraw.Draw(skin).rectangle((x+16,y,x+23,y+7),fill=tint(shoes,-28))
    skin.save(DEST/(name+("_slim" if slim else "")+".png"))


def witch_faces():
    # Retain each NPC's actual head UVs. The clipped hands show below any sleeve length.
    root=DEST.parents[1]
    target=DEST/"faces"
    target.mkdir(exist_ok=True)
    for path in [*root.glob("coven/gold_*.png"),*root.glob("coven/teal_*.png"),*root.glob("road/*_slim.png")]:
        source=Image.open(path).convert("RGBA").resize((128,128),Image.Resampling.NEAREST)
        skin=Image.new("RGBA",source.size)
        skin.paste(source.crop((0,0,128,32)),(0,0))
        for x,y in ((80,32),(64,96)):
            # Extend the original wrist through the exposed forearm, including its side faces.
            wrist=source.crop((x,y+29,x+28,y+31))
            skin.paste(wrist.resize((28,16),Image.Resampling.NEAREST),(x,y+16))
            skin.paste(source.crop((x+14,y,x+20,y+8)),(x+14,y))
        skin.save(target/path.name)


if __name__=="__main__":
    DEST.mkdir(parents=True,exist_ok=True)
    for name in FABRIC:
        for slim in (False,True): build(name,slim)
    witch_faces()
