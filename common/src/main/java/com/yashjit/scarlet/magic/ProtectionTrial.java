package com.yashjit.scarlet.magic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.platform.Services;
import java.util.Optional;
import com.yashjit.scarlet.registry.ScarletEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import static com.yashjit.scarlet.magic.StudioBlock.Part.*;
import com.yashjit.scarlet.magic.StudioBlock.Part;

final class ProtectionTrial extends SavedData {
    private static final Part[][] PHRASES={{DRUMS,BASS,PIANO},{PIANO,BASS,DRUMS,PIANO},{BASS,DRUMS,PIANO,BASS,PIANO}};
    private static final int RECORD_IDLE=0, NEED_CHALK=1, FIRST_PHRASE=2, EXIT_OPEN=5, COMPLETE=6;
    // The original stages 5 and 6 are already present in saved worlds.
    private static final int BANISHING=7, EXPOSED=8, AFTER_FIGHT=9;
    private static final double WARD_RADIUS=1.9;
    private WuCurse demon;
    private static final Codec<ProtectionTrial> CODEC=RecordCodecBuilder.create(i->i.group(
            BlockPos.CODEC.optionalFieldOf("studio").forGetter((ProtectionTrial t)->t.studio),
            Codec.INT.fieldOf("stage").forGetter((ProtectionTrial t)->t.stage),
            Codec.INT.fieldOf("note").forGetter((ProtectionTrial t)->t.note),
            Codec.LONG.fieldOf("deadline").forGetter((ProtectionTrial t)->t.deadline),
            Codec.LONG.fieldOf("demonstration").forGetter((ProtectionTrial t)->t.demonstration),
            Codec.INT.optionalFieldOf("decor_version",0).forGetter((ProtectionTrial t)->t.decorVersion),
            BlockPos.CODEC.optionalFieldOf("former_studio").forGetter((ProtectionTrial t)->t.formerStudio),
            Codec.FLOAT.optionalFieldOf("exposed_health",-1F).forGetter(t->t.exposedHealth)
    ).apply(i,ProtectionTrial::new));
    private static final SavedDataType<ProtectionTrial> TYPE=new SavedDataType<>(Scarlet.id("road_protection_trial"),
            ()->new ProtectionTrial(Optional.empty(),0,0,0,0,0,Optional.empty(),-1F),CODEC,DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    private Optional<BlockPos> studio,formerStudio;
    private int stage,note;
    private int decorVersion;
    private long deadline,demonstration;
    private long nextSiteCheck,lastTick=-1;
    private int lastCue=-1;
    private float exposedHealth;
    private ProtectionTrial(Optional<BlockPos> studio,int stage,int note,long deadline,long demonstration,int decorVersion,Optional<BlockPos> formerStudio,float exposedHealth) {
        this.exposedHealth=exposedHealth;
        this.formerStudio=formerStudio;
        this.studio=studio; this.stage=stage; this.note=note; this.deadline=deadline; this.demonstration=demonstration;
        this.decorVersion=decorVersion;
    }
    static boolean contains(ServerPlayer p) {
        return p.level().getDataStorage().computeIfAbsent(TYPE).studio.map(base ->
                AABB.encapsulatingFullBlocks(base.offset(-3,0,-6),base.offset(ProtectionStudio.LENGTH+2,7,6)).contains(p.position())).orElse(false);
    }
    private static boolean visitor(ServerPlayer p) { return Services.PLAYER_DATA.dreamwalk(p).roadOrigin().isPresent(); }
    private boolean exitOpen() { return stage==EXIT_OPEN || stage==COMPLETE; }
    static boolean complete(ServerLevel level) { return level.getDataStorage().computeIfAbsent(TYPE).stage==COMPLETE; }
    static Optional<BlockPos> site(ServerLevel level) { return level.getDataStorage().computeIfAbsent(TYPE).studio; }
    static boolean protects(ServerLevel l,BlockPos p) {
        return site(l).filter(b->AABB.encapsulatingFullBlocks(b.offset(-3,-1,-6),b.offset(ProtectionStudio.LENGTH+2,8,6))
                .contains(Vec3.atCenterOf(p))).isPresent();
    }
    static void restart(ServerLevel l) {
        var t=l.getDataStorage().computeIfAbsent(TYPE);
        t.studio.ifPresent(b->{
            t.clearDemon(); t.stage=RECORD_IDLE; t.note=0; t.deadline=t.demonstration=0; t.lastCue=-1;
            ProtectionStudio.restore(l,b); ProtectionStudio.closeExit(l,b);
            t.passageChecked=false; t.setDirty();
        });
    }
    private boolean warded(ServerPlayer p,BlockPos base) {
        if (stage<FIRST_PHRASE || stage>FIRST_PHRASE+2) return false;
        var feet=Vec3.atBottomCenterOf(base.offset(CHALK.offset));
        return Math.abs(p.getY()-feet.y)<2.4 && Math.hypot(p.getX()-feet.x,p.getZ()-feet.z)<=WARD_RADIUS;
    }
    private void manifest(ServerLevel level,BlockPos base) {
        if (demon!=null && !demon.isRemoved()) return;
        var spawned=ScarletEntities.WU_CURSE.get().create(level,EntitySpawnReason.EVENT);
        if (spawned==null) return;
        if (stage==EXPOSED && exposedHealth>0) spawned.setHealth(exposedHealth);
        spawned.snapTo(Vec3.atBottomCenterOf(base.offset(10,3,0)),90,0);
        if (level.addFreshEntity(spawned)) demon=spawned;
    }
    static void fly(ServerLevel level,WuCurse curse) {
        var t=level.getDataStorage().computeIfAbsent(TYPE);
        if (t.demon!=curse || t.studio.isEmpty() || t.stage==RECORD_IDLE || t.exitOpen()) { curse.discard(); return; }
        var base=t.studio.get();
        if (t.stage<=FIRST_PHRASE+2 && level.getGameTime()>=t.deadline) t.fail(level,base);
        ServerPlayer closest=null;
        double best=Double.MAX_VALUE;
        for (var player:level.players()) {
            if (!player.isAlive() || player.isSpectator() || player.isCreative() || !visitor(player)
                    || !indoors(player.blockPosition(),base) || t.warded(player,base)) continue;
            if (player==curse.quarry()) { closest=player; break; }
            double distance=curse.distanceToSqr(player);
            if (distance<best) { closest=player; best=distance; }
        }
        curse.fly(level,base,closest,t.stage==EXPOSED?2:t.stage==BANISHING?3:Math.max(0,t.stage-FIRST_PHRASE),t.stage==BANISHING);
        if (t.stage==BANISHING && level.getGameTime()>=t.demonstration) {
            level.sendParticles(ParticleTypes.FLAME,curse.getX(),curse.getY()+.9,curse.getZ(),48,.6,.65,.35,.065);
            t.clearDemon();
            t.stage=EXIT_OPEN;
            ProtectionStudio.openExit(level,base);
            announce(level,base,"broken");
            t.setDirty();
        }
    }
    private void clearDemon() {
        if (demon!=null) demon.discard();
        demon=null;
    }
    private static boolean indoors(BlockPos p,BlockPos base) {
        return p.getX()>=base.getX() && p.getX()<=base.getX()+ProtectionStudio.LENGTH+1 && Math.abs(p.getZ()-base.getZ())<=5
                && p.getY()>base.getY() && p.getY()<base.getY()+7;
    }
    private static void tell(ServerPlayer p,String key,Object... args) { p.sendSystemMessage(Component.translatable("studio."+key,args)); }
    private static void announce(ServerLevel level,BlockPos base,String key,Object... args) {
        for (var p:level.players()) if (visitor(p) && indoors(p.blockPosition(),base)) tell(p,key,args);
    }
    private boolean passageChecked;
    private final TrialDoors doors=new TrialDoors();
    static boolean prepareFromOven(ServerLevel level,BlockPos heart,int end,BlockPos porch) {
        var t=level.getDataStorage().computeIfAbsent(TYPE);
        if(!t.ensureStudio(level,heart,end)) return false;
        if(!t.passageChecked) {
            var shaft=porch.offset(3,0,15);
            if(!level.getBlockState(shaft.below(7)).is(net.minecraft.world.level.block.Blocks.POLISHED_DEEPSLATE))
                RoadStretch.STUDIO.connect(level,shaft,t.studio.orElseThrow());
            t.passageChecked=true;
        }
        return true;
    }
    private boolean ensureStudio(ServerLevel level,BlockPos heart,int end) {
        if(studio.isPresent() && studio.get().getZ()>heart.getZ()+end) return true;
        long now=level.getGameTime();
        if(now<nextSiteCheck) return false;
        nextSiteCheck=now+100;
        var base=ProtectionStudio.build(level,heart.south(end+TrialCoast.DEPTH));
        if(base==null) return false;
        formerStudio=studio;
        formerStudio.ifPresent(old->RoadStretch.closeOldBranch(level,heart,end,old,1));
        clearDemon();
        studio=Optional.of(base);
        decorVersion=ProtectionStudio.DECOR_VERSION;
        if(exitOpen()) ProtectionStudio.openExit(level,base);
        setDirty();
        return true;
    }
    static void tick(ServerPlayer p,BlockPos heart,int end) {
        var level=p.level();
        var t=level.getDataStorage().computeIfAbsent(TYPE);
        if(t.studio.isEmpty() || end<=0 || !t.ensureStudio(level,heart,end)) return;
        var base=t.studio.orElseThrow();
        if(t.formerStudio.isPresent() && indoors(p.blockPosition(),t.formerStudio.get())) {
            var delta=base.subtract(t.formerStudio.get());
            p.stopRiding();
            p.teleportTo(level,p.getX()+delta.getX(),p.getY()+delta.getY(),p.getZ()+delta.getZ(),java.util.Set.of(),p.getYRot(),p.getXRot(),false);
        }
        if(p.blockPosition().closerThan(base,35)) SpiritTrial.prepareFromPiano(level,heart,end,base);
        long now=level.getGameTime();
        if (t.decorVersion<ProtectionStudio.DECOR_VERSION && p.blockPosition().closerThan(base,32)) {
            ProtectionStudio.upgrade(level,base);
            t.decorVersion=ProtectionStudio.DECOR_VERSION;
            t.setDirty();
        }
        var local=p.blockPosition().subtract(base);
        if(t.stage==EXIT_OPEN && local.getX()==9 && local.getZ()==3 && local.getY()<=0 && local.getY()>=-6) {
            t.stage=COMPLETE; t.setDirty(); tell(p,"escaped");
        }
        boolean indoors=indoors(p.blockPosition(),base);
        t.doors.check(p,indoors && local.getX()>=1,base.offset(0,1,-1),2);
        if (!indoors) return;
        if (t.exitOpen()) ProtectionStudio.pianoLid(level,base,true);
        boolean enteredPiano=local.equals(PIANO.offset) && p.getY()-base.getY()<1.82
                && level.getBlockState(base.offset(PIANO.offset)).is(PIANO.state().getBlock());
        if(t.stage==EXIT_OPEN && enteredPiano) {
            if (SpiritTrial.prepareFromPiano(level,heart,end,base)) {
                t.stage=COMPLETE; t.setDirty(); tell(p,"escaped");
            }
            return;
        }
        if (t.stage==RECORD_IDLE || t.exitOpen() || t.stage==AFTER_FIGHT || t.lastTick==now) return;
        long previousTick=t.lastTick;
        t.lastTick=now;
        t.manifest(level,base);
        if (t.stage==BANISHING || t.stage==EXPOSED) return;
        if (now>=t.deadline) { t.fail(level,base); return; }
        if (t.stage>=FIRST_PHRASE) {
            var phrase=PHRASES[t.stage-FIRST_PHRASE];
            long elapsed=now-t.demonstration;
            int cue=(int)(elapsed/10);
            if (elapsed>=0 && cue<phrase.length && cue!=t.lastCue) {
                t.lastCue=cue; play(level,base,phrase[cue],cue);
                announce(level,base,"listen",cue+1,Component.translatable("studio."+phrase[cue].getSerializedName()));
            }
            if (elapsed>=phrase.length*10 && t.lastCue!=phrase.length) {
                t.lastCue=phrase.length;
                announce(level,base,"answer");
            }
        }
        if (now/12!=previousTick/12) {
            level.playSound(null,base.offset(8,3,0),SoundEvents.NOTE_BLOCK_HAT.value(),SoundSource.BLOCKS,.38F,1.2F);
            if (t.stage>=FIRST_PHRASE) ring(level,base);
        }
        if (now/20!=previousTick/20) for (var member:level.players()) {
            if (!visitor(member) || !indoors(member.blockPosition(),base)) continue;
            member.sendOverlayMessage(Component.translatable("studio.clock",(t.deadline-now+19)/20));
        }
    }
    static void use(ServerPlayer p,BlockPos pos,Part part) {
        var level=p.level();
        var t=level.getDataStorage().computeIfAbsent(TYPE);
        if (!p.isAlive() || p.isSpectator() || !visitor(p) || t.studio.isEmpty() || !pos.equals(t.studio.get().offset(part.offset))) return;
        var base=t.studio.get();
        long now=level.getGameTime();
        if (t.stage>0 && t.stage<EXIT_OPEN && now>=t.deadline) { t.fail(level,base); return; }
        if (t.stage==COMPLETE && part==RECORD && p.isShiftKeyDown()) {
            ProtectionStudio.closeExit(level,base);
            level.setBlock(base.offset(CHALK.offset),CHALK.state(),WaterTrialHouse.FLAGS);
            t.stage=RECORD_IDLE;
        }
        if (t.exitOpen()) { tell(p,t.stage==COMPLETE && part==RECORD ? "replay" : "exit"); return; }
        if (t.stage==BANISHING || t.stage==EXPOSED) return;
        if (t.stage==AFTER_FIGHT) {
            if (part==PIANO) {
                play(level,base,PIANO,0);
                t.stage=EXIT_OPEN; ProtectionStudio.openExit(level,base);
                announce(level,base,"broken"); t.setDirty();
            } else tell(p,"finish_piano");
            return;
        }
        if (t.stage==RECORD_IDLE && part==RECORD) {
            t.stage=NEED_CHALK; t.deadline=now+20*100;
            t.manifest(level,base);
            level.playSound(null,pos,SoundEvents.AMBIENT_CAVE.value(),SoundSource.BLOCKS,.9F,.65F);
            announce(level,base,"curse");
        } else if (t.stage==NEED_CHALK && part==CHALK) {
            ring(level,base);
            t.stage=FIRST_PHRASE; t.beginPhrase(level,base);
        } else if (t.stage<FIRST_PHRASE) {
            tell(p,t.stage==RECORD_IDLE ? "needle" : "ward");
        } else if (part==CHALK || part==RECORD) {
            t.beginPhrase(level,base);
        } else if (part==DRUMS || part==BASS || part==PIANO) {
            var phrase=PHRASES[t.stage-FIRST_PHRASE];
            if (now<t.demonstration+phrase.length*10) { tell(p,"wait"); return; }
            if (part!=phrase[t.note]) {
                t.deadline-=100;
                announce(level,base,"miss");
                if (t.deadline<=now) t.fail(level,base); else t.beginPhrase(level,base);
            } else {
                play(level,base,part,t.note++);
                if (t.note==phrase.length) {
                    t.note=0;
                    t.manifest(level,base);
                    if (t.stage==FIRST_PHRASE+PHRASES.length-1) {
                        t.stage=BANISHING; t.demonstration=now+32;
                        announce(level,base,"banishing");
                    } else {
                        t.stage++;
                        if (t.demon!=null) t.demon.recoil(t.stage-FIRST_PHRASE);
                        announce(level,base,"recoil");
                        t.beginPhrase(level,base);
                    }
                }
            }
        }
        t.setDirty();
    }
    private void beginPhrase(ServerLevel level,BlockPos base) {
        note=0; lastCue=-1; demonstration=level.getGameTime()+12;
        announce(level,base,"phrase",stage-FIRST_PHRASE+1);
    }
    private void fail(ServerLevel level,BlockPos base) {
        stage=EXPOSED; note=0; deadline=0; exposedHealth=-1;
        level.setBlock(base.offset(CHALK.offset),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),WaterTrialHouse.FLAGS);
        manifest(level,base); setDirty(); announce(level,base,"ward_broken");
    }
    static boolean exposed(ServerLevel l,WuCurse curse) {
        var t=l.getDataStorage().computeIfAbsent(TYPE);
        return t.stage==EXPOSED && t.demon==curse;
    }
    static void defeated(ServerLevel l,WuCurse curse) {
        var t=l.getDataStorage().computeIfAbsent(TYPE);
        if(!exposed(l,curse)) return;
        t.demon=null; t.stage=AFTER_FIGHT; t.setDirty();
        announce(l,t.studio.orElseThrow(),"finish_piano");
    }
    static void wounded(ServerLevel l,WuCurse curse) {
        var t=l.getDataStorage().computeIfAbsent(TYPE);
        if (t.stage==EXPOSED && t.demon==curse) {
            t.exposedHealth=curse.getHealth(); t.setDirty();
        }
    }
    private static void play(ServerLevel level,BlockPos base,Part part,int n) {
        var sound=switch(part) { case DRUMS->SoundEvents.NOTE_BLOCK_SNARE; case BASS->SoundEvents.NOTE_BLOCK_BASS; default->SoundEvents.NOTE_BLOCK_HARP; };
        var at=base.offset(part.offset);
        float pitch=switch(n%4) { case 1->.89F; case 2->1.12F; case 3->1.33F; default->.75F; };
        level.playSound(null,at,sound.value(),SoundSource.RECORDS,1.3F,pitch);
        level.sendParticles(ParticleTypes.NOTE,at.getX()+.5,at.getY()+1.35,at.getZ()+.5,4,.18,.08,.18,0);
    }
    private static void ring(ServerLevel level,BlockPos base) {
        var center=Vec3.atBottomCenterOf(base.offset(CHALK.offset));
        var chalk=new DustParticleOptions(0xffe3b2,.75F);
        for (int i=0;i<32;i++) {
            double a=i*Math.PI/16;
            level.sendParticles(chalk,center.x+Math.cos(a)*WARD_RADIUS,center.y+.11,center.z+Math.sin(a)*WARD_RADIUS,1,0,0,0,0);
        }
    }
}
