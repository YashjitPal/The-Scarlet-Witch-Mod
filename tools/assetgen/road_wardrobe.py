"""Player-only Road outfits, painted on vanilla wide and slim UVs."""
from PIL import Image, ImageDraw
from road_witches import ROOT, RIO_BONE, RIO_SKULL, pixel_tile

DEST = ROOT / "entity/costume/road"
# Shadow, cloth, highlight, contrast, piping, hardware, trousers, boots.
COLORS = {
    "apron":     "403739 715044 98715a 748f83 b4c7a5 f3ca89 544450 382e35",
    "moonwater": "423652 775879 ae87a7 dcaab3 e4d9c7 f6f3df 76566d 4d3b50",
    "tour":      "292e45 414c68 61788b a63b48 e4a34f fce2a0 3b374a 282631",
    "firewatch": "493637 9b4839 c06043 443e4b e9a756 f7d694 484653 302b39",
    "salon":     "422d42 713e58 96556e c09581 e7bd79 f8e1a7 654053 402f39",
    "stargazer": "272d46 384c67 526d80 664a68 b99757 eed79b 443b54 2b3041",
    "tailcoat":  "202c2b 34473c 526554 7b8580 a6ad96 e5d6ba 343d3a 24272a",
}
# Eight-column front and back panels. Dots expose the wearer's own skin.
PANELS = {
    "apron": (
        "vctvvtcv vctvvtcv vcchhccv vchhhhcv vchchccv vcchhccv vcchhhcv vcchhhcv dtcttctd cchhhhcc chhhchhc chtttthc",
        "vvtvvtvv hvcttchv vhvvvvhv vvhvvhvv vhvvvvhv vvvhhvvv vhvvvvhv vvvvvvvv tttddttt vvvccvvv vvvchcvv vvvvccvv"),
    "moonwater": (
        "chv..vhc chv..vhc cvvtgvvc chvvvvtc chhtvtvc cchhtvvc ccchhtvc vccchhtv tvccchtv ttvtvttt cchhhvvc cchhhvvc",
        "hcchhcch vhcttchv vhcttchv chvttvhc chvtgvhc chhvthhc cchhhhhc ccchhccc tvtvvtvt hchhhchh hcvhhvch hcvhhvch"),
    "tour": (
        "ctc..ctc tchtthct cchvvhcc cvhvvhvc cvvghvvc cdhvvhdc cthvvhtc cdchvhdc ccdhvhdc dtdggdtd ccdvvhcc dccvvccd",
        "cttctttc thhcccht ccdggdcc cdgvvgdc cgvvvvgc cdgvvgdc ccgtvgcc ccdvgdcc ccdgccdc hcccchhc ttcccttc dddddddd"),
    "firewatch": (
        "dvcddcvd ccchhccc hcchhcch ctcttctc ggchhcgg ccchhcch dddhhddd ccchhccc tttttttt tggttggt ccchhccc dddhhddd",
        "ddhvvhdd hhccccch cchhhccc ccttttcc cctggtcc cttggttc cccttccc cccccchc tttttttt tggttggt cchccchc ddhccchd"),
    "salon": (
        "vhv..vhv vvh..hvv vvhtthvv cvhgghvc chvggvhc chtvvthc cchhhhcc cccghccc tcchhgct tttggttt chhhchhc hcvhhvch",
        "hvvvvvvh hvhvvhvh cvvvvvvc chvvvvhc cchvvhcc ccchhccc cchcchcc ccchhccc ctchhctc tttggttt chhhchhc hcvhhvch"),
    "stargazer": (
        "chv..vhc cchvvhcc chhtthhc ccccgtcc cctthtcc cccchtcc cvvchthc chcvhthc tttggttt vccvvtcv ccvvvtcc cvvchtcc",
        "chhhcchh cgtccchc ccttccgc cccttgcc ccgctccc ctccctcc cgccctgc cccttccc cctcccgc chgccchc ctcttctc ttcggctt"),
    "tailcoat": (
        "cvt..tvc chvggvhc chvbbvhc cchvvhcc ccvtthcc cctghhcc cchvvhcc cdtggtdc ccdvvdcc cdcttcdc ccdppdcc cdppppdc",
        "dhcddchd chhddhhc cchddhcc cchddhcc ccchhccc hccddcch chcddchc cchddhcc dctggtcd cccddccc cchddhcc chhddhhc"),
}

def detail_map(name, colors):
    image = Image.new("RGB", (64,64))
    pen = ImageDraw.Draw(image)
    for i, (base, fold, seam) in enumerate([("c","h","d"), ("v","c","h"), ("t","g","h"), ("g","t","v")]):
        y = i * 16
        pen.rectangle((0,y,63,y+15), fill=colors[base])
        for x in range(-8,64,8):
            pen.line([(x,y),(x+1,y+4),(x,y+9),(x+1,y+15)],fill=colors[fold])
            pen.line([(x+4,y+6),(x+5,y+11),(x+4,y+14)],fill=colors[seam])
    if name == "stargazer":
        for xy in [(3,3),(5,4),(9,6),(11,5),(15,3),(7,9),(2,8)]:
            pen.point(xy,fill=colors["g"])
    image.save(DEST / (name+"_details.png"))

def outfit(name, slim):
    color = dict(zip("dchvtgpb", ["#"+v for v in COLORS[name].split()]))
    image = Image.new("RGBA",(64,64))
    pen = ImageDraw.Draw(image)
    def box(x,y,w,h,key):
        pen.rectangle((x,y,x+w-1,y+h-1),fill=color[key])
    box(16,16,24,16,"c")
    for x in (16,28):
        box(x,20,1,12,"d")
        box(x+2,21,1,7,"h")
    for rows,x in zip(PANELS[name], (20,32)):
        tile = pixel_tile(rows.split(),color)
        assert tile.size == (8,12)
        image.paste(tile,(x,20))
    w = 3 if slim else 4
    for ax,ay in ((40,16),(32,48)):
        circumference = 8+2*w
        length = {"apron":8,"tour":9}.get(name,10)
        sleeve = "v" if name == "apron" else "c"
        box(ax+4,ay,w,4,sleeve)
        box(ax,ay+4,circumference,length,sleeve)
        box(ax+4,ay+4,w,1,"h")
        box(ax+3+w,ay+5,1,length-2,"d")
        box(ax,ay+length+2,circumference,2,"v" if name in ("tour","salon","moonwater") else "h")
        box(ax+4,ay+length+3,w,1,"t")
        if name == "firewatch":
            box(ax,ay+8,circumference,2,"t")
            box(ax+4,ay+8,w,1,"g")
        elif name in ("stargazer","tour"):
            box(ax+4,ay+6,1,1,"g")
            box(ax+5,ay+7,1,1,"t")
    for (lx,ly), outside in zip(((0,16),(16,48)), (0,3)):
        box(lx,ly,16,16,"p")
        box(lx+4+outside,ly+4,1,8,"h" if name in ("moonwater","salon","tailcoat") else "d")
        box(lx+12+outside,ly+5,1,6,"d")
        boots = 5 if name in ("tour","firewatch","stargazer") else 3
        box(lx,ly+16-boots,16,boots,"b")
        box(lx+4,ly+16-boots,4,1,"d")
        box(lx+4+outside,ly+17-boots,1,1,"t")
        if name in ("moonwater","salon","stargazer","apron"):
            height = {"moonwater":8,"salon":8,"stargazer":7,"apron":5}[name]
            box(lx+4,ly+4,4,height,"c" if name != "apron" else "h")
            box(lx+4+outside,ly+4,1,height,"h" if name != "apron" else "c")
            box(lx+4,ly+3+height,4,1,"t")
        if name == "firewatch":
            box(lx,ly+9,16,1,"t")
        if name == "tour":
            for dy in (6,9,12):
                box(lx+4+outside,ly+dy,1,1,"g")
    if name in ("apron","tour","firewatch","tailcoat"):
        for x in (20,26):
            box(x,44,2,1,"t" if name == "tailcoat" else "d")
    if name == "moonwater":
        for x in range(8):
            box(20+x,36+x,1,2,"v")
            box(20+x,37+x,1,1,"t")
    suffix = "_slim" if slim else ""
    image.save(DEST / (name+suffix+".png"))
    if name == "tailcoat":
        masked = image.resize((128,128), Image.Resampling.NEAREST)
        apply_skull(masked)
        masked.save(DEST / ("tailcoat_skull"+suffix+".png"))
    if not slim:
        detail_map(name,color)

def apply_skull(image):
    image.alpha_composite(pixel_tile(RIO_SKULL,RIO_BONE),(80,16))
    cheek = pixel_tile(("vna...", "vlav..", "vnbdv.", ".vddv.", "..vv.."), RIO_BONE)
    image.alpha_composite(cheek,(96,26))
    image.alpha_composite(cheek.transpose(Image.Transpose.FLIP_LEFT_RIGHT),(74,26))

def build():
    for slim in (False,True):
        for name in PANELS:
            outfit(name,slim)
        suffix = "_slim" if slim else ""
        crowned = Image.open(DEST / ("rio_crowned"+suffix+".png")).convert("RGBA")
        apply_skull(crowned)
        crowned.save(DEST / ("rio_crowned_skull"+suffix+".png"))
        veil = Image.open(DEST / ("rio_veiled"+suffix+".png")).convert("RGBA")
        # The player's mourning veil is geometry; its only head texels are the skull.
        veil.paste((0,0,0,0),(0,0,128,32))
        veil.save(DEST / ("rio_veiled_open"+suffix+".png"))

if __name__ == "__main__":
    build()
