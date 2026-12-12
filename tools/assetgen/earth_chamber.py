"""Small morgue fittings and two authored mannequin skins for the earth trial."""
from PIL import Image, ImageDraw, ImageOps
import random
import json


def surface(image, metal):
    rng=random.Random(81 if metal else 23)
    def mark(x,y,amount):
        rgb=image.getpixel((x,y))
        image.putpixel((x,y),tuple(max(0,min(255,v+amount)) for v in rgb))
    for _ in range(22 if metal else 36):
        x,y=rng.randrange(2,14),rng.randrange(2,14)
        value=rng.choice((-10,-7,5,8))
        for u in range(x,min(15,x+rng.randrange(1,5))):
            mark(u,y,value)
            if not metal and u>x: mark(u,y+1,value//2)
    for n in range(16):
        mark(n,0,14); mark(0,n,9); mark(n,15,-24); mark(15,n,-19)
    if metal:
        for x,y in ((2,2),(13,13)):
            mark(x,y,-36); mark(x-1,y-1,35); mark(x-1,y,5)
    else:
        for x,y in ((3,11),(4,11),(5,10),(6,10),(7,9)):
            mark(x,y,-15); mark(x,y+1,6)


def chamber_art(model, cube, assets):
    def box(x, y, z, X, Y, Z, material):
        return cube([x, y, z], [X, Y, Z], material)

    # The light that plays across the set is lavender even in the deepest wall shadows.
    dest = assets / "textures/block/earth"
    dest.mkdir(exist_ok=True)
    grain = random.Random(1908)
    palette = {}
    for name, rgb in {"steel":(103,96,142), "slate":(48,54,81), "rubber":(42,35,54),
                      "steeltrim":(102,101,121), "wick":(255,223,255), "halo":(193,128,204),
                      "dead":(66,58,76), "shroud":(53,57,64), "zip":(162,162,179),
                      "goldrim":(167,125,67), "hair":(75,50,39)}.items():
        for suffix in (("", "_edge", "_joint", "_corner") if name in ("steel","slate") else ("",)):
            ident=name+suffix
            image=Image.new("RGB",(16,16))
            for y in range(16):
                for x in range(16):
                    noise=grain.choice((-1,0,0,0,1))
                    if name in ("steel","slate"):
                        noise+=int((15-y)*.09+(x-8)*.08)
                        if x==0 and suffix in ("_edge","_corner") or y==15 and suffix in ("_joint","_corner"):
                            noise-=32
                    image.putpixel((x,y),tuple(max(0,min(255,v+noise)) for v in rgb))
            if name in ("steel","slate","steeltrim","shroud"):
                surface(image,name in ("steel","steeltrim"))
            image.save(dest / (ident+".png")); palette[ident]="scarlet:block/earth/"+ident
    for material in ("steel","slate"):
        for suffix in ("","_edge","_joint","_corner"):
            key=material+suffix
            model(key,[box(0,0,0,16,16,16,key)],palette)
    for rise in (True,False):
        for joint in (False,True):
            key=("steel_lit" if rise else "steel_fade")+("_joint" if joint else "")
            image=Image.new("RGB",(16,16))
            for y in range(16):
                for x in range(16):
                    # Adjacent panels catch the same broad pool of violet light.
                    t=(x+.5)/16 if rise else (15.5-x)/16
                    shadow=30 if joint and y==15 else 0
                    image.putpixel((x,y),tuple(int(a+(b-a)*t)-shadow for a,b in zip((103,96,142),(155,128,183))))
            surface(image,True)
            image.save(dest/(key+".png")); palette[key]="scarlet:block/earth/"+key
            model(key,[box(0,0,0,16,16,16,key)],palette)
    for k in range(8):
        along_x=3<=k<=6
        angle=22.5*k-(90 if along_x else 180 if k==7 else 0)
        for lit in (False,True):
            bars=[]
            for width,length,y,Y,tex in ((2.8,31,15.4,16,"rubber"),(2.5,30,14.8,15.45,"halo" if lit else "rubber"),
                                         (2.1,29.5,14.5,14.9,"wick" if lit else "dead")):
                w,l=(length,width) if along_x else (width,length)
                part=box(8-w/2,y,8-l/2,8+w/2,Y,8+l/2,tex)
                for face in part["faces"].values(): face["uv"]=[0,0,16,16]
                if angle: part["rotation"]={"origin":[8,15,8],"axis":"y","angle":angle}
                if lit and tex!="rubber": part.update(light_emission=15,shade=False)
                bars.append(part)
            model(("tube_" if lit else "spent_")+str(k),bars,palette)
    model("drawer",[box(0,0,0,16,16,16,"steel"),box(.3,1,15,15.7,15,16.6,"rubber"),
                    box(.7,1.5,16.5,15.3,14.5,16.9,"steeltrim"),box(5.5,5.7,16.9,10.5,6.8,18,"rubber"),
                    box(6,6.5,17.6,10,7.4,18.2,"zip"),box(2.2,11,16.9,5.2,12.5,17.1,"page")],palette)
    tray=[box(1,3,-4,15,4.5,21,"steeltrim"),box(0,4,-4,1,5,21,"zip"),box(15,4,-4,16,5,21,"zip"),
          box(2,0,-2,4,3.5,17,"rubber"),box(12,0,-2,14,3.5,17,"rubber")]
    model("empty_tray",tray+[box(2,4.5,-3,5,5.4,19,"shroud"),box(11,4.5,-3,14,5.4,19,"shroud")],palette)
    bag=tray+[box(2,4.5,-2,14,7,18,"shroud"),box(3,7,0,13,9.2,13,"shroud"),
             box(4,7,13,12,8.5,17,"shroud"),box(5,7,-3,11,9,0,"shroud"),
             box(7.7,9.2,0,8.3,9.5,13,"zip"),box(7,8.5,13,8,8.9,17,"zip"),
             box(7,9.5,11,9,10,13,"zip"),box(9,7.2,17,13,7.5,20,"page")]
    model("body_bag",bag,palette)
    model("wrist_binding",[box(2,0,4,3,1,11,"hair"),box(3,0,3,7,1,4,"hair"),
                           box(3,0,11,8,1,12,"hair"),box(7,0,4,8,1,10,"hair"),
                           box(8,0,6,14,1,7,"hair"),box(13,0,7,14,1,13,"hair"),
                           box(8,0,12,13,1,13,"hair"),box(8,0,9,9,1,12,"hair")],palette)

    parts = []
    for x in (2, 9):
        parts += [box(x, 0, 2, x+5, 1, 13, "dark"), box(x, 1, 2, x+5, 3, 12, "leather"),
                  box(x, 3, 8, x+5, 6, 13, "leather"), box(x+1, 5.9, 9, x+4, 6.1, 12, "shadow")]
        for z in (6, 8):
            parts.append(box(x+1, 3, z, x+4, 3.4, z+1, "page"))
    model("road_shoes", parts, {"leather": "minecraft:block/brown_terracotta"})
    model("chalk", [box(1, 0, 2, 15, 1, 14, "dark"), box(3, 1, 5, 10, 2, 7, "edge"),
                    box(10, 1, 8, 12, 2, 12, "page"), box(4, 1, 10, 7, 1.4, 11, "page")])
    basin = [box(4, 0, 4, 12, 2, 12, "iron"), box(2, 2, 2, 14, 4, 14, "edge"),
             box(3, 4, 3, 13, 5, 13, "water")]
    for lo, hi in ((2, 3), (13, 14)):
        basin += [box(lo, 4, 2, hi, 6, 14, "edge"), box(3, 4, lo, 13, 6, hi, "edge")]
    model("washbowl", basin, {"water": "minecraft:block/light_blue_glazed_terracotta"})
    model("scrying_glass", [box(3, 0, 3, 13, 1, 13, "gold"), box(6, 1, 6, 10, 3, 10, "iron"),
                           box(2, 3, 6, 14, 12, 9, "iron"), box(3, 4, 5.8, 13, 11, 9.2, "mirror"),
                           box(4, 12, 6, 12, 13, 9, "gold")], {"mirror": "minecraft:block/blue_ice"})
    model("spirit_anchor", [box(3, 0, 3, 13, 2, 13, "dark"), box(4, 2, 4, 12, 3, 12, "gold"),
                            box(5, 3, 5, 11, 9, 11, "crystal"), box(6, 9, 6, 10, 11, 10, "crystal"),
                            box(7, 11, 7, 9, 12, 9, "edge")],
          {"crystal": "minecraft:block/budding_amethyst"})
    model("seed_locket", [box(5, 0, 4, 11, 1, 11, "gold"), box(6, 1, 5, 10, 2, 10, "page"),
                          box(7, 1.9, 6, 9, 2.2, 9, "wood"), box(7, 0, 11, 9, 1, 13, "gold"),
                          box(4, 0, 12, 7, .6, 13, "gold"), box(3, 0, 9, 4, .6, 13, "gold")])
    model("open_locket",[box(1,0,4,7,1,12,"goldrim"),box(2,1,5,6,1.5,11,"hair"),
                         box(7,0,7,8,1,9,"goldrim"),box(8,0,4,14,1,12,"goldrim"),
                         box(9,1,5,13,1.3,11,"page"),box(10,1.3,7,11,1.8,9,"hair")],palette)
    dirt = [box(0,0,5,16,.35,10,"soil"),box(3,0,2,10,.45,13,"soil"),box(9,0,3,14,.3,12,"soil")]
    textures = {"soil": "minecraft:block/coarse_dirt", "green": "minecraft:block/moss_block",
                "petal": "minecraft:block/yellow_wool"}
    model("earth_bed", dirt, textures)
    model("blossom", dirt + [box(7.5,.4,7.5,8.3,7,8.3,"green"),box(5,2,7,8,3,8.5,"green"),
                             box(8,3.5,7,10.5,4.5,8,"green"),box(6,7,6.5,10,8.5,9.5,"petal"),
                             box(6.5,7,6,9.5,8.5,10,"petal"),box(7,8.4,7,9,8.8,9,"gold")],textures)
    model("fissure",[box(0,0,6,5,.18,7,"soil"),box(4,.05,7,11,.22,8,"soil"),box(10,0,8,16,.18,9,"soil")],textures)
    model("withered",dirt+[box(7.4,.4,7.6,8.4,4,8.4,"wood"),box(8,3.6,7.5,10,4.4,8.5,"wood"),
                           box(9,2.3,7,11,3.7,9,"page")],textures)
    cabinet_assets(assets,box,palette,tray)
    for slim in (False,True):
        gown=Image.new("RGBA",(128,128))
        pen=ImageDraw.Draw(gown)
        for x,y,w,h in [(32,32,48,32),(80,32,28 if slim else 32,17),(64,96,28 if slim else 32,17),
                         (0,32,32,18),(32,96,32,18)]:
            pen.rectangle((x,y,x+w-1,y+h-1),fill="#c1b9c5")
            for dx in range(2,w-1,6):
                pen.line((x+dx,y+4,x+dx-1,y+h-2), fill="#b0a9b9")
            for row in range(y+3,y+h-3,6):
                for col in range(x+2+(row//6%2)*3,x+w-2,6):
                    pen.line((col,row,col+1,row),fill="#9f98af")
            pen.line((x,y+h-2,x+w-1,y+h-2),fill="#e2dce2")
        pen.line([(40,40),(47,45),(55,40)],fill="#958895",width=2)
        for y in (43,52): pen.line((69,y,77,y+2),fill="#ede4e7")
        gown.save(assets/"textures/entity/costume/coastal"/("morgue_slim.png" if slim else "morgue.png"))
    atlas=Image.new("RGB",(64,96)); pen=ImageDraw.Draw(atlas)
    for band,(base,shade,light) in enumerate([("#c8bfce","#a59cad","#e1dbe1"),("#b4a9c0","#94889e","#d7cbd9"),
                                              ("#877c95","#6c617b","#afa4b8"),("#c0b6c6","#a69caf","#e0d9e0")]):
        top=band*24
        pen.rectangle((0,top,63,top+23),fill=base)
        for x in range(2,62,7):
            pen.line([(x,top),(x,top+6),(x+1,top+7),(x+1,top+16),(x,top+17),(x,top+23)],fill=shade)
        for y in range(top+3,top+22,5):
            for x in range(3+(y%3),61,6):
                pen.point((x,y),fill=shade); pen.point((x+1,y+1),fill=light)
        if band in (1,3):
            for x in range(0,63,3): pen.line((x,top+2,x+1,top+2),fill=light)
    atlas.save(assets/"textures/entity/costume/coastal/morgue_details.png")
    root = assets / "textures/entity"
    dest = root / "earth"
    dest.mkdir(exist_ok=True)
    for name, outfit, mid, light, eyes in [
        ("demiurge", "wiccan/starfield", "#273252", "#93bccf", "#abedff"),
        ("scarlet_witch", "wanda/wundagore", "#4b2636", "#c18c94", "#ff6a69")
    ]:
        base = Image.open(root / "road/lilia.png").convert("RGBA").resize((64, 64), Image.Resampling.NEAREST)
        costume = Image.open(root / ("costume/"+outfit+".png")).convert("RGBA").resize(base.size, Image.Resampling.NEAREST)
        base.alpha_composite(costume)
        skin = ImageOps.colorize(base.convert("L"), "#100d1b", light, mid=mid).convert("RGBA")
        skin.putalpha(base.getchannel("A"))
        pen = ImageDraw.Draw(skin)
        # Crown points and eyes on both head layers, at the native player skin resolution.
        for u in (8, 40):
            pen.line([(u, 9), (u+1, 10), (u+3, 9), (u+4, 10), (u+6, 9), (u+7, 8)], fill=eyes)
            for x in (u+1, u+5):
                pen.line((x, 12, x+1, 12), fill=eyes)
        skin.save(dest / (name+".png"))


def cabinet_assets(assets,box,palette,tray):
    data=assets.parents[1]/"data"
    def write(path,value):
        path.parent.mkdir(parents=True,exist_ok=True)
        path.write_text(json.dumps(value,indent=2)+"\n",encoding="utf8")
    def model(name,pieces):
        textures=dict(palette,particle=palette["steel"],page="minecraft:block/sandstone_top",dark=palette["rubber"])
        write(assets/"models/block"/(name+".json"),{"parent":"minecraft:block/block","textures":textures,"elements":pieces})
        return "scarlet:block/"+name
    # The mouth faces south. The tray's rear channel meets the runners at the block boundary.
    shell=[box(0,0,0,16,16,2,"rubber"),box(0,0,2,2,16,16,"steeltrim"),box(14,0,2,16,16,16,"steeltrim"),
           box(2,0,2,14,2,16,"steeltrim"),box(2,14,2,14,16,16,"steeltrim"),box(2,2,2,3,4,16,"zip"),
           box(13,2,2,14,4,16,"zip"),box(2,15,14,14,16,16,"zip")]
    door=[box(2,2,13,14,14,15,"steel"),box(3,3,15,4,7,16,"zip"),box(12,3,15,13,7,16,"zip"),
          box(4,6,15,12,7,16,"rubber"),box(5,10,15,10,12,15.6,"page"),box(10,10,15,12,12,15.7,"goldrim")]
    shell_states=[model("cabinet_shut",shell+door),
                  model("cabinet_opening",shell+[box(2,8,13,14,14,15,"steel"),box(3,8,15,13,9,16,"zip")]),
                  model("cabinet_open",shell+[box(2,12,13,14,14,15,"steel"),box(2,2,2,14,4,16,"steeltrim"),
                        box(4,4,6,12,8,16,"shroud"),box(7,8,7,8,8.35,16,"zip")]),
                  model("cabinet_empty",shell+[box(2,12,13,14,14,15,"steel"),box(2,2,2,14,4,16,"steeltrim")])]
    runner=[box(1,1,0,3,3,15,"zip"),box(13,1,0,15,3,15,"zip"),box(1,3,0,15,4,16,"steeltrim"),
            box(1,4,0,2,5,16,"zip"),box(14,4,0,15,5,16,"zip"),box(3,3,15,13,5,16,"steel")]
    nose=model("cabinet_bag",runner+[box(3,4,0,13,8,9,"shroud"),box(4,4,9,12,7,13,"shroud"),
               box(5,4,13,11,6,15,"shroud"),box(7,8,0,8,8.4,9,"zip"),box(7,7,9,8,7.4,13,"zip"),
               box(7,6,13,8,6.4,15,"zip"),box(8,6.1,13,11,6.6,16,"page")])
    empty=model("cabinet_runner",runner+[box(2,4,0,4,5.3,11,"shroud"),box(12,4,0,14,5.2,10,"shroud")])
    def facing(name,models,axis=None):
        variants={}
        for face,rotation in (("south",0),("west",90),("north",180),("east",270)):
            for key,target in models.items():
                var="facing="+face+(","+axis+"="+str(key) if axis else "")
                variants[var]={"model":target,"y":rotation}
        write(assets/"blockstates"/(name+".json"),{"variants":variants})
    facing("morgue_cabinet",dict(enumerate(shell_states)),"slide")
    facing("morgue_carrier",dict(enumerate([empty,nose,nose,empty])),"slide")
    def div(name): return "scarlet:block/divination_"+name
    # Inventory and placed lights fit in a single cell and can tile end to end.
    def lamp(lit):
        return model("grow_batten_"+("on" if lit else "off"),[box(5.5,15,0,10.5,16,16,"rubber"),
                box(6,13,0,10,15,2,"steeltrim"),box(6,13,14,10,15,16,"steeltrim"),
                box(6.5,13.6,2,9.5,15,14,"wick" if lit else "dead")])
    lamp_on=lamp(True)
    facing("violet_grow_tube",{"true":lamp_on,"false":lamp(False)},"lit")
    pieces={"morgue_cabinet":shell_states[0],"violet_grow_tube":lamp_on}
    for key,art in {"examination_tray":"empty_tray","steel_washbowl":"washbowl","standing_scrying_glass":"scrying_glass",
                    "ritual_chalk_dish":"chalk","spirit_anchor":"spirit_anchor","keepsake_locket":"seed_locket",
                    "riveted_steel_panel":"steel","slate_floor_tile":"slate"}.items():
        pieces[key]=div(art)
        if key in ("riveted_steel_panel","slate_floor_tile"):
            write(assets/"blockstates"/(key+".json"),{"variants":{"":{"model":pieces[key]}}})
        else: facing(key,{"":pieces[key]})
    recipes={"riveted_steel_panel":(["In","nI"],{"I":"iron_ingot","n":"iron_nugget"},4),
             "slate_floor_tile":(["DD","nn"],{"D":"polished_deepslate","n":"iron_nugget"},2),
             "morgue_cabinet":(["PPP","PTP","PnP"],{"P":"scarlet:riveted_steel_panel","T":"scarlet:examination_tray","n":"piston"},1),
             "violet_grow_tube":(["nnn","aGa"],{"n":"iron_nugget","a":"amethyst_shard","G":"glowstone_dust"},2),
             "examination_tray":(["n n"," P "],{"n":"iron_nugget","P":"scarlet:riveted_steel_panel"},1),
             "steel_washbowl":(["n n"," I "],{"n":"iron_nugget","I":"iron_ingot"},1),
             "standing_scrying_glass":(["g","a","n"],{"g":"glass_pane","a":"amethyst_shard","n":"iron_nugget"},1),
             "ritual_chalk_dish":(["cb"," s"],{"c":"calcite","b":"bone_meal","s":"smooth_stone_slab"},1),
             "spirit_anchor":(["a","g","d"],{"a":"amethyst_shard","g":"gold_nugget","d":"polished_deepslate_slab"},1),
             "keepsake_locket":(["sg","gd"],{"s":"string","g":"gold_nugget","d":"dandelion"},1),
             "morgue_costume":(["s s","wlw","www"],{"s":"string","w":"white_wool","l":"light_gray_dye"},1)}
    pieces["morgue_costume"]="scarlet:item/morgue_costume"
    write(assets/"models/item/morgue_costume.json",{"parent":"minecraft:item/generated","textures":{"layer0":"scarlet:item/morgue_costume"}})
    icon=Image.new("RGBA",(16,16)); d=ImageDraw.Draw(icon)
    d.polygon([(2,3),(5,1),(7,3),(9,3),(11,1),(14,3),(15,7),(12,8),(12,14),(10,15),(3,14),(4,8),(1,7)],fill="#514f60")
    d.polygon([(3,3),(5,2),(7,4),(9,4),(11,2),(13,4),(14,6),(11,7),(11,13),(5,13),(5,7),(2,6)],fill="#c5bdc8")
    d.line([(8,5),(8,9),(7,12)],fill="#afa4b5"); d.rectangle((9,7,10,9),fill="#948a9e"); d.line((5,12,10,12),fill="#ece4e9")
    icon.save(assets/"textures/item/morgue_costume.png")
    for name,target in pieces.items():
        write(assets/"items"/(name+".json"),{"model":{"type":"minecraft:model","model":target}})
        pattern,keys,count=recipes[name]
        keys={k:v if ":" in v else "minecraft:"+v for k,v in keys.items()}
        write(data/"scarlet/recipe"/(name+".json"),{"type":"minecraft:crafting_shaped","category":"equipment" if name=="morgue_costume" else "building",
            "pattern":pattern,"key":keys,"result":{"id":"scarlet:"+name,"count":count}})
        trigger=next(iter(keys.values()))
        write(data/"scarlet/advancement/recipes"/(name+".json"),{"parent":"minecraft:recipes/root","criteria":{
              "material":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":trigger}]}}},
              "requirements":[["material"]],"rewards":{"recipes":["scarlet:"+name]}})
        if name!="morgue_costume":
            write(data/"scarlet/loot_table/blocks"/(name+".json"),{"type":"minecraft:block","pools":[{"rolls":1,
                  "conditions":[{"condition":"minecraft:survives_explosion"}],"entries":[{"type":"minecraft:item","name":"scarlet:"+name}]}]})
