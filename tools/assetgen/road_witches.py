"""Paint the 64px Road skins and their 16px inventory and wheel art."""
from pathlib import Path
import json
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/scarlet/textures"
ROSTER = [
  [
    "alice",
    "wu_amulet",
    [
      "ember_chord",
      "warding_verse",
      "cinder_step",
      "countermelody",
      "ring_of_fire",
      "ballad_ward"
    ]
  ],
  [
    "jen",
    "kale_vial",
    [
      "caustic_splash",
      "healing_draught",
      "moonwater",
      "sleeping_mist",
      "quicksilver",
      "unbinding_bath"
    ]
  ],
  [
    "lilia",
    "calderu_deck",
    [
      "ace_of_swords",
      "high_priestess",
      "three_of_pentacles",
      "reversed_tower",
      "wheel_of_fortune",
      "death_reversed"
    ]
  ],
  [
    "rio",
    "vidal_flower",
    [
      "thorn_knife",
      "green_bind",
      "grave_bloom",
      "reaping_touch",
      "wild_growth",
      "deaths_harvest"
    ]
  ]
]
# Base skin, shadow, highlight, hair, hair highlight, coat, coat shadow, trim and lining.
PALETTES = {
    "alice": ("cc9679","a16c5e","ebbb99","282028","643744","703432","432830","f49a55","34333e"),
    "jen": ("a46f54","754a40","c99272","29252c","594144","d08a99","995d76","f4d0bd","e7b5b7"),
    "lilia": ("c89a78","966f59","edbf98","504044","a9957d","896936","4d4448","e4c47e","7a4257"),
    "rio": ("c8a183","8f715f","e6bb99","282b2b","454642","3e5648","242f31","aac382","282c30"),
}
def save(im,path):
    dest = ROOT / path
    dest.parent.mkdir(parents=True, exist_ok=True)
    im.save(dest)

# Only the bone details use half texels. Rio's own face uses vanilla's eight-pixel grid.
RIO_PORTRAIT = (
    "HhHHhhHH",
    "HhhhsSHh",
    "HhsSSSSh",
    "hsSSSSSs",
    "sWiSSiWs",
    "SSSSSSSS",
    "sSSmmSSS",
    "ssSSSSss",
)
RIO_SKIN = {
    "H":"#26212a","h":"#413136","s":"#c0967e","S":"#dbb299",
    "W":"#f7edda","i":"#544035","m":"#c1877c",
}

# Front and side of the same outer head shell. Transparent brow and eye openings
# keep the wearer's gaze visible. The nose cavity tapers into the upper jaw.
RIO_SKULL = (
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    ".......vv.......",
    ".......an.......",
    ".vdb..vnXv..bdv.",
    "dalllnnaXXnlllad",
    ".vXXbdlaaaldXXv.",
    "..vxvialalaivx..",
    "..vbdadxaxdbbv..",
    "...dbalalanbd...",
    "....vblaaalv....",
)
RIO_BONE = {"v":"#594841","d":"#736158","b":"#907967","n":"#ad9580",
            "a":"#c1aa8e","l":"#d0bca0","i":"#e3d0b1","x":"#473a38","X":"#30282a"}

RIO_BODICE = (
    "hrd..........drh",
    "hllrd......drllh",
    "drhllhd..dhllhrd",
    "ddrrrhhdhhrrrddd",
    "dhrddrhllhrddrhd",
    "drhlrdrhhrrrlhrd",
    "ddrhllrhhrlhhrdd",
    "dhrddrhllhrddrhd",
    ".dhlrdrhhrdrlhd.",
    "..drhlrhhrrlhd..",
    "...ddrhllhrdd...",
    ".....drhhrd.....",
    "......dhhd......",
    ".......hh.......",
    ".......dd.......",
)

def pixel_tile(rows, colors):
    tile = Image.new("RGBA", (len(rows[0]), len(rows)))
    for y,row in enumerate(rows):
        assert len(row) == tile.width, row
        for x,key in enumerate(row):
            if key != ".":
                tile.putpixel((x,y), tuple(bytes.fromhex(colors[key][1:])) + (255,))
    return tile

def save_road_skin(image, who, look, slim, player=False):
    if who == "rio":
        image = image.resize((128,128), Image.Resampling.NEAREST)
        if not player:
            face = pixel_tile(RIO_PORTRAIT, RIO_SKIN).resize((16,16), Image.Resampling.NEAREST)
            image.paste(face, (16,16))
        if look in ("rio_death","rio_veiled"):
            skull = pixel_tile(RIO_SKULL, RIO_BONE)
            image.alpha_composite(skull, (80,16))
            # The cheek arch turns the corner toward the ear, one texel lower at the hinge.
            sides = pixel_tile(("vna...", "vlav..", "vnbdv.", ".vddv.", "..vv.."), RIO_BONE)
            image.alpha_composite(sides, (96,26))
            image.alpha_composite(sides.transpose(Image.Transpose.FLIP_LEFT_RIGHT), (74,26))
    folder = "entity/costume/road/" if player else "entity/road/"
    save(image, folder + look + ("_slim" if slim else "") + ".png")

def skin(who, slim):
    skin, shadow, light, hair, lock, coat, dark, trim, lining = ["#"+c for c in PALETTES[who]]
    im=Image.new("RGBA",(64,64))
    d=ImageDraw.Draw(im)
    def rect(x,y,w,h,c): d.rectangle((x,y,x+w-1,y+h-1),fill=c)
    def line(points,c): d.line(points,fill=c)
    # Head, ears and a separate fringe painted on the hat UV.
    rect(0,0,32,16,hair)
    for x in range(0,32,3):
        rect(x,8+x%3,1,4+(x%4),lock)
    rect(8,8,8,8,skin)
    rect(8,14,8,2,shadow); rect(10,14,4,2,skin)
    rect(9,12,2,1,light); rect(13,12,2,1,light)
    rect(10,12,1,1,hair); rect(13,12,1,1,hair)
    rect(11,14,2,1,shadow)
    for side in [9,13]: rect(side,11,2,1,hair)
    fringe={"alice":[4,3,2,1,1,1,2,3],"jen":[2,2,1,1,1,1,2,2],
            "lilia":[4,2,3,2,1,2,3,4],"rio":[8,3,2,2,2,2,3,8]}[who]
    for x,h in enumerate(fringe):
        rect(8+x,8,1,h,hair); rect(40+x,8,1,max(1,h-1),dark if who=="rio" else lock)
    if who=="alice":
        for x,y in [(40,10),(41,9),(42,8),(46,8),(47,9)]: rect(x,y,1,2,"#ab594d")
        rect(8,14,1,2,"#7e413d");rect(15,13,1,3,hair)
    elif who=="jen":
        for x in (8,12):
            d.rectangle((x,11,x+3,13),outline="#954f66"); rect(x+1,12,1,1,"#eab9b8")
        rect(8,14,1,2,trim);rect(15,14,1,2,trim)
        for x in (32,35,38,49,53,57,60):rect(x,9+x%2,2,4,lock)
    elif who=="lilia":
        for x in (32,35,38,40,46,49,52,55,59):
            rect(x,9+x%3,2,3,lock);rect(x,9+x%3,1,1,"#c2ad96")
        rect(8,14,1,1,trim);rect(15,14,1,1,trim);rect(9,13,1,1,shadow)
    else:
        rect(32,0,32,8,dark); rect(32,8,8,8,coat);rect(48,8,16,8,dark)
        line([(40,14),(40,10),(43,8),(45,8),(47,11),(47,15)],coat)
        rect(39,13,2,3,dark);rect(47,12,2,4,dark)
    # Body base and jacket layer, including back and side panels.
    rect(16,16,24,16,dark);rect(20,20,8,12,lining);rect(32,20,8,12,coat)
    for x in (20,27,32,39):rect(x,20,1,12,dark)
    rect(22,20,4,2,skin)
    for x in (20,26):rect(x,36,2,10,coat)
    rect(16,43,24,1,dark)
    if who=="alice":
        line([(20,36),(22,38),(21,39),(24,42)],trim);line([(27,36),(25,39),(24,40)],dark)
        rect(16,43,24,2,coat);rect(24,43,2,1,"#d6a06b")
        line([(33,37),(36,40),(38,37)],trim); rect(23,23,2,2,"#bf8245")
    elif who=="jen":
        d.polygon([(20,36),(23,36),(24,40),(22,43),(20,42)],fill="#efb6b6")
        d.polygon([(27,36),(26,36),(24,40),(25,42),(27,39)],fill="#ad677c")
        rect(16,44,24,1,trim);rect(21,45,2,3,coat);rect(25,45,2,3,coat)
        for y in (40,42,44):rect(24,y,1,1,"#77515d")
    elif who=="lilia":
        for x in range(8):
            length=4+min(x,7-x)
            rect(20+x,36,1,length,coat);rect(20+x,34+length,1,1,trim)
            rect(32+x,36,1,length+1,coat);rect(32+x,36+length,1,1,trim)
        for x in (20,22,25,27):rect(x,43+(x%2),1,2,lining)
        rect(24,39,1,2,"#f1d392");rect(23,41,3,1,trim)
    else:
        for x in range(8):
            h=2+abs(3-x)
            rect(20+x,36,1,h,coat); rect(32+x,36,1,h+2,dark)
        line([(20,36),(22,38),(21,40),(24,42),(24,46)],trim)
        line([(27,36),(25,39),(26,40),(24,42)],"#76916b")
    width=3 if slim else 4
    for ax,ay in ((40,16),(32,48)):
        rect(ax,ay,8+width*2,16,coat);rect(ax,ay+12,8+width*2,4,skin)
        rect(ax,ay+11,8+width*2,1,trim);rect(ax+4,ay+14,1,2,shadow)
        for y in (6,9):rect(ax+4,ay+y,width-1,1,dark)
        if who=="rio":rect(ax,ay+13,8+width*2,3,dark)
    for lx,ly in ((0,16),(16,48)):
        cloth=lining if who=="jen" else dark
        rect(lx,ly,16,16,cloth);rect(lx+4,ly+4,2,7,coat)
        rect(lx,ly+12,16,4,"#373036");rect(lx+4,ly+13,4,1,shadow)
        if who in ("rio","lilia"):rect(lx,ly+6,16,1,trim);rect(lx+6,ly+7,1,4,coat)
    if who != "rio":
        # Shoulder stitching, sleeve seams, boot soles and a house motif down the back.
        for ax,ay in ((40,16),(32,48)):
            rect(ax+4,ay+4,width,1,lining)
            rect(ax+3+width,ay+5,1,6,dark)
            rect(ax+4,ay+8,1,1,trim)
        for lx,ly in ((0,16),(16,48)):
            rect(lx,ly+15,16,1,dark)
            rect(lx+4,ly+8,1,3,lining)
        if who == "alice":
            line([(32,22),(35,25),(37,22),(35,23)],"#c16d51")
            line([(34,26),(36,28),(38,25)],trim)
            for x in (21,26): rect(x,26,2,1,"#b87862")
        if who == "jen":
            line([(22,22),(24,25),(26,22)],"#f4cfc5")
            rect(32,26,8,1,"#c78290")
            for x in (21,26): rect(x,28,2,2,"#ad6a82")
        if who == "lilia":
            for x in (20,23,26,32,35,38):
                rect(x,26+(x%2),1,2,trim)
                rect(x,29,2,1,"#ad8057")
    save_road_skin(im, who, who, slim)
    player_outfit(im, who, slim)
    if who=="rio":
        rio_finale(im,slim)
        save_road_skin(im, who, "rio_death", slim)
        player_outfit(im, who, slim, visage=True)

def player_outfit(npc, who, slim, visage=False):
    outfit = npc.copy()
    # Keep the NPC portrait on the mob. Only worn accessories occupy the player's hat layer.
    outfit.paste((0,0,0,0), (0,0,64,16))
    draw = ImageDraw.Draw(outfit)
    if who == "rio":
        outfit.paste(npc.crop((32,0,64,16)), (32,0))
    elif who == "jen":
        # At eight pixels across, half-rims leave both eyes and the wearer's cheeks visible.
        draw.line((36,11,51,11), fill="#ab7584")
        for x in (40,47):
            draw.point((x,12), fill="#794a60")
        for x in (41,46):
            draw.point((x,13), fill="#d8a5a9")
    elif who == "lilia":
        for x in (40,47):
            draw.point((x,14), fill="#e4c47e")
    outfit.paste((0,0,0,0), (22,20,26,22))
    width = 3 if slim else 4
    for x,y in ((40,16),(32,48)):
        # The palm end cap sits at the top of the UV island, apart from the wrist.
        bottom = (x+4+width,y,x+4+2*width,y+4)
        outfit.paste("#242f31" if who == "rio" else (0,0,0,0), bottom)
        outfit.paste((0,0,0,0), (x,y+12,x+8+2*width,y+(13 if who == "rio" else 16)))
    look = "rio_death" if visage else who
    save_road_skin(outfit, who, look, slim, player=True)

def rio_finale(original, slim):
    skin = "#c8a183"
    clear = (0,0,0,0)
    for veiled in (False,True):
        npc = original.copy()
        d = ImageDraw.Draw(npc)
        d.rectangle((0,0,31,15),fill="#272326")
        d.rectangle((32,0,63,15),fill=clear)
        if not veiled:
            for x in (34,37,49,51,54,57,61):
                d.rectangle((x,9+(x%2),x+1,15),fill="#393033")
            for x in (0,2,5,17,20,23,25,28,30):
                d.line([(x,9),(x,11),(x+1,13),(x,15)],fill="#3e3337")
        # Open shoulders and waist, a ribbed bodice, detached sleeves and a dark split skirt.
        d.rectangle((16,16,39,31),fill="#1d2829")
        d.rectangle((16,25,39,28),fill=skin)
        d.rectangle((16,29,39,31),fill="#222b29")
        d.rectangle((16,32,39,47),fill=clear)
        for x in (20,32):
            d.line([(x,20),(x+3,23),(x+7,20)],fill="#52645a")
            d.line([(x,23),(x+3,25),(x+6,23)],fill="#354b43")
            d.rectangle((x+3,25,x+4,29),fill="#253830")
            d.line([(x,29),(x+3,31),(x+7,29)],fill="#566754")
        w=3 if slim else 4
        for x,y in ((40,16),(32,48)):
            d.rectangle((x,y,x+7+2*w,y+15),fill=skin)
            d.rectangle((x,y+8,x+7+2*w,y+12),fill="#2d3734")
            d.line((x+4,y+8,x+3+w,y+8),fill="#566659")
        for x,y in ((0,16),(16,48)):
            d.rectangle((x,y,x+15,y+15),fill="#22272a")
            for k in (2,6,12):
                d.line([(x+k,y+4),(x+k+1,y+8),(x+k,y+14)],fill="#39433f")
        outfit=npc.copy()
        outfit.paste(clear,(0,0,64,16))
        # A charcoal mesh lining under the player's openwork bodice covers shirts printed onto skins.
        outfit.paste("#353633",(16,25,40,29))
        mesh=ImageDraw.Draw(outfit)
        for x in range(16,40,2):
            mesh.point((x,26+(x//2)%2),fill="#515148")
        for x in (20,32):
            outfit.paste("#253830",(x+3,25,x+5,29))
        for x,y in ((40,16),(32,48)):
            outfit.paste("#2e3131",(x,y,x+8+2*w,y+8))
            mesh.line([(x+4,y+4),(x+3+w,y+6),(x+4,y+7)],fill="#526053")
            outfit.paste(clear,(x,y+13,x+8+2*w,y+16))
            outfit.paste(clear,(x+4+w,y,x+4+2*w,y+4))
        if veiled:
            for img in (npc,outfit):
                jaw=ImageDraw.Draw(img)
                for ax,ay in ((40,16),(32,48)):
                    # A dark shoulder cape and gauze sleeves cover the shirt under the mourning veil.
                    jaw.rectangle((ax,ay,ax+7+2*w,ay+7),fill="#29272b")
                    jaw.line((ax+4,ay+5,ax+3+w,ay+6),fill="#494146")
                    jaw.point((ax+4,ay+7),fill="#665649")
                jaw.rectangle((16,25,39,28),fill="#302d30")
                for x in (20,32):
                    jaw.line([(x,25),(x+3,28),(x+7,25)],fill="#4b5148")
                    jaw.point((x+3,27),fill="#7e7861")
        look = "rio_veiled" if veiled else "rio_crowned"
        save_road_skin(npc, "rio", look, slim)
        save_road_skin(outfit, "rio", look, slim, player=True)

def details():
    materials = {
        "lilia": ("947448","653c4b","caa66d","f4dc95"),
        "alice": ("824538","472e33","c0884e","f5a652"),
        "jen": ("ce919b","96586f","b6845d","b2dfce"),
        "rio": ("35483d","252d32","74836a","a1b783"),
        "rio_final": ("25282b","302f36","354a40","81998b")}
    for who,bands in materials.items():
        im=Image.new("RGB",(64,64))
        draw=ImageDraw.Draw(im)
        for band,base in enumerate(bands):
            rgb=tuple(bytes.fromhex(base))
            for y in range(16):
                for x in range(64):
                    # Fold highlights stay in groups rather than individual noise pixels.
                    shift=(0,0,-6,-6,3,8,4,0)[(x+(y//5 if band!=2 else y//2))%8]
                    if who=="rio_final" and band<2:
                        if (x-y//3)%8==2 and y%7 in (2,3,4): shift+=17
                        if (x+y//3)%9==0 and y%5==2: shift+=11
                    if band==2 and (x+y)%7 in (1,2): shift+=18
                    if band==3 and x%6==1 and y%8<5: shift+=24
                    draw.point((x,band*16+y),fill=tuple(max(0,min(255,v+shift)) for v in rgb))
        if who=="rio_final":
            for x in range(32,60):
                for y in range(48,64):
                    shade=("#211e22","#2b262a","#392e33","#30292d","#292326")[(x+y//5)%5]
                    draw.point((x,y),fill=shade)
            im=im.convert("RGBA")
            plate=pixel_tile(RIO_BODICE,{"d":"#202a2b","r":"#30403c","h":"#465950","l":"#667869"})
            # 16 x 15 x 1 cuboid UV, including the half-texel return at each edge.
            im.paste((0,0,0,0),(28,0,62,16))
            im.paste(plate,(29,1))
            im.paste(plate.transpose(Image.Transpose.FLIP_LEFT_RIGHT),(46,1))
            im.paste(plate.crop((0,0,1,15)),(28,1))
            im.paste(plate.crop((15,0,16,15)),(45,1))
            im.paste(plate.crop((0,0,16,1)),(29,0))
            im.paste(plate.crop((0,14,16,15)),(45,0))
        save(im,"entity/costume/road/"+who+"_details.png")

def death_props():
    # Display-only held models. A single block-scale palette is shared by petals, stone and patinated metal.
    colors=["332e31","53443c","23382e","40594b","647768","89978a","c3c1a8","ece4bd","f7eecf","b6a169"]
    tex=Image.new("RGB",(16,16))
    draw=ImageDraw.Draw(tex)
    for i,c in enumerate(colors):
        x=(i%5)*3; y=(i//5)*7
        draw.rectangle((x,y,x+2,y+6),fill="#"+c)
    save(tex,"item/death_props.png")
    assets=ROOT.parent
    def piece(a,b,swatch):
        x=(swatch%5)*3; y=(swatch//5)*7
        face={"uv":[x,y,x+2,y+4],"texture":"#palette"}
        return {"from":a,"to":b,"faces":{side:face for side in ("up","down","north","south","east","west")}}
    blade=[piece((7,1,7),(8.6,6.5,8.6),1),piece((6.4,5.5,6.9),(9.7,6.7,8.7),3),
           piece((5.8,6.25,7.1),(6.85,7.45,8.45),4),piece((6.65,0.5,6.9),(8.9,1.55,8.7),3)]
    for y in (1.85,3.15,4.45):
        blade.append(piece((6.9,y,6.92),(8.72,y+0.42,8.68),0))
    # The belly broadens past the guard, then the sharpened edge sweeps back to the point.
    for left,right,bottom,top in ((6.9,9.3,6.6,8.4),(7.05,9.85,8.4,10.3),(7.55,10.3,10.3,11.9),
                                  (8.25,10.8,11.9,13.25),(9.25,11.25,13.25,14.45),
                                  (10.35,11.9,14.45,15.35),(11.45,12.6,15.35,16)):
        blade.append(piece((left,bottom,7.38),(right-0.55,top,8.18),4))
        blade.append(piece((right-0.55,bottom,7.53),(right,top,8.03),6))
    flower=[piece((7.3,1,7.4),(8.1,10.5,8.2),2),piece((6,4,7.2),(7.5,5.3,8.1),3),
            piece((4.9,5.2,7.3),(6.6,6.1,7.95),4),piece((8,7,7.3),(10.5,8.1,8.1),3)]
    for x,z in ((-1,0),(1,0),(0,-1),(0,1)):
        flower.append(piece((6.6+1.2*x,9.4,6.6+1.2*z),(9+1.2*x,11.3,9+1.2*z),6))
        flower.append(piece((6.85+2*x,10.7,6.85+2*z),(8.75+2*x,12.4,8.75+2*z),7))
        flower.append(piece((7.2+2.5*x,11.7,7.2+2.5*z),(8.4+2.5*x,12.8,8.4+2.5*z),8))
    flower.append(piece((7.2,10.7,7.2),(8.5,12.1,8.5),9))
    for name,parts in (("thorn_blade",blade),("death_flower",flower)):
        model={"parent":"minecraft:item/handheld","textures":{"palette":"scarlet:item/death_props","particle":"#palette"},"elements":parts}
        bloom=name=="death_flower"
        model["display"]={}
        for hand in ("righthand","lefthand"):
            # Minecraft mirrors the left-hand display transform. Locate the handle inside the palm
            # after rotating the vertical item out of the default horizontal hand plane.
            model["display"]["thirdperson_"+hand]={
                "rotation":[24,8,-36] if bloom else [-52,14,-20],
                "translation":[1.4,0.55,2.95] if bloom else [1.1,0.9,-0.85],
                "scale":[0.74]*3 if bloom else [0.81]*3}
            model["display"]["firstperson_"+hand]={
                "rotation":[8,-18,3] if bloom else [6,-26,10],
                "translation":[-1.2,1.4,0.7],"scale":[0.54]*3 if bloom else [0.62]*3}
        for path,data in ((assets/"models/item"/(name+".json"),model),(assets/"items"/(name+".json"),{"model":{"type":"minecraft:model","model":"scarlet:item/"+name}})):
            path.write_text(json.dumps(data,indent=2)+"\n",encoding="utf-8")

# Silhouettes drawn on the inventory grid. A card, flask or chord is readable before its highlight.
SYMBOLS = {
 "ember_chord":"note","warding_verse":"shield","cinder_step":"boot","countermelody":"clef","ring_of_fire":"ring","ballad_ward":"domes",
 "caustic_splash":"vial","healing_draught":"cross","moonwater":"moon","sleeping_mist":"sleep","quicksilver":"wing","unbinding_bath":"basin",
 "ace_of_swords":"sword","high_priestess":"eye","three_of_pentacles":"coins","reversed_tower":"tower","wheel_of_fortune":"wheel","death_reversed":"skull",
 "thorn_knife":"knife","green_bind":"vine","grave_bloom":"rose","reaping_touch":"claw","wild_growth":"leaf","deaths_harvest":"sickle"}
PATHS={
 "note":[[(4,12),(6,12),(7,10),(7,4),(12,2),(12,9),(10,11),(9,10)]],
 "shield":[[(3,3),(8,2),(13,3),(12,9),(8,14),(4,10),(3,3)],[(8,4),(8,10)]],
 "boot":[[(5,2),(10,2),(9,8),(12,10),(14,12),(13,13),(4,13),(3,10),(5,7),(5,2)]],
 "clef":[[(8,14),(6,11),(8,7),(11,4),(10,2),(7,4),(7,8),(11,10),(9,12),(5,11),(4,8)]],
 "ring":[[(2,10),(4,7),(5,3),(7,6),(9,2),(10,7),(12,4),(14,10),(11,13),(5,13),(2,10)]],
 "domes":[[(1,12),(3,7),(6,4),(8,3),(12,6),(15,12)],[(4,12),(5,9),(8,6),(11,9),(12,12)]],
 "vial":[[(6,2),(10,2),(9,3),(9,6),(13,10),(12,13),(5,13),(3,11),(7,6),(7,3)],[(5,10),(11,10)]],
 "cross":[[(6,3),(9,3),(9,6),(13,6),(13,9),(9,9),(9,13),(6,13),(6,9),(2,9),(2,6),(6,6),(6,3)]],
 "moon":[[(11,2),(7,3),(5,6),(5,9),(7,11),(12,11),(10,13),(6,13),(3,10),(2,7),(4,4),(7,2),(11,2)]],
 "sleep":[[(3,4),(12,4),(4,12),(12,12)],[(2,14),(5,14)]],
 "wing":[[(2,13),(5,7),(13,2),(11,7),(7,9),(12,8),(8,12),(2,13)]],
 "basin":[[(2,8),(14,8),(11,13),(5,13),(2,8)],[(5,6),(7,4),(6,2)],[(10,6),(12,3)]],
 "sword":[[(3,13),(12,3),(13,2),(13,5),(5,13)],[(3,8),(8,13)]],
 "eye":[[(1,8),(5,4),(10,4),(14,8),(10,11),(5,11),(1,8)],[(7,6),(9,6),(9,9),(7,9),(7,6)]],
 "coins":[[(8,2),(10,4),(8,6),(6,4),(8,2)],[(4,8),(6,10),(4,12),(2,10),(4,8)],[(12,8),(14,10),(12,12),(10,10),(12,8)]],
 "tower":[[(4,2),(12,2),(11,9),(13,9),(12,13),(10,12),(8,14),(6,12),(3,13),(3,9),(5,9),(4,2)],[(8,4),(7,7),(9,7),(8,10)]],
 "wheel":[[(5,2),(10,2),(13,5),(13,10),(10,13),(5,13),(2,10),(2,5),(5,2)],[(4,4),(11,11)],[(11,4),(4,11)]],
 "skull":[[(4,3),(11,3),(13,6),(12,10),(10,10),(10,13),(5,13),(5,10),(3,9),(3,5),(4,3)],[(5,7),(6,7)],[(9,7),(10,7)]],
 "knife":[[(2,13),(5,9),(8,8),(10,4),(14,2),(12,7),(8,11),(6,10),(3,14)]],
 "vine":[[(3,14),(6,10),(9,9),(8,6),(11,3)],[(6,10),(3,8),(2,5),(6,7)],[(9,7),(13,5),(13,8),(9,9)]],
 "rose":[[(4,5),(6,3),(9,4),(12,3),(13,6),(11,9),(7,10),(4,8),(4,5)],[(9,10),(7,14)],[(7,12),(4,11)]],
 "claw":[[(2,10),(5,12),(9,12),(14,7)],[(3,7),(6,9),(10,9),(14,4)],[(4,4),(7,6),(10,6),(13,2)]],
 "leaf":[[(2,14),(4,7),(8,4),(14,2),(12,9),(8,12),(2,14)],[(5,10),(10,6)]],
 "sickle":[[(3,14),(8,8),(10,5),(8,3),(5,2),(10,2),(13,5),(12,9),(8,11)],[(3,14),(4,14),(9,9)]]}
def glyph(who,shape,path):
    highlights={"alice":("#622c2c","#ed823e","#ffe5a0"),"jen":("#632b53","#ef93b1","#ffedef"),
                "lilia":("#65422d","#dfb85c","#fff0b6"),"rio":("#253b33","#82b875","#d6edab")}
    edge,body,light=highlights[who]
    im=Image.new("RGBA",(16,16)); d=ImageDraw.Draw(im)
    if who=="lilia":
        d.rectangle((1,0,14,15),fill="#302735",outline="#99794c")
    for points in PATHS[shape]:d.line(points,fill=edge,width=3)
    for points in PATHS[shape]:
        d.line(points,fill=body,width=1)
        d.point(points[0],fill=light);d.point(points[len(points)//2],fill=light)
    save(im,path)

if __name__=="__main__":
    details()
    death_props()
    for who,focus,spells in ROSTER:
        for slim in (False,True):skin(who,slim)
        for spell in spells:glyph(who,SYMBOLS[spell],"gui/sprites/spell/"+spell+".png")
        glyph(who,{"alice":"shield","jen":"vial","lilia":"eye","rio":"rose"}[who],"item/"+focus+".png")

