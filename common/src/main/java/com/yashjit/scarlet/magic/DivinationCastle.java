package com.yashjit.scarlet.magic;

import com.yashjit.scarlet.registry.ScarletBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import static com.yashjit.scarlet.magic.DivinationBlock.Part.*;

/** Coordinates are relative to the reading-room floor. North is the gold Road. */
final class DivinationCastle {
    static final BlockPos DECK_POS=new BlockPos(0,2,-2), EXIT=new BlockPos(0,1,9), SHELF_POS=new BlockPos(9,1,2);
    static final BlockPos[] SPREAD={new BlockPos(0,2,0),new BlockPos(0,2,1),new BlockPos(-1,2,0),
            new BlockPos(1,2,0),new BlockPos(-1,2,-1),new BlockPos(1,2,-1),new BlockPos(0,2,-1)};
    static final List<BlockPos> BLADES=BlockPos.betweenClosedStream(-6,0,-6,6,0,6)
            .filter(p->p.getX()%2==0 && p.getZ()%2==0 && Math.abs(p.getX())+Math.abs(p.getZ())<=10)
            .map(BlockPos::immutable).toList();
    private final Map<BlockPos,BlockState> cells=new LinkedHashMap<>();
    private static final BlockState GOLD=SpiritProp.Part.GOLD_LEAVES.state(Direction.NORTH);
    private static final Block CANOPY=ScarletBlocks.ROAD_CANOPY.get();
    private static final Block ROCK=Blocks.TUFF_BRICKS;
    private void put(int x,int y,int z,BlockState s) { cells.put(new BlockPos(x,y,z),s); }
    private void put(int x,int y,int z,Block b) { put(x,y,z,b.defaultBlockState()); }
    private void fill(int x,int y,int z,int X,int Y,int Z,Block b) {
        if(x>X || y>Y || z>Z) return;
        BlockPos.betweenClosedStream(x,y,z,X,Y,Z).forEach(p->cells.put(p.immutable(),b.defaultBlockState()));
    }
    private void lamp(int x,int y,int z,int light) {
        put(x,y,z,Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL,light));
    }
    static void restore(ServerLevel level,BlockPos base) {
        var castle=longValley();
        castle.cells.forEach((p,s)->set(level,base.offset(p),s));
        finishApproach(level,base);
    }
    static void finishApproach(ServerLevel level,BlockPos base) {
        var cabin=base.offset(49,-DivinationValley.RISE,-DivinationValley.LENGTH);
        SpiritCabin.loftPassage(level,cabin);
        // Low overlapping boughs at the cabin mouth give way to taller, more widely spaced trees.
        var leaves=Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true);
        for(int side:new int[]{-1,1}) {
            for(int i=0;i<6;i++) {
                int z=-135-DivinationValley.EXTRA+i*6+(side>0?2:0);
                int reach=i<3?4:3;
                int x=DivinationValley.trail(z)+side*(4+i/2);
                int y=DivinationValley.floor(x,z),height=4+i/2+(side>0?1:0);
                if(DivinationValley.originalZ(z)>=-129 && DivinationValley.originalZ(z)<=-121 && x>=2 && x<=9) continue;
                for(int h=1;h<=height;h++) plant(level,base.offset(x,y+h,z),Blocks.DARK_OAK_WOOD.defaultBlockState());
                for(int d=0;d<=reach;d++) {
                    int branchY=y+height+d/2;
                    var limb=base.offset(x-side*d,branchY,z);
                    plant(level,limb,Blocks.DARK_OAK_WOOD.defaultBlockState());
                    for(int dz=-2;dz<=2;dz++) {
                        plant(level,limb.offset(0,1,dz),leaves);
                        if(Math.abs(dz)<2) plant(level,limb.offset(side,1,dz),leaves);
                    }
                }
            }
        }
    }
    private static void plant(ServerLevel level,BlockPos pos,BlockState state) {
        if(level.isEmptyBlock(pos)) set(level,pos,state);
    }
    private static DivinationCastle originalValley() {
        var old=new DivinationCastle();
        old.valley(); old.chamber(); old.outerKeep(); old.tunnel(); old.mire();
        return old;
    }
    private static DivinationCastle longValley() {
        var castle=new DivinationCastle();
        originalValley().cells.forEach((p,s)->castle.cells.put(p.getZ()<DivinationValley.JOIN?p.north(DivinationValley.EXTRA):p,s));
        castle.middleValley();
        return castle;
    }
    static BlockPos build(ServerLevel level,BlockPos cabin,BlockPos former) {
        var center=cabin.offset(-49,DivinationValley.RISE,DivinationValley.LENGTH);
        var castle=longValley();
        var min=center.offset(-DivinationValley.WIDTH,-16,4-DivinationValley.LENGTH);
        var max=center.offset(DivinationValley.WIDTH,49,DivinationValley.BACK);
        if(!level.isInWorldBounds(min) || !level.isInWorldBounds(max) ||
                !level.getWorldBorder().isWithinBounds(min) || !level.getWorldBorder().isWithinBounds(max)) return null;
        boolean replacing=former!=null;
        boolean previousValley=cabin.offset(-49,DivinationValley.RISE,DivinationValley.OLD_LENGTH).equals(former);
        var old=previousValley?originalValley():new DivinationCastle();
        var preserved=new java.util.HashSet<BlockPos>();
        if(replacing) {
            if(!previousValley) { old.approach(); old.chamber(); old.prototypeTunnel(); }
            old.cells.forEach((off,state)->{
                var pos=former.offset(off);
                var actual=level.getBlockState(pos);
                if(!actual.isAir() && actual!=state && !actual.is(ScarletBlocks.DIVINATION.get()) &&
                        !(state.getBlock() instanceof DoorBlock && actual.is(state.getBlock())) &&
                        !(state.isAir() && actual.is(Blocks.CHISELED_TUFF_BRICKS) &&
                                BLADES.contains(new BlockPos(off.getX(),0,off.getZ())))) preserved.add(pos);
            });
        }
        for(var offset:castle.cells.keySet()) {
            var pos=center.offset(offset);
            if(pos.getZ()<=cabin.getZ()+10 || replacing && old.cells.containsKey(pos.subtract(former))) continue;
            if(!TrialCoast.natural(level.getBlockState(pos)) && !RoadShell.existingShell(level,pos)) {
                com.yashjit.scarlet.Scarlet.LOG.debug("Divination valley blocked by {} at {}",level.getBlockState(pos),pos);
                return null;
            }
        }
        old.cells.forEach((off,state)->{
            var pos=former.offset(off);
            if((!previousValley || off.getZ()>=DivinationValley.JOIN) && pos.getZ()>cabin.getZ()+10 && !preserved.contains(pos) && !level.isEmptyBlock(pos))
                set(level,pos,Blocks.AIR.defaultBlockState());
        });
        castle.cells.forEach((p,s)->{
            var pos=center.offset(p);
            if(!preserved.contains(pos)) set(level,pos,s);
        });
        return center;
    }
    private void middleValley() {
        var rng=new java.util.Random(94177);
        for(int z=DivinationValley.JOIN-DivinationValley.EXTRA;z<DivinationValley.JOIN;z++) {
            int mid=DivinationValley.trail(z);
            double grove=.5+.5*Math.cos(z*.041);
            for(int x=-DivinationValley.WIDTH;x<=DivinationValley.WIDTH;x++) {
                int y=DivinationValley.floor(x,z),d=Math.abs(x-mid);
                fill(x,y-3,z,x,y-1,z,Blocks.TUFF);
                boolean trail=d<=2 || d==3 && rng.nextBoolean();
                put(x,y,z,trail?GOLD.setValue(SpiritProp.FACING,Direction.from2DDataValue(rng.nextInt(4))):
                        (rng.nextInt(12)==0?Blocks.PODZOL:ScarletBlocks.ROAD_FOREST_SOIL.get()).defaultBlockState());
                if(Math.abs(x)==DivinationValley.WIDTH) fill(x,y+1,z,x,48,z,Blocks.BARRIER);
                else if(d>10 && Math.abs(x)<DivinationValley.WIDTH-5 && rng.nextDouble()<.004+.011*grove) bareTree(x,y+1,z,rng);
                else if(d>4 && rng.nextInt(39)==0) put(x,y+1,z,Blocks.LEAF_LITTER);
                if(d==3 && z%9==0) lamp(x,y+2,z,10);
            }
            // The mire passage follows the whole route below the hill, with two blocks of headroom.
            for(int x=11;x<=15;x++) {
                put(x,-16,z,Blocks.PACKED_MUD);
                boolean wall=x==11 || x==15;
                fill(x,-15,z,x,-14,z,wall?Blocks.TUFF:Blocks.AIR);
                if(DivinationValley.floor(x,z)>-13) put(x,-13,z,Blocks.ROOTED_DIRT);
            }
            if(z%12==0) put(15,-15,z,Blocks.SHROOMLIGHT);
        }
    }
    private void valley() {
        var rng=new java.util.Random(198607);
        for(int z=4-DivinationValley.OLD_LENGTH;z<=DivinationValley.BACK;z++) {
            int width=Math.clamp(2+(z+139)*3,2,DivinationValley.WIDTH);
            int mid=DivinationValley.originalTrail(z);
            for(int x=-width;x<=width;x++) {
                int y=DivinationValley.originalFloor(x,z);
                int distance=Math.abs(x-mid);
                boolean road=distance<=2 || distance==3 && rng.nextInt(3)!=0;
                if(z>=10 && Math.abs(x)<=3) y=0;
                fill(x,y-3,z,x,y-1,z,ROCK);
                put(x,y,z,road ? (rng.nextInt(11)==0?Blocks.COARSE_DIRT.defaultBlockState():
                        GOLD.setValue(SpiritProp.FACING,Direction.from2DDataValue(rng.nextInt(4)))):
                        rng.nextInt(15)==0?Blocks.PODZOL.defaultBlockState():ScarletBlocks.ROAD_FOREST_SOIL.get().defaultBlockState());
                if(z<=-138 && distance<=1) fill(x,y+1,z,x,y+4,z,Blocks.AIR);
                if(Math.abs(x)==width || z==DivinationValley.BACK || z>-139 && Math.abs(x)>Math.clamp(2+(z+138)*3,2,DivinationValley.WIDTH)) {
                    fill(x,y+1,z,x,48,z,Blocks.BARRIER);
                } else if(z<-26 && Math.abs(x)>11 && distance>8 && rng.nextInt(95)==0) {
                    bareTree(x,y+1,z,rng);
                } else if(distance>4 && z<-25 && rng.nextInt(29)==0) {
                    put(x,y+1,z,rng.nextInt(4)==0?Blocks.DEAD_BUSH:Blocks.LEAF_LITTER);
                }
                if(z<-18 && Math.floorMod(z,7)==0 && (x==mid-3 || x==mid+3)) lamp(x,y+2,z,11);
            }
        }
        for(int s:new int[]{-1,1}) fill(s<0?-37:7,0,8,s<0?-7:37,36,9,Blocks.BARRIER);
        for(int x:new int[]{-3,3}) for(int z:new int[]{15,24}) { put(x,1,z,Blocks.TUFF_BRICK_WALL); put(x,2,z,Blocks.LANTERN); }
    }
    private void bareTree(int x,int y,int z,java.util.Random rng) {
        int h=6+rng.nextInt(9);
        Direction bend=Direction.from2DDataValue(rng.nextInt(4));
        var root=new BlockPos(x,y,z);
        var stem=root;
        for(int k=0;k<h;k++) {
            if(k==h/3 || k==2*h/3) {
                put(stem.getX(),stem.getY(),stem.getZ(),Blocks.DARK_OAK_WOOD);
                stem=stem.relative(bend);
            }
            put(stem.getX(),stem.getY(),stem.getZ(),Blocks.DARK_OAK_WOOD);
            if(k>=h/3 && (k-h/3)%3==0) {
                var dir=Direction.from2DDataValue((k+rng.nextInt(2))%4);
                var tip=stem;
                int reach=2+rng.nextInt(4);
                for(int j=1;j<=reach;j++) {
                    tip=tip.relative(dir);
                    put(tip.getX(),tip.getY(),tip.getZ(),j>2?Blocks.DARK_OAK_FENCE:Blocks.DARK_OAK_WOOD);
                    if(j%2==1) {
                        tip=tip.above();
                        put(tip.getX(),tip.getY(),tip.getZ(),Blocks.DARK_OAK_FENCE);
                    }
                    if(j==2 && rng.nextBoolean()) dir=dir.getClockWise();
                }
                if(rng.nextInt(3)==0) put(tip.getX(),tip.getY(),tip.getZ(),
                        Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true));
            }
            stem=stem.above();
        }
        put(stem.getX(),stem.getY(),stem.getZ(),Blocks.DARK_OAK_FENCE);
    }
    private void outerKeep() {
        // A tall square lantern above the chamber, with a hipped slate roof and a slender finial.
        for(int y=15;y<=43;y++) {
            int r=y<29?7:Math.max(0,8-(y-29)/2);
            for(int x=-r;x<=r;x++) for(int z=-r;z<=r;z++) {
                if(Math.max(Math.abs(x),Math.abs(z))!=r) continue;
                int bay=Math.abs(x)==7?Math.abs(z):Math.abs(x);
                boolean window=r==7 && bay==3 && (y>=20 && y<=22 || y==25 || y==26);
                int px=x-2,pz=z+2;
                put(px,y,pz,window?Blocks.STAINED_GLASS.orange():y>=29?Blocks.DEEPSLATE_TILES:y==18||y==28?Blocks.POLISHED_BLACKSTONE_BRICKS:Blocks.DEEPSLATE_BRICKS);
                if(window) put(px-(Math.abs(x)==7?Integer.signum(x):0),y,
                        pz-(Math.abs(z)==7?Integer.signum(z):0),Blocks.SHROOMLIGHT);
            }
        }
        fill(-2,43,2,-2,47,2,Blocks.POLISHED_BLACKSTONE_WALL);
        for(int side:new int[]{-1,1}) {
            for(int z:new int[]{-5,6}) {
                int cx=side*(z<0?12:18), h=z<0?23:28+(side<0?2:0);
                for(int y=-2;y<=h+8;y++) {
                    int r=y<=h?2:Math.max(0,3-(y-h)/2);
                    for(int x=-r;x<=r;x++) for(int dz=-r;dz<=r;dz++) if(Math.abs(x)+Math.abs(dz)<=r+1)
                        put(cx+x,y,z+dz,y>=h?Blocks.DEEPSLATE_TILES:y==h-1?Blocks.CHISELED_TUFF_BRICKS:Blocks.DEEPSLATE_BRICKS);
                    if(y==h-4 || y==h-5 || y==h-10 || y==h-11) {
                        put(cx,y,z-2,Blocks.STAINED_GLASS.orange()); put(cx,y,z-1,Blocks.SHROOMLIGHT);
                    }
                }
            }
            int a=side<0?-13:9, end=side<0?-9:13;
            fill(a,5,-4,end,13,6,Blocks.DEEPSLATE_BRICKS);
            for(int x=a;x<=end;x+=2) { put(x,10,-4,Blocks.STAINED_GLASS.orange()); put(x,10,-3,Blocks.SHROOMLIGHT); }
            for(int z=-8;z<=5;z+=3) put(side*9,15,z,Blocks.DEEPSLATE_BRICK_WALL);
        }
        // The east-wing tunnel runs under this bridge, clear of the buttresses.
        for(int side:new int[]{-1,1}) {
            for(int x=2;x<=6;x++) for(int y=1;y<=13;y++) {
                boolean slit=(x==3 || x==5) && (y>=6 && y<=8 || y==11);
                put(side*x,y,-9,slit?Blocks.STAINED_GLASS.orange():Blocks.DEEPSLATE_BRICKS);
                if(slit) put(side*x,y,-8,Blocks.SHROOMLIGHT);
                if(x==6 || x==2 && y<6) put(side*x,y,-10,Blocks.POLISHED_BLACKSTONE_BRICKS);
            }
            put(side,4,-10,Blocks.DEEPSLATE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.HALF,Half.TOP)
                    .setValue(StairBlock.FACING,side<0?Direction.WEST:Direction.EAST));
        }
        put(0,5,-10,Blocks.CHISELED_POLISHED_BLACKSTONE);
    }
    private static int path(int z) { return z < -38 ? 0 : (int)Math.round(2.4*Math.sin((z+38)*.16)); }
    private void approach() {
        for(int z=-48;z<=23;z++) {
            int width=Math.clamp(2+(z+43)*2,2,19);
            int rise=Math.clamp((z+39)/5,0,5);
            for(int x=-width;x<=width;x++) {
                int y=rise-5;
                int dist=Math.abs(x-path(z));
                int bank=dist<3 ? 0 : Math.min(3,(dist-2)/3);
                boolean edge=Math.abs(x)==width || z==23;
                fill(x,-11,z,x,y+bank-1,z,ROCK);
                put(x,y+bank,z,dist<=2 || z>=10&&Math.abs(x)<=2 ? GOLD : ScarletBlocks.ROAD_FOREST_SOIL.get().defaultBlockState());
                if(edge || z>-43 && Math.abs(x)>=Math.clamp(2+(z+42)*2,2,19)) fill(x,y+bank+1,z,x,z<-39?1:25,z,CANOPY);
                else if(z<-12 && dist>=4 && Math.floorMod(x*41+z*79+x*z,23)==0) {
                    int h=5+Math.floorMod(x+z,4);
                    fill(x,y+bank+1,z,x,y+bank+h,z,ScarletBlocks.ROAD_ELM.get());
                    int arm=x>path(z)?-1:1;
                    put(x+arm,y+bank+h-2,z,ScarletBlocks.ROAD_ELM.get());
                    for(int dx=-2;dx<=2;dx++) if(Math.abs(x+dx)<width)
                        put(x+dx,y+bank+h,z,Math.abs(dx)%2==0?Blocks.DYED_TERRACOTTA.yellow():Blocks.OAK_WOOD);
                }
            }
            if(z<-39) {
                for(int x=-1;x<=1;x++) fill(x,-4,z,x,-1,z,Blocks.AIR);
                fill(-2,0,z,2,0,z,CANOPY);
            } else {
                // A dark vault hides the void above the treetops.
                fill(-width,26,z,width,26,z,CANOPY);
                if(z%6==0) lamp(path(z),3,z,10);
            }
        }
        // A bend at the far end gives the party somewhere to stand after leaving the maiden.
        for(int z=10;z<=21;z++) for(int x=-2;x<=2;x++) {
            put(x,0,z,GOLD); fill(x,1,z,x,4,z,Blocks.AIR);
        }
        for(int side:new int[]{-1,1}) fill(side<0?-19:7,0,8,side<0?-7:19,25,9,CANOPY);
        for(int x:new int[]{-3,3}) for(int z:new int[]{14,19}) {
            put(x,1,z,Blocks.CHISELED_TUFF_BRICKS); put(x,2,z,Blocks.LANTERN);
        }
    }
    private void chamber() {
        for(int x=-10;x<=10;x++) for(int z=-10;z<=10;z++) {
            if(Math.abs(x)+Math.abs(z)>15 || Math.max(Math.abs(x),Math.abs(z))>9) continue;
            boolean edge=Math.abs(x)==9 || Math.abs(z)==9 || Math.abs(x)+Math.abs(z)==15;
            fill(x,-4,z,x,0,z,ROCK);
            put(x,0,z,(Math.floorDiv(x+1,2)+Math.floorDiv(z+1,2))%2==0 ? Blocks.SMOOTH_SANDSTONE : Blocks.POLISHED_DEEPSLATE);
            fill(x,1,z,x,13,z,edge ? Blocks.STONE_BRICKS : Blocks.AIR);
            put(x,14,z,ROCK);
            if(edge) for(int y:new int[]{4,10,13}) put(x,y,z,Blocks.CHISELED_TUFF_BRICKS);
        }
        for(int y=15;y<=25;y++) {
            int r=10-(y-15);
            for(int x=-r;x<=r;x++) for(int z=-r;z<=r;z++)
                if(Math.max(Math.abs(x),Math.abs(z))==r) put(x,y,z,Blocks.POLISHED_BLACKSTONE_BRICKS);
        }
        for(int x:new int[]{-8,8}) for(int z:new int[]{-8,8}) turret(x,z);
        // Stone mullions frame a pointed rose of blue, amber and pale glass.
        for(int x=-4;x<=4;x++) for(int y=3;y<=12-Math.abs(x);y++) {
            boolean rib=Math.abs(x)==4 || y==12-Math.abs(x) || (x%2==0 && y<=8) || y==7;
            put(x,y,9,rib ? Blocks.CHISELED_STONE_BRICKS : (x+y)%4==0?Blocks.STAINED_GLASS.yellow():
                    (x-y)%3==0?Blocks.STAINED_GLASS.lightBlue():Blocks.STAINED_GLASS.white());
            lamp(x,y,10,15);
        }
        for(int x:new int[]{-6,6}) for(int z:new int[]{-6,6}) {
            for(int y=1;y<=11;y++) {
                put(x,y,z,Blocks.POLISHED_TUFF);
                var dir=Direction.from2DDataValue(y%4);
                put(x+dir.getStepX(),y,z+dir.getStepZ(),Blocks.TUFF_BRICK_WALL);
            }
            for(int d=-1;d<=1;d++) put(x+d,12,z,Blocks.CHISELED_TUFF_BRICKS);
        }
        for(int z:new int[]{-5,0,5}) { fill(-8,1,z,-8,5,z+1,Blocks.BOOKSHELF); candelabra(7,z); }
        candelabra(-5,5); candelabra(5,5);
        for(int z:new int[]{-8,-7}) for(int x:new int[]{-3,3}) put(x,2,z,Blocks.LANTERN);
        fill(-1,1,-9,1,3,-9,Blocks.AIR);
        fill(-2,4,-9,2,4,-9,Blocks.CHISELED_TUFF_BRICKS);
        door(0,-9);
        put(-1,1,-9,Blocks.STONE_BRICKS); put(-1,2,-9,Blocks.STONE_BRICKS);
        put(1,1,-9,Blocks.STONE_BRICKS); put(1,2,-9,Blocks.STONE_BRICKS);
        put(0,3,-9,Blocks.CHISELED_TUFF_BRICKS);
        for(int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) if(x*x+z*z<=5) {
            put(x,1,z,Blocks.SMOOTH_SANDSTONE);
            if(x*x+z*z>=4) put(x,0,z,Blocks.CHISELED_SANDSTONE);
        }
        cells.put(DECK_POS,DECK.state());
        for(var p:SPREAD) cells.put(p,SPACE.state());
        put(-3,1,0,READER.state()); put(3,1,0,VISITOR.state());
        for(int z:new int[]{-3,0,3}) { put(-7,1,z,Blocks.POLISHED_BLACKSTONE); put(-7,2,z,MEMORY.state()); }
        cells.put(EXIT,MAIDEN.state()); cells.put(EXIT.above(),MAIDEN_HEAD.state());
        put(-1,2,9,Blocks.POLISHED_BLACKSTONE); put(1,2,9,Blocks.POLISHED_BLACKSTONE);
        lamp(0,8,0,13);
        for(var p:BLADES) cells.put(p.above(12),BLADE.state());
    }
    private void turret(int x,int z) {
        for(int y=0;y<=19;y++) {
            int r=y<15?2:Math.max(0,2-(y-15)/2);
            for(int dx=-r;dx<=r;dx++) for(int dz=-r;dz<=r;dz++) {
                if(Math.abs(dx)+Math.abs(dz)>r+1) continue;
                put(x+dx,y,z+dz,y>=14?Blocks.POLISHED_BLACKSTONE_BRICKS:y==8||y==13?Blocks.CHISELED_TUFF_BRICKS:ROCK);
            }
            if(y>=9 && y<=11) put(x,y,z-2,Blocks.OCHRE_FROGLIGHT);
        }
    }
    private void door(int x,int z) {
        var door=Blocks.DARK_OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING,Direction.SOUTH);
        put(x,1,z,door); put(x,2,z,door.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
    }
    private void candelabra(int x,int z) {
        put(x,1,z,Blocks.POLISHED_BLACKSTONE_WALL); put(x,2,z,Blocks.IRON_BARS);
        put(x,3,z,Blocks.CHISELED_POLISHED_BLACKSTONE);
        put(x,4,z,Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES,4).setValue(CandleBlock.LIT,true));
        lamp(x,5,z,13);
    }
    private void tunnel() {
        // The entrance cuts into the east bank. As the steps sink, the roof meets the hillside.
        for(int x=3;x<=11;x++) {
            int floor=3-x;
            fill(x,floor,-32,x,Math.max(0,floor+4),-32,ROCK);
            fill(x,floor,-28,x,Math.max(0,floor+4),-28,ROCK);
            for(int z=-31;z<=-29;z++) {
                passage(x,floor,z);
                if(x<8) fill(x,floor+4,z,x,Math.max(floor+4,DivinationValley.floor(x,z)+1),z,Blocks.AIR);
                put(x,floor,z,Blocks.TUFF_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.WEST));
            }
        }
        fill(12,-9,-32,15,-5,-32,ROCK);
        for(int z=-31;z<=3;z++) {
            int floor=-9+Math.clamp(z+14,0,9);
            fill(15,floor,z,15,floor+5,z,ROCK);
            if(z>-29 && z<1) fill(11,floor,z,11,floor+5,z,ROCK);
            for(int x=12;x<=14;x++) {
                passage(x,floor,z);
                if(z>=-14 && z<-5) put(x,floor,z,Blocks.TUFF_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.SOUTH));
            }
        }
        fill(10,0,4,15,4,4,ROCK);
        fill(10,0,0,11,4,0,ROCK);
        for(int x=10;x<=11;x++) for(int z=1;z<=3;z++) passage(x,0,z);
        cells.put(SHELF_POS,SHELF.state()); cells.put(SHELF_POS.above(),SHELF.state());
    }
    private void mire() {
        // This tunnel fits inside the same valley shell as the surface trail.
        int bottom=-16;
        for(int z=-128;z<=-122;z++) for(int x=3;x<=8;x++) {
            put(x,bottom,z,Blocks.PACKED_MUD);
            fill(x,bottom+1,z,x,-12,z,Blocks.AIR);
            put(x,-13,z,MIRE.state());
        }
        for(int x=3;x<=8;x++) {
            fill(x,bottom+1,-129,x,-13,-129,Blocks.MANGROVE_ROOTS);
            fill(x,bottom+1,-121,x,-13,-121,Blocks.MUD);
        }
        for(int z=-128;z<=-122;z++) {
            fill(2,bottom+1,z,2,-13,z,Blocks.MUD);
            fill(9,bottom+1,z,9,-13,z,Blocks.MUD);
        }
        for(int x=4;x<=6;x++) for(int y=bottom+1;y<=-13;y++)
            put(x,y,-128,Blocks.VINE.defaultBlockState().setValue(VineBlock.NORTH,true));
        for(int x=8;x<=14;x++) {
            for(int z=-127;z<=-123;z++) {
                put(x,bottom,z,Blocks.PACKED_MUD);
                fill(x,bottom+1,z,x,-14,z,z==-127||z==-123?Blocks.ROOTED_DIRT:Blocks.AIR);
            }
        }
        for(int z=-126;z<=-32;z++) {
            int y=MirePassage.floor(z);
            for(int x=11;x<=15;x++) {
                boolean wall=x==15 || x==11 && z>-124;
                put(x,y,z,z%12==0?Blocks.ROOTED_DIRT:Blocks.PACKED_MUD);
                fill(x,y+1,z,x,y+2,z,wall?Blocks.TUFF:Blocks.AIR);
                if(y+3<DivinationValley.originalFloor(x,z) || z==-32) put(x,y+3,z,Blocks.ROOTED_DIRT);
                if(!wall && y<MirePassage.floor(z+1)) {
                    put(x,y+1,z,Blocks.MUD_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.SOUTH));
                    put(x,y+3,z,Blocks.AIR);
                    put(x,y+4,z,Blocks.ROOTED_DIRT);
                }
            }
            if(z%10==0) {
                put(15,y+1,z,Blocks.SHROOMLIGHT);
                put(14,y+1,z,Blocks.MANGROVE_ROOTS);
            }
        }
        fill(11,bottom+1,-127,15,-14,-127,Blocks.ROOTED_DIRT);
        fill(11,bottom+1,-123,11,-14,-123,Blocks.TUFF);
    }
    private void prototypeTunnel() {
        // A second path descends through the bank, then rises behind the chamber bookcase.
        // Cross sections share a floor only on turns. Do not overwrite an adjoining tread.
        for(int x=3;x<=11;x++) {
            int y=-4-Math.min(5,x-3);
            for(int z=-31;z<=-29;z++) passage(x,y,z);
            if(x<=5) for(int z=-31;z<=-29;z++) fill(x,y+4,z,x,1,z,Blocks.AIR);
        }
        for(int z=-31;z<=3;z++) for(int x=12;x<=14;x++)
            passage(x,-9+Math.clamp(z+14,0,9),z);
        for(int x=10;x<=11;x++) for(int z=1;z<=3;z++) passage(x,0,z);
        // Retaining walls cover the above-ground part of the tunnel. The shelf is the only way in.
        fill(11,1,-12,11,4,0,ROCK); fill(15,1,-12,15,4,4,ROCK);
        fill(10,1,4,15,4,4,ROCK); fill(10,1,0,11,4,0,ROCK);
        fill(12,4,-6,14,4,4,ROCK); fill(10,4,0,11,4,4,ROCK);
        for(int z=1;z<=3;z++) for(int x=10;x<=14;x++) fill(x,1,z,x,3,z,Blocks.AIR);
        cells.put(SHELF_POS,SHELF.state()); cells.put(SHELF_POS.above(),SHELF.state());
    }
    private void passage(int x,int y,int z) {
        put(x,y,z,Blocks.TUFF_BRICKS);
        fill(x,y+1,z,x,y+3,z,Blocks.AIR);
        put(x,y+4,z,ROCK);
        if(z%6==0) lamp(x,y+3,z,11);
    }
    static void set(ServerLevel level,BlockPos at,BlockState state) { level.setBlock(at,state,WaterTrialHouse.FLAGS); }
}
