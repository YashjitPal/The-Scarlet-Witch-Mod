"""Build original pixel materials and solid furniture for the Vision tower."""
import json
from pathlib import Path
from random import Random
from PIL import Image, ImageDraw


ASSETS = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets"
BASE = ASSETS / "scarlet"
SIDES = ("north", "south", "east", "west", "up", "down")
MATERIALS = {
    "walnut": ("#52372e","#583b32","#614237","#69483a"),
    "ochre": ("#a97939","#b88742","#c08f49","#c79650"),
    "velvet": ("#723540","#813c49","#8e4450","#994c57"),
    "enamel": ("#254c4b","#2a5450","#305a56","#38635b"),
    "brass": ("#ad8150","#b99058","#c59a61","#d5ad76"),
    "iron": ("#383c3c","#434844","#4f534c","#595b52"),
    "ivory": ("#cbbd9b","#d6c9aa","#e1d5b7","#e7ddc1"),
}


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, separators=(",", ":"))+"\n", encoding="utf-8")


def materials():
    folder=BASE/"textures/block/mindspace"
    folder.mkdir(parents=True,exist_ok=True)
    for index,(name,palette) in enumerate(MATERIALS.items()):
        rng=Random(344+index)
        im=Image.new("RGB",(16,16),palette[1])
        d=ImageDraw.Draw(im)
        for y in range(16):
            for x in range(16):
                if name=="walnut":
                    if rng.random()<.23: d.line((x,y,x,y+rng.randrange(1,5)),fill=rng.choice(palette))
                elif name in ("ochre","velvet"):
                    if (x+2*y)%5==0: d.point((x,y),fill=rng.choice(palette))
                elif rng.random()<.13:
                    d.line((x,y,x+1,y),fill=rng.choice(palette))
        im.save(folder/(name+".png"))
    atlas=Image.new("RGB",(64,64))
    for (x,y),material in zip(((0,0),(32,0),(0,32),(32,32)),("brass","enamel","iron","walnut")):
        tile=Image.open(folder/(material+".png"))
        for u in (0,16):
            for v in (0,16): atlas.paste(tile,(x+u,y+v))
    atlas.save(BASE/"textures/entity/mindspace_engine.png")


def box(start,end,material,rotation=None):
    # The long sloped rails extend beyond their block. Keep every face within its atlas sprite.
    w,h,d=[min(16,b-a) for a,b in zip(start,end)]
    faces={}
    for side in SIDES:
        u,v=(w,d) if side in ("up","down") else (d,h) if side in ("east","west") else (w,h)
        faces[side]={"texture":"#"+material,"uv":[0,0,u,v]}
    element={"from":start,"to":end,"faces":faces}
    if rotation:
        axis,angle,pivot=rotation
        element["rotation"]={"axis":axis,"angle":angle,"origin":pivot}
    return element


def model(name,parts,namespace="scarlet",kind="block",extra=None):
    textures={k:"scarlet:block/mindspace/"+k for k in MATERIALS}
    textures.update(extra or {})
    textures["particle"]=textures["walnut"]
    write(ASSETS/namespace/"models"/kind/(name+".json"),{"textures":textures,"elements":parts})


def state(name, variants=None):
    if variants is None: variants={"":"scarlet:block/"+name}
    write(BASE/"blockstates"/(name+".json"),{"variants":{
        key:{"model":value} if isinstance(value,str) else value for key,value in variants.items()}})


def facing(name, parts=None):
    variants={}
    for index,direction in enumerate(("north","east","south","west")):
        for part in parts or ("",):
            key="facing="+direction+(",part="+part if part else "")
            variants[key]={"model":"scarlet:block/"+name+("_"+part if part else ""),"y":90*index}
    state(name,variants)


def seat(name, upholstery, sofa=False, dining=False):
    for part in ("single","left","middle","right") if sofa else ("single",):
        pieces=[]
        def add(a,b,m): pieces.append(box(a,b,m))
        left,right=(0,16) if sofa else (1,15)
        for x in (left+1,right-3):
            for z in (3,12):
                add([x,0,z],[x+2,3,z+2],"walnut")
                add([x,0,z],[x+2,.65,z+2],"brass")
        add([left,2.5,2],[right,4.5,15],"walnut")
        add([left,4.5,2],[right,5,15],"brass")
        add([left+.4,5,1.7],[right-.4,7.2,14],upholstery)
        if dining:
            for x in (2,12):
                add([x,4,12],[x+1.7,17.5,14],"walnut")
            add([2,14.7,12.4],[14,17.7,14.6],"walnut")
            add([4,10,12.3],[12,15,14],upholstery)
            add([4,15.3,12.2],[12,16,12.5],"brass")
        else:
            add([left,6,12],[right,13.2,15.4],upholstery)
            add([left+.4,9,11],[right-.4,13.7,13],upholstery)
            for x in (4,8,12):
                add([x-.28,10.8,10.86],[x+.28,11.4,11.12],"brass")
            arms=[]
            if part in ("left","single"): arms.append(left)
            if part in ("right","single"): arms.append(right-2.6)
            for x in arms:
                add([x,5,2],[x+2.6,9.8,15],upholstery)
                add([x+.25,8.5,1.25],[x+2.35,10.8,12.5],upholstery)
        model(name+("_"+part if sofa else ""),pieces)
    facing(name,("single","left","middle","right") if sofa else None)


def banister():
    pieces=[box([6,-12,6],[10,11,10],"walnut"),box([5.6,-5,5.6],[10.4,-3,10.4],"brass"),
            box([5.8,7,5.8],[10.2,9,10.2],"brass")]
    for height,width,mat in ((10,3.5,"walnut"),(9,2.4,"brass"),(0,1.25,"brass")):
        pieces.append(box([8-width/2,height-1,-3.32],[8+width/2,height+1,19.32],mat,
                          ("x",45,[8,height,8])))
    model("tower_banister",pieces)
    facing("tower_banister")


def engine():
    pieces=[box([1,1,0],[15,14,3],"iron"),box([3,2,2],[13,13,6],"enamel"),
            box([5,5,6],[11,12,9],"brass"),box([6,6,8],[10,11,10],"iron"),
            box([3,22,0],[13,29,4],"iron"),box([5,25,3],[11,30,14],"enamel"),
            box([4,26,8],[12,31,15],"brass"),box([5,27,8],[11,30,15.5],"enamel")]
    for x in (1,13):
        pieces.append(box([x,1,3],[x+2,3,4],"brass"))
        pieces.append(box([x,11,3],[x+2,13,4],"brass"))
    model("engine_bearing",pieces)
    state("engine_bearing")
    jacket=[box([0,0,1],[16,16,16],"enamel"),box([.2,.25,.65],[15.8,1.4,2],"brass"),
            box([.2,14.6,.65],[15.8,15.75,2],"brass")]
    for x in (2.4,7.0,11.6):
        jacket.append(box([x,1.4,0],[x+2,14.6,2],"iron"))
        jacket.append(box([x+.45,1.4,-.2],[x+1.55,14.6,.15],"brass"))
    model("engine_jacket",jacket)
    facing("engine_jacket")


def lighting():
    pedestal=[]
    for bottom,top,width,material in ((0,1,12,"walnut"),(1,2,10,"brass"),(2,4,7,"walnut"),
                                     (4,12,4,"walnut"),(6,7,5,"brass"),(12,14,6,"brass"),(14,16,8,"walnut")):
        pedestal.append(box([8-width/2,bottom,8-width/2],[8+width/2,top,8+width/2],material))
    model("tower_pedestal",pedestal)
    state("tower_pedestal")
    shade=[box([6,0,6],[10,4,10],"brass"),box([1.5,3,1.5],[14.5,4.1,14.5],"brass"),
           box([2,4.1,2],[14,7.5,14],"ivory"),box([3,7.5,3],[13,9.5,13],"ivory"),
           box([4.5,9.5,4.5],[11.5,11,11.5],"ivory"),box([6,11,6],[10,12,10],"brass")]
    for x in (2,7.7,13.4):
        for z in (1.9,13.6): shade.append(box([x,4,z],[x+.6,7.5,z+.5],"brass"))
    model("tower_lampshade",shade)
    state("tower_lampshade")


def coffee_table():
    for name in ("end","center"):
        edge=1 if name=="end" else 0
        parts=[box([edge,8,0],[16,9.5,16],"walnut"),
               box([edge,8.9,0],[16,9.2,16],"brass"),
               box([edge+.25,9.5,.25],[16,10,15.75],"enamel"),
               box([0,5,7],[16,6,9],"walnut")]
        if name=="end":
            parts.extend([box([4,0,2],[9,1,14],"brass"),box([5.5,1,2],[7.5,8,4],"walnut"),
                          box([5.5,1,12],[7.5,8,14],"walnut"),box([5,7,2],[8,8,14],"brass")])
        else:
            parts.extend([box([5,10,5],[11,10.8,11],"brass"),box([3.5,10.8,4],[12.5,11.8,12],"brass"),
                          box([5,11.8,6],[7.5,14,8.5],"velvet"),box([7.7,11.8,7.9],[10.2,14.2,10.4],"ochre"),
                          box([9,11.8,5.2],[11.2,13.8,7.4],"velvet")])
        model("parlour_table_"+name,parts)
        facing("parlour_table_"+name)


def instruments():
    # Item displays in the map stretch X and Y independently. Keep the enamel, bezels
    # and control stems in actual depth; retain the map's lettering on the dial glass.
    for name in ("switch","gauge"):
        board=name=="switch"
        pieces=[box([0,0,6],[16,16,10],"walnut" if board else "iron"),
                box([.22,.22,5.5],[15.78,15.78,10.5],"brass"),
                box([.48,.48,5.25],[15.52,15.52,10.75],"enamel")]
        dials=[(x,12,1.72) for x in (2.7,6.7,10.7)] if board else [(8,8,6.9)]
        for x,y,r in dials:
            for a in (0,45):
                pieces.append(box([x-r*.72,y-r*.72,4],[x+r*.72,y+r*.72,12],"brass",("z",a,[x,y,8])))
            lens=box([x-r*.77,y-r*.77,3.8],[x+r*.77,y+r*.77,12.2],"ivory")
            for side in ("north","south"): lens["faces"][side]={"texture":"#dial","uv":[1.2,1.2,14.8,14.8]}
            pieces.append(lens)
        if board:
            for x in (2.3,4.15,6,7.85,9.7,11.55):
                for y in (2.8,5,7.2):
                    pieces.append(box([x-.45,y-.42,4.2],[x+.45,y+.42,11.8],"brass"))
                    pieces.append(box([x-.19,y-.2,3.25],[x+.19,y+.7,12.75],"iron"))
            for x in (13.0,13.8,14.6):
                pieces.append(box([x,1,4.35],[x+.36,15,11.65],"brass"))
        model(name,pieces,"mindspace","item",{"dial":"mindspace:block/gauge"})


def generate():
    materials()
    seat("parlour_chair","ochre")
    seat("cinema_chair","velvet")
    seat("dining_chair","enamel",dining=True)
    seat("parlour_sofa","ochre",sofa=True)
    banister()
    engine()
    lighting()
    coffee_table()
    instruments()


if __name__=="__main__":
    generate()
