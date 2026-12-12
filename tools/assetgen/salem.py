"""Generate Salem's hooded habits and the witch spawn eggs at native Minecraft scale."""
import json
from pathlib import Path
from PIL import Image, ImageDraw, ImageColor

ASSETS = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/scarlet"
MEMBERS = {
    "vertigo": ("#ac9680", ("x...x","xx.xx",".xxx.",".xxx.","x.x.x")),
    "coyote":  ("#aa8e72", ("x...x","xx.xx",".x.x.",".xxx.","..x..")),
    "crow":    ("#819ba4", ("...xx","..xx.","xxx..",".xx..","..x..")),
    "fox":     ("#b47c61", ("x...x",".xxx.","xxxxx",".x.x.","..x..")),
    "owl":     ("#b2ac8c", ("x...x","xxxxx","x.x.x",".xxx.","..x..")),
    "rat":     ("#a58d9b", ("..xx.",".x..x","xx.x.","xx...","..xxx")),
    "snake":   ("#92a389", (".xxxx","xx...",".xxx.","...xx","xxxx.")),
}
VISITORS = {"wandering_witch":("#587975","#b4d9cb"), "alice":("#925345","#e7ad68"),
            "jen":("#b97b90","#f3d1cd"), "lilia":("#80623d","#e5bd71"), "rio":("#344a3f","#ccc6a4")}

def store_png(image, relative):
    path = ASSETS / "textures" / relative
    path.parent.mkdir(parents=True,exist_ok=True)
    image.save(path)

def emblem(draw, pattern, x, y, color):
    for dy,row in enumerate(pattern):
        for dx,ch in enumerate(row):
            if ch == "x": draw.point((x+dx,y+dy), fill=color)

# Shadow, body cloth, raised fold and trim. The veil and the member's emblems retain their own inks.
PERIOD_CLOTH = {
    "1950s": ("#242327", "#48454a", "#716e74", "#d3cbc0"),
    "1960s": ("#202932", "#354958", "#54717a", "#bccec4"),
    "1970s": ("#33272b", "#65443e", "#967155", "#d2aa70"),
    "1980s": ("#262236", "#4b3555", "#745477", "#c087a2"),
    "2000s": ("#20262a", "#3a454a", "#586568", "#9b9f98"),
    "present": ("#172829", "#304849", "#4e6563", "#8da99c"),
}

def period_robe(original, member, color, pattern, era, inks):
    im = original.copy()
    d = ImageDraw.Draw(im)
    shadow, cloth, fold, trim = inks
    shades = [ImageColor.getrgb(ink) for ink in (shadow,cloth,fold)]
    ramp = []
    for value in range(256):
        low = 0 if value < 128 else 1
        t = (value - 128*low)/127
        ramp.append(tuple(round(a+(b-a)*t) for a,b in zip(shades[low],shades[low+1])))
    for box in ((0,16,64,32), (84,0,112,16), (64,20,112,75), (0,82,52,101)):
        for y in range(box[1],box[3]):
            for x in range(box[0],box[2]):
                r,g,b,a = original.getpixel((x,y))
                if not a: continue
                # Preserve the existing lighting painted into the pleats and the lip of the hood.
                tone = max(0, min(255, (g-18)*6))
                d.point((x,y), fill=ramp[tone])

    # The custom ring mesh uses the same 48-texel strip on its front and back.
    for x in range(48):
        u = 64 + x
        center = min(x, 47-x)
        if era == "1950s":
            # A pale, curved collar and checked wool at the skirt hem.
            depth = 25 + min(6,center//2)
            d.line((u,23,u,depth),fill=trim)
            d.point((u,depth+1),fill=fold)
            for y in range(60,71):
                if x%6==0 or y%6==1: d.point((u,y), fill=fold)
        elif era == "1960s":
            # Geometric color blocking on a capelet and a double band around the hem.
            y = 27 + center//4
            d.line((u,y,u,y+3),fill=trim)
            for y in (62,63,68): d.point((u,y),fill=trim)
        elif era == "1970s":
            # Woven chevrons and a short fringe on the shawl.
            v = abs(4-x%8)
            for y in (25,29,63,67): d.point((u,y+v),fill=trim)
            if x%3==0: d.line((u,35,u,38),fill=fold)
        elif era == "1980s":
            # Broad satin revers against a dark shoulder and an asymmetric skirt band.
            y = 22 + min(10,center)
            d.line((u,y,u,y+3),fill=fold)
            d.point((u,y+4),fill=trim)
            d.line((u,64+x//9,u,66+x//9),fill=fold)
        elif era == "2000s":
            # A waxed long coat with narrow topstitching and a storm flap.
            y = 32 + center//7
            d.line((u,y,u,y+1),fill=shadow)
            if x%4 < 2: d.point((u,y-1),fill=trim)
            if center in (1,2): d.line((u,42,u,71),fill=fold)
        else:
            # Overlapping panels with a single sage binding.
            y = 24 + (x//3)%12
            d.line((u,y,u,y+2),fill=fold)
            d.point((u,y+3),fill=trim)
            if center in (4,5): d.line((u,46,u,71),fill=fold)
    # The badge sits on a visible shoulder facet, echoed at the hem.
    for u in (66,102):
        emblem(d,pattern,u,27,color)
        emblem(d,pattern,u,61,color)
    emblem(d,pattern,21,23,color)
    d.line((24,90,45,90),fill=trim)
    store_png(im, f"entity/salem/{era}/{member}.png")

def robe(member, color, pattern):
    im = Image.new("RGBA",(128,128))
    d = ImageDraw.Draw(im)
    cloth = ("#141820","#1c2029","#242934","#2b323c","#323a45","#262c36")
    for bounds in ((0,0,32,16),(0,16,64,32),(0,82,52,101)):
        x0,y0,x1,y1 = bounds
        for y in range(y0,y1):
            for x in range(x0,x1):
                d.point((x,y),fill=cloth[(x//2+(y//6 if y<16 else 0))%6])
    d.rectangle((8,8,15,15),fill="#272b31")
    for ax in (40,):
        d.rectangle((ax,28,ax+15,31),fill="#48464a")
        d.line((ax+4,29,ax+7,29),fill="#797273")
    # Restrict the exposed face to the brow and eyes. The lower half is gathered silk.
    mask = (
        "...ssddddddss...", "..sddhhllhhdds..", ".sddhllllllhhds.",
        ".sdhhllllllhhds.", ".dhsssbhhbssshd.", ".dhLWihllhiWLhd.",
        ".sdsbbhllhbbsds.", ".sddvvhhllvvdds.", ".svvttvvvvttvvs.",
        ".sttffttttfftts.", ".stfffttttfffts.", ".sdtttfffvtttds.",
        ".sdtvvvttttvvds.", ".sddtttfftttdss.", ".ssddtffttddsss.",
        ".sssddtttddsss..")
    palette={".":"#17191f","s":"#2a2a32","d":"#343138","h":"#575057",
             "l":"#766d70","b":"#45434b","W":"#f2efe2","L":"#b4b7bc","i":"#65646d",
             "v":"#67616b","t":"#49464f","f":"#35353f"}
    for y,row in enumerate(mask):
        for x,mark in enumerate(row): d.point((64+x,y),fill=palette[mark])
    # Tonal embroidery follows the right temple and ends at the gathered edge.
    emblem(d,pattern,74,7,"#55515a")
    d.point((77,7),fill=color)
    for x in range(84,112):
        for y in range(16):
            base=("#222730","#282d37","#2e333d","#313640","#2b303a","#252a33")[(x//3+y//8)%6]
            if x<90: base=("#10131a","#141820","#1a1e26")[(x//2+y//5)%3]
            if 90<=x<98 and y==3: base="#393f48"
            d.point((x,y),fill=base)
    # Each strip traverses a facet. Long highlights follow the grain down the pleats.
    for y in range(20,75):
        for x in range(48):
            if y < 40:
                stripe=(y+(x//5))%7
                tone=("#181d26","#232a35","#363d49","#303743","#272e39","#222833","#20252e")[stripe]
            else:
                phase=(x+(y-40)//14)%8
                tone=("#171c24","#202632","#2b323e","#363d49","#2b313c","#252b34","#212630","#1c2029")[phase]
                if y in (69,70): tone=("#40454e","#303640")[(x//4)%2]
            d.point((64+x,y),fill=tone)
    d.rectangle((52,81,62,90),fill="#45444b")
    d.rectangle((52,81,54,83),fill="#55555c")
    d.point((53,82),fill=color)
    emblem(d,pattern,21,23,color)
    store_png(im, f"entity/salem/{member}.png")
    for era,inks in PERIOD_CLOTH.items():
        period_robe(im,member,color,pattern,era,inks)

def egg(name, shell, spots, mark=None):
    im = Image.new("RGBA",(16,16))
    d = ImageDraw.Draw(im)
    d.polygon([(6,1),(9,1),(11,3),(13,7),(14,10),(13,13),(11,15),(5,15),(2,13),(1,10),(3,5)],fill="#29252b")
    d.polygon([(6,2),(9,2),(11,5),(13,9),(13,11),(11,13),(9,14),(5,13),(3,11),(3,8),(4,5)],fill=shell)
    for rect in ((6,3,7,4),(3,8,4,9),(10,11,11,12),(5,12,6,12)):
        d.rectangle(rect,fill=spots)
    if mark: emblem(d,mark,6,6,spots)
    else: d.polygon([(8,6),(10,7),(9,9),(7,9),(6,7)],fill=spots)
    key=name+"_spawn_egg"
    store_png(im, f"item/{key}.png")
    for path, data in ((ASSETS/"models/item"/(key+".json"),{"parent":"minecraft:item/generated","textures":{"layer0":"scarlet:item/"+key}}),
                       (ASSETS/"items"/(key+".json"),{"model":{"type":"minecraft:model","model":"scarlet:item/"+key}})):
        path.write_text(json.dumps(data,indent=2)+"\n",encoding="utf-8")

if __name__ == "__main__":
    for name,(color,pattern) in MEMBERS.items():
        robe(name,color,pattern)
        egg("salem_"+name,"#414046",color,pattern)
    for name,(shell,spots) in VISITORS.items(): egg(name,shell,spots)
