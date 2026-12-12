package com.yashjit.scarlet.client.dev;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.magic.*;
import com.yashjit.scarlet.platform.Services;
import com.yashjit.scarlet.registry.ScarletBlocks;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class WitchesRoadShowcase {
    private static GlobalPos origin;
    private static List<BlockState> ground;
    private static BlockPos landing;
    private static Vec3 gate;
    private static boolean steppedDown;
    private static final java.util.Map<BlockPos,BlockState> ledge = new java.util.HashMap<>();

    static void placeLedge(ServerPlayer p) {
        for (int x=-3; x<=-1; x++) for (int y=0; y < -x; y++) for (int z=-1; z<=1; z++) {
            var pos = p.blockPosition().offset(x,y,z);
            ledge.put(pos,p.level().getBlockState(pos));
            p.level().setBlock(pos,Blocks.GRANITE.defaultBlockState(),net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        }
    }

    static boolean summonFrame(Minecraft mc, boolean door) {
        var hatches = mc.level.getEntitiesOfClass(RoadHatch.class,mc.player.getBoundingBox().inflate(8));
        if (hatches.isEmpty()) return false;
        var hatch = hatches.getFirst();
        return hatch.summonAge(0) >= (door ? hatch.revealTick()+8 : 14);
    }

    static void findGround(ServerPlayer player) {
        var level = player.level();
        level.getEntitiesOfClass(RoadHatch.class,player.getBoundingBox().inflate(48)).forEach(RoadHatch::discard);
        var from = player.blockPosition();
        BlockPos site = null;
        long best = Long.MAX_VALUE;
        for (var point : BlockPos.spiralAround(from, 64, net.minecraft.core.Direction.EAST, net.minecraft.core.Direction.SOUTH)) {
            var at = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, point);
            boolean clear = BlockPos.betweenClosedStream(at,at.offset(4,0,2)).allMatch(pos ->
                    (level.getBlockState(pos.below()).is(net.minecraft.tags.BlockTags.DIRT)
                            || level.getBlockState(pos.below()).is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)
                            || level.getBlockState(pos.below()).is(net.minecraft.tags.BlockTags.SAND))
                    && level.getBlockState(pos).getCollisionShape(level,pos).isEmpty() && level.getFluidState(pos).isEmpty()
                    && level.getBlockState(pos.above()).isAir());
            if (clear) {
                long uneven = BlockPos.betweenClosedStream(at.offset(-4,0,-4),at.offset(4,0,4)).filter(pos ->
                        !level.getBlockState(pos).getCollisionShape(level,pos).isEmpty() || level.isEmptyBlock(pos.below())
                                || level.getBlockState(pos.below()).is(net.minecraft.tags.BlockTags.PLANKS)
                                || level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                                        pos.getX(),pos.getZ()) > at.getY()+1).count();
                if (uneven < best) {
                    best = uneven;
                    site = at;
                    if (best == 0) break;
                }
            }
        }
        if (site == null) throw new IllegalStateException("No clear natural hatch site near " + from);
        player.teleportTo(level,site.getX()+0.5,site.getY(),site.getZ()+0.5,Set.of(),0,0,false);
    }

    static void floodTestGround(ServerPlayer p) {
        var at=p.blockPosition().above(5);
        for (var pos:BlockPos.betweenClosed(at.offset(-7,-6,-7),at.offset(7,3,7))) {
            var state=pos.getY()<at.getY() ? Blocks.STONE : Blocks.AIR;
            p.level().setBlockAndUpdate(pos,state.defaultBlockState());
        }
        p.teleportTo(p.level(),at.getX()+.5,at.getY(),at.getZ()+.5,Set.of(),0,0,false);
    }

    static void cast(ServerPlayer player) {
        origin = GlobalPos.of(player.level().dimension(), player.blockPosition());
        gate = player.position();
        player.setYRot(0);
        ground = sample(player);
        var refusal = Magic.check(player, Spell.WITCHES_ROAD, player.level().getGameTime());
        if (refusal != Magic.Refusal.NONE) throw new IllegalStateException("Road spell unavailable: " + refusal);
        Magic.handleCast(player, true, Spell.WITCHES_ROAD.ordinal());
        var entrance=hatch(player);
        originalHatch=entrance.getUUID();
        if (entrance.openAmount(0) != 0 || !player.blockPosition().equals(origin.pos())) throw new IllegalStateException("Cast did not leave a closed hatch");
    }

    private static List<BlockState> sample(ServerPlayer player) {
        return BlockPos.betweenClosedStream(origin.pos().offset(-6,-5,-6), origin.pos().offset(6,0,6))
                .map(player.level()::getBlockState).toList();
    }

    private static RoadHatch hatch(ServerPlayer p) {
        return p.level().getEntitiesOfClass(RoadHatch.class, new net.minecraft.world.phys.AABB(origin.pos()).inflate(2)).getFirst();
    }

    static void open(ServerPlayer p) {
        var hatch = hatch(p);
        for (var pos : ledge.keySet()) if (!p.level().getBlockState(pos).is(com.yashjit.scarlet.registry.ScarletBlocks.ROAD_CLEARANCE.get()))
            throw new IllegalStateException("Granite still obstructs the lid at "+pos);
        var start = p.position();
        p.teleportTo(p.level(), start.x, start.y - 2, start.z, Set.of(), 0, -85, false);
        if (hatch.interact(p, InteractionHand.MAIN_HAND, Vec3.ZERO) != InteractionResult.FAIL) throw new IllegalStateException("Hatch admitted entry from below");
        p.teleportTo(p.level(), start.x+4.1, start.y, start.z, Set.of(), 90, 30, false);
        if (hatch.interact(p, InteractionHand.MAIN_HAND, Vec3.ZERO) != InteractionResult.SUCCESS) throw new IllegalStateException("Top refused caster");
    }

    private static BlockPos probe;
    private static BlockState previous;
    static void changeTread(ServerPlayer p) {
        var road = p.level().getServer().getLevel(WiccanMagic.ROAD);
        probe = WitchesRoad.landing(road).below().north();
        previous = road.getBlockState(probe);
        road.setBlockAndUpdate(probe, Blocks.GOLD_BLOCK.defaultBlockState());
    }
    static boolean seesTread(Minecraft mc) {
        return mc.level.dimension() == origin.dimension() && com.yashjit.scarlet.client.entity.RoadPortalView.shows(probe,Blocks.GOLD_BLOCK.defaultBlockState());
    }
    static void restoreTread(ServerPlayer p) {
        p.level().getServer().getLevel(WiccanMagic.ROAD).setBlockAndUpdate(probe,previous);
    }
    static boolean seesRestoredTread(Minecraft mc) {
        return com.yashjit.scarlet.client.entity.RoadPortalView.shows(probe,previous);
    }

    private static BlockPos miningProbe;
    static void prepareMiningProbe(ServerPlayer p) {
        if (p.level().dimension()!=origin.dimension()) throw new IllegalStateException("Mining probe still in "+p.level().dimension()+" at "+p.position());
        if (hatch(p).isPickable()) throw new IllegalStateException("Open hatch swallowed the block target");
        miningProbe=p.blockPosition().east(2);
        p.level().setBlockAndUpdate(miningProbe,Blocks.STONE.defaultBlockState());
        verifySolid(p,p.level(),p.position(),new Vec3(3,0,0),"Overworld wall with open hatch");
    }
    static void mineProbe(Minecraft mc) {
        if (mc.player.level()!=mc.level || mc.level.dimension()!=origin.dimension() || !mc.level.getBlockState(miningProbe).is(Blocks.STONE))
            throw new IllegalStateException("Client is missing the Overworld wall");
        mc.gameMode.startDestroyBlock(miningProbe,Direction.WEST);
    }
    static void checkMiningProbe(ServerPlayer p) {
        if (p.level().dimension()!=origin.dimension() || !p.level().isEmptyBlock(miningProbe)) throw new IllegalStateException("Server did not accept Overworld mining");
        Scarlet.LOG.info("Verified server acknowledged Overworld mining with hatch open");
    }
    static boolean climbBack(Minecraft mc) {
        if (mc.gui.screen() != null) throw new IllegalStateException("Loading screen on return");
        boolean outside = mc.level.dimension()==origin.dimension();
        var local = outside ? RoadHatch.toStairs(mc.player.position().subtract(gate),0).add(1,0,0)
                : mc.player.position().subtract(Vec3.atBottomCenterOf(landing.south()));
        if (outside && local.z < -4.1 && mc.player.getY()>=gate.y-0.01) return true;
        int n=(Math.max(0,tread-1)+3)%24;
        var to = outside && tread==0 ? new Vec3(1-local.x,0,-4.7-local.z)
                : new Vec3((n<6 ? n-3 : 3)-local.x,0,(n<6 ? -1 : n-7)-local.z);
        if (to.horizontalDistance()<0.34 && tread>0) tread--;
        else mc.player.setYRot((outside ? 90 : 0)+(float)Math.toDegrees(Math.atan2(-to.x,to.z)));
        return false;
    }
    static boolean atFirstTread(Minecraft mc) {
        if (mc.gui.screen() != null) throw new IllegalStateException("Screen at the Road hatch");
        if (mc.level.dimension() != WiccanMagic.ROAD) {
            beforeForest = RoadHatch.toStairs(mc.player.position().subtract(gate),0);
            // Follow the actual top flight while the player's eyes are still upstairs.
            Vec3 relative = beforeForest.add(1,0,0);
            int n=(tread+3)%24;
            double x=n<6 ? n-3 : 3;
            double z=n<6 ? -1 : n-7;
            Vec3 to=new Vec3(x-relative.x,0,z-relative.z);
            if (to.horizontalDistance()<0.34) tread++;
            else mc.player.setYRot(90+(float)Math.toDegrees(Math.atan2(-to.x,to.z)));
            heading = mc.player.getYRot();
            return false;
        }
        if (landing == null) {
            var server = mc.getSingleplayerServer();
            server.executeBlocking(() -> verifyArrival(server.getPlayerList().getPlayer(mc.player.getUUID())));
            var arrival = mc.player.position().subtract(Vec3.atBottomCenterOf(landing.south().east()));
            if (!mc.level.getChunkSource().hasChunk(landing.getX()>>4,landing.getZ()>>4) || beforeForest == null
                    || arrival.distanceTo(beforeForest)>1.6 || Math.abs(net.minecraft.util.Mth.wrapDegrees(mc.player.getYRot()-heading+90))>3)
                throw new IllegalStateException("Portal changed motion or heading on first tread " + arrival + " from " + beforeForest);
        }
        return true;
    }

    private static int tread;
    private static Vec3 landingStart;
    private static float landingYaw, landingPitch;

    static void pauseOnLanding(ServerPlayer p) {
        verifyArrival(p);
        var top = Vec3.atBottomCenterOf(landing.south().east()).add(0,0.012,0);
        verifySolid(p,p.level(),top.add(1.8,-2.2,4),new Vec3(0,1,0),"stairwell ceiling");
        verifySolid(p,p.level(),top.add(2,-5,2),new Vec3(2,0,0),"shaft wall");
        landingStart = p.position();
        landingYaw = p.getYRot();
        landingPitch = p.getXRot();
        p.teleportTo(p.level(),landing.getX()-0.5,landing.getY(),landing.getZ()+0.5,Set.of(),0,0,false);
    }
    static void resumeFromLanding(ServerPlayer p) {
        verifyArrival(p);
        p.teleportTo(p.level(),landingStart.x,landingStart.y,landingStart.z,Set.of(),landingYaw,landingPitch,false);
    }
    static void stepAwayFromExit(ServerPlayer p) {
        if (p.level().dimension()!=origin.dimension()) throw new IllegalStateException("Missing return to source");
        var h=hatch(p);
        var from=new Vec3(0,.4,1.5).yRot((float)Math.toRadians(-h.getYRot()-90)).add(h.position());
        var push=new Vec3(0,0,3).yRot((float)Math.toRadians(-h.getYRot()-90));
        verifySolid(p,p.level(),from,push,"raised hatch lid");
        p.teleportTo(p.level(),gate.x+1,gate.y,gate.z,Set.of(),90,25,false);
    }
    private static void verifySolid(ServerPlayer p, net.minecraft.world.level.Level level, Vec3 feet, Vec3 push, String part) {
        var box=p.getBoundingBox().move(feet.subtract(p.position()));
        var colliders=level.getEntityCollisions(p,box.expandTowards(push));
        var result=net.minecraft.world.entity.Entity.collideBoundingBox(p,push,box,level,colliders);
        if (result.length() < 0.01 || result.length() > push.length()-0.05)
            throw new IllegalStateException("Expected approach and contact with "+part+", movement "+result);
        Scarlet.LOG.info("Verified movement stops at {} after {} blocks",part,result.length());
    }
    static void checkWalkOut(ServerPlayer p) {
        if (p.level().dimension()!=origin.dimension() || !hatch(p).hasPassage())
            throw new IllegalStateException("Moving on the hatch after returning sent the visitor back into the Road");
        p.teleportTo(p.level(),gate.x,gate.y,gate.z,Set.of(),0,0,false);
        Scarlet.LOG.info("Verified stable top landing and walking across the sill after returning");
    }
    private static int reverse;
    private static boolean climbed;
    private static Vec3 beforeForest;
    private static float heading;

    static boolean halfway(Minecraft mc) {
        descend(mc);
        return tread>=13;
    }

    static void lookAtHatch(Minecraft mc) {
        var eye = mc.player.getEyePosition();
        var direction = Vec3.atCenterOf(landing.south().east()).subtract(eye);
        mc.player.setYRot((float)Math.toDegrees(Math.atan2(-direction.x,direction.z)));
        mc.player.setXRot((float)-Math.toDegrees(Math.atan2(direction.y,direction.horizontalDistance())));
    }

    static boolean descend(Minecraft mc) {
        if (mc.gui.screen() != null) throw new IllegalStateException("Screen opened while walking into the Road: "+mc.gui.screen().getClass().getSimpleName());
        var p = mc.player;
        if (mc.level.dimension() != WiccanMagic.ROAD) return false;
        var local = p.position().subtract(Vec3.atBottomCenterOf(landing.south()));
        if (tread >= 64 && climbed && steppedDown) return true;
        if (local.y < -4) steppedDown = true;
        int n=(tread+3)%24;
        double x=n<6 ? n-3 : n<12 ? 3 : n<18 ? 15-n : -3;
        double z=(n<6 ? -3 : n<12 ? n-9 : n<18 ? 3 : 21-n)+2;
        if (tread>=60) { x=0; z=tread-55; }
        var to = new Vec3(x-local.x,0,z-local.z);
        if (to.horizontalDistance()<0.34) {
            if (tread==17 && !climbed && reverse==0) reverse=5;
            if (reverse>0) {
                reverse--; tread--;
                if (reverse==0) climbed=true;
            } else tread++;
        } else {
            var world = to;
            p.setYRot((float)Math.toDegrees(Math.atan2(-world.x,world.z)));
        }
        if (tread==12 && reverse==0 && !climbed) {
            var floor = p.blockPosition().below();
            var server = mc.getSingleplayerServer();
            server.executeBlocking(() -> {
                var walker = server.getPlayerList().getPlayer(p.getUUID());
                var current = BlockPos.betweenClosedStream(origin.pos().offset(-6,-5,-6), origin.pos().offset(6,0,6))
                        .map(server.getLevel(origin.dimension())::getBlockState).toList();
                for (int i=0;i<current.size();i++) if (current.get(i)!=ground.get(i)
                        && !current.get(i).is(com.yashjit.scarlet.registry.ScarletBlocks.ROAD_CLEARANCE.get()))
                    throw new IllegalStateException("Source terrain changed under the hatch");
                if (walker.isInWall() || walker.level().dimension()!=WiccanMagic.ROAD)
                    throw new IllegalStateException("Hidden stair admission or collision failed at "+floor);
            });
        }
        beforeForest=local;
        heading=p.getYRot();
        return false;
    }

    static void verifyArrival(ServerPlayer p) {
        if (!WitchesRoad.contains(p) || p.level().dimension() != WiccanMagic.ROAD
                || !Services.PLAYER_DATA.dreamwalk(p).roadOrigin().orElseThrow().equals(origin))
            throw new IllegalStateException("Missing Road dimension arrival or return address at tread "+tread+" offset "+beforeForest);
        landing = WitchesRoad.landing(p.level()).north();
    }
    static void verifyCrossing(ServerPlayer p) {
        verifyArrival(p);
        if (!steppedDown || tread < 60) throw new IllegalStateException("Spiral did not reach the forest");
    }

    static void forest(ServerPlayer p) {
        var center = landing.offset(0,-18,3);
        double previous = landing.getY();
        int landings = 0;
        for (int i = 0; i < 60; i++) {
            int n = (i+3) % 24;
            int x = n < 6 ? n-3 : n < 12 ? 3 : n < 18 ? 15-n : -3;
            int z = n < 6 ? -3 : n < 12 ? n-9 : n < 18 ? 3 : 21-n;
            var pos = new BlockPos(center.getX()+x,(int)Math.ceil(previous)-1,center.getZ()+z);
            if (p.level().isEmptyBlock(pos)) pos = pos.below();
            var shape = p.level().getBlockState(pos).getCollisionShape(p.level(),pos);
            if (shape.isEmpty()) throw new IllegalStateException("Gap before tread " + i);
            double top = pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
            if (top > previous || previous-top > 0.5 ||
                    !p.level().noCollision(p,p.getBoundingBox().move(pos.getX()+0.5-p.getX(),top-p.getY(),pos.getZ()+0.5-p.getZ())))
                throw new IllegalStateException("Unwalkable spiral tread " + i);
            if (i>0 && top==previous) landings++;
            if (i>0 && (n%6==0 || n%6==1) && top!=previous) throw new IllegalStateException("Uneven corner " + i);
            previous = top;
        }
        if (previous != center.getY()+1 || landings < 20) throw new IllegalStateException("Missing lower landing or level sections");
        p.teleportTo(p.level(),center.getX()+0.5,center.getY()+1,center.getZ()+5.5,Set.of(),0,0,false);
    }

    static void stairView(ServerPlayer p) {
        p.teleportTo(p.level(), landing.getX()+0.5,landing.getY(),landing.getZ()+0.5,Set.of(),-29,49,false);
    }

    static void woodlandBend(ServerPlayer p) {
        var center=landing.offset(0,-18,3);
        boolean extended=p.level().getBlockState(center.offset(0,-2,76)).is(Blocks.BEDROCK);
        int end=extended ? 80 : 30;
        int bend=(int)(end*0.61)-4;
        int previous=0;
        for (int z=5;z<end-6;z++) {
            int next=previous;
            double best=Double.MAX_VALUE;
            for (int x=previous-1;x<=previous+1;x++) {
                var pos=center.offset(x,0,z);
                var floor=p.level().getBlockState(pos);
                if (!(floor.is(com.yashjit.scarlet.registry.ScarletBlocks.ROAD_INDIGO_LEAVES.get())
                        || floor.is(com.yashjit.scarlet.registry.ScarletBlocks.ROAD_EMBER_LEAVES.get()))) continue;
                if (!p.level().noCollision(p,p.getBoundingBox().move(Vec3.atBottomCenterOf(pos.above()).subtract(p.position())))) continue;
                double score=Math.abs(x-(Math.sin((z-5)*0.135)*(extended ? 10 : 4)*0.58+Math.sin((z-5)*0.24)*0.85));
                if (score<best) {best=score; next=x;}
            }
            if (best==Double.MAX_VALUE) throw new IllegalStateException("Leaf path obstructed at z="+z);
            if (z==bend) p.teleportTo(p.level(),center.getX()+next+0.5,center.getY()+1,center.getZ()+z+0.5,Set.of(),0,2,false);
            previous=next;
        }
        Scarlet.LOG.info("Verified connected leaf path up to the coastal approach");
    }

    static void stumpClearing(ServerPlayer p) {
        var center = landing.offset(0,-18,3);
        boolean extended = p.level().getBlockState(center.offset(0,-2,76)).is(Blocks.BEDROCK);
        int z = extended ? 37 : 19;
        var stump = com.yashjit.scarlet.registry.ScarletBlocks.ROAD_STUMP.get();
        for (int x = -8; x <= 10; x++) {
            var pos = center.offset(x,1,z);
            if (!p.level().getBlockState(pos).is(stump)) continue;
            p.teleportTo(p.level(),pos.getX()-2.8,pos.getY(),pos.getZ()-3.5,Set.of(),-41,9,false);
            return;
        }
        throw new IllegalStateException("Missing elm stump in the clearing");
    }

    static void climbOut(ServerPlayer p) {
        if (!p.level().getBlockState(landing.offset(-1,-1,0)).is(Blocks.SEA_LANTERN)) throw new IllegalStateException("Missing threshold");
        p.teleportTo(p.level(),landing.getX()-0.5,landing.getY(),landing.getZ()+0.5,Set.of(),0,0,false);
    }

    private static BlockPos camp;
    static void beginTrialRoute(ServerPlayer p) {
        var road=p.level().getServer().getLevel(WiccanMagic.ROAD);
        landing=WitchesRoad.landing(road).north();
        var floor=Vec3.atBottomCenterOf(landing);
        p.teleportTo(road,floor.x,floor.y,floor.z,Set.of(),0,0,false);
        Services.PLAYER_DATA.setDreamwalk(p,Services.PLAYER_DATA.dreamwalk(p).withRoadOrigin(java.util.Optional.of(origin)));
    }
    static void pianoPassage(ServerPlayer p) {
        var piano=studio.offset(StudioBlock.Part.PIANO.offset);
        if (!p.level().getBlockState(piano).getValue(StudioBlock.OPEN))
            throw new IllegalStateException("Solved studio did not raise the lid");
        p.teleportTo(p.level(),piano.getX()-1.6,piano.getY()+.7,piano.getZ()+.6,Set.of(),-90,30,false);
    }
    static void enterPiano(ServerPlayer p) {
        var feet=Vec3.atBottomCenterOf(studio.offset(StudioBlock.Part.PIANO.offset)).add(0,.25,.02);
        if (!p.level().noCollision(p,p.getBoundingBox().move(feet.subtract(p.position()))))
            throw new IllegalStateException("Open piano cannot fit a player");
        p.teleportTo(p.level(),feet.x,feet.y,feet.z,Set.of(),90,0,false);
    }
    static void backFromPiano(ServerPlayer p) {
        if(p.getY()>=studio.getY() || !WitchesRoad.contains(p)) throw new IllegalStateException("Piano did not drop into its gallery");
        Scarlet.LOG.info("Verified restored studio piano opens into the Road");
    }
    static void spiritCamp(ServerPlayer p) {
        var arrival=studio.offset(14,1,32);
        for(int dx:new int[]{-14,50,-78,114,-142,178,-206}) {
            var base=arrival.offset(dx,-1,52);
            if(!p.level().getBlockState(base.offset(-11,1,6)).is(Blocks.CAMPFIRE)) continue;
            camp=base;
            checkWalk(p,base.offset(-29,1,0));
            for(var pos:new BlockPos[]{base.offset(-6,1,2),base.offset(-9,1,0),base.offset(-38,1,-2)})
                if(p.level().getBlockState(pos).is(ScarletBlocks.SPIRIT_PROP.get()))
                    throw new IllegalStateException("Obsolete trial quest fixture at "+pos);
            spiritLook(p,7,1,1,65,6);
            return;
        }
        throw new IllegalStateException("No forward trail to cabin");
    }
    // Traverse the leaf carpet and porch using a survival-sized collision box.
    private static void checkWalk(ServerPlayer p,BlockPos porch) {
        var start=p.blockPosition();
        var queue=new java.util.ArrayDeque<BlockPos>();
        var seen=new java.util.HashSet<BlockPos>();
        queue.add(start); seen.add(start);
        while(!queue.isEmpty()) {
            var here=queue.removeFirst();
            if(here.equals(porch)) return;
            for(var dir:Direction.Plane.HORIZONTAL) {
                for(int dy=-1;dy<=1;dy++) {
                    var next=here.relative(dir).above(dy);
                    if(seen.contains(next) || next.distManhattan(start)>340) continue;
                    var floor=p.level().getBlockState(next.below());
                    if(!floor.is(ScarletBlocks.ROAD_EMBER_LEAVES.get()) && !floor.is(ScarletBlocks.ROAD_INDIGO_LEAVES.get())
                            && !floor.is(Blocks.DEEPSLATE_BRICK_STAIRS) && !floor.is(Blocks.DARK_OAK_PLANKS) && !floor.is(Blocks.SPRUCE_PLANKS)) continue;
                    if(p.level().noCollision(p,p.getBoundingBox().move(Vec3.atBottomCenterOf(next).subtract(p.position())))) {
                        seen.add(next); queue.add(next);
                    }
                }
            }
        }
        throw new IllegalStateException("No continuous walk on leaves from "+start+" to "+porch);
    }
    static void spiritLook(ServerPlayer p,int u,int y,int z,float yaw,float pitch) {
        var feet=Vec3.atBottomCenterOf(camp.offset(-u,y,z));
        p.teleportTo(p.level(),feet.x,feet.y,feet.z,Set.of(),yaw,pitch,false);
    }
    private static void touch(ServerPlayer p,int u,int y,int z) {
        var where=camp.offset(-u,y,z);
        var s=p.level().getBlockState(where);
        if (!s.is(ScarletBlocks.SPIRIT_PROP.get()) && !s.is(ScarletBlocks.SPIRIT_BOARD.get()))
            throw new IllegalStateException("Missing seance fixture at "+where);
        s.useWithoutItem(p.level(),p,new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(where),Direction.UP,where,false));
    }
    static void cabinFront(ServerPlayer p) {
        spiritLook(p,23,1,0,90,-10);
    }
    private static void openTrialDoor(ServerPlayer p,BlockPos pos) {
        var state=p.level().getBlockState(pos);
        if(!state.getValue(DoorBlock.OPEN))
            state.useWithoutItem(p.level(),p,new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false));
        if(!p.level().getBlockState(pos).getValue(DoorBlock.OPEN)) throw new IllegalStateException("Door failed to open at "+pos);
    }
    static void enterCabin(ServerPlayer p) {
        openTrialDoor(p,camp.offset(-33,1,0));
        spiritLook(p,35,1,2,104,3);
    }
    static void checkCabinClosed(ServerPlayer p) {
        if(p.level().getBlockState(camp.offset(-33,1,0)).getValue(DoorBlock.OPEN)) throw new IllegalStateException("Cabin door stayed open");
    }
    static void enterStudio(ServerPlayer p) {
        var porch=locateStudio(p);
        openTrialDoor(p,porch.offset(0,1,0));
        findStudio(p);
    }
    static void checkStudioClosed(ServerPlayer p) {
        for(int z=-1;z<=0;z++) if(p.level().getBlockState(studio.offset(0,1,z)).getValue(DoorBlock.OPEN))
            throw new IllegalStateException("Studio door stayed open");
    }
    static void startSeance(ServerPlayer p) { touch(p,37,2,4); resumeSeance(p); }
    static void resumeSeance(ServerPlayer p) { spiritLook(p,38,1,0,90,19); touch(p,39,2,0); }
    static void shareSeance(ServerPlayer host) {
        spiritLook(host,38,1,0,90,19);
        CovenShowcase.withGuest(host,"BoardGuest",guest -> {
            guest.teleportTo(host.level(),host.getX(),host.getY(),host.getZ()+.65,Set.of(),90,20,false);
            Services.PLAYER_DATA.setDreamwalk(guest,Services.PLAYER_DATA.dreamwalk(guest)
                    .withRoadOrigin(Services.PLAYER_DATA.dreamwalk(host).roadOrigin()));
            touch(guest,39,2,0);
            touch(host,39,2,0);
        });
    }
    static void trueContact(ServerPlayer p) { resumeSeance(p); resumeSeance(p); }
    static void revealMother(ServerPlayer p) {
        readFloor(p);
        for(var off:new int[][]{{40,1,-3},{41,1,3},{44,2,-2},{38,1,3},{41,1,-4},{36,1,-2}})
            if(p.level().getBlockState(camp.offset(-off[0],off[1],off[2])).is(ScarletBlocks.SPIRIT_PROP.get()))
                throw new IllegalStateException("Unexpected cabin character");
        spiritLook(p,38,1,-1,99,-5);
    }
    static void callAlice(ServerPlayer p) { readFloor(p); spiritLook(p,37,1,0,90,-3); }
    static void readFloor(ServerPlayer p) { spiritLook(p,41,1,1,90,36); touch(p,42,1,1); }
    static void closeSeance(ServerPlayer p) {
        touch(p,42,1,1); touch(p,42,1,1);
        if(p.level().isEmptyBlock(camp.offset(-46,6,0))) throw new IllegalStateException("Loft opened before Goodbye");
        p.setShiftKeyDown(true); touch(p,42,1,1);
        if(p.level().isEmptyBlock(camp.offset(-46,6,0))) throw new IllegalStateException("Wrong section closed board");
        var floor=camp.offset(-42,1,1);
        if(p.level().getBlockState(camp.offset(-42,1,0)).is(Blocks.SPRUCE_STAIRS))
            throw new IllegalStateException("Loft stair already deployed");
        p.level().getBlockState(floor).useWithoutItem(p.level(),p,new net.minecraft.world.phys.BlockHitResult(
                Vec3.atLowerCornerOf(floor).add(.5,.1,.82),Direction.UP,floor,false));
        p.setShiftKeyDown(false);
    }
    static void climbSpiritStairs(ServerPlayer p) {
        var body=p.getBoundingBox();
        for(int u=42;u<=46;u++) {
            if(!p.level().getBlockState(camp.offset(-u,u-41,0)).is(Blocks.SPRUCE_STAIRS))
                throw new IllegalStateException("Missing unfolding stair at "+u);
            var feet=Vec3.atBottomCenterOf(camp.offset(-u,u-40,0));
            if(!p.level().noCollision(p,body.move(feet.subtract(p.position())))) throw new IllegalStateException("Blocked loft at "+u);
        }
        spiritLook(p,47,6,0,90,0);
    }
    static void throughLoft(ServerPlayer p) {
        if(p.blockPosition().distManhattan(camp.offset(-47,6,0))>1) throw new IllegalStateException("Loft crossing moved player");
        spiritLook(p,49,1,7,0,0);
    }
    static void checkReturnLantern(ServerPlayer p) {
        spiritLook(p,48,1,-6,180,0);
        touch(p,49,2,-6);
        if(p.blockPosition().distManhattan(landing)>1) throw new IllegalStateException("Return lantern did not reach entrance stairs");
        Scarlet.LOG.info("Verified forward cabin path, optional campfire, player calling Nicholas, Goodbye and loft exit");
    }
    static void replayCabin(ServerPlayer p) {
        spiritLook(p,37,1,3,90,10);
        p.setShiftKeyDown(true); touch(p,37,2,4); p.setShiftKeyDown(false);
        resumeSeance(p);
    }
    static void beginDescent(ServerPlayer p) {
        climbSpiritStairs(p);
        for(int u=47;u<=49;u++) castleTread(p,camp.offset(-u,5,0));
        for(int z=1;z<=8;z++) castleTread(p,camp.offset(-49,Math.max(0,6-z),z));
        spiritLook(p,49,6,0,0,12);
    }
    static void checkDescent(ServerPlayer p) {
        var at=p.blockPosition().subtract(camp);
        if(at.getZ()<7 || at.getY()!=1 || at.getZ()>18) throw new IllegalStateException("Did not walk down to the trail: "+at);
        Scarlet.LOG.info("Verified Goodbye, deployed attic stairs and normal walking from the loft to the Road");
    }
    static void standOnGoldTrail(ServerPlayer p) {
        var b=castle(); int z=-127-DivinationValley.EXTRA,x=DivinationValley.trail(z);
        var floor=b.offset(x,DivinationValley.floor(x,z),z);
        p.teleportTo(p.level(),floor.getX()+.5,floor.getY()+1,floor.getZ()+.5,Set.of(),0,-4,false);
    }
    static void checkGoldTrail(ServerPlayer p) {
        var b=castle(); int z=-127-DivinationValley.EXTRA,x=DivinationValley.trail(z);
        if(!p.blockPosition().equals(b.offset(x,DivinationValley.floor(x,z)+1,z)))
            throw new IllegalStateException("Main trail triggered the side encounter");
        castleApproach(p);
    }
    private static BlockPos castle() { return camp.offset(-49,DivinationValley.RISE,DivinationValley.LENGTH); }
    private static BlockPos earthRoom,earthHeart;
    private static GlobalPos earthHome;
    private static void earthWalk(ServerPlayer p,BlockPos at,float yaw,float pitch) {
        p.teleportTo(p.level(),at.getX()+.5,at.getY(),at.getZ()+.5,Set.of(),yaw,pitch,true);
    }
    static void reachEarthLanterns(ServerPlayer p) {
        earthHeart=WitchesRoad.landing(p.level()).offset(0,-18,2);
        earthHome=Services.PLAYER_DATA.dreamwalk(p).roadOrigin().orElseThrow();
        if(earthHome.dimension()==WiccanMagic.ROAD) throw new IllegalStateException("Fixture missing Overworld hatch");
        if(p.level().getBlockState(castle().offset(0,1,9))!=DivinationBlock.Part.OPEN.state())
            throw new IllegalStateException("Fixture requires solved reading");
        p.setItemSlot(EquipmentSlot.HEAD,com.yashjit.scarlet.registry.ScarletItems.WICCAN_CROWN.get().getDefaultInstance());
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        earthWalk(p,castle().offset(0,1,20),0,0);
    }
    static void crossShoeLine(ServerPlayer p) {
        if(!earthHeart.south(14).closerThan(p.blockPosition(),8)) throw new IllegalStateException("Lanterns did not fold to woodland "+p.blockPosition());
        if(p.level().getBlockState(earthHeart.offset(-1,1,7))!=DivinationBlock.Part.ROAD_SHOES.state()) throw new IllegalStateException("Missing shoes");
        earthWalk(p,earthHeart.offset(0,1,7),180,0);
    }
    static void inspectMorgue(ServerPlayer p) {
        earthRoom=p.blockPosition().offset(0,-1,5);
        if(!p.level().getBlockState(earthRoom.offset(0,1,-7)).is(ScarletBlocks.MORGUE_CARRIER.get())
                || TrialClothing.of(p)!=TrialClothing.MORGUE || !p.level().isEmptyBlock(earthRoom.offset(0,1,1)))
            throw new IllegalStateException("Morgue entrance, gown or sealed floor missing at "+p.position());
        earthWalk(p,earthRoom.offset(0,1,8),180,-19);
    }
    static void wakeEarth(ServerPlayer p,boolean reflections,boolean departures) {
        earthWalk(p,earthRoom.offset(0,1,-5),180,18);
        earthUse(p,0,1,-7);
        if(reflections) earthUse(p,-7,2,0);
        else {
            if(departures) tryEarthDeparture(p,false);
            else earthUse(p,-5,2,-7);
            earthUse(p,0,1,-7);
        }
    }
    static void tryEarthDeparture(ServerPlayer host,boolean billy) {
        CovenShowcase.withGuest(host,billy?"TommyWitness":"JenWitness",guest->{
            var l=host.level();
            var at=castle().offset(0,1,20);
            guest.teleportTo(l,at.getX()+.5,at.getY(),at.getZ()+.5,Set.of(),0,0,true);
            Services.PLAYER_DATA.setDreamwalk(guest,Services.PLAYER_DATA.dreamwalk(guest).withRoadOrigin(java.util.Optional.of(earthHome)));
            guest.tickCount=4; Magic.tick(guest);
            earthWalk(guest,earthHeart.offset(0,1,7),180,0); Magic.tick(guest);
            if(billy) guest.setItemSlot(EquipmentSlot.HEAD,com.yashjit.scarlet.registry.ScarletItems.WICCAN_CROWN.get().getDefaultInstance());
            else {
                guest.setItemSlot(EquipmentSlot.OFFHAND,com.yashjit.scarlet.registry.ScarletItems.KALE_VIAL.get().getDefaultInstance());
                earthUse(guest,-5,2,-7);
            }
            guest.setShiftKeyDown(true); earthUse(guest,billy?5:-5,1,-7);
            if(guest.level().dimension()!=earthHome.dimension() || host.level().dimension()!=WiccanMagic.ROAD)
                throw new IllegalStateException("Personal release did not leave the coven in the trial");
            checkRoadReward(guest);
        });
    }
    static void inspectReflections(ServerPlayer p) {
        var mirrors=p.level().getEntitiesOfClass(net.minecraft.world.entity.decoration.Mannequin.class,new net.minecraft.world.phys.AABB(earthRoom).inflate(14));
        if(mirrors.size()!=2) throw new IllegalStateException("Expected Demiurge and Scarlet Witch, got "+mirrors.size());
        var mirror=mirrors.getFirst(); p.setHealth(p.getMaxHealth());
        float health=p.getHealth(),copy=mirror.getHealth();
        mirror.hurtServer(p.level(),p.level().damageSources().playerAttack(p),4);
        if(p.getHealth()>=health || mirror.getHealth()!=copy) throw new IllegalStateException("Reflection did not return damage");
        if(p.level().isEmptyBlock(earthRoom.offset(0,6,9))) throw new IllegalStateException("Early bloom");
    }
    private static void earthUse(ServerPlayer p,int x,int y,int z) {
        var at=earthRoom.offset(x,y,z); var state=p.level().getBlockState(at);
        if(!state.is(ScarletBlocks.DIVINATION.get()) && !state.is(ScarletBlocks.MORGUE_CARRIER.get())) throw new IllegalStateException("Missing earth fixture "+at);
        state.useWithoutItem(p.level(),p,new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false));
    }
    static void solveEarth(ServerPlayer p,boolean cooperative) {
        if(cooperative) {
            CovenShowcase.withGuest(p,"EarthGuest",guest->{
                var l=p.level(); var at=castle().offset(0,1,20);
                guest.teleportTo(l,at.getX()+.5,at.getY(),at.getZ()+.5,Set.of(),0,0,true);
                Services.PLAYER_DATA.setDreamwalk(guest,Services.PLAYER_DATA.dreamwalk(guest).withRoadOrigin(java.util.Optional.of(earthHome)));
                guest.tickCount=4; Magic.tick(guest);
                earthWalk(guest,earthHeart.offset(0,1,7),180,0); Magic.tick(guest);
                if(!earthRoom.closerThan(guest.blockPosition(),11)) throw new IllegalStateException("Guest did not join morgue");
                RoadMagic.cast(l,p,Spell.BALLAD_WARD,null);
                RoadMagic.cast(l,guest,Spell.UNBINDING_BATH,null);
                RoadMagic.cast(l,p,Spell.HIGH_PRIESTESS,null);
            });
        } else earthUse(p,7,2,0);
        earthUse(p,4,2,5);
        for(int x:new int[]{-6,0,6}) {
            earthUse(p,x,2,x==0?-8:-7);
            if(p.level().getEntitiesOfClass(net.minecraft.world.entity.decoration.Mannequin.class,new net.minecraft.world.phys.AABB(earthRoom).inflate(14)).isEmpty()) break;
            earthUse(p,4,2,5);
        }
    }
    static void plantEarth(ServerPlayer p) {
        if(p.level().getBlockState(earthRoom.offset(0,1,1))!=DivinationBlock.Part.EARTH_BED.state())
            throw new IllegalStateException("Memory did not split the floor");
        earthUse(p,-7,2,4); earthUse(p,-7,2,4); earthUse(p,0,1,1);
        earthWalk(p,earthRoom.offset(-2,1,-2),-33,24);
    }
    static void leaveEarth(ServerPlayer p) {
        if(p.level().getBlockState(earthRoom.offset(0,1,1))!=DivinationBlock.Part.WITHERED.state()
                || !p.level().getBlockState(earthRoom.offset(0,6,9)).is(Blocks.LADDER)) throw new IllegalStateException("Missing cellar ladder");
        earthWalk(p,earthRoom.offset(0,6,9),0,-75);
        p.tickCount=4;
        Magic.tick(p);
        if(p.level().dimension()!=WiccanMagic.ROAD) throw new IllegalStateException("Last stair forced a return");
        earthUse(p,0,8,9);
        if(p.level().getBlockState(earthRoom.offset(0,8,9))!=DivinationBlock.Part.RETURN_HATCH_OPEN.state())
            throw new IllegalStateException("Cellar hatch failed to open");
    }
    static void checkMigratedEarth(ServerPlayer p) {
        var heart=WitchesRoad.landing(p.level()).offset(0,-18,2);
        earthRoom=java.util.stream.IntStream.of(0,48,-48,96,-96).mapToObj(dx->heart.offset(dx,3,-64))
                .filter(at->p.level().getBlockState(at.offset(0,8,9))==DivinationBlock.Part.RETURN_HATCH.state()
                        && p.level().getBlockState(at.offset(0,1,1))==DivinationBlock.Part.WITHERED.state())
                .findFirst().orElseThrow(()->new IllegalStateException("No migrated hatch beside the completed trial"));
        earthHome=Services.PLAYER_DATA.dreamwalk(p).roadOrigin().orElseThrow();
        leaveEarth(p);
    }
    static void checkEarthHome(ServerPlayer p) {
        if(p.level().dimension()!=earthHome.dimension() || !p.blockPosition().closerThan(earthHome.pos(),6)
                || Services.PLAYER_DATA.dreamwalk(p).roadOrigin().isPresent()) throw new IllegalStateException("Did not return to original hatch");
        checkRoadReward(p);
        Scarlet.LOG.info("Verified cellar ladder, return to original hatch, completion advancement and compass target");
    }
    private static void checkRoadReward(ServerPlayer p) {
        var advancement=p.level().getServer().getAdvancements().get(Scarlet.id("walked_the_road"));
        if(advancement==null || !p.getAdvancements().getOrStartProgress(advancement).isDone())
            throw new IllegalStateException("The Road completion was not recorded");
        int compasses=0;
        for(int i=0;i<p.getInventory().getContainerSize();i++) {
            var stack=p.getInventory().getItem(i);
            if(!stack.is(com.yashjit.scarlet.registry.ScarletItems.DANDELION_COMPASS.get())) continue;
            var tracker=stack.get(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER);
            if(tracker==null || !tracker.target().orElseThrow().equals(earthHome) || tracker.tracked())
                throw new IllegalStateException("Keepsake lost the entrance");
            compasses+=stack.getCount();
        }
        if(compasses!=1) throw new IllegalStateException("Expected one Dandelion Compass, found "+compasses);
    }
    static void loadDivinationLoft(ServerPlayer p) {
        var road=p.level().getServer().getLevel(WiccanMagic.ROAD);
        var from=Services.PLAYER_DATA.dreamwalk(p).roadOrigin().orElse(GlobalPos.of(p.level().dimension(),p.blockPosition()));
        landing=WitchesRoad.landing(road).north();
        p.teleportTo(road,landing.getX()+.5,landing.getY(),landing.getZ()+.5,Set.of(),0,0,false);
        Services.PLAYER_DATA.setDreamwalk(p,Services.PLAYER_DATA.dreamwalk(p).withRoadOrigin(java.util.Optional.of(from)));
        studio=locateStudio(p);
        for(int shift:new int[]{0,64,-64,128,-128,192,-192}) {
            var base=studio.offset(shift,0,84);
            if(road.getBlockState(base.offset(-11,1,6)).is(Blocks.CAMPFIRE)) {
                camp=base; spiritLook(p,47,6,0,90,0); return;
            }
        }
        throw new IllegalStateException("Fourth trial test requires a completed cabin world");
    }
    static void enterMire(ServerPlayer p) {
        var b=castle().north(DivinationValley.EXTRA);
        if(p.level().getBlockState(b.offset(5,-13,-125))!=DivinationBlock.Part.MIRE.state())
            throw new IllegalStateException("Missing mire in the completed-cabin world");
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,net.minecraft.world.item.ItemStack.EMPTY);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var lip=b.offset(2,-12,-127);
        p.teleportTo(p.level(),lip.getX()+.5,lip.getY(),lip.getZ()+.5,Set.of(),-82,12,false);
    }
    static void enterMireAsBilly(ServerPlayer p) {
        enterMire(p);
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,
                com.yashjit.scarlet.registry.ScarletItems.WICCAN_CROWN.get().getDefaultInstance());
    }
    static void checkMireAsBilly(ServerPlayer p) {
        var lip=castle().north(DivinationValley.EXTRA).offset(2,-12,-127);
        if(!p.blockPosition().equals(lip)) throw new IllegalStateException("Billy was swept off the surface route");
        castleApproach(p);
        Scarlet.LOG.info("Verified Billy stays on the surface with the Wiccan crown");
    }
    static void checkMire(ServerPlayer p) {
        var b=castle().north(DivinationValley.EXTRA); var at=p.blockPosition().subtract(b);
        if(at.getX()<3 || at.getX()>8 || at.getZ() < -128 || at.getZ()>-122 || at.getY()!=-15)
            throw new IllegalStateException("Player did not land below the mire: "+at);
        for(int x=5;x<=13;x++) castleTread(p,b.offset(x,-16,-125));
        for(int y=-15;y<=-13;y++) if(!p.level().getBlockState(b.offset(5,y,-128)).is(net.minecraft.tags.BlockTags.CLIMBABLE))
            throw new IllegalStateException("Missing climbable root at "+y);
        for(int z=-125-DivinationValley.EXTRA;z<=-32;z++) {
            int floor=MirePassage.floor(z);
            castleTread(p,castle().offset(13,floor+(MirePassage.floor(z+1)>floor?1:0),z));
        }
        Scarlet.LOG.info("Verified the blue surge, physical mud landing, climbable roots and continuous tunnel to the castle");
        var foot=b.offset(13,-15,-124);
        p.teleportTo(p.level(),foot.getX()+.5,foot.getY(),foot.getZ()+.5,Set.of(),0,0,false);
    }
    static void longValley(ServerPlayer p) {
        double distance=0;
        for(int z=9-DivinationValley.LENGTH;z<=-10;z++) {
            int dx=DivinationValley.trail(z)-DivinationValley.trail(z-1);
            distance+=Math.hypot(1,dx);
            if(z>=-125-DivinationValley.EXTRA && z<=-32) {
                int floor=MirePassage.floor(z);
                castleTread(p,castle().offset(13,floor+(MirePassage.floor(z+1)>floor?1:0),z));
            }
        }
        Scarlet.LOG.info("Measured {} blocks along the gold trail and verified the extended mire tunnel",Math.round(distance));
        int z=-334,x=DivinationValley.trail(z);
        var pos=castle().offset(x,DivinationValley.floor(x,z)+1,z);
        float yaw=(float)-Math.toDegrees(Math.atan2(DivinationValley.trail(z+14)-x,14));
        p.teleportTo(p.level(),pos.getX()+.5,pos.getY(),pos.getZ()+.5,Set.of(),yaw,0,false);
    }
    static void lookDownGoldRoad(ServerPlayer p) {
        spiritLook(p,49,3,4,0,2);
    }
    static void castleApproach(ServerPlayer p) {
        var b=castle();
        if(!p.level().getBlockState(b.offset(0,2,-2)).is(ScarletBlocks.DIVINATION.get()))
            throw new IllegalStateException("Cabin loft did not unlock the divination castle");
        for(int z=8-DivinationValley.LENGTH;z<=-10;z++) {
            int x=DivinationValley.trail(z),y=DivinationValley.floor(x,z);
            castleTread(p,b.offset(x,y,z));
        }
        for(int x=2;x<=11;x++) castleTread(p,b.offset(x,x==2?DivinationValley.floor(x,-30):3-x,-30));
        for(int z=-30;z<=2;z++) castleTread(p,b.offset(13,-9+Math.clamp(z+14,0,9),z));
        tarot(p,9,1,2);
        for(int x=13;x>=8;x--) castleTread(p,b.offset(x,0,2));
        Scarlet.LOG.info("Verified the valley centerline, both tunnel staircases and the open bookcase");
        int z=-80,x=DivinationValley.trail(z);
        var foot=b.offset(x,DivinationValley.floor(x,z)+1,z);
        p.teleportTo(p.level(),foot.getX()+.5,foot.getY(),foot.getZ()+.5,Set.of(),0,-6,false);
    }
    private static void castleTread(ServerPlayer p,BlockPos floor) {
        // The full valley extends beyond the player's simulation distance.
        p.level().getChunkAt(floor);
        var foot=Vec3.atBottomCenterOf(floor.above());
        var body=p.getBoundingBox().move(foot.subtract(p.position()));
        if(!p.level().noCollision(p,body) || p.level().noCollision(p,body.move(0,-.51,0)))
            throw new IllegalStateException("Valley route obstructed or unsupported at "+floor);
    }
    private static void tarot(ServerPlayer p,int x,int y,int z) {
        var at=castle().offset(x,y,z); var state=p.level().getBlockState(at);
        if(!state.is(ScarletBlocks.DIVINATION.get())) throw new IllegalStateException("Missing trial fixture at "+at);
        state.useWithoutItem(p.level(),p,new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false));
    }
    static void castleInterior(ServerPlayer p) {
        openTrialDoor(p,castle().offset(0,1,-9));
        enterForReading(p);
    }
    static void enterForReading(ServerPlayer p) {
        var foot=castle().offset(0,1,-6);
        p.teleportTo(p.level(),foot.getX()+.5,foot.getY(),foot.getZ()+.5,Set.of(),0,-8,false);
    }
    static void wrongTarot(ServerPlayer p) {
        var b=castle();
        // A solved prototype save must still contain its complete reading after the valley moves.
        if(p.level().getBlockState(b.offset(0,1,9))==DivinationBlock.Part.OPEN.state()) {
            if(p.level().getBlockState(b.offset(0,2,-1))!=DivinationBlock.Part.DEATH.state() ||
                    p.level().getBlockState(b.offset(1,2,-1))!=DivinationBlock.Part.TOWER.state())
                throw new IllegalStateException("Migrated trial lost its final cards");
            Scarlet.LOG.info("Verified the migrated open maiden, Death and the upright Tower");
            p.setShiftKeyDown(true); tarot(p,0,2,-2); p.setShiftKeyDown(false);
        }
        for(int y=1;y<=2;y++) {
            tarot(p,0,y,-9);
            var sealed=y==1?DivinationBlock.Part.SEALED_DOOR:DivinationBlock.Part.SEALED_DOOR_TOP;
            if(p.level().getBlockState(b.offset(0,y,-9))!=sealed.state()) throw new IllegalStateException("Castle door could be reopened");
        }
        if(!TrialClothing.of(p).storybook()) throw new IllegalStateException("Missing storybook clothes");
        tarot(p,0,2,-2); tarot(p,3,1,0);
        if(!p.level().getBlockState(b.offset(0,11,-6)).is(ScarletBlocks.DIVINATION.get())) throw new IllegalStateException("No falling sword");
        var side=b.offset(-4,1,-2);
        p.teleportTo(p.level(),side.getX()+.5,side.getY(),side.getZ()+.5,Set.of(),-65,10,false);
    }
    static void solveTarot(ServerPlayer p) {
        tarot(p,-3,1,0);
        int[][] places={{0,0},{0,1},{-1,0},{1,0},{-1,-1},{1,-1},{0,-1}};
        int[] draws={5,5,4,6,5,5,6};
        for(int i=0;i<places.length;i++) {
            for(int j=0;j<draws[i];j++) tarot(p,0,2,-2);
            if(i==5) {
                p.setShiftKeyDown(true); tarot(p,0,2,-2); p.setShiftKeyDown(false);
            }
            tarot(p,places[i][0],2,places[i][1]);
        }
        var at=castle().offset(0,1,9);
        if(!p.level().getBlockState(castle().offset(0,1,-9)).is(Blocks.DARK_OAK_DOOR))
            throw new IllegalStateException("Solved reading did not release entrance lock");
        if(!p.level().noCollision(p,p.getBoundingBox().move(Vec3.atBottomCenterOf(at).subtract(p.position()))))
            throw new IllegalStateException("Solved reading did not open maiden");
        tarot(p,1,2,-1);
        if(!p.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION)) throw new IllegalStateException("Tower did not reverse");
        Scarlet.LOG.info("Verified wrong querent, all seven cards, reversal, iron maiden and inverted tower");
    }

    static void craftStorybookCostumes(ServerPlayer p) {
        var level=p.level().getServer().overworld();
        var column=new BlockPos(8,0,8);
        level.getChunkAt(column);
        var land=level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,column);
        p.teleportTo(level,land.getX()+.5,land.getY()+.1,land.getZ()+.5,Set.of(),0,0,false);
        p.resetFallDistance();
        Services.PLAYER_DATA.setTrialClothing(p,TrialClothing.NONE);
        var tab=com.yashjit.scarlet.registry.ScarletCreativeTabs.COSTUMES.get();
        tab.buildContents(new net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(),false,level.registryAccess()));
        if(tab.getDisplayItems().size()!=TrialClothing.CRAFTABLE.size()) throw new IllegalStateException("Incomplete costume tab");
        for(var look:TrialClothing.STORYBOOK) {
            var wool=switch(look) {
                case GLINDA -> Items.WOOL.lightBlue(); case MALEFICENT -> Items.WOOL.purple();
                case WICKED -> Items.WOOL.black(); case HAG -> Items.WOOL.gray(); default -> throw new AssertionError(look);
            };
            var trim=switch(look) {
                case GLINDA -> Items.AMETHYST_SHARD; case MALEFICENT -> Items.OBSIDIAN;
                case WICKED -> Items.GOLD_NUGGET; case HAG -> Items.APPLE; default -> throw new AssertionError(look);
            };
            var grid=net.minecraft.world.item.crafting.CraftingInput.of(2,2,List.of(wool.getDefaultInstance(),Items.STRING.getDefaultInstance(),
                    trim.getDefaultInstance(),Items.LEATHER.getDefaultInstance()));
            var recipe=level.recipeAccess().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,grid,level).orElseThrow();
            var item=recipe.value().assemble(grid);
            if(!tab.contains(item)) throw new IllegalStateException("Missing Creative costume "+look);
            p.setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.MAIN_HAND,item);
            p.gameMode.useItem(p,level,item,InteractionHand.MAIN_HAND);
            if(TrialClothing.visibleOn(p)!=look || TrialClothing.of(p)!=TrialClothing.NONE)
                throw new IllegalStateException("Crafting or equipping "+look+" failed");
            p.setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY);
            if(TrialClothing.visibleOn(p)!=TrialClothing.NONE) throw new IllegalStateException("Unequipped costume stayed on");
        }
        p.setItemSlot(EquipmentSlot.CHEST,com.yashjit.scarlet.registry.ScarletItems.COSTUMES.get(TrialClothing.HAG).get().getDefaultInstance());
        // The saved showcase player can carry a falling velocity between the two camera setups.
        p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
        Scarlet.LOG.info("Verified all four Overworld costume recipes, Creative entries, equip actions and removal");
    }
    static void prepareCastleCoven(ServerPlayer p) {
        var l=p.level(); var b=castle();
        if(l.getBlockState(b.offset(0,1,9))==DivinationBlock.Part.OPEN.state()) {
            p.setShiftKeyDown(true); tarot(p,0,2,-2); p.setShiftKeyDown(false);
        }
        var center=b.offset(0,1,-17);
        p.teleportTo(l,center.getX()+.5,center.getY(),center.getZ()+.5,Set.of(),0,0,false);
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,com.yashjit.scarlet.registry.ScarletItems.WICCAN_CROWN.get().getDefaultInstance());
        for(var side:Direction.Plane.HORIZONTAL) l.setBlockAndUpdate(center.relative(side,2),Blocks.CANDLE.defaultBlockState()
                .setValue(net.minecraft.world.level.block.CandleBlock.LIT,true));
        int x=-3;
        for(var role:List.of(RoadWitch.LILIA,RoadWitch.JEN,RoadWitch.ALICE)) {
            var witch=com.yashjit.scarlet.registry.ScarletEntities.WANDERING_WITCH.get().create(l,net.minecraft.world.entity.EntitySpawnReason.EVENT);
            witch.identify(role); witch.snapTo(p.position().add(1,0,0),180,0);
            var offering=switch(role) {
                case LILIA -> net.minecraft.world.item.Items.PAPER;
                case JEN -> net.minecraft.world.item.Items.HONEY_BOTTLE;
                default -> net.minecraft.world.item.Items.COPPER_INGOT;
            };
            p.setItemInHand(InteractionHand.MAIN_HAND,offering.getDefaultInstance());
            witch.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
            if(!witch.recruited() || !l.addFreshEntity(witch)) throw new IllegalStateException("Missing recruited "+role);
            witch.setNoAi(true);
            witch.snapTo(Vec3.atBottomCenterOf(b.offset(x,1,-3)),180,0);
            witch.setYHeadRot(180); witch.setYBodyRot(180);
            x+=3;
        }
    }
    static void enterWithCastleCoven(ServerPlayer p) {
        if(TrialClothing.of(p).storybook()) throw new IllegalStateException("Dressed outside the castle");
        castleInterior(p);
        var foot=castle().offset(0,1,-8);
        p.teleportTo(p.level(),foot.getX()+.5,foot.getY(),foot.getZ()+.5,Set.of(),0,0,false);
    }
    static void checkCastleCoven(ServerPlayer p) {
        var b=castle(); var l=p.level();
        if(TrialClothing.of(p)!=TrialClothing.MALEFICENT) throw new IllegalStateException("Billy did not receive the horns");
        if(TrialClothing.visibleOn(p)!=TrialClothing.MALEFICENT) throw new IllegalStateException("Crafted outfit covered trial assignment");
        var coven=l.getEntitiesOfClass(com.yashjit.scarlet.entity.WanderingWitch.class,new net.minecraft.world.phys.AABB(b).inflate(9),
                w->p.getUUID().equals(w.patron()));
        if(coven.size()!=3) throw new IllegalStateException("Castle coven missing");
        for(var witch:coven) {
            var expected=switch(witch.identity()) {
                case LILIA -> TrialClothing.GLINDA; case JEN -> TrialClothing.HAG; default -> TrialClothing.WICKED;
            };
            if(witch.trialClothing()!=expected) throw new IllegalStateException("Wrong costume for "+witch.identity()+": "+witch.trialClothing());
        }
        var wood=b.offset(-3,1,-4);
        l.setBlockAndUpdate(wood,Blocks.OAK_PLANKS.defaultBlockState());
        var mode=p.gameMode.getGameModeForPlayer();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        for(var pos:List.of(wood,b.offset(0,1,-9),b.offset(0,2,-2),b.offset(4,0,-4))) {
            var before=l.getBlockState(pos);
            if(before.isAir() || p.gameMode.destroyBlock(pos) || l.getBlockState(pos)!=before)
                throw new IllegalStateException("Unprotected castle block "+pos);
        }
        p.setGameMode(mode);
        l.setBlockAndUpdate(wood,Blocks.AIR.defaultBlockState());
        Scarlet.LOG.info("Verified the sealed castle wardrobe for Billy, Lilia, Jen and a random guest, and Survival mining protection");
    }
    static void standWithCastleCoven(ServerPlayer p) {
        var pos=castle().offset(-1,1,-4);
        p.teleportTo(p.level(),pos.getX()+.5,pos.getY(),pos.getZ()+.5,Set.of(),180,0,false);
    }
    static void leaveCastleCoven(ServerPlayer p) {
        var at=castle().offset(0,1,12);
        for(var witch:p.level().getEntitiesOfClass(com.yashjit.scarlet.entity.WanderingWitch.class,new net.minecraft.world.phys.AABB(castle()).inflate(10))) {
            witch.snapTo(Vec3.atBottomCenterOf(at),0,0);
            WaterTrial.checkWitchClothing(p.level(),witch);
            if(witch.trialClothing()!=TrialClothing.NONE) throw new IllegalStateException("Costume escaped the trial");
        }
        p.teleportTo(p.level(),at.getX()+.5,at.getY(),at.getZ()+.5,Set.of(),0,0,false);
    }
    static void checkCastleExit(ServerPlayer p) {
        if(TrialClothing.of(p)!=TrialClothing.NONE) throw new IllegalStateException("Castle costume persisted outside");
        if(TrialClothing.visibleOn(p)!=TrialClothing.HAG) throw new IllegalStateException("Equipped costume did not return");
        Scarlet.LOG.info("Verified the equipped Disguised Queen costume returned after the castle trial");
        Scarlet.LOG.info("Verified castle costumes cleared on exit");
    }

    private static BlockPos porch;
    static void approachHouse(ServerPlayer p) {
        var center=landing.offset(0,-18,3);
        int end=p.level().getBlockState(center.offset(0,-2,76)).is(Blocks.BEDROCK) ? 80 : 30;
        porch=center.offset(0,0,end+27);
        look(p,0,1,-50,0,0);
    }
    private static void look(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {
        p.teleportTo(p.level(),porch.getX()+x+.5,porch.getY()+y,porch.getZ()+z+.5,Set.of(),yaw,pitch,false);
    }
    static void houseFront(ServerPlayer p) {
        if (!p.level().getBlockState(porch.above()).is(com.yashjit.scarlet.registry.ScarletBlocks.WATER_TRIAL.get()))
            throw new IllegalStateException("The water trial did not appear");
        // Inspect the actual sightline from the start of the sandy approach.
        for (int z=-31;z<=-4;z++) {
            if (!p.level().getBlockState(porch.offset(0,-1,z)).is(com.yashjit.scarlet.registry.ScarletBlocks.DUNE_SAND.get()))
                throw new IllegalStateException("Missing beach at "+z);
        }
        look(p,-1,1,-29,-2,-5);
    }
    static void viewBeachFromWoods(ServerPlayer p) {
        look(p,0,1,-37,0,-3);
        if(p.level().getBlockState(p.blockPosition().below()).is(ScarletBlocks.DUNE_SAND.get()))
            throw new IllegalStateException("Camera left the forest before the beach view");
    }
    private static void use(ServerPlayer p,int x,int y,int z) {
        var pos=porch.offset(x,y,z);
        var hit=new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos),net.minecraft.core.Direction.UP,pos,false);
        p.level().getBlockState(pos).useWithoutItem(p.level(),p,hit);
    }
    static void upgradedEstate(ServerPlayer p) {
        if (!openDoor(p) ||
                p.level().getBlockState(porch.offset(0,1,8)).getValue(WaterTrialBlock.FIXTURE)!=WaterTrialBlock.Fixture.ANTIDOTE)
            throw new IllegalStateException("Completed trial did not migrate to the coast");
        look(p,-1,1,-29,-2,-5);
    }
    static void enterHouse(ServerPlayer p) {
        use(p,0,2,0);
        if (!openDoor(p)) throw new IllegalStateException("Moon door stayed closed");
        var threshold=Vec3.atBottomCenterOf(porch.above());
        if (!p.level().noCollision(p,p.getBoundingBox().move(threshold.subtract(p.position()))))
            throw new IllegalStateException("Hinged door obstructs entry");
        look(p,2,1,1,-36,6);
    }
    static void checkLatch(ServerPlayer p) {
        if (openDoor(p)) throw new IllegalStateException("Door stayed open after entry");
        use(p,0,1,0);
        if (openDoor(p)) throw new IllegalStateException("Latched door opened from inside");
    }
    static void covenEntry(ServerPlayer host) {
        CovenShowcase.recruit(host);
        var extra=new java.util.ArrayList<com.yashjit.scarlet.entity.WanderingWitch>();
        for (int i=0;i<11;i++) {
            var witch=com.yashjit.scarlet.registry.ScarletEntities.WANDERING_WITCH.get()
                    .create(host.level(),net.minecraft.world.entity.EntitySpawnReason.EVENT);
            if (i<4) witch.identify(RoadWitch.values()[i]);
            witch.snapTo(host.position().add(0,0,1),0,0);
            host.level().addFreshEntity(witch);
            var offering=switch (witch.specialty()) {
                case PROTECTION -> net.minecraft.world.item.Items.COPPER_INGOT;
                case NATURE -> net.minecraft.world.item.Items.FLOWERING_AZALEA;
                case DIVINATION -> net.minecraft.world.item.Items.PAPER;
                case POTIONS -> net.minecraft.world.item.Items.HONEY_BOTTLE;
                case GREEN -> net.minecraft.world.item.Items.WITHER_ROSE;
            };
            host.setItemInHand(InteractionHand.MAIN_HAND,offering.getDefaultInstance());
            witch.interact(host,InteractionHand.MAIN_HAND,Vec3.ZERO);
            if (!witch.recruited()) throw new IllegalStateException("Test coven recruitment failed");
            witch.setNoAi(true);
            witch.snapTo(Vec3.atBottomCenterOf(porch.offset(-14+i%7,1,7+i/7)),180,0);
            extra.add(witch);
        }
        CovenShowcase.withGuest(host,"TrialGuest",guest -> {
            guest.snapTo(host.position(),0,0);
            var commands=host.level().getServer().getCommands();
            commands.performPrefixedCommand(host.createCommandSourceStack(),"coven invite TrialGuest");
            commands.performPrefixedCommand(guest.createCommandSourceStack(),"coven accept");
            if (!com.yashjit.scarlet.entity.CovenRitual.allied(host,guest)) throw new IllegalStateException("Guest did not join the trial coven");
            Services.PLAYER_DATA.setDreamwalk(guest,Services.PLAYER_DATA.dreamwalk(guest).withRoadOrigin(java.util.Optional.of(origin)));
            enterHouse(guest);
            Magic.tick(guest);
            drinkAtTable(guest);
            if (TrialClothing.of(guest)!=TrialClothing.NONE || TrialClothing.of(host)!=TrialClothing.NONE)
                throw new IllegalStateException("Trial clothing appeared before the door latched");
            if (!openDoor(guest)) throw new IllegalStateException("Locked out a coven member on the coastal approach");
            look(host,1,1,2,0,0);
            Magic.tick(guest);
            checkLatch(guest);
            if (TrialClothing.of(host)!=TrialClothing.BILLY || TrialClothing.of(guest)!=TrialClothing.SHARON)
                throw new IllegalStateException("Missing host or guest coastal clothing");
            var counts=new java.util.EnumMap<TrialClothing,Integer>(TrialClothing.class);
            counts.put(TrialClothing.BILLY,1);
            counts.put(TrialClothing.SHARON,1);
            var witches=host.level().getEntitiesOfClass(com.yashjit.scarlet.entity.WanderingWitch.class,
                    new net.minecraft.world.phys.AABB(porch).inflate(42),w->host.getUUID().equals(w.patron()));
            for (var witch:witches) counts.merge(witch.trialClothing(),1,Integer::sum);
            if (witches.size()!=13 || counts.size()!=13 || counts.containsKey(TrialClothing.NONE) ||
                    java.util.Collections.max(counts.values())!=2 ||
                    extra.get(0).trialClothing()!=TrialClothing.ALICE || extra.get(1).trialClothing()!=TrialClothing.JEN ||
                    extra.get(2).trialClothing()!=TrialClothing.LILIA || extra.get(3).trialClothing()!=TrialClothing.FERN_WRAP)
                throw new IllegalStateException("Incorrect 15-member wardrobe: "+counts);
            Scarlet.LOG.info("Verified all five witch specialties and 13 coastal outfits across 15 participants: {}",counts);
            use(guest,4,2,3); // The earlier click on the sealed invitation must not have enabled the wine.
            Scarlet.LOG.info("Verified the moon door waited for the second coven member and latched when both were inside");
        });
    }
    static void drinkWine(ServerPlayer p) {
        drinkAtTable(p);
        if (openDoor(p)) throw new IllegalStateException("Wine did not seal the house");
    }
    static void viewCoastalCoven(ServerPlayer p) { look(p,-11,1,3,0,4); }
    static void returnToWine(ServerPlayer p) { look(p,2,1,1,-36,6); }
    private static void drinkAtTable(ServerPlayer p) {
        use(p,2,2,3);
        use(p,4,2,3);
    }
    private static boolean openDoor(ServerPlayer p) {
        var state=p.level().getBlockState(porch.above());
        return state.is(ScarletBlocks.WATER_TRIAL.get()) && state.getValue(WaterTrialBlock.FIXTURE)==WaterTrialBlock.Fixture.MOON_OPEN;
    }
    static void brewTrial(ServerPlayer p) {
        for (int[] shelf : new int[][]{{-4,7},{-4,10},{4,9},{4,6}}) {
            use(p,shelf[0],2,shelf[1]); use(p,0,1,8);
        }
        use(p,0,1,8);
        p.setShiftKeyDown(true);
        use(p,0,1,8);
        p.setShiftKeyDown(false);
        use(p,-2,2,8); use(p,0,1,8);
        if (p.level().getBlockState(porch.offset(0,1,8)).getValue(WaterTrialBlock.FIXTURE)!=WaterTrialBlock.Fixture.ANTIDOTE)
            throw new IllegalStateException("The antidote did not turn cerulean");
        look(p,0,1,5,0,9);
    }

    private static BlockPos floodBed;
    private static java.util.UUID originalHatch;
    static void setFloodBed(ServerPlayer p) {
        originalHatch=hatch(p).getUUID();
        floodBed=origin.pos().east(9);
        for (var at:BlockPos.betweenClosed(floodBed.offset(-2,-1,-2),floodBed.offset(2,2,2)))
            p.level().setBlockAndUpdate(at,at.getY()<floodBed.getY()?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState());
        var bed=Blocks.BED.red().defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING,Direction.EAST);
        p.level().setBlock(floodBed.west(),bed,18);
        p.level().setBlock(floodBed,bed.setValue(net.minecraft.world.level.block.BedBlock.PART,net.minecraft.world.level.block.state.properties.BedPart.HEAD),18);
        p.setRespawnPosition(new ServerPlayer.RespawnConfig(net.minecraft.world.level.storage.LevelData.RespawnData.of(p.level().dimension(),floodBed,0,0),false),false);
    }
    static void nearFlood(ServerPlayer p) {
        for (int i=0;i<21;i++) use(p,4,2,6);
        if (!p.level().isEmptyBlock(porch.offset(-2,3,10))) throw new IllegalStateException("Flood started early");
        look(p,0,1,7,5,0);
    }
    static void checkRush(ServerPlayer p) {
        if (!p.level().getFluidState(porch.offset(-2,3,12)).is(net.minecraft.tags.FluidTags.WATER)
                || !p.level().getBlockState(porch.offset(-2,3,10)).is(ScarletBlocks.TRIAL_FLOOD.get())
                || !p.level().getBlockState(porch.offset(-2,3,11)).is(ScarletBlocks.TRIAL_FLOOD.get())
                || !p.level().isEmptyBlock(porch.offset(0,4,6))) throw new IllegalStateException("Missing progressive window surge");
        for (int i=0;i<6;i++) use(p,4,2,6);
    }
    static void fullFlood(ServerPlayer p) {
        for (int x:new int[]{0,-11,11}) if (!p.level().getBlockState(porch.offset(x,4,6)).is(ScarletBlocks.TRIAL_FLOOD.get()))
            throw new IllegalStateException("Missing full flood in room at "+x);
        p.removeAllEffects();
        Scarlet.LOG.info("Flood at eye {}, eye block {}, water {}, health {}, air {}",p.getEyePosition(),
                p.level().getBlockState(BlockPos.containing(p.getEyePosition())),p.isUnderWater(),p.getHealth(),p.getAirSupply());
        p.setHealth(2);
        p.setAirSupply(0);
    }
    static boolean atFloodBed(Minecraft mc) {
        return mc.player!=null && mc.player.isAlive() && mc.player.blockPosition().closerThan(floodBed,4);
    }
    static boolean originalHatchLoaded(Minecraft mc) {
        if (mc.gui.screen()!=null || mc.level==null || mc.player==null || !mc.player.blockPosition().closerThan(origin.pos(),18)) return false;
        var bounds=new net.minecraft.world.phys.AABB(origin.pos()).inflate(2);
        if (mc.level.getEntitiesOfClass(RoadHatch.class,bounds,hatch -> hatch.getUUID().equals(originalHatch) && hatch.hasPassage()).isEmpty()) return false;
        var server=mc.getSingleplayerServer();
        if (server==null) return false;
        return server.submit(() -> !server.getLevel(origin.dimension()).getEntitiesOfClass(RoadHatch.class,bounds,
                hatch -> hatch.getUUID().equals(originalHatch) && hatch.hasPassage()).isEmpty()).join();
    }
    static void backAtHatch(ServerPlayer p) {
        if (!p.blockPosition().closerThan(floodBed,4)) throw new IllegalStateException("Did not respawn at bed: pos="+p.blockPosition()+
                " eye="+p.level().getBlockState(BlockPos.containing(p.getEyePosition()))+" air="+p.getAirSupply()+" health="+p.getHealth()+
                " water="+p.isUnderWater()+" invulnerable="+p.getAbilities().invulnerable);
        if (TrialClothing.of(p)!=TrialClothing.NONE || !p.getOffhandItem().is(net.minecraft.world.item.Items.DIAMOND) || p.getOffhandItem().getCount()!=7
                || Services.PLAYER_DATA.dreamwalk(p).roadOrigin().isPresent())
            throw new IllegalStateException("Lost inventory or retained stale Road origin after drowning");
        var entrance=hatch(p);
        if (!entrance.getUUID().equals(originalHatch) || !entrance.hasPassage() || entrance.openAmount(0)!=1)
            throw new IllegalStateException("Persistent staircase missing after bed respawn");
        p.teleportTo(p.level(),gate.x,gate.y,gate.z,Set.of(),0,52,false);
        tread=0; reverse=0; climbed=false; steppedDown=false;
    }
    static void dryHouse(ServerPlayer p) {
        if (!p.level().getBlockState(porch.offset(-2,3,11)).is(Blocks.GLASS)) throw new IllegalStateException("Shattered window did not reset");
        for (int x:new int[]{0,-11,11}) if (!p.level().getFluidState(porch.offset(x,3,6)).isEmpty())
            throw new IllegalStateException("House did not drain on retry");
        enterHouse(p);
        Scarlet.LOG.info("Verified window surge, full-house flood, bed respawn, retained items, same hatch and fresh trial");
    }
    static void escapeTrial(ServerPlayer p) {
        use(p,0,1,8);
        for (int z=11;z<=15;z++) {
            var feet=Vec3.atBottomCenterOf(porch.offset(3,1,z));
            if (!p.level().noCollision(p,p.getBoundingBox().move(feet.subtract(p.position()))))
                throw new IllegalStateException("Oven escape blocked at "+z);
        }
        look(p,3,1,15,0,0);
        if (!WitchesRoad.contains(p)) throw new IllegalStateException("Oven exit left the Road");
    }
    static void trialComplete(ServerPlayer p) {
        if (TrialClothing.of(p)!=TrialClothing.NONE) throw new IllegalStateException("Still wearing trial clothes after the oven");
        if (!openDoor(p)) throw new IllegalStateException("Crossing the oven exit did not finish the trial");
        if (p.getY()>=porch.getY() || !WitchesRoad.contains(p))
            throw new IllegalStateException("Oven did not lead forward");
        var next=locateStudio(p);
        if(next==null) throw new IllegalStateException("Missing studio beyond oven");
        checkWalk(p,next.offset(-2,1,0));
        Scarlet.LOG.info("Verified water trial discovery, brewing, cerulean antidote and walkable oven exit");
    }
    private static BlockPos studio;
    private static BlockPos locateStudio(ServerPlayer p) {
        var heart=landing.offset(0,-18,3);
        int end=p.level().getBlockState(heart.offset(0,-2,76)).is(Blocks.BEDROCK)?80:30;
        for(int x:new int[]{0,64,-64,128,-128,192,-192}) {
            var base=heart.offset(x,0,end+57+64);
            if (p.level().getBlockState(base.offset(StudioBlock.Part.RECORD.offset)).is(ScarletBlocks.STUDIO.get())) return base;
        }
        return null;
    }
    static void checkOvenGate(ServerPlayer p) {
        approachHouse(p);
        var oven=porch.offset(3,1,11);
        if (!p.level().getBlockState(oven).is(ScarletBlocks.WATER_TRIAL.get()) ||
                p.level().getBlockState(oven).getValue(WaterTrialBlock.FIXTURE)!=WaterTrialBlock.Fixture.OVEN)
            throw new IllegalStateException("Oven opened before the antidote");
    }
    static void findStudio(ServerPlayer p) {
        studio=locateStudio(p);
        if (studio==null) throw new IllegalStateException("Second trial did not appear on the Road");
        p.teleportTo(p.level(),studio.getX()+2.0,studio.getY()+1,studio.getZ()+1.3,Set.of(),-94,2,false);
    }

    static void markOldStudio(ServerPlayer p) {
        studio=locateStudio(p);
        if (studio==null || !p.level().getBlockState(studio.offset(2,4,5)).is(Blocks.OCHRE_FROGLIGHT))
            throw new IllegalStateException("Expected a pre-decor studio for the migration check");
        p.level().setBlockAndUpdate(studio.offset(2,4,5),Blocks.GRANITE.defaultBlockState());
    }

    static void studioEntrance(ServerPlayer p) {
        studio=locateStudio(p);
        if (studio==null) throw new IllegalStateException("Missing studio");
        p.teleportTo(p.level(),studio.getX()-3.6,studio.getY()+1,studio.getZ(),Set.of(),-90,1,false);
    }

    static void checkStudioDecor(ServerPlayer p,boolean upgraded) {
        if (upgraded && (!p.level().getBlockState(studio.offset(2,4,5)).is(Blocks.GRANITE)
                || !p.level().isEmptyBlock(studio.offset(16,1,0))))
            throw new IllegalStateException("Upgrade overwrote a player edit or closed the solved exit");
        var wallArt=p.level().getEntitiesOfClass(net.minecraft.world.entity.decoration.painting.Painting.class,
                new net.minecraft.world.phys.AABB(studio).inflate(19));
        if (wallArt.stream().filter(painting -> painting.getVariant().unwrapKey().orElseThrow().identifier()
                .getNamespace().equals("scarlet")).map(painting -> painting.getVariant()).distinct().count()!=4)
            throw new IllegalStateException("Missing studio painting");
        for (int i=0;i<2;i++) {
            BlockPos pos=studio.offset(0,i+1,i-1);
            var state=p.level().getBlockState(pos);
            if (!state.is(ScarletBlocks.MOON_DIAL_DOOR.get())) throw new IllegalStateException("Missing moon door");
            state.useWithoutItem(p.level(),p,new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos),Direction.WEST,pos,false));
            for (int z=-1;z<=0;z++) for (int y=1;y<=2;y++) {
                if (p.level().getBlockState(studio.offset(0,y,z)).getValue(DoorBlock.OPEN)!=(i==0))
                    throw new IllegalStateException("Moon door leaves did not swing together");
            }
            if (i==0) {
                var threshold=Vec3.atBottomCenterOf(studio.offset(0,1,0));
                if (!p.level().noCollision(p,p.getBoundingBox().move(threshold.subtract(p.position()))))
                    throw new IllegalStateException("Doorway is obstructed");
            }
        }
        var chair=studio.offset(7,1,5);
        p.level().getBlockState(chair).useWithoutItem(p.level(),p,new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(chair),Direction.UP,chair,false));
        if (!(p.getVehicle() instanceof com.yashjit.scarlet.entity.Seat)) throw new IllegalStateException("Lounge chair could not seat visitor");
        p.stopRiding();
        studioEntrance(p);
        Scarlet.LOG.info("Verified double moon door, accessible threshold, lounge seating and four studio paintings (upgraded={})",upgraded);
    }

    static void studioLounge(ServerPlayer p) {
        p.teleportTo(p.level(),studio.getX()+12.7,studio.getY()+1,studio.getZ()-1.8,Set.of(),52,-6,false);
    }

    static void studioGallery(ServerPlayer p) {
        p.teleportTo(p.level(),studio.getX()+8.9,studio.getY()+1,studio.getZ()+1.6,Set.of(),178,-8,false);
    }
    private static void studioUse(ServerPlayer p,StudioBlock.Part part) {
        var pos=studio.offset(part.offset);
        var hit=new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos),net.minecraft.core.Direction.UP,pos,false);
        p.level().getBlockState(pos).useWithoutItem(p.level(),p,hit);
    }
    static void dropNeedle(ServerPlayer p) { studioUse(p,StudioBlock.Part.RECORD); }
    private static float exposedHealth,guardedHealth;
    private static List<WuCurse> curses(ServerPlayer p) {
        return p.level().getEntitiesOfClass(WuCurse.class,new net.minecraft.world.phys.AABB(studio).inflate(22));
    }
    static void replayCurse(ServerPlayer p) {
        p.setShiftKeyDown(true);
        dropNeedle(p);
        p.setShiftKeyDown(false);
        p.teleportTo(p.level(),studio.getX()+6.5,studio.getY()+1,studio.getZ()+.5,Set.of(),-90,-15,false);
        p.setHealth(p.getMaxHealth());
        exposedHealth=p.getHealth();
        stillSealed(p);
    }
    static void stillSealed(ServerPlayer p) {
        if (p.level().isEmptyBlock(studio.offset(16,1,0)) || curses(p).size()!=1)
            throw new IllegalStateException("Exit must stay shut while one curse is manifested");
    }
    static void takeWard(ServerPlayer p) {
        if (p.getHealth()>=exposedHealth) throw new IllegalStateException("Curse missed exposed survival player");
        studioUse(p,StudioBlock.Part.CHALK);
        var feet=Vec3.atBottomCenterOf(studio.offset(StudioBlock.Part.CHALK.offset));
        p.teleportTo(p.level(),feet.x,feet.y,feet.z,Set.of(),-90,-15,false);
        p.setHealth(p.getMaxHealth());
        guardedHealth=p.getHealth();
    }
    static void safeInWard(ServerPlayer p) {
        stillSealed(p);
        if (p.getHealth()!=guardedHealth || curses(p).getFirst().flightPose()!=WuCurse.HOVER)
            throw new IllegalStateException("Chalk ward did not repel the curse");
        Scarlet.LOG.info("Verified curse strike outside ward and unharmed survival player inside");
    }
    static void startPerformance(ServerPlayer p) {
        dropNeedle(p);
        studioUse(p,StudioBlock.Part.CHALK);
    }
    static void wrongInstrument(ServerPlayer p) { studioUse(p,StudioBlock.Part.PIANO); }
    static void playPhrase(ServerPlayer p,int phrase) {
        var drums=StudioBlock.Part.DRUMS; var bass=StudioBlock.Part.BASS; var piano=StudioBlock.Part.PIANO;
        var notes=switch(phrase) {
            case 0->List.of(drums,bass,piano); case 1->List.of(piano,bass,drums,piano); default->List.of(bass,drums,piano,bass,piano);
        };
        for (var part:notes) studioUse(p,part);
    }
    static void walkStudioExit(ServerPlayer p) {
        if (!curses(p).isEmpty()) throw new IllegalStateException("Curse survived banishment");
        if(p.level().isEmptyBlock(studio.offset(16,1,0))) throw new IllegalStateException("Studio rear wall disappeared");
        pianoPassage(p);
        enterPiano(p);
    }
    static void backOnRoad(ServerPlayer p) {
        backFromPiano(p);
        Scarlet.LOG.info("Verified protection trial gate, timeout, retry, wrong note, three phrases and rear exit");
    }

    static void returned(ServerPlayer p) {
        var original=hatch(p);
        if (!original.hasPassage()) throw new IllegalStateException("Original hatch lost its staircase");
        // Removing the test fixture also restores granite phased by the summon scene.
        original.discard();
        if (!ground.equals(sample(p)) || !p.blockPosition().equals(origin.pos()) || Services.PLAYER_DATA.dreamwalk(p).roadOrigin().isPresent())
            throw new IllegalStateException("Road did not return to the original floor");
        Scarlet.LOG.info("Verified dimension crossing at the hatch, original ground, all 60 physical Road treads and return");
        for (var entry : ledge.entrySet()) {
            if (!p.level().getBlockState(entry.getKey()).is(Blocks.GRANITE)) throw new IllegalStateException("Granite did not return at "+entry.getKey());
            p.level().setBlock(entry.getKey(),entry.getValue(),net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        }
        if (!ledge.isEmpty()) Scarlet.LOG.info("Verified phased granite ledge and restored all {} original granite blocks",ledge.size());
        ledge.clear();
    }
}
