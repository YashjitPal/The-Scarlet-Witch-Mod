"""Import the VisionQuest tower and its immediate approach from a Java-world zip.

Usage: python tools/assetgen/mindspace.py <world.zip> (requires nbtlib).
"""
import gzip
import io
import math
from pathlib import Path
import sys
import zipfile
import zlib

import nbtlib as n


ROOT = Path(__file__).resolve().parents[2] / "common/src/main/resources"
RADIUS = 84
BASE = 59


def chunks(raw):
    for i in range(1024):
        start = int.from_bytes(raw[i*4:i*4+3], "big") * 4096
        if start:
            end = start + 4 + int.from_bytes(raw[start:start+4], "big")
            yield n.File.parse(io.BytesIO(zlib.decompress(raw[start+5:end])))


def inside(x, y, z):
    return BASE <= y <= 134 and x*x + z*z < RADIUS*RADIUS


def vector(values, tag):
    return n.List[tag]([tag(v) for v in values])


def convert(archive):
    blocks, entities, palette, ids = [], [], [], {}
    with zipfile.ZipFile(archive) as world:
        for name in world.namelist():
            if "/region/" in name:
                for chunk in chunks(world.read(name)):
                    cx, cz = int(chunk["xPos"])*16, int(chunk["zPos"])*16
                    if abs(cx+8) > RADIUS+8 or abs(cz+8) > RADIUS+8:
                        continue
                    tiles = {(int(b["x"]),int(b["y"]),int(b["z"])): b for b in chunk["block_entities"]}
                    for section in chunk["sections"]:
                        bottom = int(section["Y"])*16
                        if bottom+15 < BASE or bottom > 134: continue
                        states = section.get("block_states", {})
                        local = states.get("palette", [])
                        if not local or len(local)==1 and str(local[0]["Name"])=="minecraft:air": continue
                        bits = max(4,(len(local)-1).bit_length())
                        packed = states.get("data")
                        for i in range(4096):
                            x,y,z = cx+i%16,bottom+i//256,cz+(i//16)%16
                            if not inside(x,y,z): continue
                            per = 64//bits
                            idx = 0 if packed is None else (int(packed[i//per]) >> ((i%per)*bits)) & ((1<<bits)-1)
                            state = local[idx]
                            if str(state["Name"])=="minecraft:air": continue
                            if str(state["Name"])=="minecraft:magenta_glazed_terracotta":
                                state = n.Compound({**state,"Name":n.String("scarlet:mindspace_wallpaper")})
                            key = state.snbt()
                            if key not in ids:
                                ids[key]=len(palette)
                                palette.append(state)
                            entry = n.Compound({"pos":vector((x+RADIUS,y-BASE,z+RADIUS),n.Int),"state":n.Int(ids[key])})
                            if (x,y,z) in tiles:
                                entry["nbt"] = n.Compound({k:v for k,v in tiles[x,y,z].items() if k not in ("x","y","z")})
                            blocks.append(entry)
            elif "/entities/" in name:
                for chunk in chunks(world.read(name)):
                    for e in chunk.get("Entities",[]):
                        x,y,z=map(float,e["Pos"])
                        if not inside(x,y,z) or str(e["id"]) not in ("minecraft:item_display","minecraft:text_display","minecraft:block_display"): continue
                        pos=(x+RADIUS,y-BASE,z+RADIUS)
                        entities.append(n.Compound({"pos":vector(pos,n.Double),"blockPos":vector(map(math.floor,pos),n.Int),
                                "nbt":n.Compound({k:v for k,v in e.items() if k not in ("UUID","Pos")})}))
        pack=next(k for k in world.namelist() if k.endswith("/resources.zip"))
        with zipfile.ZipFile(io.BytesIO(world.read(pack))) as assets:
            for key in assets.namelist():
                if key.startswith("assets/mindspace/") and ".." not in Path(key).parts and not key.endswith("/"):
                    dest=ROOT/key
                elif key=="assets/minecraft/textures/block/magenta_glazed_terracotta.png":
                    dest=ROOT/"assets/scarlet/textures/block/mindspace_wallpaper.png"
                else: continue
                dest.parent.mkdir(parents=True,exist_ok=True)
                dest.write_bytes(assets.read(key))
    tiles = {(x,z): ([],[]) for x in range(12) for z in range(12)}
    for entries, index in ((blocks,0),(entities,1)):
        for entry in entries:
            x,y,z = entry["pos"]
            tx,tz = (math.floor(x)+12)//16,(math.floor(z)+12)//16
            for key in ("pos","blockPos"):
                if key in entry:
                    pos=entry[key]
                    pos[0]=type(pos[0])(pos[0]+12-tx*16)
                    pos[2]=type(pos[2])(pos[2]+12-tz*16)
            tiles[tx,tz][index].append(entry)
    dest=ROOT/"data/scarlet/structure/mindspace/tower"
    dest.mkdir(parents=True,exist_ok=True)
    for (tx,tz),(pieces,decor) in tiles.items():
        used=sorted({int(b["state"]) for b in pieces})
        indices={v:k for k,v in enumerate(used)}
        for b in pieces: b["state"]=n.Int(indices[int(b["state"])])
        result=n.File({"DataVersion":n.Int(4671),"size":vector((16,76,16),n.Int),
                "palette":n.List[n.Compound]([palette[j] for j in used]),"blocks":n.List[n.Compound](pieces),
                "entities":n.List[n.Compound](decor)})
        with (dest/f"{tx}_{tz}.nbt").open("wb") as stream, gzip.GzipFile(fileobj=stream,mode="wb",mtime=0) as out:
            result.write(out)
    print(len(blocks),"blocks,",len(entities),"display entities,",len(palette),"states")


if __name__=="__main__":
    convert(sys.argv[1])
    from mindspace_furniture import generate
    generate()
