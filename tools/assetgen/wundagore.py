"""Build the 26.3 summit temple structure. Requires nbtlib."""
import gzip
import math
from pathlib import Path

from nbtlib import Byte, Compound, Double, File, Int, IntArray, List, String


blocks = {}
brick = "deepslate_bricks"
tile = "deepslate_tiles"
trim = "polished_blackstone"
carved = "chiseled_polished_blackstone"
bronze = "exposed_cut_copper"
ember = "red_nether_bricks"


def put(x, y, z, block, **properties):
    blocks[x, y, z] = block, tuple(sorted(properties.items()))


def box(x1, y1, z1, x2, y2, z2, block, **properties):
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            for y in range(y1, y2 + 1):
                put(x, y, z, block, **properties)


def candles(x, y, z, count):
    put(x, y, z, "red_candle", candles=str(count), lit="true")


def brazier(x, y, z):
    put(x, y, z, carved)
    put(x, y + 1, z, "netherrack")
    put(x, y + 2, z, "fire")
    for dx, dz in [(1, 0), (-1, 0), (0, 1), (0, -1)]:
        put(x + dx, y + 1, z + dz, "polished_blackstone_brick_slab")




def tower_crown():
    # The rear and front lips share one circular bore so daylight carries through at an angle.
    cy = 68
    for z in range(-8, 5):
        end_bevel = max(0, abs(z + 2) - 3)
        outer = 15.8 - end_bevel * 0.5
        bore = 10.4 + end_bevel * 0.5
        for y in range(53, 85):
            for x in range(-19, 20):
                radius = math.hypot(x, y - cy)
                angle = math.degrees(math.atan2(y - cy, x))
                # The long left hook turns inward past twelve o'clock. The shorter right
                # horn shears diagonally across the rim, leaving a gap between the tips.
                fracture = 41 + (radius - bore) * 1.1 + (z + 2) * 0.33
                left_tip = 79 + (radius - bore) * 0.6 + (z + 2) * 0.18
                tip_distance = max(fracture - angle, angle - left_tip)
                thickness = min(7, 1.4 + max(0, tip_distance) * 0.22)
                if bore <= radius <= outer and tip_distance >= 0 and abs(z+1) <= thickness:
                    block = brick
                    if radius - bore < 1.5 or outer - radius < 1.3:
                        block = "polished_deepslate"
                    elif (x * 7 + y * 3 + z) % 19 < 3:
                        block = "cracked_deepslate_bricks"
                    if z == 4 and 12 < radius < 14 and int(angle + 180) % 22 < 5:
                        block = carved
                    put(x, y, z, block)
                elif radius < bore or 0 < angle < left_tip and radius < outer:
                    put(x, y, z, "air")
    # The surviving upper lip curls back into the opening at its broken end.
    for y, x, width, depth in [(80, 2, 2, 3), (79, 2, 2, 3), (78, 3, 1, 2), (77, 3, 1, 2), (76, 4, 0, 1)]:
        box(x-width, y, -1-depth, x+width, y, -1+depth, "polished_deepslate")
    # Ribbed piers cradle either side of the ring below its widest point.
    for side in (-1, 1):
        for y in range(41, 73):
            outer = 15 + (y - 41)//10
            inner = 10 if y < 57 else 13
            for x in range(inner, outer + 1):
                for z in range(-9, 4):
                    if y > 65 + (outer-x)*2 - (1 if side == 1 else 0):
                        continue
                    block = "polished_basalt" if x in (inner, outer) else brick
                    put(side*x, y, z, block)
        for y in range(25, 42):
            edge = 11 + (y-25)//4
            for x in range(10, edge+1):
                box(side*x, y, -8, side*x, y, 2, "polished_basalt" if x == edge else brick)


def sanctum():
    # Build into the crag. Explicit air preserves passage headroom at every terrain slope.
    for x in range(-17, 18):
        for z in range(-19, 9):
            width = 18 - max(0, -15-z, z-4)
            if abs(x) > width:
                continue
            vault = 17 + (16-abs(x))//3
            box(x, 1, z, x, vault, z, "air")
            put(x, vault+1, z, brick)
            ring = math.hypot(x, z+5)
            paving = bronze if 6.4 < ring < 7.2 or 4.4 < ring < 5.1 else tile
            put(x, 0, z, "cracked_deepslate_tiles" if x == z == 0 else paving)
    # Four square pilasters, like the figure columns of the chamber maquette.
    for side in (-1, 1):
        for z in (-12, 3):
            x = side*12
            box(x-2, 1, z-2, x+2, 1, z+2, trim)
            box(x-1, 2, z-1, x+1, 16, z+1, "polished_tuff")
            for y in range(3, 15):
                put(x, y, z+2, carved if y % 4 == 0 else "chiseled_tuff")
                put(x+side, y, z+1, "polished_basalt")
            box(x-2, 16, z-2, x+2, 17, z+2, trim)
        brazier(side*8, 1, -13)
        for z in (-8, 0):
            candles(side*15, 1, z, 4)

    # The arched relief faces the aisle. The shallow dais sits below the hems of the sculpted robe.
    box(-8, 1, -18, 8, 1, -13, "polished_deepslate")
    box(-6, 2, -18, 6, 2, -15, brick)
    box(-2, 3, -17, 2, 3, -15, carved)
    for side in (-1, 1):
        put(side*2, 4, -16, "polished_blackstone_stairs", facing="north")
    box(-7, 2, -20, 7, 20, -19, trim)
    for y in (5, 9, 13, 16):
        for x in (-3, 0, 3):
            put(x, y, -19, "ochre_froglight",axis="y")
    for side in (-1,1):
        for x in range(8,17):
            for y in range(1,17):
                z=-19 + max(0,x-13)
                put(side*x,y,z,"polished_deepslate" if y in (2,14) else brick)
                if (x+y)%6==0 or (x-y)%6==0:
                    put(side*x,y,z+1,"chiseled_tuff")
    for y in range(3, 21):
        edge = 6 if y < 17 else 5 if y < 19 else 3 if y == 19 else 1
        for side in (-1, 1):
            put(side*edge, y, -18, "chiseled_tuff" if y%3 == 0 else "polished_tuff")
            if y <= 14:
                put(side*7, y, -19, "shroomlight")
                put(side*7, y, -18, "waxed_weathered_copper_grate")
    # Masonry returns enclose the hall where the free-standing peak falls away.
    for z in range(-19, 9):
        width = min(17, 18 - max(0, -15-z, z-4)) + 1
        for side in (-1, 1):
            box(side*width, -4, z, side*width, 18, z, brick)
            for y in (1, 8, 16, 18):
                put(side*width, y, z, trim)
    box(-14, 0, -20, 14, 18, -20, brick)
    # A low rock shelf meets the first masonry course. The portal opens directly
    # into the hall and the flanking sanctuary walls can be seen from the valley.
    for x in range(-20, 21):
        distance = abs(x)
        height = 23 - max(0, distance-10)//2
        box(x, -5, 7, x, 0, 11, "polished_deepslate")
        for y in range(1, height+1):
            opening = 3 if y < 6 else 8-y
            if distance <= opening:
                continue
            z = 9 - y//10 - max(0, distance-15)//3
            face = trim if y in (2, height-1) else brick
            box(x, y, 7, x, y, max(z,7), face)
            if distance == opening+1 and y <= 9:
                put(x, y, z+1, carved)
            if distance in (6, 13, 19):
                box(x, y, z, x, y, z+1, "chiseled_deepslate" if y%5 == 0 else "polished_basalt")
            elif distance in (8,9,10,11,15,16,17) and 4 <= y <= height-3 and (distance+y)%5 == 0:
                put(x, y, z+1, "polished_tuff")
        put(x, height+1, 7, "deepslate_tile_slab")
    for side in (-1,1):
        brazier(side*6, 1, 11)
    # Narrow descending passage to the burial chamber beneath the throne.
    for z in range(-16, 9):
        depth = -min(9, (8-z)//2)
        box(8, depth+1, z, 11, depth+4, z, "air")
        box(8, depth, z, 11, depth, z, "polished_deepslate")
        if (8-z)%2 and depth > -9:
            box(8, depth, z, 11, depth, z, "deepslate_brick_stairs", facing="south")
    box(-9,-10,-23, 11,-10,-10, tile)
    box(-9,-9,-23, 11,-4,-10, "air")
    box(8,-9,-10,11,-9,-10,"deepslate_brick_stairs",facing="south")
    box(-10,-3,-24, 12,-3,-9, brick)
    for z in range(-23,-9):
        for side in (-10,12):
            box(side,-9,z,side,-4,z,brick)
            if (z+23)%5 in (1,2):
                for dx in range(2):
                    xx = side + (-dx if side < 0 else dx)
                    box(xx,-8,z,xx,-6,z,"air")
                    put(xx,-8,z,"bone_block",axis="z")
                put(side,-5,z,carved)
    for x in range(-9,12):
        box(x,-9,-24,x,-4,-24,brick)
        if x < 8: box(x,-9,-9,x,-4,-9,brick)
    box(-4,-9,-21,4,-9,-13,trim)
    box(-2,-8,-20,2,-7,-14,"chiseled_deepslate")
    box(-2,-6,-20,2,-6,-14,"polished_blackstone_brick_slab")
    for z in (-19,-15):
        put(0,-6,z,carved)
    for x in (-7,7):
        for z in (-22,-12):
            put(x,-9,z,carved)
            put(x,-8,z,"ochre_froglight",axis="y")
            candles(x,-7,z,3)
    # Twin stone bands and a seal across the coffin lid, flanked by ribbed burial niches.
    for z in (-19,-15):
        box(-2,-6,z,2,-6,z,"polished_tuff_slab")
    put(0,-6,-17,"chiseled_tuff")
    for z in (-22,-17,-12):
        for x in (-9,11):
            box(x,-9,z,x,-4,z,"polished_basalt")
            put(x,-5,z,"chiseled_deepslate")
    # The descending aisle remains open through the eastern end of the crypt.
    box(8,-8,-10,11,-6,-10,"air")

    # A tapering field of interlaced diamonds runs down from the circular crown.
    for y in range(23, 58):
        width = 11 + (y - 23)//15
        for x in range(-width, width+1):
            for z in range(-10, 3):
                if abs(x) < width-2 and -8 < z < 0:
                    continue
                put(x, y, z, "cracked_deepslate_bricks" if (x+2*y+3*z)%19 == 0 else brick)
            inner = 3 + (57-y)//4
            if abs(x) in (inner, width):
                put(x, y, 3, "polished_basalt")
            elif abs(x) < inner and ((x+y)%6 == 0 or (x-y)%6 == 0):
                put(x, y, 3, "polished_tuff")
    tower_crown()
    for side in (-1, 1):
        for x in range(17,22):
            for y in range(13,32-(x-17)*3):
                put(side*x,y,-5,brick)
                put(side*x,y,-4,trim)
    # Low, fractured buttresses and a lintel above the concealed portal.
    for side in (-1,1):
        for y in range(9,23):
            x=side*(14-(y-9)//5)
            box(x-1,y,3,x+1,y,6,brick)
    for x in range(-11,12):
        box(x,17,3,x,18,6,"polished_tuff" if x%3 else carved)


def export():
    palette = {}
    states = List[Compound]()
    entries = List[Compound]()
    for (x, y, z), state in sorted(blocks.items(), key=lambda item: (item[0][1], item[0][2], item[0][0])):
        assert -24 <= x <= 24 and -20 <= y <= 84 and -28 <= z <= 30
        if state not in palette:
            name, props = state
            tag = Compound({"id": String("minecraft:" + name)})
            if props:
                tag["properties"] = Compound({k: String(v) for k, v in props})
            palette[state] = len(states)
            states.append(tag)
        entries.append(Compound({"pos": List[Int]([x+24, y+20, z+28]), "state": Int(palette[state])}))
    # Odd dimensions place the anchor at the middle block of the 9 by 15 relief.
    anchor = [24, 31, 10]
    mural = Compound({"pos": List[Double]([24.5, 31.5, 10.03125]), "blockPos": List[Int](anchor),
                      "nbt": Compound({"id": String("minecraft:painting"), "variant": String("scarlet:wundagore_relief"),
                                       "facing": Byte(0), "block_pos": IntArray(anchor), "Invulnerable": Byte(1)})})
    template = File({"DataVersion": Int(5023), "size": List[Int]([49, 105, 59]), "palette": states,
                     "blocks": entries, "entities": List[Compound]([mural])})
    output = Path(__file__).resolve().parents[2] / "common/src/main/resources/data/scarlet/structure/wundagore/sanctum.nbt"
    output.parent.mkdir(parents=True, exist_ok=True)
    with output.open("wb") as raw, gzip.GzipFile(fileobj=raw, filename="", mode="wb", mtime=0) as packed:
        template.write(packed)


if __name__ == "__main__":
    sanctum()
    export()
