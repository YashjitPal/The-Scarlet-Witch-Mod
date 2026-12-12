"""Generate the player-placeable editions of the Road sets and Mindspace furniture."""
from pathlib import Path
import json
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
MAIN = ROOT / "common/src/main"
ART = MAIN / "resources/assets/scarlet"
DATA = MAIN / "resources/data/scarlet"
JAVA = MAIN / "java/com/yashjit/scarlet/registry"


def read(path):
    return json.loads(path.read_text(encoding="utf8"))


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2)+"\n", encoding="utf8")


def namespace(key):
    return key if ":" in key else "minecraft:"+key


def recipe(name, ingredients, result=None, count=1, category="building"):
    inputs = [namespace(i) for i in ingredients.split()]
    write(DATA/"recipe"/(name+".json"), dict(type="minecraft:crafting_shapeless", category=category,
          ingredients=inputs, result=result or dict(id="scarlet:"+name, count=count)))
    write(DATA/"advancement/recipes"/(name+".json"), dict(parent="minecraft:recipes/root",
          criteria=dict(material=dict(trigger="minecraft:inventory_changed", conditions=dict(items=[dict(items=inputs[0])]))),
          requirements=[["material"]], rewards=dict(recipes=["scarlet:"+name])))


def block_item(name, model, tall=False):
    write(ART/"items"/(name+".json"), dict(model=dict(type="minecraft:model", model=model)))
    entry = dict(type="minecraft:item", name="scarlet:"+name)
    conditions = [dict(condition="minecraft:survives_explosion")]
    if tall:
        conditions.append(dict(condition="minecraft:block_state_property",block="scarlet:"+name,properties=dict(half="lower")))
    write(DATA/"loot_table/blocks"/(name+".json"), dict(type="minecraft:block", pools=[dict(rolls=1, conditions=conditions, entries=[entry])]))


def variants(name):
    return read(ART/"blockstates"/(name+".json"))["variants"]


def first_model(name):
    states=variants(name)
    target=next((v for k,v in states.items() if "part=single" in k), next(iter(states.values())))
    return (target[0] if isinstance(target,list) else target)["model"]


# Each row names the existing block (or model) and the materials that distinguish it in the recipe book.
EXISTING = """
mindspace_wallpaper paper paper pink_dye white_dye
parlour_chair birch_stairs yellow_wool stick
parlour_table_end dark_oak_slab dark_oak_fence gold_nugget
parlour_table_center dark_oak_slab dark_oak_slab dark_oak_fence
dining_chair dark_oak_stairs red_carpet stick
cinema_chair dark_oak_stairs red_wool black_carpet
parlour_sofa birch_slab yellow_wool yellow_wool stick
tower_banister dark_oak_fence stripped_dark_oak_log stick
engine_bearing copper_ingot iron_ingot redstone piston
engine_jacket copper_ingot cyan_dye iron_nugget
tower_pedestal dark_oak_log dark_oak_slab gold_nugget
tower_lampshade lantern yellow_wool gold_nugget
moon_dial_door dark_oak_door cyan_dye gold_ingot
ribbon_glass glass_pane orange_dye cyan_dye
jewel_glass glass_pane orange_dye red_dye amethyst_shard
globe_pendant lantern white_stained_glass iron_chain
studio_lounge_chair acacia_stairs orange_wool red_carpet
studio_cocktail_table acacia_slab acacia_fence glass_pane
studio_fieldstone stone bricks orange_terracotta
camp_log spruce_log spruce_slab
dune_sand sand short_grass
road_indigo_leaves oak_leaves blue_dye
road_violet_leaves oak_leaves purple_dye
road_ember_leaves oak_leaves orange_dye
road_forest_soil rooted_dirt moss_carpet
road_fern fern blue_dye
road_elm dark_oak_log gray_dye
road_bough scarlet:road_elm stick
road_stump scarlet:road_elm dark_oak_slab
road_canopy azalea_leaves blue_dye purple_dye
"""

# part, item ID, ingredients. Models and their rotations come straight from the corresponding trial blockstate.
SETS = {
"water_trial": """
invitation coastal_invitation paper ink_sac pink_dye
wine wine_service glass_bottle sweet_berries glass_pane
honey coastal_honey_jar honey_bottle glass_pane
seed seed_jar glass_bottle wheat_seeds
jelly jelly_jar glass_bottle slime_ball
oil oil_bottle glass_bottle sunflower
sink coastal_sink cauldron quartz_slab iron_nugget
antidote antidote_basin cauldron amethyst_shard glow_ink_sac
vial coastal_vial glass_bottle pink_dye iron_nugget
oven coastal_oven furnace iron_trapdoor quartz
oven_hood coastal_oven_hood smooth_quartz_slab iron_bars
""",
"protection_studio": """
record studio_turntable jukebox black_carpet iron_nugget
chalk studio_chalk_circle calcite bone_meal white_dye
drums studio_drum_kit red_wool leather iron_bars stick
bass studio_bass_guitar acacia_planks string copper_nugget
piano studio_piano black_wool bone_block note_block
moon studio_moon_panel gold_ingot cyan_terracotta glowstone_dust
""",
"spirit_cabin": """
water camp_water_basin bowl blue_stained_glass
besoms cabin_besom_bundle hay_block stick string
box cabin_board_box spruce_planks paper black_dye
lamp cabin_lamp lantern orange_wool spruce_slab
crt cabin_crt black_concrete glass_pane redstone
garland cabin_garland string glow_berries yellow_dye
quilt cabin_quilt red_wool white_carpet blue_carpet
sofa cabin_sofa spruce_stairs brown_wool red_carpet
shelf cabin_shelf spruce_slab book flower_pot
papers cabin_papers paper paper ink_sac
moon cabin_moon smooth_quartz_slab glowstone_dust yellow_dye
board_table cabin_board_table spruce_slab spruce_fence green_carpet
floor_cushion cabin_floor_cushion orange_wool string
striped_cushion cabin_striped_cushion orange_wool red_carpet string
wrapped_post cabin_wrapped_post stripped_spruce_log glow_berries string
watch cabin_watch clock leather iron_nugget
gold_leaves golden_road_leaves oak_leaves yellow_dye gold_nugget
return_lantern cabin_return_lantern lantern amethyst_shard
loft_panel cabin_loft_panel spruce_trapdoor spruce_slab
""",
"divination_chamber": """
deck reading_deck paper purple_dye amethyst_shard
space tarot_mat purple_carpet gold_nugget
queen queen_of_cups_card paper gold_nugget water_bucket
pentacles three_of_pentacles_card paper gold_nugget emerald
knight knight_of_wands_card paper gold_nugget blaze_powder
priestess high_priestess_card paper gold_nugget lapis_lazuli
swords three_of_swords_card paper gold_nugget iron_nugget
tower tower_card paper gold_nugget stone_bricks
reversed reversed_tower_card paper gold_nugget cracked_stone_bricks
death death_card paper gold_nugget bone
reader tarot_reader_seat dark_oak_stairs purple_wool
visitor tarot_guest_seat dark_oak_stairs blue_wool
memory pressed_memory book amethyst_shard feather
blade castle_ceiling_sword iron_sword iron_chain
embedded embedded_castle_sword iron_sword stone_bricks
shelf castle_bookshelf bookshelf dark_oak_slab amethyst_shard
road_shoes road_shoes_display leather leather black_dye
wrist_binding braided_binding string brown_dye rabbit_hide
open_locket open_keepsake_locket scarlet:keepsake_locket iron_nugget
earth_bed cracked_earth_bed coarse_dirt deepslate
blossom trial_dandelion dandelion coarse_dirt deepslate
withered withered_trial_flower dead_bush coarse_dirt deepslate
fissure slate_fissure deepslate flint
drawer morgue_drawer_face scarlet:riveted_steel_panel iron_trapdoor
"""}
DOORS = [("coastal_moon_door","trial_moon","trial_moon_top","birch_door gold_nugget prismarine_crystals"),
         ("castle_iron_maiden","divination_maiden","divination_maiden_head","iron_door iron_bars black_dye"),
         ("castle_chamber_door","minecraft:block/dark_oak_door_bottom_left","minecraft:block/dark_oak_door_top_left","dark_oak_door iron_ingot purple_dye")]
CLOTHES = dict(billy="cyan",agatha="purple",jen="pink",alice="orange",lilia="yellow",sharon="white",
               peacoat="blue",botanical="lime",fern_wrap="green",sailor="light_blue",lavender="magenta",chambray="gray",marigold="red")


def generate():
    lang_path=ART/"lang/en_us.json"
    lang=read(lang_path)
    registrations=[]
    for line in EXISTING.strip().splitlines():
        name, ingredients=line.split(" ",1)
        recipe(name, ingredients)
        if not (ART/"items"/(name+".json")).exists():
            block_item(name,first_model(name))
        lang.setdefault("block.scarlet."+name, name.replace("_"," ").title())
    for state, rows in SETS.items():
        source=variants(state)
        for line in rows.strip().splitlines():
            part,name,ingredients=line.split(" ",2)
            target=next(v for k,v in source.items() if part == k.split(",")[0].split("=")[-1] and
                        ("facing=" not in k or "facing=north" in k) and "open=true" not in k)
            model=target["model"]
            light={"lamp":14,"crt":9,"moon":12,"garland":9,"wrapped_post":9,"return_lantern":14,"antidote":13}.get(part,0)
            material=("METAL" if state=="water_trial" else "WOOL" if part in ("quilt","sofa","floor_cushion","striped_cushion")
                      else "WOOD")
            path=model.split(":")[1]
            elems=read(ART/"models"/(path+".json")).get("elements",[]) if model.startswith("scarlet:") else []
            bounds=[max(0,min(16,f(e[end][a] for e in elems))) for end,f in (("from",min),("to",max)) for a in range(3)] if elems else [0,13,0,16,16,16]
            for a in range(3): bounds[a+3]=max(bounds[a]+0.1,bounds[a+3])
            box=",".join(f"{v:g}" for v in bounds)
            registrations.append(f'        prop("{name}", Block.box({box}), SoundType.{material}, {light});')
            write(ART/"blockstates"/(name+".json"),dict(variants={"facing="+d:dict(model=model,y=(y+target.get("y",0))%360)
                  for d,y in zip(("north","east","south","west"),(0,90,180,270))}))
            block_item(name,model)
            recipe(name,ingredients)
            lang["block.scarlet."+name]=name.replace("_"," ").title()
    for name,lower,upper,ingredients in DOORS:
        out={}
        for side,angle in zip(("north","east","south","west"),(0,90,180,270)):
            for half,art in (("lower",lower),("upper",upper)):
                for hinge in ("left","right"):
                    for opened in (False,True):
                        turn=(90 if hinge=="left" else -90) if opened else 0
                        state=f"facing={side},half={half},hinge={hinge},open={str(opened).lower()}"
                        if name=="castle_chamber_door":
                            vanilla=variants("moon_dial_door")[state]
                            out[state]=dict(model=vanilla["model"].replace("scarlet:block/moon_dial_door_","minecraft:block/dark_oak_door_"),y=vanilla.get("y",0))
                        else:
                            out[state]=dict(model="scarlet:block/"+art,y=(angle+turn)%360)
        write(ART/"blockstates"/(name+".json"),dict(variants=out))
        block_item(name,lower if ":" in lower else "scarlet:block/"+lower,True)
        registrations.append(f'        door("{name}");')
        recipe(name,ingredients)
        lang["block.scarlet."+name]=name.replace("_"," ").title()
    name="parlour_spirit_board"
    states={"facing="+d+",pointer="+str(i):dict(model=f"scarlet:block/spirit/board_{i}",y=y)
            for d,y in zip(("north","east","south","west"),(0,90,180,270)) for i in range(28)}
    write(ART/"blockstates"/(name+".json"),dict(variants=states))
    block_item(name,"scarlet:block/spirit/board_0")
    recipe(name,"spruce_slab paper ink_sac glass_pane")
    lang["block.scarlet."+name]="Parlour Spirit Board"
    for i,name in enumerate(("the_binding","the_summons","the_singer","the_watchfire")):
        recipe(name, "painting "+("purple_dye","cyan_dye","orange_dye","red_dye")[i],dict(id="minecraft:painting",components={"minecraft:painting/variant":"scarlet:"+name}))
    for name,color in CLOTHES.items():
        key=name+"_costume"
        recipe(key,f"white_wool string {color}_dye leather",category="equipment")
        texture="scarlet:item/"+key
        write(ART/"items"/(key+".json"),dict(model=dict(type="minecraft:model",model=texture)))
        write(ART/"models/item"/(key+".json"),dict(parent="minecraft:item/generated",textures=dict(layer0=texture)))
        skin=Image.open(ART/"textures/entity/costume/coastal"/(name+".png")).convert("RGBA")
        w,h=skin.size
        def patch(rect,size):
            return skin.crop(tuple(int(p*k/64) for p,k in zip(rect,(w,h,w,h)))).resize(size,Image.Resampling.NEAREST)
        icon=Image.new("RGBA",(16,16))
        icon.paste(patch((20,20,28,32),(8,12)),(4,2))
        sleeve=patch((44,20,48,28),(3,6))
        icon.paste(sleeve,(1,2)); icon.paste(sleeve.transpose(Image.Transpose.FLIP_LEFT_RIGHT),(12,2))
        icon.save(ART/"textures/item"/(key+".png"))
        lang["item.scarlet."+key]=name.replace("_"," ").title()+" Coastal Outfit"
    lang.update({"itemGroup.scarlet.road":"Witches' Road","itemGroup.scarlet.mindspace":"Vision's Mindspace",
                 "block.scarlet.radial_grow_light":"Radial Grow Light"})
    write(lang_path,lang)
    radial()
    java = """// Generated by tools/assetgen/trial_furnishings.py
package com.yashjit.scarlet.registry;

import com.yashjit.scarlet.decor.MoonDialDoor;
import com.yashjit.scarlet.decor.StudioFurnishing;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.VoxelShape;

final class TrialFurnishings {
    private static void prop(String id, VoxelShape shape, SoundType sound, int light) {
        ScarletBlocks.road(id, p -> new StudioFurnishing(p,shape),
                BlockBehaviour.Properties.of().noOcclusion().strength(1).sound(sound).lightLevel(s -> light));
    }
    private static void door(String id) {
        ScarletBlocks.road(id, MoonDialDoor::new, BlockBehaviour.Properties.of().noOcclusion().strength(2).sound(SoundType.WOOD), true);
    }
    static void register() {
"""+ "\n".join(registrations)+"\n    }\n}\n"
    (JAVA/"TrialFurnishings.java").write_text(java,encoding="utf8")


def radial():
    name="radial_grow_light"
    vs={}
    # The long tubes on the set overlap adjacent cells. Rotate the brackets and end caps on the same axis.
    for angle in range(8):
        for lit in (False,True):
            key=("tube_" if lit else "spent_")+str(angle)
            src=read(ART/"models/block"/("divination_"+key+".json"))
            elems=src["elements"]
            rot=elems[0].get("rotation")
            along_x=3<=angle<=6
            def piece(x,y,z,X,Y,Z,tex):
                start,end=([z,y,x],[Z,Y,X]) if along_x else ([x,y,z],[X,Y,Z])
                e=dict(**{"from":start,"to":end},faces={d:dict(texture="#"+tex,uv=[0,0,8,8]) for d in ("north","south","east","west","up","down")})
                if rot: e["rotation"]=rot
                elems.append(e)
            for z in (-6,20):
                piece(5.5,13.4,z,10.5,16,z+2,"steeltrim")
                piece(6,13,z+.5,10,13.6,z+1.5,"goldrim")
            piece(4.5,15,5.5,11.5,16,10.5,"rubber")
            model="radial_"+key
            write(ART/"models/block"/(model+".json"),src)
            vs[f"angle={angle},lit={str(lit).lower()}"]=dict(model="scarlet:block/"+model)
    write(ART/"blockstates"/(name+".json"),dict(variants=vs))
    block_item(name,"scarlet:block/radial_tube_0")
    recipe(name,"scarlet:violet_grow_tube scarlet:violet_grow_tube copper_ingot")


if __name__=="__main__":
    generate()
