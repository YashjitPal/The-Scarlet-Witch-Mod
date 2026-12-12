package com.yashjit.scarlet.client.dev;

import com.yashjit.scarlet.player.Mindspace;
import com.yashjit.scarlet.player.Mindspace.Action;
import com.yashjit.scarlet.player.VisionPower;
import com.yashjit.scarlet.entity.TowerLift;
import com.yashjit.scarlet.entity.StarkAI;
import com.yashjit.scarlet.registry.ScarletBlocks;
import com.yashjit.scarlet.client.fx.MindspacePassage;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import java.util.Set;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class MindspaceChecks {
    private static Vec3 entry;
    private static BlockPos mark;
    private static volatile long requested;
    private static volatile String visit;
    static void timing(String name) { visit=name; requested=System.nanoTime(); }
    static void enterTower(ServerPlayer p) {
        entry = p.position();
        timing("fresh tower");
        VisionPowerChecks.cast(p,VisionPower.MINDSPACE);
    }
    static void portrait(Minecraft mc) {
        check(mc.level.dimension() != Mindspace.LEVEL && MindspacePassage.active(), "camera precedes dimension change");
        check(mc.gameRenderer.mainCamera().isDetached(), "external portrait camera");
    }
    static void arrived(Minecraft mc) {
        check(mc.level.dimension() == Mindspace.LEVEL && mc.gui.screen() == null, "terrain revealed");
        check(!MindspacePassage.active() && mc.options.getCameraType() == CameraType.FIRST_PERSON
                && !mc.gameRenderer.mainCamera().isDetached(), "first person restored");
        com.yashjit.scarlet.Scarlet.LOG.info("Mindspace {} request to playable: {} ms",visit,(System.nanoTime()-requested)/1_000_000);
    }
    static void warmBlank(ServerPlayer p) {
        check(p.level().getBlockState(mark).is(Blocks.SEA_LANTERN), "arrival at saved blank layout");
        check(Mindspace.act(p,Action.RETURN), "return from repeat visit");
        com.yashjit.scarlet.Scarlet.LOG.info("Mindspace cinematic passed for cold tower and saved blank");
    }
    static void warmTower(ServerPlayer p) {
        check(p.level().dimension() == Mindspace.LEVEL && Mindspace.cell(p.getZ()) + 78 == p.blockPosition().getZ(),
                "saved tower landing");
        check(p.gameMode.getGameModeForPlayer() == GameType.ADVENTURE, "saved adventure mode");
        check(Mindspace.act(p,Action.RETURN), "return from saved tower");
        com.yashjit.scarlet.Scarlet.LOG.info("Mindspace cinematic passed for all three Vision suits");
    }
    static void towerReady(ServerPlayer p) {
        check(p.level().dimension()==Mindspace.LEVEL && p.isCreative(), "enter with power");
        check(Mindspace.act(p,Action.TOWER), "tower selected");
        int x=Mindspace.cell(p.getX()),z=Mindspace.cell(p.getZ());
        check(p.level().getBlockState(new BlockPos(x+8,125,z+7)).is(Blocks.SMOOTH_STONE),"tower spire");
        check(p.level().isEmptyBlock(new BlockPos(x+100,63,z)),"void outside crop");
        check(Mindspace.privateOwner(p), "private owner command access");
    }
    static void towerFloor(ServerPlayer p) {
        check(Mindspace.act(p,Action.FLOOR_2),"floor transport");
        check(p.getY()==88 && p.level().noCollision(p),"walkable floor landing");
    }
    private static TowerLift cabin(ServerPlayer p) {
        var car=TowerLift.find(p.level(),Mindspace.cell(p.getX()),Mindspace.cell(p.getZ()));
        check(car!=null,"native cabin installed");
        return car;
    }
    private static void click(ServerPlayer p, BlockPos pos, Vec3 point, Direction face) {
        var hand=InteractionHand.MAIN_HAND;
        var hit=new BlockHitResult(point,face,pos,false);
        check(p.gameMode.useItemOn(p,p.level(),p.getItemInHand(hand),hand,hit).consumesAction(),"use fixture "+pos);
    }
    private static void stand(ServerPlayer p,double x,int y,double z,float yaw) {
        p.teleportTo(p.level(),Mindspace.cell(p.getX())+x,y,Mindspace.cell(p.getZ())+z,java.util.Set.of(),yaw,0,true);
    }
    static void callLift(ServerPlayer p) {
        var car=cabin(p);
        check(car.floor()==0 && car.open(),"lift starts open in lobby");
        var pos=new BlockPos(Mindspace.cell(p.getX())+6,89,Mindspace.cell(p.getZ())-7);
        click(p,pos,Vec3.atCenterOf(pos),Direction.SOUTH);
        check((car.calls() & 4)!=0,"hall call registered");
    }
    static boolean docked(Minecraft mc,int floor) {
        return !mc.level.getEntitiesOfClass(TowerLift.class,mc.player.getBoundingBox().inflate(45),
                c -> Math.abs(c.getY()-TowerLift.height(floor))<0.01 && c.open()).isEmpty();
    }
    static void board(ServerPlayer p) {
        check(cabin(p).floor()==2 && cabin(p).open(),"floor two doors open");
        check(Mindspace.act(p,Action.SURVIVAL),"ride in survival");
        stand(p,4.5,88,-10.4F,180);
    }
    static void selectLobby(ServerPlayer p) {
        var car=cabin(p);
        var point=new Vec3(car.getX()-1.35,car.getY()+1.42,car.getZ()-2.5);
        click(p,BlockPos.containing(point.add(0,0,-0.01)),point,Direction.SOUTH);
        check((car.calls() & 1)!=0,"rear panel registered lobby");
        stand(p,4.5,88,-8.75,180);
    }
    static void clearDoor(ServerPlayer p) {
        check(cabin(p).open() && cabin(p).floor()==2,"obstructed doorway held open");
        stand(p,4.5,88,-11.8,0);
    }
    static boolean riding(Minecraft mc) {
        return mc.player.getVehicle() instanceof TowerLift car && car.getY()>70 && car.getY()<86;
    }
    static void checkRide(ServerPlayer p) {
        var car=cabin(p);
        check(p.getVehicle()==car && car.getY()<88 && car.getY()>68,"travelling with cabin");
        check(Math.abs(p.getY()-car.getY())<0.8,"deck follows cabin");
        // Another floor calls while this car is carrying a passenger down.
        car.call(1);
        check((car.calls() & 2)!=0,"next floor queued");
    }
    static void furniture(ServerPlayer p) {
        var car=cabin(p);
        check(car.floor()==0 && car.open() && !p.isPassenger() && Math.abs(p.getY()-68)<0.1 && p.isAlive(),"survival disembark");
        int x=Mindspace.cell(p.getX()),z=Mindspace.cell(p.getZ());
        var chair=new BlockPos(x+10,68,z-1);
        check(p.level().getBlockState(chair).is(ScarletBlocks.DINING_CHAIR.get()),"native dining seat");
        stand(p,10.5,68,1,180);
        click(p,chair,Vec3.atCenterOf(chair),Direction.SOUTH);
        check(p.isPassenger(),"usable furniture seat");
        p.stopRiding();
        var pantry=new BlockPos(x+19,69,z-15);
        stand(p,17.5,68,-14.5,90);
        click(p,pantry,Vec3.atCenterOf(pantry),Direction.WEST);
        check(p.containerMenu!=p.inventoryMenu,"pantry inventory");
        p.closeContainer();
        check(p.level().getBlockState(pantry.north()).is(Blocks.SMOKER),"kitchen smoker");
        stand(p,-15.5,69,3.5,90);
        var hearth=new BlockPos(x-19,70,z+3);
        click(p,hearth,new Vec3(x-18,70.45,z+3.5),Direction.EAST);
        var lit=net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
        check(p.level().getBlockState(new BlockPos(x-18,68,z+3)).getValue(lit),"hearth ignited");
        stand(p,-2.3,70,-18.6,180);
        click(p,new BlockPos(x-3,71,z-21),new Vec3(x-2.25,71.3,z-20),Direction.SOUTH);
        check(!p.level().getBlockState(new BlockPos(x-2,75,z-20)).getValue(lit),"switchboard lights");
        stand(p,-13.5,80,-17.5,180);
        var wall=new BlockPos(x-14,81,z-21);
        var screenPoint=new Vec3(x-13.5,81.96,z-20);
        click(p,wall,screenPoint,Direction.SOUTH);
        check(!p.level().getEntitiesOfClass(net.minecraft.world.entity.Display.ItemDisplay.class,
                new net.minecraft.world.phys.AABB(wall).inflate(2),e->e.entityTags().contains("scarlet_cinema")
                && "mindspace:crt0".equals(String.valueOf(e.getSlot(0).get().get(net.minecraft.core.component.DataComponents.ITEM_MODEL)))).isEmpty(),
                "cinema switched to first channel");
        com.yashjit.scarlet.Scarlet.LOG.info("Mindspace native elevator and furniture passed");
    }
    static void queuedArrival(ServerPlayer p) {
        check(cabin(p).floor()==1 && cabin(p).open() && cabin(p).calls()==0,"queued call served after disembark");
    }
    static void fixtures(ServerPlayer p) {
        var base=new BlockPos(Mindspace.cell(p.getX()),0,Mindspace.cell(p.getZ()));
        var level=p.level();
        for (int x : new int[]{-18,-13}) check(level.getBlockEntity(base.offset(x,70,-14))
                instanceof com.yashjit.scarlet.decor.EngineBearing.Bearing,"engine crank at "+x);
        for (int i=0;i<5;i++) check(level.getBlockState(base.offset(-3,69+i,5-i)).is(ScarletBlocks.TOWER_BANISTER.get()),"continuous stair rail");
        var sofa=level.getBlockState(base.offset(-10,68,3));
        check(sofa.is(ScarletBlocks.PARLOUR_SOFA.get()) && sofa.getValue(com.yashjit.scarlet.decor.CouchBlock.PART)
                ==com.yashjit.scarlet.decor.CouchPart.MIDDLE,"joined parlour sofa");
        check(level.getBlockState(base.offset(-11,88,4)).is(ScarletBlocks.PARLOUR_CHAIR.get()),"reading room seat on floor");
        check(level.getBlockState(base.offset(-16,80,-12)).is(ScarletBlocks.TOWER_LAMPSHADE.get()),"cinema aisle light");
        check(level.getBlockState(base.offset(-14,68,3)).is(ScarletBlocks.PARLOUR_TABLE_CENTER.get()),"parlour table");
        check(level.isEmptyBlock(base.offset(-18,72,-15)),"gauge face clear");
    }
    static void viewRoom(ServerPlayer p,double x,int y,double z,double lookX,double lookY,double lookZ) {
        double dx=lookX-x,dz=lookZ-z;
        float yaw=(float)Math.toDegrees(Math.atan2(-dx,dz));
        float pitch=(float)Math.toDegrees(-Math.atan2(lookY-y-p.getEyeHeight(),Math.hypot(dx,dz)));
        p.teleportTo(p.level(),Mindspace.cell(p.getX())+x,y,Mindspace.cell(p.getZ())+z,java.util.Set.of(),yaw,pitch,true);
    }
    private static java.util.List<StarkAI> residents(ServerPlayer p) {
        var center=new BlockPos(Mindspace.cell(p.getX()),84,Mindspace.cell(p.getZ()));
        return p.level().getEntitiesOfClass(StarkAI.class,new net.minecraft.world.phys.AABB(center).inflate(40));
    }
    static void castCheck(ServerPlayer p) {
        var cast=residents(p);
        for (var id : StarkAI.Identity.values()) {
            var matches=cast.stream().filter(ai->ai.identity==id).toList();
            check(matches.size()==1,"one resident for "+id+", found "+matches.size());
            var ai=matches.getFirst();
            check(ai.hasHome() && ai.isPersistenceRequired() && Math.abs(ai.getY()-id.y)<1,"station for "+id);
            check(ai.interact(p,InteractionHand.MAIN_HAND,new Vec3(0,1,0)).consumesAction(),"conversation with "+id);
        }
        var gate=new BlockPos(Mindspace.cell(p.getX())-6,99,Mindspace.cell(p.getZ())-2);
        check(p.level().getBlockState(gate).is(Blocks.COPPER_BARS.waxed().exposed())
                && !p.level().getBlockState(gate).getCollisionShape(p.level(),gate).isEmpty(),"barred loft");
        var ultron=cast.stream().filter(ai->ai.identity==StarkAI.Identity.ULTRON).findFirst().orElseThrow();
        check(!ultron.startRiding(p,true,true),"cannot carry Ultron");
        check(!ultron.teleportTo(p.level(),p.getX(),68,p.getZ(),java.util.Set.of(),0,0,true),"cannot teleport Ultron out of loft");
        check(!ultron.teleportTo(p.level().getServer().overworld(),0,68,0,java.util.Set.of(),0,0,true),"cannot teleport Ultron to overworld");
        ultron.setPos(ultron.getX(),88,ultron.getZ());
    }
    static void loftCheck(ServerPlayer p) {
        var ultron=residents(p).stream().filter(ai->ai.identity==StarkAI.Identity.ULTRON).findFirst().orElseThrow();
        check(ultron.getHomePosition().getY()==98 && Math.abs(ultron.getY()-98)<.3,"Ultron returned to loft after displacement");
    }
    static void emptyHousehold(ServerPlayer p) { check(residents(p).isEmpty(),"blank has no household"); }
    static void castPortrait(ServerPlayer p,StarkAI.Identity id) {
        var ai=residents(p).stream().filter(e->e.identity==id).findFirst().orElseThrow();
        var home=ai.getHomePosition();
        ai.getNavigation().stop();
        ai.setNoAi(true);
        double dx=id==StarkAI.Identity.DUM_E ? 2.25 : .6;
        double dz=id==StarkAI.Identity.ULTRON ? 1.85 : 2.5;
        float yaw=(float)Math.toDegrees(Math.atan2(-dx,dz));
        ai.snapTo(home.getX()+.5,home.getY()+p.level().getBlockFloorHeight(home),home.getZ()+.5,yaw,0);
        double x=ai.getX()-Mindspace.cell(p.getX()),z=ai.getZ()-Mindspace.cell(p.getZ());
        viewRoom(p,x+dx,home.getY(),z+dz,x,ai.getY()+1.06,z);
        ai.setYBodyRot(yaw);
        ai.setYHeadRot(yaw);
    }
    static void endPortrait(ServerPlayer p,StarkAI.Identity id) {
        residents(p).stream().filter(ai->ai.identity==id).findFirst().orElseThrow().setNoAi(false);
    }
    static void blank(ServerPlayer p) {
        check(Mindspace.act(p,Action.BLANK),"blank");
        mark=p.blockPosition().offset(2,0,0);
        p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(),"mindspace setblock ~2 ~ ~ minecraft:sea_lantern");
        check(p.level().getBlockState(mark).is(Blocks.SEA_LANTERN),"local command");
        check(Mindspace.act(p,Action.ADVENTURE) && p.gameMode.getGameModeForPlayer()==GameType.ADVENTURE,"adventure");
    }
    static void roundTrip(ServerPlayer p) {
        int cx=Mindspace.cell(p.getX()), cz=Mindspace.cell(p.getZ());
        Vec3 before = p.position();
        check(!p.teleportTo(p.level(),cx+85.5,70,cz,Set.of(),0,0,true) && p.position().equals(before),"enforced boundary");
        check(Mindspace.act(p,Action.TOWER) && Mindspace.act(p,Action.BLANK),"switch layouts");
        check(p.level().getBlockState(mark).is(Blocks.SEA_LANTERN),"retained build");
        check(Mindspace.act(p,Action.RETURN) && p.position().distanceTo(entry)<0.01,"return position");
        check(p.gameMode.getGameModeForPlayer()==GameType.SURVIVAL,"restored mode");
        check(!Mindspace.privateOwner(p),"regular command access restored");
        com.yashjit.scarlet.Scarlet.LOG.info("Mindspace round trip passed");
    }

    static void testBoundary(ServerPlayer p) {
        int x=Mindspace.cell(p.getX()), z=Mindspace.cell(p.getZ());
        check(Mindspace.act(p,Action.CREATIVE),"creative boundary");
        p.getAbilities().flying=true;
        p.onUpdateAbilities();
        stand(p,82,150,0,0);
        p.move(MoverType.SELF,new Vec3(8,16,0));
        check(p.getX()>x+83 && p.getBoundingBox().maxX<=x+Mindspace.RADIUS
                && Math.abs(p.getBoundingBox().maxY-Mindspace.TOP)<1e-5,"creative flight into wall and ceiling");

        check(Mindspace.act(p,Action.SURVIVAL),"survival boundary");
        stand(p,57,56,57,0);
        p.move(MoverType.SELF,new Vec3(8,-7,8));
        check(p.getX()>x+58 && Math.hypot(p.getBoundingBox().maxX-x,p.getBoundingBox().maxZ-z)<=Mindspace.RADIUS
                && Math.abs(p.getY()-Mindspace.BOTTOM)<1e-5 && p.verticalCollisionBelow,"diagonal wall and floor");
        Vec3 before=p.position();
        check(!p.teleportTo(p.level(),x+Mindspace.SPACING,70,z,Set.of(),0,0,true),"neighboring room teleport");
        check(!p.teleportTo(p.level(),30,0,0,Set.of(Relative.X,Relative.Y,Relative.Z),0,0,true),"relative teleport");
        check(!p.teleportTo(p.level().getServer().overworld(),0,70,0,Set.of(),0,0,true),"external teleport");
        p.teleportRelative(0,-5,0);
        p.setPos(x,70,z+Mindspace.SPACING);
        check(p.position().equals(before),"direct movement and relative connection teleport");
        check(p.teleportTo(p.level(),x+12,75,z+10,Set.of(),0,0,true)
                && p.position().equals(new Vec3(x+12,75,z+10)),"legal room teleport");
        var horse=EntityTypes.HORSE.create(p.level(),EntitySpawnReason.COMMAND);
        horse.snapTo(p.position());
        p.level().addFreshEntity(horse);
        check(p.startRiding(horse,true,true),"mount in room");
        horse.positionRider(p);
        check(!horse.teleportTo(p.level(),x+Mindspace.SPACING,80,z,Set.of(),0,0,true),"mounted teleport");
        horse.move(MoverType.SELF,new Vec3(85,0,0));
        horse.positionRider(p);
        check(p.isPassenger() && horse.getX()>x+78 && horse.getBoundingBox().maxX<x+Mindspace.RADIUS
                && p.getBoundingBox().maxX<x+Mindspace.RADIUS,"mounted movement");
        p.stopRiding();
        horse.discard();

        p.setGameMode(GameType.SPECTATOR);
        p.noPhysics=true;
        p.move(MoverType.SELF,new Vec3(200,200,0));
        check(p.getBoundingBox().maxX<x+Mindspace.RADIUS && p.getBoundingBox().maxY<=Mindspace.TOP,"spectator");
        check(Mindspace.act(p,Action.ADVENTURE),"adventure boundary");
        p.noPhysics=false;
        check(Mindspace.act(p,Action.HOME),"return to room landing");
    }

    static void strikePhysicalBody(ServerPlayer p, boolean lethal) {
        var body = Mindspace.bodyOf(p);
        check(body != null && body.mindspace() && body.level() == p.level().getServer().overworld()
                && body.position().distanceTo(entry)<.02 && body.appearance()!=null,"idle physical Vision at entry");
        var physical = (net.minecraft.server.level.ServerLevel)body.level();
        float before = p.getHealth();
        check(p.isCreative(),"temporary creative mode");
        check(body.hurtServer(physical,physical.damageSources().generic(),lethal ? 10000 : 8),"physical hit accepted");
        if (lethal) {
            check(!p.isAlive() && p.level()==physical && p.gameMode.getGameModeForPlayer()==GameType.SURVIVAL
                    && p.position().distanceTo(entry)<.02 && body.isRemoved() && Mindspace.bodyOf(p)==null,"death at physical body");
        } else {
            check(p.isAlive() && p.getHealth()<before && p.level().dimension()==Mindspace.LEVEL && p.getAbilities().invulnerable,
                    "nonlethal hit reaches owner in Creative Mindspace");
        }
    }

    static void markTower(ServerPlayer p) {
        mark = new BlockPos(Mindspace.cell(p.getX())+36,104,Mindspace.cell(p.getZ())+3);
        p.level().setBlockAndUpdate(mark,Blocks.LAPIS_BLOCK.defaultBlockState());
    }

    static void enterStormTower(ServerPlayer p) {
        entry = p.position();
        check(Mindspace.act(p,Action.TOWER),"tower selected for storm");
    }

    static void verifyTowerAfterDeath(ServerPlayer p) {
        check(mark.getX()-36==Mindspace.cell(p.getX()) && mark.getZ()-3==Mindspace.cell(p.getZ())
                && p.level().getBlockState(mark).is(Blocks.LAPIS_BLOCK),"player build survived death and new suit");
        check(Mindspace.bodyOf(p).appearance().outfit()==com.yashjit.scarlet.player.VisionAppearance.Outfit.WHITE,"white suit on return visit");
        check(Mindspace.act(p,Action.RETURN) && Mindspace.bodyOf(p)==null,"return removed physical body");
        com.yashjit.scarlet.Scarlet.LOG.info("Mindspace physical body, storm, death and cross-suit persistence passed");
    }
    private static void check(boolean condition,String label) {
        if (!condition) throw new IllegalStateException("Mindspace check failed: "+label);
    }
}
