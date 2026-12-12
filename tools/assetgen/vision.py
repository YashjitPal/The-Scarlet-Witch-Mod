"""Paint Vision's player-model UVs at two texels per model unit, and his inventory art."""
from pathlib import Path
from PIL import Image, ImageColor, ImageDraw

ROOT = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/scarlet/textures"
FORMS = ("mind_stone_vision_suit", "hex_vision_suit", "white_vision_suit", "visionquest_suit")


def ramp(colors):
    return ["#" + c for c in colors.split()]


CRIMSON = ramp("361d34 602a4d 88355e af466e c85c80 d87b98")
TEAL = ramp("192831 293e49 374f58 4b6972 739596 9ab3ae")
GOLD = ramp("583840 895242 b67c51 d4a566 edca82 fff0b3")
PEARL = ramp("525767 757d8a 9da8b1 c2cbd0 dee4e3 f8f8ed")
IVORY = ramp("636474 888b98 adb1bb d2d0d3 e4e2e0 fdf8ed")
BLUE = ramp("194358 287181 53b1bf 8bdadd b8f5ed eafffb")
AMBER = ramp("7a4029 b56a27 e99e32 ffd25c ffe88c fff9d0")
HEXLIGHT = ramp("572735 8e374a c55154 e97965 f8a47b ffe4ad")
EMERALD = ramp("112e35 17443f 255953 317261 55907a 85b299")
BRASS = ramp("664239 94653e bf8c49 e0b462 f5d683 fff1ad")




def mix(a, b, t):
    return tuple(round(x + (y-x)*t) for x,y in zip(ImageColor.getrgb(a),ImageColor.getrgb(b))) + (255,)


def save(img, name):
    dest = ROOT / name
    dest.parent.mkdir(parents=True, exist_ok=True)
    img.save(dest)


def cube(atlas, uv, size, painter):
    """Minecraft box unwrap. Paint faces separately so edges cannot bleed across islands."""
    u, v = uv
    w, h, d = size
    faces = (("top", d, 0, w, d), ("bottom", d+w, 0, w, d),
             ("left", 0, d, d, h), ("front", d, d, w, h),
             ("right", d+w, d, d, h), ("back", 2*d+w, d, w, h))
    for face, x, y, width, height in faces:
        im = Image.new("RGBA", (width*2, height*2))
        painter(im, face)
        atlas.paste(im, ((u+x)*2, (v+y)*2))


def surface(im, face, palette, textile=False):
    w, h = im.size
    d = ImageDraw.Draw(im)
    band = {"top": 3, "bottom": 1, "left": 2, "right": 2, "front": 3, "back": 2}[face]
    d.rectangle((0, 0, w-1, h-1), fill=palette[band])
    d.line((w-1, 0, w-1, h-1), fill=palette[max(0,band-1)])
    if textile:
        # Low-contrast pairs keep the weave visible on close inspection.
        for y in range(1, h, 4):
            for x in range((y//4 % 2)*2, w-2, 4):
                d.line((x, y+1, x+1, y), fill=palette[band-1])


def skin(form, slim):
    white, quest, hexed = form == FORMS[2], form == FORMS[3], form == FORMS[1]
    skin = IVORY if white else CRIMSON
    suit = PEARL if white else EMERALD if quest else TEAL
    trim = IVORY if white else BRASS if quest else GOLD
    cape = IVORY if white else BRASS if quest else GOLD
    atlas = Image.new("RGBA", (128, 256))
    light = Image.new("RGBA", atlas.size)

    def metal(palette, pattern):
        def paint(im, face):
            surface(im,face,palette)
            w,h = im.size
            d = ImageDraw.Draw(im)
            d.line((0,0,w-1,0),fill=palette[5])
            d.line((0,h-1,w-1,h-1),fill=palette[0])
            if pattern == "etched" and h >= 4:
                d.line([(0,h-2),(w//2,h//2-1),(w-1,h//2-1)],fill=palette[1])
                d.line([(0,h-1),(w//2,h//2),(w-1,h//2)],fill=palette[4])
            if pattern == "gem" and face in ("front","back"):
                d.polygon([(0,0),(w-1,0),(w-1,h//2),(w//2,h-1),(0,1)],fill=palette[4])
                d.line([(0,0),(w//2,0),(1,h//2)],fill=palette[5])
        return paint

    cube(atlas,(40,64),(2,2,1),metal(skin,"gem"))
    cube(atlas,(20,72),(4,3,4),metal(trim,"etched"))
    cube(atlas,(50,72),(2,3,3),metal(trim,"etched"))
    cube(atlas,(56,64),(1,4,1),metal(PEARL,"etched"))

    def cloth(im, face, row, column):
        w,h = im.size
        d = ImageDraw.Draw(im)
        if face not in ("front","back"):
            surface(im,face,cape)
            return
        # The two sides of the cape have independent cloth and lining across a 28 x 42 field.
        for y in range(h):
            gy = row*14 + y
            for x in range(w):
                gx = column*4 + (x if face == "front" else w-1-x)
                edge = min(gx,27-gx)
                fold = (0.14,0.49,0.68,0.32,0.10,0.54,0.76)[column]
                shade = fold + 0.15*(x%2) + 0.10*(1-gy/42)
                lining = face == "front"
                color = mix(cape[2 if not lining else 1],cape[5 if not lining else 4],shade)
                if edge == 0 or gy == 41: color = cape[2]
                elif edge == 1 or gy == 39: color = cape[4]
                elif edge >= 3:
                    if gy in (5+edge//2,21+edge//3,32+edge//3):
                        color = mix(cape[2],cape[4],fold)
                    if edge in (4,7,11) and gy > 7+edge//2:
                        color = mix(cape[3],cape[5],fold)
                if hexed and gx < 8 and (gy + 2*(gx//3)) % 17 == 0: color = HEXLIGHT[3]
                d.point((x,y),fill=color)
    for row,v in enumerate((84,94,104)):
        for column in range(7):
            cube(atlas,(column*7,v),(2,7,1),lambda im,f: cloth(im,f,row,column))
    player_skin(atlas, light, slim, white, quest, hexed)
    save(atlas, "entity/costume/vision/" + form + ("_slim" if slim else "") + ".png")
    if not slim: save(light,"entity/costume/vision/" + form + "_light.png")


def slim_arms(skin):
    # Repack each face separately: the sides stay four pixels deep on both arm models.
    for u,v in ((40,16),(40,32),(32,48),(48,48)):
        arm = skin.crop((u,v,u+16,v+16))
        skin.paste((0,0,0,0),(u,v,u+16,v+16))
        for x,y,w,h,dest,width in ((4,0,4,4,4,3),(8,0,4,4,7,3),
                                   (0,4,4,12,0,4),(4,4,4,12,4,3),
                                   (8,4,4,12,7,4),(12,4,4,12,11,3)):
            face = arm.crop((x,y,x+w,y+h)).resize((width,h),Image.Resampling.NEAREST)
            skin.paste(face,(u+dest,v+y))


def graded(color, dark, pale):
    # Preserve the source's highlights and shadows within each material.
    r,g,b = color[:3]
    tone = min(1, (0.30*r + 0.55*g + 0.15*b) / 210)
    return mix(dark, pale, tone)


def player_skin(atlas, light, slim, white, quest, hexed):
    with Image.open(Path(__file__).with_name("vision_base.png")) as src:
        body = src.convert("RGBA")

    if white or quest:
        for y in range(64):
            for x in range(64):
                pixel = body.getpixel((x,y))
                r,g,b,alpha = pixel
                if not alpha or (quest and y < 16):
                    continue
                gold = r > g and g > b + 12
                if white:
                    if y < 16 and (x,y) in ((11,10),(12,10),(42,12),(45,12)):
                        color = graded(pixel,"#24667e","#b6f0f1")
                    elif y < 16 and g >= r and b >= r:
                        color = graded(pixel,"#687889","#ecf1ee")
                    elif gold:
                        color = graded(pixel,"#858b91","#fff9e9")
                    elif r > g:
                        color = graded(pixel,"#8d8c9b","#f8f6ed")
                    else:
                        color = graded(pixel,"#66747e","#e1e6e3")
                elif gold:
                    color = graded(pixel,"#755122","#ffdc87")
                elif g >= r or (b > r and b > g):
                    color = graded(pixel,"#123a38","#63ab79")
                else:
                    color = graded(pixel,"#451e3a","#d2586a")
                body.putpixel((x,y),color)

    if quest:
        # The gold yoke crosses from the shoulder onto the upper chest around the red diamond.
        for u,v in ((20,20),(20,36)):
            for x in range(8):
                depth = min(x,7-x)
                for y in range(depth+2):
                    rgba = body.getpixel((u+x,v+y))
                    if rgba[3] and (y >= depth-1 or depth == 0):
                        body.putpixel((u+x,v+y),graded(rgba,"#946334","#ffdf87"))

    if hexed:
        for dx,dy,color in ((0,4,2),(1,5,3),(0,6,2),(2,6,2),(1,7,3),(3,7,1)):
            for v in (20,36):
                pos = (20+dx,v+dy)
                if body.getpixel(pos)[3]:
                    body.putpixel(pos,ImageColor.getcolor(HEXLIGHT[color],"RGBA"))

    # The finale chip sits on the raised head layer. Fill the old stone underneath
    # with adjacent skin so it cannot peek through when the head turns.
    glow = Image.new("RGBA",body.size)
    for x in (11,12):
        if quest:
            neighbor = 10 if x == 11 else 13
            body.putpixel((x,10),body.getpixel((neighbor,10)))
        else:
            glow.putpixel((x,10),body.getpixel((x,10)))
    if white:
        for x in (42,45):
            glow.putpixel((x,12),ImageColor.getcolor(BLUE[1],"RGBA"))
    if slim:
        slim_arms(body)
    atlas.paste(body.resize((128,128),Image.Resampling.NEAREST),(0,0))
    light.paste(glow.resize((128,128),Image.Resampling.NEAREST),(0,0))
    if quest:
        # Center the six-texel lip and its stepped bevel above the bridge of the nose.
        chip = ImageDraw.Draw(atlas)
        for row, shades in enumerate(((3,5,5,4,4,2), (3,4,3,1), (3,2))):
            for column, shade in enumerate(shades):
                chip.point((85+row+column,20+row),fill=BRASS[shade])
        ImageDraw.Draw(light).line((86,20,87,20),fill=BRASS[5])


def inventory():
    # The edges, main facet and small inclusion differ for each stone.
    stones = {
        "mind": ([(5,2),(10,2),(12,5),(11,9),(8,14),(5,12),(3,7)], (8,6), AMBER),
        "space": ([(7,2),(11,3),(13,7),(10,12),(5,13),(2,9),(3,5)], (7,7),
                  ramp("142b66 244a9b 286bd0 449ce9 80d4f8 d4f9ff")),
        "reality": ([(8,1),(12,4),(11,7),(13,9),(9,13),(5,14),(3,11),(4,6)], (8,8),
                    ramp("551b36 8b2542 bc344a e6515a ff8990 ffd1c7")),
        "power": ([(5,2),(11,2),(13,6),(12,11),(8,14),(3,11),(2,6)], (9,7),
                  ramp("3b2158 5c3586 8147b1 a76ad8 d19aee f6dbff")),
        "time": ([(7,2),(11,3),(12,8),(9,13),(5,14),(3,10),(4,5)], (7,8),
                 ramp("193f3d 246552 31a368 64c78a 9fedab e4ffcb")),
        "soul": ([(6,2),(10,1),(12,4),(12,8),(9,13),(6,14),(3,11),(4,6)], (7,8),
                 ramp("683139 9e462d d46731 ef9141 ffc46c fff0b1")),
    }
    for name,(outline,center,p) in stones.items():
        im = Image.new("RGBA",(16,16))
        d = ImageDraw.Draw(im)
        for i,a in enumerate(outline):
            d.polygon([a,outline[(i+1)%len(outline)],center],fill=p[(3,4,2,1,2,4,3,2)[i]])
        d.line(outline+[outline[0]],fill=p[0])
        d.line((outline[-1],outline[0],outline[1]),fill=p[4])
        cx,cy = center
        d.line([(cx-2,cy),(cx-1,cy-2),(cx+1,cy-2)],fill=p[5])
        d.line([(cx+1,cy+1),(cx,cy+3)],fill=p[3])
        save(im,"item/"+name+"_stone.png")

    alloy = ramp("22293e 364359 485e77 728ba2 9cb5c5 cbe5e5")
    vein = ramp("37345b 515483 687eaf 839ac4 93cbd5 c5f0eb")
    im = Image.new("RGBA",(16,16))
    d = ImageDraw.Draw(im)
    d.polygon([(1,9),(9,4),(13,4),(15,7),(15,10),(7,14),(2,13),(0,11)],fill=alloy[0])
    d.polygon([(1,9),(9,5),(12,5),(14,7),(6,11)],fill=alloy[4])
    d.polygon([(7,11),(14,7),(14,10),(7,13)],fill=alloy[2])
    d.polygon([(1,10),(6,11),(6,13),(2,12)],fill=alloy[3])
    d.line([(3,9),(10,5),(12,5)],fill=alloy[5])
    d.line([(8,11),(12,9)],fill=vein[4])
    save(im,"item/vibranium_ingot.png")
    im = Image.new("RGBA",(16,16))
    d = ImageDraw.Draw(im)
    d.polygon([(1,8),(4,4),(8,5),(11,2),(14,4),(15,10),(12,13),(6,14),(2,12)],fill=alloy[0])
    for x,y in ((2,7),(5,9),(9,5),(11,8),(3,10)):
        d.polygon([(x,y+1),(x+2,y-2),(x+4,y-1),(x+3,y+2),(x+1,y+3)],fill=alloy[2])
        d.line([(x,y+1),(x+2,y-2),(x+3,y-2)],fill=vein[3])
        d.line([(x+1,y+1),(x+2,y)],fill=vein[5])
    save(im,"item/raw_vibranium.png")
    im = Image.new("RGBA",(16,16),alloy[1])
    d = ImageDraw.Draw(im)
    strata = ramp("292e40 34394a 414557 4d5060 595a68")
    for y in range(16):
        for x in range(16):
            offset = (x//4+(y//3)*3)%4
            d.point((x,y),fill=strata[(y + offset//2 + (x+2*y)//7)%5])
    for x,y in [(1,3),(4,5),(10,1),(12,9),(8,11),(2,14)]:
        d.line([(x-1,y+1),(x+1,y-1),(x+3,y-1)],fill=alloy[0],width=3)
        d.line([(x-1,y+1),(x+1,y-1),(x+3,y-1)],fill=vein[2],width=2)
        d.line([(x,y),(x+1,y-1),(x+2,y-1)],fill=vein[4])
        d.point((x+1,y-1),fill=vein[5])
    save(im,"block/vibranium_ore.png")

    im = Image.new("RGBA",(16,16))
    d = ImageDraw.Draw(im)
    # A clipped metal package surrounds the dark substrate and its gold contacts.
    d.polygon([(2,3),(13,3),(14,4),(14,6),(9,13),(8,14),(7,14),(1,6),(1,4)],fill=BRASS[0])
    d.polygon([(2,4),(13,4),(13,6),(8,12),(7,12),(2,6)],fill=BRASS[3])
    d.line([(2,6),(2,4),(12,4)],fill=BRASS[5])
    d.line([(13,6),(8,13),(7,13)],fill=BRASS[1])
    d.polygon([(3,5),(12,5),(12,6),(8,11),(7,11),(3,6)],fill=EMERALD[0])
    for x in (4,7,10):
        d.line((x,3,x,5),fill=BRASS[2])
        d.point((x,3),fill=BRASS[4])
    d.line([(4,6),(6,8),(7,8)],fill=BRASS[3])
    d.line([(11,6),(9,8),(9,9),(8,10)],fill=EMERALD[4])
    d.rectangle((6,6,8,7),fill=BRASS[4])
    d.point((6,6),fill=BRASS[5])
    save(im,"item/horton_source_code.png")

    for i,form in enumerate(FORMS):
        fabric = (TEAL,TEAL,PEARL,EMERALD)[i]
        facing = (GOLD,HEXLIGHT,IVORY,BRASS)[i]
        im = Image.new("RGBA",(16,16))
        d = ImageDraw.Draw(im)
        d.polygon([(3,1),(5,1),(6,3),(9,3),(10,1),(12,1),(15,4),(14,7),(12,7),
                   (12,13),(10,14),(5,14),(3,13),(3,7),(1,7),(0,4)],fill=fabric[0])
        d.polygon([(2,4),(4,2),(7,5),(8,5),(11,2),(13,3),(14,5),(11,5),(10,12),
                   (7,13),(4,12),(4,5),(2,6)],fill=fabric[3])
        d.line([(2,3),(4,2),(7,5),(8,5),(11,2),(13,3)],fill=facing[4],width=2 if i==3 else 1)
        d.line([(5,7),(7,8),(10,6)],fill=fabric[1])
        d.line([(5,10),(7,11),(10,9)],fill=fabric[4])
        d.line([(5,12),(8,13),(10,12)],fill=facing[2])
        if i == 3: d.polygon([(7,4),(9,6),(7,8),(5,6)],fill=CRIMSON[3])
        if i == 1:
            for x,y in [(3,5),(4,6),(3,8),(5,9)]: d.point((x,y),fill=HEXLIGHT[4])
        save(im,"item/"+form+".png")


if __name__ == "__main__":
    for form in FORMS:
        for slim in (False,True):
            skin(form, slim)
    inventory()
