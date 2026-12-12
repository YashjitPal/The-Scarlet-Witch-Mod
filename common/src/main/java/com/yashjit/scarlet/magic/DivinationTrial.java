package com.yashjit.scarlet.magic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.platform.Services;
import java.util.Optional;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import com.yashjit.scarlet.entity.WanderingWitch;
import com.yashjit.scarlet.entity.CovenRitual;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.*;
import net.minecraft.world.phys.AABB;
import static com.yashjit.scarlet.magic.DivinationBlock.Part.*;
import static com.yashjit.scarlet.magic.DivinationCastle.*;

final class DivinationTrial extends SavedData {
    private enum Stage { WAITING, SUBJECT, READING, OPEN, INVERTED }
    static final DivinationBlock.Part[] ANSWERS={QUEEN,PENTACLES,KNIGHT,PRIESTESS,SWORDS,REVERSED,DEATH};
    private static final DivinationBlock.Part[] DECK_ORDER={KNIGHT,DEATH,TOWER,PENTACLES,SWORDS,QUEEN,PRIESTESS};
    private static final int CELL_TIME=420;
    private static final Codec<DivinationTrial> CODEC=RecordCodecBuilder.create(i->i.group(
            BlockPos.CODEC.optionalFieldOf("room").forGetter((DivinationTrial t)->t.room),
            Codec.STRING.xmap(Stage::valueOf,Stage::name).fieldOf("stage").forGetter(t->t.stage),
            Codec.intRange(0,7).fieldOf("cards").forGetter(t->t.cards),
            Codec.intRange(0,6).fieldOf("selection").forGetter(t->t.selection),
            Codec.BOOL.fieldOf("reversed").forGetter(t->t.reversed),
            Codec.INT.fieldOf("elapsed").forGetter(t->t.elapsed),
            BlockPos.CODEC.optionalFieldOf("falling_sword").forGetter(t->t.falling),
            Codec.BOOL.optionalFieldOf("mire_built",false).forGetter(t->t.mireBuilt),
            UUIDUtil.CODEC.listOf().optionalFieldOf("mire_witnesses",List.of()).forGetter(t->List.copyOf(t.witnesses)),
            Codec.unboundedMap(UUIDUtil.STRING_CODEC,TrialClothing.CODEC).optionalFieldOf("wardrobe",Map.of()).forGetter(t->t.wardrobe)
    ).apply(i,DivinationTrial::new));
    private static final SavedDataType<DivinationTrial> TYPE=new SavedDataType<>(Scarlet.id("road_divination_trial"),
            ()->new DivinationTrial(Optional.empty(),Stage.WAITING,0,0,false,0,Optional.empty(),false,List.of(),Map.of()),CODEC,DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    private Optional<BlockPos> room,falling;
    private Stage stage;
    private int cards,selection,elapsed;
    private long lastTick=-1,nextBuild;
    private long lastEntryTick=-1;
    private final Map<UUID,TrialClothing> wardrobe;
    private final MirePassage mire=new MirePassage();
    private final Set<UUID> witnesses;
    private boolean mireBuilt;
    private boolean approachChecked, hallLit;
    private DivinationTrial(Optional<BlockPos> room,Stage stage,int cards,int selection,boolean reversed,int elapsed,
                            Optional<BlockPos> falling,boolean mireBuilt,List<UUID> witnesses,Map<UUID,TrialClothing> wardrobe) {
        this.room=room; this.stage=stage; this.cards=cards; this.selection=selection;
        this.reversed=reversed; this.elapsed=elapsed; this.falling=falling;
        this.mireBuilt=mireBuilt; this.witnesses=new HashSet<>(witnesses);
        this.wardrobe=new HashMap<>(wardrobe);
    }
    private boolean reversed;
    private final java.util.Set<ServerPlayer> informed=java.util.Collections.newSetFromMap(new com.google.common.collect.MapMaker().weakKeys().makeMap());
    private static DivinationTrial get(ServerLevel level) { return level.getDataStorage().computeIfAbsent(TYPE); }
    static Optional<BlockPos> site(ServerLevel l) { return get(l).room; }
    static boolean maidenOpen(ServerLevel level) {
        var stage=get(level).stage;
        return stage==Stage.OPEN || stage==Stage.INVERTED;
    }
    static boolean protects(ServerLevel l,BlockPos p) {
        return site(l).filter(b-> Math.abs(p.getX()-b.getX())<=21 && Math.abs(p.getZ()-b.getZ())<=30).isPresent();
    }
    static void restart(ServerLevel l) {
        var t=get(l);
        t.room.ifPresent(b->{
            t.reset(l,b);
            t.wardrobe.clear();
            t.hallLit=false;
            t.unseal(l,b);
            set(l,b.offset(SHELF_POS),SHELF.state());
            set(l,b.offset(SHELF_POS.above()),SHELF.state());
            if(SpiritTrial.site(l).filter(cabin->b.equals(cabin.offset(-49,DivinationValley.RISE,DivinationValley.LENGTH))).isPresent()) {
                DivinationCastle.restore(l,b);
                t.mireBuilt=true;
            }
            t.witnesses.clear(); t.mire.clear(); t.setDirty();
            t.informed.clear();
        });
    }
    static void prepare(ServerLevel l,BlockPos cabin) {
        var t=get(l);
        var current=cabin.offset(-49,DivinationValley.RISE,DivinationValley.LENGTH);
        if(t.room.filter(current::equals).isPresent()) {
            if(!t.approachChecked) { DivinationCastle.finishApproach(l,current); t.approachChecked=true; }
            return;
        }
        if(l.getGameTime()<t.nextBuild) return;
        if(t.room.isPresent()) {
            var old=t.room.get();
            int startZ=Math.max(DivinationValley.JOIN-1,cabin.getZ()+11-old.getZ());
            var relocating=AABB.encapsulatingFullBlocks(old.offset(-DivinationValley.WIDTH-2,-18,startZ),
                    old.offset(DivinationValley.WIDTH+2,50,DivinationValley.BACK+2));
            if(l.players().stream().anyMatch(p->relocating.contains(p.position()))) return;
        }
        t.nextBuild=l.getGameTime()+200;
        var previous=t.room;
        boolean shelfOpen=previous.map(b->l.getBlockState(b.offset(SHELF_POS))==SHELF_OPEN.state()).orElse(false);
        var next=DivinationCastle.build(l,cabin,previous.orElse(null));
        if(next==null) return;
        t.room=Optional.of(next);
        t.hallLit=false;
        DivinationCastle.finishApproach(l,next);
        t.approachChecked=true;
        t.mireBuilt=true;
        if(previous.isPresent()) {
            if(shelfOpen) {
                set(l,next.offset(SHELF_POS),SHELF_OPEN.state()); set(l,next.offset(SHELF_POS.above()),SHELF_OPEN.state());
            }
            t.falling=Optional.empty();
            for(int i=0;i<t.cards;i++) set(l,next.offset(SPREAD[i]),ANSWERS[i].state());
            if(t.stage==Stage.READING) set(l,next.offset(DECK_POS),t.selected().state());
            if(t.stage==Stage.OPEN || t.stage==Stage.INVERTED) {
                boolean flipped=t.stage==Stage.INVERTED;
                t.finish(l,next);
                if(flipped) t.invert(l,next);
            } else if(t.stage==Stage.READING || t.stage==Stage.SUBJECT) t.ceiling(l,next,12,t.height());
        }
        t.informed.clear(); t.setDirty();
    }
    private boolean within(BlockPos p) {
        return Math.abs(p.getX())<9 && Math.abs(p.getZ())<9 && Math.abs(p.getX())+Math.abs(p.getZ())<15 && p.getY()>0 && p.getY()<=14;
    }
    static boolean wearingInHall(ServerLevel l,WanderingWitch witch) {
        var t=get(l);
        return l.dimension()==WiccanMagic.ROAD && t.wardrobe.containsKey(witch.getUUID())
                && t.room.filter(b->t.within(witch.blockPosition().subtract(b))).isPresent();
    }
    private void unseal(ServerLevel l,BlockPos b) {
        var door=b.offset(0,1,-9);
        if(l.getBlockState(door)!=SEALED_DOOR.state()) return;
        var oak=Blocks.DARK_OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING,Direction.SOUTH);
        set(l,door,oak);
        set(l,door.above(),oak.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
    }
    private void updateEntry(ServerLevel l,BlockPos b) {
        if(lastEntryTick==l.getGameTime()) return;
        lastEntryTick=l.getGameTime();
        var door=b.offset(0,1,-9);
        var guests=l.players().stream().filter(p->p.isAlive() && !p.isSpectator()
                && Services.PLAYER_DATA.dreamwalk(p).roadOrigin().isPresent()).toList();
        var inside=guests.stream().filter(p->within(p.blockPosition().subtract(b))).toList();
        if(inside.isEmpty()) { unseal(l,b); return; }
        if(!hallLit) {
            var light=Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL,15);
            for(int x:new int[]{-3,3}) for(int z:new int[]{-5,5}) {
                var pos=b.offset(x,3,z);
                if(l.isEmptyBlock(pos)) set(l,pos,light);
            }
            hallLit=true;
        }
        if(stage==Stage.OPEN || stage==Stage.INVERTED) return;
        if(l.getBlockState(door)!=SEALED_DOOR.state()) {
            var threshold=new AABB(door).expandTowards(0,1,0).inflate(.18,0,.18);
            for(var p:guests) {
                if(threshold.intersects(p.getBoundingBox())) return;
                if(!inside.contains(p) && p.blockPosition().closerThan(door,12)
                        && inside.stream().anyMatch(member->CovenRitual.allied(member,p))) return;
            }
            if(!l.getBlockState(door).is(Blocks.DARK_OAK_DOOR)) return;
            set(l,door,SEALED_DOOR.state()); set(l,door.above(),SEALED_DOOR_TOP.state());
            l.playSound(null,door,SoundEvents.IRON_DOOR_CLOSE,SoundSource.BLOCKS,.85F,.78F);
        }
        var members=new ArrayList<LivingEntity>(inside);
        for(var witch:l.getEntitiesOfClass(WanderingWitch.class,new AABB(b).inflate(20),w->w.isAlive() && w.recruited())) {
            if(!within(witch.blockPosition().subtract(b))) {
                for(var p:inside) if(witch.following(p.getUUID())) {
                    witch.moveBeside(l,p.blockPosition(),at->within(at.subtract(b))); break;
                }
            }
            if(within(witch.blockPosition().subtract(b)) && inside.stream().anyMatch(witch::companion)) members.add(witch);
        }
        // Reserve the named characters' looks before drawing lots for the rest of this coven.
        for(var member:members) {
            var role=TrialClothing.castleRole(member);
            if(role!=TrialClothing.NONE && wardrobe.putIfAbsent(member.getUUID(),role)==null) setDirty();
        }
        for(var member:members) {
            var look=wardrobe.get(member.getUUID());
            if(look==null) {
                var available=TrialClothing.STORYBOOK.stream().filter(c->!wardrobe.containsValue(c)).toList();
                var pool=available.isEmpty()?TrialClothing.STORYBOOK:available;
                look=pool.get(l.getRandom().nextInt(pool.size()));
                wardrobe.put(member.getUUID(),look); setDirty();
            }
            if(member instanceof ServerPlayer p && TrialClothing.of(p)!=look) Services.PLAYER_DATA.setTrialClothing(p,look);
            if(member instanceof WanderingWitch witch && witch.trialClothing()!=look) witch.setTrialClothing(look);
        }
    }
    private static void say(ServerPlayer p,String key,Object... args) { p.sendSystemMessage(Component.translatable("divination."+key,args)); }
    private void announce(ServerLevel l,String key,Object... args) {
        for(var p:l.players()) if(within(p.blockPosition().subtract(room.orElseThrow()))) say(p,key,args);
    }
    private DivinationBlock.Part selected() { return reversed && DECK_ORDER[selection]==TOWER ? REVERSED : DECK_ORDER[selection]; }
    private static Component name(DivinationBlock.Part card) { return Component.translatable("divination.card."+card.getSerializedName()); }
    private int height() { return Math.max(3,12-elapsed/CELL_TIME); }
    private void ceiling(ServerLevel l,BlockPos b,int old,int height) {
        for(var off:BLADES) {
            var a=b.offset(off).above(old);
            if(l.getBlockState(a)==BLADE.state()) set(l,a,Blocks.AIR.defaultBlockState());
            var beam=a.above();
            if(l.getBlockState(beam).is(Blocks.CHISELED_TUFF_BRICKS)) set(l,beam,Blocks.AIR.defaultBlockState());
            var next=b.offset(off).above(height);
            set(l,next,BLADE.state()); set(l,next.above(),Blocks.CHISELED_TUFF_BRICKS.defaultBlockState());
        }
    }
    private void clearFall(ServerLevel l) {
        falling.ifPresent(at->{if(l.getBlockState(at)==BLADE.state()) set(l,at,Blocks.AIR.defaultBlockState());});
        falling=Optional.empty();
    }
    private void wrong(ServerPlayer player) {
        var l=player.level(); var b=room.orElseThrow();
        if(falling.isPresent()) return;
        int x=Math.clamp(player.blockPosition().getX()-b.getX(),-6,6);
        int z=Math.clamp(player.blockPosition().getZ()-b.getZ(),-6,6);
        var start=b.offset(x,height()-1,z);
        if(l.isEmptyBlock(start)) { falling=Optional.of(start); set(l,start,BLADE.state()); }
        int old=height(); elapsed+=80;
        if(old!=height()) ceiling(l,b,old,height());
        l.playSound(null,start,SoundEvents.CHAIN_BREAK,SoundSource.BLOCKS,1,.65F);
        announce(l,"wrong"); setDirty();
    }
    private void advanceSword(ServerLevel l,BlockPos b) {
        var pos=falling.orElseThrow(); var next=pos.below();
        clearFall(l);
        for(var who:l.players()) if(who.isAlive() && !who.isSpectator() && who.getBoundingBox().intersects(new AABB(next))) {
            who.hurtServer(l,l.damageSources().stalagmite(),4);
        }
        if(next.getY()<=b.getY()+1 || !l.isEmptyBlock(next.below()) || !l.isEmptyBlock(next)) {
            if(l.isEmptyBlock(next)) set(l,next,EMBEDDED.state());
            l.playSound(null,next,SoundEvents.ANVIL_LAND,SoundSource.BLOCKS,.55F,1.65F);
        } else { set(l,next,BLADE.state()); falling=Optional.of(next); }
    }
    static void tick(ServerPlayer p) {
        var l=p.level(); var t=get(l);
        if(t.room.isEmpty()) return;
        var b=t.room.get(); var off=p.blockPosition().subtract(b);
        var entrance=b.north(DivinationValley.EXTRA);
        if(t.mireBuilt && !t.witnesses.contains(p.getUUID()) && t.mire.play(p,entrance)) {
            t.witnesses.add(p.getUUID()); t.setDirty();
        }
        if(t.mireBuilt) t.mire.routeCue(p,b,off);
        if(Math.abs(off.getX())<55 && off.getZ()>=-DivinationValley.LENGTH-12 && off.getZ()<40) {
            if(t.informed.add(p) || p.tickCount%120==0) Services.NETWORK.sendToPlayer(p,new com.yashjit.scarlet.network.DivinationViewPayload(b));
        } else t.informed.remove(p);
        boolean in=t.within(off);
        if((!in || !p.isAlive() || p.isSpectator()) && TrialClothing.of(p).storybook()) TrialClothing.clear(p);
        if(off.closerThan(BlockPos.ZERO,28)) t.updateEntry(l,b);
        if(!in || !p.isAlive() || p.isSpectator() || t.lastTick==l.getGameTime()) return;
        t.lastTick=l.getGameTime();
        if(t.stage!=Stage.READING && t.stage!=Stage.SUBJECT) return;
        int old=t.height(); t.elapsed+=4;
        if(t.falling.isPresent()) t.advanceSword(l,b);
        if(t.elapsed>=CELL_TIME*10) {
            t.announce(l,"timeout"); t.reset(l,b); return;
        }
        if(old!=t.height()) {
            t.ceiling(l,b,old,t.height()); t.announce(l,"lower");
            l.playSound(null,b.above(t.height()),SoundEvents.PISTON_EXTEND,SoundSource.BLOCKS,1,.55F);
        }
        if(t.elapsed%20==0 && t.stage==Stage.READING && t.cards<7) {
            var at=b.offset(SPREAD[t.cards]);
            l.sendParticles(ParticleTypes.ENCHANT,at.getX()+.5,at.getY()+.3,at.getZ()+.5,5,.12,.14,.12,.04);
        }
        t.setDirty();
    }
    static void use(ServerPlayer p,BlockPos at,DivinationBlock.Part part) {
        var l=p.level(); var t=get(l);
        if(t.room.isEmpty() || !p.isAlive() || p.isSpectator() || Services.PLAYER_DATA.dreamwalk(p).roadOrigin().isEmpty()) return;
        var b=t.room.get(); var off=at.subtract(b);
        if(part==SEALED_DOOR || part==SEALED_DOOR_TOP) { say(p,"sealed"); return; }
        if((off.equals(SHELF_POS)||off.equals(SHELF_POS.above())) && part==SHELF) {
            set(l,b.offset(SHELF_POS),SHELF_OPEN.state()); set(l,b.offset(SHELF_POS.above()),SHELF_OPEN.state());
            l.playSound(null,at,SoundEvents.PISTON_CONTRACT,SoundSource.BLOCKS,.7F,.7F); return;
        }
        if(part==MEMORY && off.getX()==-7 && off.getY()==2) { say(p,"memory."+off.getZ()); return; }
        if(part==MAIDEN || part==MAIDEN_HEAD) { say(p,"locked"); return; }
        if(t.stage==Stage.OPEN || t.stage==Stage.INVERTED) {
            if(t.stage==Stage.OPEN && off.equals(SPREAD[5])) t.invert(l,b);
            else if(off.equals(DECK_POS) && p.isShiftKeyDown()) {
                t.reset(l,b); t.wardrobe.clear(); t.lastEntryTick=-1; t.updateEntry(l,b); say(p,"retry");
            }
            else say(p,"open");
            return;
        }
        if(l.getBlockState(b.offset(0,1,-9))!=SEALED_DOOR.state()) return;
        if(off.equals(DECK_POS)) {
            if(t.stage==Stage.WAITING) { t.stage=Stage.SUBJECT; t.announce(l,"instructions"); }
            else if(t.stage==Stage.SUBJECT) say(p,"subject");
            else {
                if(p.isShiftKeyDown() && DECK_ORDER[t.selection]==TOWER) t.reversed=!t.reversed;
                else { t.selection=(t.selection+1)%DECK_ORDER.length; t.reversed=false; }
                set(l,at,t.selected().state()); t.announce(l,"selection",name(t.selected()));
            }
        } else if(part==READER || part==VISITOR) {
            if(t.stage==Stage.WAITING) say(p,"deck");
            else if(part==VISITOR) t.wrong(p);
            else { t.stage=Stage.READING; set(l,b.offset(DECK_POS),t.selected().state()); t.prompt(l); }
        } else if(t.stage==Stage.READING && t.cards<7) {
            if(!off.equals(SPREAD[t.cards])) { t.prompt(l); return; }
            if(t.selected()!=ANSWERS[t.cards]) t.wrong(p);
            else {
                set(l,at,t.selected().state()); t.announce(l,"meaning."+t.cards);
                l.playSound(null,at,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,1,.85F+t.cards*.08F);
                t.cards++;
                if(t.cards==7) t.finish(l,b); else t.prompt(l);
            }
        } else say(p,"deck");
        t.setDirty();
    }
    private void prompt(ServerLevel l) { announce(l,"prompt",Component.translatable("divination.slot."+cards),name(selected())); }
    private void finish(ServerLevel l,BlockPos b) {
        clearFall(l); ceiling(l,b,height(),12); stage=Stage.OPEN;
        unseal(l,b);
        set(l,b.offset(EXIT),OPEN.state()); set(l,b.offset(EXIT.above()),OPEN_HEAD.state());
        for(int x=-3;x<=3;x++) set(l,b.offset(x,1,-7),SHADOW.state());
        l.playSound(null,b.offset(EXIT),SoundEvents.IRON_DOOR_OPEN,SoundSource.BLOCKS,1,.65F);
        announce(l,"open");
    }
    private void invert(ServerLevel l,BlockPos b) {
        set(l,b.offset(SPREAD[5]),TOWER.state()); stage=Stage.INVERTED;
        for(int x=-3;x<=3;x++) { set(l,b.offset(x,1,-7),Blocks.AIR.defaultBlockState()); set(l,b.offset(x,10,-6),SHADOW.state()); }
        for(var member:l.players()) if(within(member.blockPosition().subtract(b))) {
            member.addEffect(new MobEffectInstance(MobEffects.LEVITATION,50,2));
            member.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,170,0));
        }
        l.playSound(null,b,SoundEvents.PORTAL_TRAVEL,SoundSource.BLOCKS,.55F,1.5F);
        announce(l,"invert"); setDirty();
    }
    private void reset(ServerLevel l,BlockPos b) {
        clearFall(l); ceiling(l,b,stage==Stage.OPEN||stage==Stage.INVERTED?12:height(),12);
        for(var pos:BlockPos.betweenClosed(b.offset(-7,1,-7),b.offset(7,8,7))) if(l.getBlockState(pos)==EMBEDDED.state()) set(l,pos,Blocks.AIR.defaultBlockState());
        for(int x=-3;x<=3;x++) for(var off:new BlockPos[]{new BlockPos(x,1,-7),new BlockPos(x,10,-6)})
            if(l.getBlockState(b.offset(off))==SHADOW.state()) set(l,b.offset(off),Blocks.AIR.defaultBlockState());
        for(var off:SPREAD) set(l,b.offset(off),SPACE.state());
        set(l,b.offset(DECK_POS),DECK.state()); set(l,b.offset(EXIT),MAIDEN.state()); set(l,b.offset(EXIT.above()),MAIDEN_HEAD.state());
        stage=Stage.WAITING; cards=selection=elapsed=0; reversed=false; setDirty();
    }
}
