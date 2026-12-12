"""Block-scale cabin props, alphabet board and sleepover costumes for the spirit trial."""
import math
import random
from PIL import Image, ImageDraw, ImageFont
from studio_decor import assets, directions, finish, save, write

base="scarlet:block/spirit/"
palette={"wood":"walnut","gold":"brass","cloth":"fabric_cream","blue":"fabric_teal","red":"fabric_red",
         "dark":"black_ash","cream":"shade_cream_lit","paper":"paper_white","metal":"brushed_steel"}
mats={k:"scarlet:block/decor/"+v for k,v in palette.items()}
mats["beam"]="minecraft:block/stripped_dark_oak_log"
states={}


def box(x,y,z,X,Y,Z,tex,front=None,top=None,light=0):
    faces={d:{"texture":"#"+tex} for d in (*directions,"up","down")}
    if front: faces["north"]={"texture":"#"+front,"uv":[0,0,16,16]}
    if top: faces["up"]={"texture":"#"+top,"uv":[0,0,16,16]}
    e={"from":[x,y,z],"to":[X,Y,Z],"faces":faces}
    if light: e["light_emission"]=light
    return e


def model(name,pieces,block=True):
    used={f["texture"][1:] for el in pieces for f in el["faces"].values()}
    tex={k:mats.get(k,base+k) for k in sorted(used)}
    write(assets/"models/block/spirit"/(name+".json"),{"parent":"minecraft:block/block","textures":tex|{"particle":mats["wood"]},"elements":pieces})
    if block:
        for i,d in enumerate(directions): states["part="+name+",facing="+d]={"model":base+name,"y":i*90}


def tile(name,im):
    if im.width%16 or im.height%16:
        im=im.resize(((im.width+15)//16*16,(im.height+15)//16*16),Image.Resampling.NEAREST)
    save(im,"block/spirit/"+name)


def patterned(name,colors,mode):
    im=Image.new("RGB",(32,32)); pix=im.load()
    for y in range(32):
        for x in range(32):
            if mode=="granny":
                k=(max(abs(x%16-7.5),abs(y%16-7.5))+int((x+y)%3==0))//2
            elif mode=="chevron": k=(y+abs(x%16-8))//3
            else: k=(x//4+y//5)%2+(x%9==0 or y%8==0)*2
            from PIL import ImageColor
            pix[x,y]=ImageColor.getrgb(colors[int(k)%len(colors)])
    finish(im,17,8); tile(name,im)


def art():
    patterned("crochet",["#452e45","#cc614f","#dfa949","#efe1be","#285e66"],"granny")
    patterned("afghan",["#3a6161","#d05c60","#e2b562","#593849","#ead6a9"],"chevron")
    patterned("plaid",["#3b5358","#8a4957","#be9468","#4b7170"],"plaid")
    rng=random.Random(61)
    im=Image.new("RGB",(128,112),"#c29862"); d=ImageDraw.Draw(im)
    for y in range(112):
        for _ in range(4):
            x=rng.randrange(128); d.line((x,y,x+rng.randrange(1,16),y),fill=rng.choice(("#c8a473","#bc935e")))
    d.rectangle((1,1,126,110),outline="#583923",width=2); d.rectangle((5,5,122,106),outline="#947049")
    font=ImageFont.truetype("georgiab.ttf",10); small=ImageFont.truetype("georgiab.ttf",8)
    for i,ch in enumerate("ABCDEFGHIJKLMNOPQRSTUVWXYZ"):
        x,y=letter_xy(i)
        d.text((x,y),ch,font=font,fill="#362923",anchor="mm")
    for loc,word in [((23,16),"YES"),((105,16),"NO"),((64,78),"1234567890"),((64,96),"GOOD BYE")]:
        d.text(loc,word,font=small,fill="#3c2d28",anchor="mm")
    for x in (11,116):
        d.ellipse((x-3,88,x+3,94),fill="#6e4835")
    tile("alphabet",im)
    label=Image.new("RGB",(64,42),"#332f42"); d=ImageDraw.Draw(label)
    d.rectangle((1,1,62,40),outline="#d2ac71"); d.text((32,16),"OUIJA",fill="#e9c38c",font=font,anchor="mm")
    d.text((32,30),"MYSTIC ORACLE",fill="#c3a684",font=ImageFont.truetype("georgiab.ttf",6),anchor="mm"); tile("lid",label)
    im=Image.new("RGB",(32,32),"#1c2333"); d=ImageDraw.Draw(im)
    for y in range(3,28): d.line((2,y,29,y),fill=(45+y,115+y*2,129+y*2) if y%3 else (50,115,123))
    d.line((4,6,14,4),fill="#b8e5dd"); tile("screen",im)
    im=Image.new("RGBA",(48,48)); d=ImageDraw.Draw(im)
    d.ellipse((2,2,45,45),fill="#df6873"); d.ellipse((6,4,39,43),fill="#ef9191")
    for _ in range(28):
        x,y=rng.randint(9,37),rng.randint(8,37)
        if math.hypot(x-23,y-23)<16: d.ellipse((x,y,x+3,y+2),fill=rng.choice(("#cf6570","#df7882","#f7b5a6")))
    tile("blood_moon",im)
    for c,rgb in {"pink":"#ee7d9e","aqua":"#58c3c3","amber":"#f4ca78","violet":"#a898d0","wick":"#5a4848"}.items():
        im=Image.new("RGB",(8,8),rgb);finish(im,1,6);tile(c,im)
    im=Image.new("RGB",(64,64),"#725037"); finish(im,32,15)
    d=ImageDraw.Draw(im); d.rectangle((0,32,15,41),fill="#cf9852")
    for x in range(16,60,3): d.line((x,32,x+3,55),fill="#a18042")
    save(im,"entity/trial_besom")


def letter_xy(i):
    col=i%13
    return 10+9*col,37+23*(i//13)+round(8*((col-6)/6)**2)


def board():
    variants={}
    for i in range(28):
        x,y=(16,77) if i==0 else (64,96) if i==27 else letter_xy(i-1)
        cx=x/8; cz=1+y/8
        pieces=[box(0,0,1,16,.85,15,"wood",top="alphabet")]
        for dx,dz,w,h in [(-.7,-.72,1.4,.32),(-.85,-.4,.34,.88),(.51,-.4,.34,.88),(-.55,.4,1.1,.32),(-.28,.72,.56,.26)]:
            pieces.append(box(cx+dx,.85,cz+dz,cx+dx+w,1.35,cz+dz+h,"gold"))
        name="board_"+str(i); model(name,pieces,False); variants["pointer="+str(i)]={"model":base+name}
    write(assets/"blockstates/spirit_board.json",{"variants":variants})


def furniture():
    model("board_table",[box(0,14,0,16,16,16,"wood"),box(2,12,2,14,14,14,"gold")]+
          [box(x,0,z,x+2,14,z+2,"wood") for x in (1,13) for z in (1,13)])
    for name,pattern in (("floor_cushion","crochet"),("striped_cushion","afghan")):
        model(name,[box(2,0,2,14,2.7,14,pattern),box(3,2.7,3,13,4,13,pattern),
                    box(2,.8,1.8,14,1.3,2.1,"cloth")])
    model("watch",[box(3,0,5,13,1,8,"red"),box(6,1,4,10,2.1,9,"metal"),
                   box(6.35,2.1,4.5,9.65,2.35,8.5,"screen"),box(4,0,10,14,.5,15,"paper")])
    model("box",[box(1,0,2,15,2,12,"wood",top="lid"),box(2,2,3,15,3.2,13,"dark",top="lid")])
    model("lamp",[box(4,0,4,12,1,12,"red"),box(7,1,7,9,10,9,"gold"),box(2,8,2,14,12,14,"cream",light=12),
                  box(3,12,3,13,14,13,"cream",light=12),box(4,14,4,12,15,12,"cream",light=12)])
    model("crt",[box(1,0,3,15,11,14,"wood"),box(2,2,2.7,12,10,3,"dark",front="screen",light=7),
                 box(13,7,2.5,14,8.2,3,"metal"),box(13,4,2.5,14,5.2,3,"metal"),box(4,11,6,11,12,11,"dark")])
    for name,pattern in (("sofa","plaid"),("quilt","crochet")):
        model(name,[box(0,1,2,16,4,15,"wood"),box(0,4,1,16,8,14,pattern),box(0,7,12,16,14,16,pattern),
                    box(2,7,9,10,12,12,"afghan"),box(12,7,10,15,10,13,"cloth")])
    books=[box(0,0,1,16,1,15,"wood"),box(0,1,13,16,15,15,"wood"),box(0,8,1,16,9,15,"wood"),
           box(0,15,1,16,16,15,"wood")]
    for i,c in enumerate(("red","aqua","gold","dark","pink","cloth")):
        books.append(box(1+i*1.7,1,4,2.4+i*1.7,5+i%3,12,c))
    books.extend([box(2,9,3,12,14,11,"dark"),box(3,10,2.8,8,13,3,"metal"),box(9,10,2.8,11,12,3,"wood")])
    model("shelf",books)
    for name in ("garland","garland_dark"):
        parts=[]
        for i in range(8):
            h=14-4*math.sin((i+.5)/8*math.pi)
            parts.append(box(2*i,h,7.5,2*i+2,h+.55,8.4,"wick"))
            if i%2==0:
                color=("pink","amber","aqua","violet")[i//2] if name=="garland" else "wick"
                parts.extend([box(2*i,h-1.7,7.1,2*i+2.3,h,8.8,color,light=11 if name=="garland" else 0),
                              box(2*i+.65,h-2.5,7.4,2*i+1.55,h-1.7,8.5,color)])
        model(name,parts)
    # A continuous, sloping loop around a timber post, descending one block per turn.
    for name in ("wrapped_post","wrapped_post_dark"):
        pieces=[box(2,0,2,14,16,14,"beam")]
        for i in range(16):
            side,k=divmod(i,4); along=(3+3*k)
            x,z=[(along,1.5),(14.4,along),(13-along+2,14.4),(1.5,13-along+2)][side]
            y=15.4-i*.94
            pieces.append(box(x-.6,y-.35,z-.6,x+1.2,y+.45,z+1.2,"wick"))
            if i%2==0:
                color=("amber","pink","aqua","violet")[i//2%4] if name=="wrapped_post" else "wick"
                pieces.append(box(x-.6,y-1.8,z-.6,x+1.1,y-.25,z+1.1,color,light=13 if name=="wrapped_post" else 0))
        model(name,pieces)
    model("water",[box(1,0,1,15,2,15,"wood"),box(2,2,2,14,4,14,"blue",top="aqua",light=5),
                   box(3,4,5,6,5,8,"metal"),box(6,4,6,11,4.6,7,"gold")])
    broom=[]
    for x,z in ((5,0),(10,2)):
        broom.extend([box(x,2,1+z,x+1.2,3,12+z,"wood"),box(x-1,1,10+z,x+2,3.7,14+z,"gold")])
        for n in range(5): broom.append(box(x-1.6+n*.75,.8,12+z,x-1+n*.75,2,16+z-n%2,"wood"))
    model("besoms",broom)
    model("moon",[box(0,0,7,16,16,7.1,"blood_moon",front="blood_moon",light=15)])
    model("papers",[box(1,0,5,8,.25,12,"paper"),box(8,0,2,15,.3,9,"cloth")])
    gold_trail()


def gold_trail():
    rng=random.Random(704)
    soil=Image.new("RGB",(32,32),"#493b29")
    d=ImageDraw.Draw(soil)
    for _ in range(360):
        x,z=rng.randrange(32),rng.randrange(32)
        d.line((x,z,x+rng.randrange(1,4),z),fill=rng.choice(["#594735","#514031","#423729","#685437"]))
    litter=soil.copy()
    d=ImageDraw.Draw(litter)
    for _ in range(114):
        x,z=rng.randrange(32),rng.randrange(32)
        lean=rng.choice([-1,1])
        c=rng.choice(["#806533","#977640","#ac8444","#706135","#b09750","#6e5735"])
        for dx in (-32,0,32):
            for dz in (-32,0,32):
                a,b=x+dx,z+dz
                d.line((a,b+1,a+2,b+1+lean),fill="#443525",width=2)
                d.line((a,b,a+2,b+lean),fill=c,width=2)
    soil.paste(litter.crop((0,0,32,4)),(0,0))
    tile("ochre_bank",soil)
    tile("ochre_litter",litter)
    model("gold_leaves",[box(0,0,0,16,16,16,"ochre_bank",top="ochre_litter")])


def people():
    # The jersey, raglan sleeves and striped headband identify the three actors at room scale.
    looks={"agatha":("#d6a385","#3e2c32","#593c65"),"possessed":("#92a19b","#342b36","#59435e"),
           "alice":("#ca956d","#34272e","#427a79"),"teen":("#d0a185","#49343a","#c3b9a1"),
           "evanora":("#a9c1c7","#8f999f","#adbcc2"),"watcher":("#736b71","#262632","#302e3a"),
           "jen":("#9b6854","#302830","#e6a8b2"),"lilia":("#c99776","#514049","#d6ae53"),"rio":("#b57c66","#332c35","#d4b78d")}
    for name,(skin,hair,shirt) in looks.items():
        face=Image.new("RGB",(16,16),skin);d=ImageDraw.Draw(face)
        d.polygon([(0,0),(15,0),(15,7),(12,4),(9,5),(5,3),(2,7),(0,10)],fill=hair)
        d.line((3,7,6,6),fill=hair);d.line((10,6,13,7),fill=hair)
        for x in (4,10):
            d.rectangle((x,8,x+2,8),fill="#ede0be" if name!="possessed" else "#22232a");d.point((x+1,8),fill="#473e47")
        if name=="teen": d.rectangle((0,3,15,5),fill="#4f627f")
        d.line((7,11,9,11),fill="#a37c6a");d.line((6,13,9,13),fill="#77565b")
        finish(face,4,5);tile(name+"_face",face)
        torso=Image.new("RGB",(16,16),shirt);d=ImageDraw.Draw(torso)
        if name in ("agatha","possessed"):
            d.polygon([(3,0),(12,0),(8,5)],fill="#e9d9b8");d.text((8,10),"03",font=ImageFont.truetype("arialbd.ttf",9),fill="#efdfc4",anchor="mm")
        elif name=="alice":
            d.polygon([(2,0),(13,0),(9,4),(7,3)],fill="#ceb26d");d.line((8,4,8,15),fill="#745f39")
        elif name=="evanora":
            for x in (2,5,9,12): d.line((8,1,x,15),fill="#d6e1df")
        elif name=="lilia":
            for x,y in ((3,4),(11,8),(6,11),(14,3)):
                d.line((x-2,y+2,x+1,y-1),fill="#547f76",width=2)
                d.rectangle((x,y-1,x+2,y+1),fill="#cd7465")
        elif name=="jen":
            d.line((4,0,7,5,10,1),fill="#f9dabf"); d.line((8,5,8,15),fill="#af7785")
        elif name=="rio":
            d.line((1,4,14,4),fill="#997654");d.line((6,1,9,4),fill="#704e46")
        finish(torso,3,5);tile(name+"_shirt",torso)
        for kind,c in (("skin",skin),("hair",hair),("fabric",shirt)):
            pic=Image.new("RGB",(8,8),c);finish(pic,19,8);tile(name+"_"+kind,pic)
        sk=name+"_skin"; ha=name+"_hair"; fab=name+"_fabric"
        hand="red" if name=="teen" else fab
        robe=name in ("evanora","watcher")
        parts=[box(4,19,4,12,27,12,sk,front=name+"_face"),box(3.7,26,4,12.3,28,12.3,ha),
               box(4,17,10,12,26,13,ha),box(4,9,5.5,12,19,10.5,fab,front=name+"_shirt")]
        for x in (2,12):
            parts.extend([box(x,12,6,x+2.4,18.6,10,hand),box(x,9,5.5,x+2.4,12,9,sk)])
        if robe: parts.append(box(2.9,0,4,13.1,12,12,fab))
        else:
            for x in (4.4,8.5): parts.extend([box(x,3,6,x+3.2,10,10,"dark"),box(x,0,5,x+3.4,3,10,"cloth")])
        if name in ("agatha","possessed","evanora","watcher","jen","rio"):
            for x in (3.5,11): parts.append(box(x,15,7,x+1.5,26,12,ha))
        model(name,parts)
        if name in ("alice","agatha"):
            pose=[p for p in parts if p["from"][0] not in (2,12)]
            for x in (1.7,11.9):
                pose.extend([box(x,14,4,x+2.5,18,8,hand),box(x,14,0,x+2.5,16,5,hand),
                             box(x,14,-2,x+2.5,16.2,.3,sk)])
            model("alice_cast" if name=="alice" else "agatha_drain",pose)
    for n,face,blanket in [("teen_rest","teen","afghan"),("alice_fallen","alice","alice_fabric")]:
        model(n,[box(2,0,0,14,1.3,16,"plaid"),box(5,1.3,0,11,5,6,face+"_hair",top=face+"_face"),
                 box(3,1.3,6,13,4,16,blanket),box(6,3.9,7,12,4.7,10,face+"_skin")])


if __name__=="__main__":
    art(); board(); furniture(); people()
    states["part=return_lantern"]={"model":"minecraft:block/lantern"}
    states["part=loft_panel"]={"model":"minecraft:block/spruce_trapdoor_top"}
    write(assets/"blockstates/spirit_cabin.json",{"variants":states})
