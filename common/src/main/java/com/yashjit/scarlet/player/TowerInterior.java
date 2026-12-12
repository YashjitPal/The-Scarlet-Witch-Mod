package com.yashjit.scarlet.player;

import com.yashjit.scarlet.decor.DecorBlock;
import com.yashjit.scarlet.entity.TowerLift;
import com.yashjit.scarlet.registry.ScarletBlocks;
import com.yashjit.scarlet.registry.ScarletEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/** The imported tower's fixtures, in coordinates relative to its own cell. */
public final class TowerInterior {
    private TowerInterior() {}

    static boolean install(ServerLevel world,int cx,int cz) {
        var lift = TowerLift.find(world,cx,cz);
        if (lift == null) {
            lift = new TowerLift(ScarletEntities.TOWER_LIFT.get(),world);
            lift.setPos(cx+4.5,68,cz-11.5);
            if (!world.addFreshEntity(lift)) return false;
        }
        var shaft=new AABB(cx+1,65,cz-15,cx+8,104,cz-8);
        for (var display : world.getEntitiesOfClass(Display.class,shaft))
            if (display.entityTags().contains("vq_shell") || display.entityTags().stream().anyMatch(t->t.startsWith("vq_legend"))) display.discard();
        for (int x=2;x<=6;x++) for (int z=-14;z<=-9;z++) {
            var p=new BlockPos(cx+x,67,cz+z);
            if (world.getBlockState(p).is(Blocks.CUT_COPPER.waxed().unaffected())) world.removeBlock(p,false);
        }
        var base=new BlockPos(cx,0,cz);
        replace(world,base.offset(19,69,-15),Blocks.WARPED_PLANKS,Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING,Direction.WEST));
        replace(world,base.offset(19,69,-16),Blocks.WARPED_PLANKS,Blocks.SMOKER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.WEST));
        for (int y : new int[]{80,90}) replace(world,base.offset(12,y,-19),Blocks.BOOKSHELF,
                Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING,Direction.SOUTH));
        replace(world,base.offset(-18,68,3),Blocks.POLISHED_BLACKSTONE,
                Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT,false));
        var bulb=Blocks.COPPER_BULB.waxed().unaffected().defaultBlockState().setValue(BlockStateProperties.LIT,true);
        for (var lamp : new BlockPos[]{base.offset(-2,75,-20),base.offset(0,75,-14)})
            replace(world,lamp,Blocks.OCHRE_FROGLIGHT,bulb);
        return true;
    }
    static void furnish(ServerLevel world,int cx,int cz) {
        var base=new BlockPos(cx,0,cz);
        var lounge=ScarletBlocks.PARLOUR_CHAIR.get();
        var dining=ScarletBlocks.DINING_CHAIR.get();
        var sofa=ScarletBlocks.PARLOUR_SOFA.get();
        for (int z=-1;z<=8;z+=3) for (int x : new int[]{10,18}) seat(world,base.offset(x,68,z),Blocks.RED_SANDSTONE_STAIRS,dining);
        for (int z : new int[]{0,6}) seat(world,base.offset(-15,68,z),Blocks.RED_SANDSTONE_STAIRS,lounge);
        for (int z=1;z<=6;z++) seat(world,base.offset(-10,68,z),Blocks.BAMBOO_STAIRS,sofa);
        for (int z : new int[]{-16,-13,-10}) seat(world,base.offset(11,68,z),Blocks.WARPED_STAIRS,dining);
        for (int z=1;z<=5;z++) {
            seat(world,base.offset(16,78,z),Blocks.JUNGLE_STAIRS,sofa);
            seat(world,base.offset(16,88,z),Blocks.WARPED_STAIRS,sofa);
        }
        for (int z : new int[]{-12,-7,-2,3}) for (int x : new int[]{-17,-14,-11}) {
            int y=z < -2 ? 79 : 80;
            seat(world,base.offset(x,y,z),Blocks.CRIMSON_STAIRS,ScarletBlocks.CINEMA_CHAIR.get());
            lamp(world,base.offset(x+1,y,z));
        }
        for (int z=-11;z<=-5;z++) seat(world,base.offset(-4,98,z),Blocks.JUNGLE_STAIRS,dining);
        for (int z : new int[]{1,6}) seat(world,base.offset(-4,98,z),Blocks.JUNGLE_STAIRS,lounge);
        seat(world,base.offset(6,98,8),Blocks.JUNGLE_STAIRS,lounge);
        for (var p : new BlockPos[]{base.offset(-7,98,-3),base.offset(-4,98,-13),base.offset(8,98,0)}) lamp(world,p);
        var floating=base.offset(-11,92,4);
        var floor=floating.below(4);
        var throne=world.getBlockState(floating);
        if (throne.is(Blocks.RED_SANDSTONE_STAIRS) && world.isEmptyBlock(floor) && world.getBlockState(floor.below()).is(Blocks.STRIPPED_MANGROVE_WOOD)) {
            world.setBlockAndUpdate(floor,lounge.defaultBlockState().setValue(DecorBlock.FACING,throne.getValue(DecorBlock.FACING).getOpposite()));
            world.removeBlock(floating,false);
        }
        for (int x : new int[]{12,16}) for (int z : new int[]{-1,8}) {
            var p=base.offset(x,68,z);
            if (world.getBlockState(p.above()).is(Blocks.JUNGLE_SLAB)) replace(world,p,Blocks.DARK_OAK_FENCE,ScarletBlocks.TOWER_PEDESTAL.get().defaultBlockState());
        }
        for (int h : new int[]{0,10}) {
            for (int i=0;i<5;i++) {
                flightRail(world,base.offset(-3,69+h+i,5-i),Direction.NORTH,Direction.WEST);
                flightRail(world,base.offset(-2,74+h+i,1+i),Direction.SOUTH,Direction.EAST);
            }
            for (int i=0;i<4;i++) rail(world,base.offset(8+i,80+h+i,-9),Blocks.BIRCH_FENCE,Direction.EAST);
        }
        for (int i=0;i<4;i++) rail(world,base.offset(-10,89+i,-14+i),Blocks.DARK_OAK_FENCE,Direction.SOUTH);
        for (int x : new int[]{-18,-13}) {
            var mount=base.offset(x,70,-14);
            if (world.getBlockState(mount.north()).is(Blocks.BLAST_FURNACE) && world.isEmptyBlock(mount)
                    && world.isEmptyBlock(mount.above())) world.setBlockAndUpdate(mount,ScarletBlocks.ENGINE_BEARING.get().defaultBlockState());
            for (int y=69;y<=71;y++) for (int dx=-1;dx<=1;dx++) {
                var original=Blocks.COPPER_BLOCK.waxed().unaffected();
                for (var side : Direction.Plane.HORIZONTAL) {
                    var section=base.offset(x,y,-18).relative(side,2).relative(side.getClockWise(),dx);
                    replace(world,section,original,ScarletBlocks.ENGINE_JACKET.get().defaultBlockState().setValue(DecorBlock.FACING,side));
                }
            }
        }
    }
    static void finishParlourAndGauges(ServerLevel world,int cx,int cz) {
        var base=new BlockPos(cx,0,cz);
        for (int z : new int[]{0,7}) {
            var cushion=base.offset(-10,68,z==0 ? 1 : 6);
            if (world.getBlockState(cushion).is(ScarletBlocks.PARLOUR_SOFA.get())) replace(world,base.offset(-10,68,z),
                    Blocks.STRIPPED_BAMBOO_BLOCK,Blocks.CARPET.red().defaultBlockState());
        }
        furnishCoffeeTable(world,base);
        for (int x : new int[]{-18,-13}) {
            if (world.getBlockState(base.offset(x,70,-14)).is(ScarletBlocks.ENGINE_BEARING.get()))
                replace(world,base.offset(x,72,-15),Blocks.COPPER_GRATE.weathering().unaffected(),Blocks.AIR.defaultBlockState());
        }
    }
    private static void furnishCoffeeTable(ServerLevel world,BlockPos base) {
        var flower=base.offset(-14,69,3);
        if (!world.getBlockState(flower).is(Blocks.POTTED_DANDELION) && !world.isEmptyBlock(flower)) return;
        for (int x=-15;x<=-13;x++) for (int z=2;z<=4;z++) {
            var p=base.offset(x,68,z);
            if (!world.getBlockState(p).is(Blocks.DARK_OAK_SLAB) || !p.above().equals(flower) && !world.isEmptyBlock(p.above())) return;
        }
        if (!world.isEmptyBlock(flower)) world.removeBlock(flower,false);
        for (int x=-15;x<=-13;x++) {
            for (int z : new int[]{2,4}) world.setBlockAndUpdate(base.offset(x,68,z),Blocks.CARPET.red().defaultBlockState());
            var part=x==-14 ? ScarletBlocks.PARLOUR_TABLE_CENTER : ScarletBlocks.PARLOUR_TABLE_END;
            world.setBlockAndUpdate(base.offset(x,68,3),part.get().defaultBlockState()
                    .setValue(DecorBlock.FACING,x==-13 ? Direction.SOUTH : Direction.NORTH));
        }
    }
    private static void lamp(ServerLevel world,BlockPos p) {
        if (!world.getBlockState(p).is(Blocks.DARK_OAK_FENCE) || !world.getBlockState(p.above()).is(Blocks.LANTERN)) return;
        world.setBlockAndUpdate(p.above(),ScarletBlocks.TOWER_LAMPSHADE.get().defaultBlockState());
        world.setBlockAndUpdate(p,ScarletBlocks.TOWER_PEDESTAL.get().defaultBlockState());
    }
    private static void flightRail(ServerLevel world,BlockPos p,Direction ascent,Direction stair) {
        if (!world.getBlockState(p.below().relative(stair)).is(Blocks.OAK_STAIRS)) return;
        var state=world.getBlockState(p);
        if (state.is(Blocks.DARK_OAK_FENCE) || state.isAir()) rail(world,p,state.getBlock(),ascent);
    }
    private static void rail(ServerLevel world,BlockPos p,Block original,Direction ascent) {
        replace(world,p,original,ScarletBlocks.TOWER_BANISTER.get().defaultBlockState().setValue(DecorBlock.FACING,ascent));
    }
    private static void seat(ServerLevel world,BlockPos pos,Block expected,Block target) {
        var old=world.getBlockState(pos);
        boolean couch=target==ScarletBlocks.PARLOUR_SOFA.get();
        if (!old.is(expected) && !old.is(couch ? ScarletBlocks.COUCH.get() : ScarletBlocks.ARMCHAIR.get())) return;
        var facing=old.getValue(DecorBlock.FACING);
        if (old.is(expected)) facing=facing.getOpposite();
        var state=target.defaultBlockState().setValue(DecorBlock.FACING,facing);
        if (couch) state=state.setValue(com.yashjit.scarlet.decor.CouchBlock.PART,com.yashjit.scarlet.decor.CouchBlock.partAt(world,pos,facing));
        world.setBlockAndUpdate(pos,state);
    }
    private static void replace(ServerLevel world,BlockPos pos,Block expected,net.minecraft.world.level.block.state.BlockState state) {
        if (world.getBlockState(pos).is(expected)) world.setBlockAndUpdate(pos,state);
    }

    public static boolean use(ServerPlayer p,BlockHitResult hit) {
        var level=p.level();
        if (level.dimension()!=Mindspace.LEVEL || p.isSecondaryUseActive() || p.isSpectator()) return false;
        var room=MindspaceData.get(p).rooms.get(p.getUUID());
        if (room==null || room.blank() || room.origin().isEmpty() || !Mindspace.contains(room,p.position())) return false;
        var pos=hit.getBlockPos();
        int x=pos.getX()-room.x(), z=pos.getZ()-room.z(), y=pos.getY();
        if (x==6 && z==-7 && y>=69 && y<=99 && (y-69)%10==0 && level.getBlockState(pos).is(Blocks.STONE_BUTTON)) {
            return call(p,room,(y-69)/10);
        }
        if (z==-15 && x>=2 && x<=6 && hit.getDirection()==Direction.SOUTH) {
            var car=TowerLift.find(level,room.x(),room.z());
            if (car!=null && Math.abs(hit.getLocation().y-car.getY()-1.45)<0.52 && Math.abs(hit.getLocation().x-car.getX())<1.86) {
                return call(p,room,Math.clamp((int)Math.floor((hit.getLocation().x-car.getX())/0.90+2),0,3));
            }
        }
        // These wall-mounted models have no vanilla hit box. Use the wall face immediately behind the artwork.
        var point=hit.getLocation();
        var displays=level.getEntitiesOfClass(Display.ItemDisplay.class,new AABB(point,point).inflate(6));
        Display.ItemDisplay nearest=null;
        double best=Double.POSITIVE_INFINITY;
        for (var d : displays) {
            var item=d.getSlot(0).get();
            var id=item.get(DataComponents.ITEM_MODEL);
            if (id==null || !id.getNamespace().equals("mindspace")) continue;
            String kind=id.getPath();
            boolean crt=isChannel(kind), cinema=d.entityTags().contains("scarlet_cinema") || kind.equals("cinema");
            if (!(crt || cinema || kind.equals("pantry") || kind.equals("hearth") || kind.equals("archive")
                    || kind.equals("switch") || kind.equals("gauge"))) continue;
            boolean side=(crt && !cinema) || kind.equals("pantry") || kind.equals("hearth");
            double normal=side ? point.x-d.getX() : point.z-d.getZ();
            double across=side ? point.z-d.getZ() : point.x-d.getX();
            double high=point.y-d.getY();
            double width=cinema ? 5.75 : kind.equals("archive") || kind.equals("switch") ? 3.3 :
                    kind.equals("hearth") || kind.equals("pantry") ? 2.1 : 0.96;
            if (Math.abs(normal)>1.35 || Math.abs(across)>width || Math.abs(high)>(cinema ? 2.7 : kind.equals("switch") ? 2.2 : 1.2)) continue;
            double score=normal*normal+across*across+high*high;
            if (score<best) { best=score; nearest=d; }
        }
        if (nearest==null) return false;
        var slot=nearest.getSlot(0);
        var stack=slot.get().copy();
        String model=stack.get(DataComponents.ITEM_MODEL).getPath();
        var base=new BlockPos(room.x(),0,room.z());
        if (model.equals("cinema") || nearest.entityTags().contains("scarlet_cinema") || isChannel(model)) {
            boolean cinema=model.equals("cinema") || nearest.entityTags().contains("scarlet_cinema");
            if (cinema) nearest.addTag("scarlet_cinema");
            int channel=model.equals("cinema") ? 0 : model.charAt(3)-'0'+1;
            stack.set(DataComponents.ITEM_MODEL,Identifier.fromNamespaceAndPath("mindspace",cinema && channel==6 ? "cinema" : "crt"+(channel%6)));
            slot.set(stack);
        } else if (model.equals("pantry") || model.equals("archive")) {
            var cabinet=model.equals("pantry") ? base.offset(19,69,-15) : base.offset(12,nearest.getY()<86 ? 80 : 90,-19);
            var provider=level.getBlockState(cabinet).getMenuProvider(level,cabinet);
            if (provider==null) return false;
            p.openMenu(provider);
        } else if (model.equals("switch")) {
            boolean west=nearest.getX()<room.x()-8;
            var first=west ? base.offset(-19,73,-21) : base.offset(-2,75,-20);
            var second=west ? base.offset(-19,73,-12) : base.offset(0,75,-14);
            var type=west ? Blocks.REDSTONE_LAMP : Blocks.COPPER_BULB.waxed().unaffected();
            var state=level.getBlockState(first);
            if (!state.is(type)) return false;
            boolean lit=!state.getValue(BlockStateProperties.LIT);
            for (var lamp : new BlockPos[]{first,second}) {
                var light=level.getBlockState(lamp);
                if (light.is(type)) level.setBlockAndUpdate(lamp,light.setValue(BlockStateProperties.LIT,lit));
            }
        } else if (model.equals("hearth")) {
            var fire=base.offset(-18,68,3);
            var state=level.getBlockState(fire);
            if (!state.is(Blocks.CAMPFIRE)) return false;
            level.setBlockAndUpdate(fire,state.cycle(BlockStateProperties.LIT));
        } else if (model.equals("gauge")) {
            var car=TowerLift.find(level,room.x(),room.z());
            if (car==null) return false;
            p.sendOverlayMessage(Component.translatable("mindspace.lift_gauge", Math.round(car.getY())-68, TowerLift.height(car.target())-68));
        } else return false;
        level.playSound(null,pos,SoundEvents.COPPER_BULB_TURN_ON,SoundSource.BLOCKS,0.42F,1.22F);
        return true;
    }
    private static boolean isChannel(String model) {
        return model.length()==4 && model.startsWith("crt") && model.charAt(3)>='0' && model.charAt(3)<='5';
    }
    private static boolean call(ServerPlayer p,MindspaceData.Room r,int floor) {
        var car=TowerLift.find(p.level(),r.x(),r.z());
        if (car==null) return false;
        car.call(floor);
        p.level().playSound(null,p.blockPosition(),SoundEvents.STONE_BUTTON_CLICK_ON,SoundSource.BLOCKS,0.5F,1.35F);
        p.sendOverlayMessage(Component.translatable("mindspace.lift_call",Component.translatable("mindspace.floor"+floor)));
        return true;
    }
}
