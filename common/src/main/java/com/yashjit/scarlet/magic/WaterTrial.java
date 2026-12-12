package com.yashjit.scarlet.magic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.platform.Services;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import com.yashjit.scarlet.entity.WanderingWitch;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import static com.yashjit.scarlet.magic.WaterTrialBlock.Fixture.*;

public final class WaterTrial extends SavedData {
    private static final int FLOODED=13;
    private static final String DROWNED="scarlet.water_trial_drowned";
    private static final int READY=10, COMPLETE=11, ESCAPING=12, DURATION=20*180;
    private static final WaterTrialBlock.Fixture[] INGREDIENTS={HONEY,SEED,JELLY,OIL};
    private static final Codec<WaterTrial> CODEC=RecordCodecBuilder.create(i -> i.group(
            BlockPos.CODEC.optionalFieldOf("porch").forGetter((WaterTrial t)->t.porch),
            Codec.INT.fieldOf("stage").forGetter((WaterTrial t)->t.stage),
            Codec.INT.fieldOf("supplies").forGetter((WaterTrial t)->t.supplies),
            Codec.LONG.fieldOf("deadline").forGetter((WaterTrial t)->t.deadline),
            Codec.BOOL.optionalFieldOf("coastal_estate",false).forGetter((WaterTrial t)->t.coastal),
            Codec.BOOL.optionalFieldOf("door_latched",false).forGetter((WaterTrial t)->t.latched),
            Codec.unboundedMap(net.minecraft.core.UUIDUtil.STRING_CODEC,TrialClothing.CODEC).optionalFieldOf("wardrobe",Map.of()).forGetter((WaterTrial t)->t.wardrobe)
    ).apply(i,WaterTrial::new));
    private static final SavedDataType<WaterTrial> TYPE=new SavedDataType<>(Scarlet.id("first_water_trial"),
            ()->new WaterTrial(Optional.empty(),0,0,0,false,false,Map.of()),CODEC,DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    private Optional<BlockPos> porch;
    private int stage, supplies, lastTide=-1, floodSecond=-1;
    private long deadline, nextSiteCheck;
    private boolean coastal,latched;
    private boolean tideLoaded;
    private final Map<UUID,TrialClothing> wardrobe;
    private long wardrobeTick=-1;
    private WaterTrial(Optional<BlockPos> porch,int stage,int supplies,long deadline,boolean coastal,boolean latched,Map<UUID,TrialClothing> wardrobe) {
        this.wardrobe=new HashMap<>(wardrobe);
        this.porch=porch; this.stage=stage; this.supplies=supplies; this.deadline=deadline;
        this.coastal=coastal; this.latched=latched;
    }
    private static void say(ServerPlayer p,String key) {
        p.sendSystemMessage(Component.translatable("water_trial."+key));
    }
    private static boolean visitor(ServerPlayer p) {
        return Services.PLAYER_DATA.dreamwalk(p).roadOrigin().isPresent();
    }
    static boolean hasCoast(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE).coastal;
    }
    static boolean complete(ServerLevel level) { return level.getDataStorage().computeIfAbsent(TYPE).stage==COMPLETE; }
    static boolean protects(ServerLevel level,BlockPos pos) {
        return level.getDataStorage().computeIfAbsent(TYPE).porch.filter(b -> {
            var off=pos.subtract(b);
            return Math.abs(off.getX())<=17 && off.getZ()>=-4 && off.getZ()<=17 && off.getY()>=-1 && off.getY()<=15;
        }).isPresent();
    }

    static void restart(ServerLevel level) {
        var t=level.getDataStorage().computeIfAbsent(TYPE);
        t.porch.ifPresent(b->{
            t.resetWhenEmpty(level,b);
            WaterTrialHouse.build(level,b,false);
            t.tideLoaded=false;
        });
    }
    private boolean inside(BlockPos local) {
        int x=local.getX(), ax=Math.abs(x), y=local.getY(), z=local.getZ();
        if (y<1) return false;
        if (ax<=4 && z>=1 && z<=10) return y<=3+(6-ax)/2;
        if (x==0 && z==0 || x==3 && z>=11 && z<=15) return y<=2;
        if (!coastal) return false;
        if (ax==5 || ax==6) return (z==5 || z==6) && y<=3;
        return ax>=7 && ax<=15 && z>=(x<0 ? 3 : 0) && z<=9 && y<=4+(6-Math.abs(ax-11))*2/3;
    }
    static void tick(ServerPlayer p,BlockPos heart,int end) {
        if (end<=0) return;
        var level=p.level();
        var trial=level.getDataStorage().computeIfAbsent(TYPE);
        if (!trial.coastal && !trial.timed() && trial.stage!=ESCAPING && trial.stage!=FLOODED) {
            if(level.getGameTime()<trial.nextSiteCheck) return;
            var site=heart.south(end+TrialCoast.PORCH);
            if (!level.getWorldBorder().isWithinBounds(heart.offset(-TrialCoast.WIDTH,-2,end+TrialCoast.START))
                    || !level.getWorldBorder().isWithinBounds(heart.offset(TrialCoast.WIDTH,TrialCoast.HEIGHT,end+TrialCoast.DEPTH))) return;
            if (trial.porch.isPresent() && level.players().stream().anyMatch(other ->
                    trial.inside(other.blockPosition().subtract(trial.porch.get())))) return;
            trial.nextSiteCheck=level.getGameTime()+100;
            var original=new HashMap<BlockPos,BlockState>();
            RoadForest.generate(end==30 ? 8 : RoadForest.RADIUS,end,original::put);
            trial.porch.ifPresent(old -> WaterTrialHouse.restoreForest(level,heart,old,original));
            TrialCoast.build(level,heart,end,original);
            WaterTrialHouse.build(level,site,trial.stage==COMPLETE);
            trial.porch=Optional.of(site);
            trial.coastal=true;
            trial.setDirty();
            say(p,"appears");
        }
        if (trial.porch.isEmpty()) return;
        var porch=trial.porch.get();
        var local=p.blockPosition().subtract(porch);
        if(local.closerThan(BlockPos.ZERO,40)) ProtectionTrial.prepareFromOven(level,heart,end,porch);
        if (!trial.tideLoaded && local.closerThan(BlockPos.ZERO,42)) {
            var oven=porch.offset(WaterTrialHouse.OVEN_POS);
            boolean open=trial.stage==ESCAPING || trial.stage==COMPLETE;
            if(level.getBlockState(oven.above()).is(Blocks.POLISHED_BLACKSTONE) || open && level.isEmptyBlock(oven.above()))
                level.setBlock(oven.above(),WaterTrialHouse.prop(OVEN_HOOD),WaterTrialHouse.FLAGS);
            if(open && level.isEmptyBlock(oven))
                level.setBlock(oven,WaterTrialHouse.prop(OVEN_OPEN),WaterTrialHouse.FLAGS);
            WaterTrialHouse.tide(level,porch,(trial.stage==FLOODED || trial.stage==ESCAPING || trial.stage==COMPLETE) ? 4 : 0);
            trial.tideLoaded=true;
        }
        if (local.closerThan(BlockPos.ZERO,22)) trial.updateDoor(p,porch,local);
        boolean dressing=trial.stage!=COMPLETE && (trial.latched || trial.timed() || trial.stage==FLOODED || trial.stage==ESCAPING);
        if (dressing && trial.pastDoor(local))
            trial.dressCoven(level,porch);
        else if (!TrialClothing.of(p).storybook() && TrialClothing.of(p)!=TrialClothing.MORGUE && (!trial.pastDoor(local) || trial.stage!=COMPLETE))
            TrialClothing.clear(p);
        if (trial.timed() || trial.stage==FLOODED) trial.updateFlood(level,porch);
        if (trial.stage==FLOODED) {
            trial.resetWhenEmpty(level,porch);
            return;
        }
        if (trial.stage==ESCAPING || (trial.coastal && trial.stage==COMPLETE)) {
            boolean exit=trial.coastal ? local.getX()==3 && local.getZ()==15 && local.getY()>=1 && local.getY()<=2 :
                    Math.abs(local.getX()-3)<=1 && local.getZ()>=14 && local.getZ()<=16 && local.getY()>=1 && local.getY()<=3;
            if (trial.stage==ESCAPING && (exit || local.getX()==3 && local.getZ()==15 && local.getY()>=-6 && local.getY()<=0)) {
                if (!ProtectionTrial.prepareFromOven(level,heart,end,porch)) return;
                TrialClothing.clear(p);
                trial.stage=COMPLETE;
                WaterTrialHouse.door(level,porch,true);
                trial.setDirty();
                say(p,"cleared");
            } else if (trial.stage==ESCAPING && trial.inside(local) && p.tickCount%8==0) {
                double front=10-((level.getGameTime()/4)%10);
                level.sendParticles(ParticleTypes.SPLASH,porch.getX()+.5,porch.getY()+1.2,porch.getZ()+front,90,2.6,.12,.45,.15);
                if (p.tickCount%40==0) level.playSound(null,porch.offset(0,2,10),SoundEvents.PLAYER_SPLASH,SoundSource.BLOCKS,.9F,.65F);
            }
        }
        if (!trial.inside(local) || !trial.timed()) return;
        int seconds=(int)Math.max(0,(trial.deadline-level.getGameTime()+19)/20);
        int tide=seconds<=35 ? 4 : seconds<=75 ? 3 : seconds<=120 ? 2 : 0;
        if (trial.lastTide!=tide) {
            WaterTrialHouse.tide(level,porch,tide);
            trial.lastTide=tide;
        }
        if (p.tickCount%20==0) {
            p.sendOverlayMessage(Component.translatable("water_trial.clock",seconds/60,String.format(java.util.Locale.ROOT,"%02d",seconds%60)));
            if (seconds%36==15) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS,55,0,false,false));
        }
    }
    private boolean timed() { return stage>=2 && stage<=READY; }
    private void dressCoven(ServerLevel level,BlockPos base) {
        if (wardrobeTick==level.getGameTime()) return;
        wardrobeTick=level.getGameTime();
        var guests=level.players().stream().filter(p->p.isAlive() && !p.isSpectator() && visitor(p) && pastDoor(p.blockPosition().subtract(base))).toList();
        var members=new ArrayList<LivingEntity>(guests);
        for (var witch:level.getEntitiesOfClass(WanderingWitch.class,new AABB(base).inflate(38),w->w.isAlive() && w.recruited())) {
            var owner=guests.stream().filter(p->witch.following(p.getUUID())).findFirst();
            if (!pastDoor(witch.blockPosition().subtract(base)) && owner.isPresent() && witch.trialClothing()==TrialClothing.NONE)
                witch.moveBeside(level,owner.get().blockPosition(),at->pastDoor(at.subtract(base)));
            if (pastDoor(witch.blockPosition().subtract(base)) && guests.stream().anyMatch(witch::companion)) members.add(witch);
        }
        if (TrialClothing.dress(members,wardrobe)) setDirty();
    }
    public static void checkWitchClothing(ServerLevel level,WanderingWitch witch) {
        if(witch.trialClothing().storybook()) {
            if(!DivinationTrial.wearingInHall(level,witch)) witch.setTrialClothing(TrialClothing.NONE);
            return;
        }
        var trial=level.getDataStorage().computeIfAbsent(TYPE);
        if (trial.porch.isEmpty() || !trial.wardrobe.containsKey(witch.getUUID())
                || !trial.pastDoor(witch.blockPosition().subtract(trial.porch.get())))
            witch.setTrialClothing(TrialClothing.NONE);
    }
    private boolean pastDoor(BlockPos local) {
        return inside(local) && !(local.getX()==0 && local.getZ()==0);
    }
    private boolean gathering(ServerPlayer p,BlockPos base) {
        for (var other:p.level().players()) {
            if (!other.isAlive() || other.isSpectator() || (other!=p && !com.yashjit.scarlet.entity.CovenRitual.allied(p,other))) continue;
            if (visitor(other) && !pastDoor(other.blockPosition().subtract(base))) return true;
        }
        return false;
    }
    private void updateDoor(ServerPlayer p,BlockPos base,BlockPos local) {
        var level=p.level();
        BlockPos door=base.offset(WaterTrialHouse.DOOR);
        boolean missingBottom=level.isEmptyBlock(door), missingTop=level.isEmptyBlock(door.above());
        if (missingBottom || missingTop) {
            var bottom=level.getBlockState(door);
            var top=level.getBlockState(door.above());
            if ((missingBottom || bottom==WaterTrialHouse.prop(MOON) || bottom==WaterTrialHouse.prop(MOON_OPEN))
                    && (missingTop || top==WaterTrialHouse.prop(MOON_TOP) || top==WaterTrialHouse.prop(MOON_TOP_OPEN))) {
                boolean open=stage==COMPLETE || !latched && stage<=1
                        && (bottom==WaterTrialHouse.prop(MOON_OPEN) || top==WaterTrialHouse.prop(MOON_TOP_OPEN));
                WaterTrialHouse.door(level,base,open);
            }
        }
        if (stage>1) return;
        if (latched) {
            if (level.players().stream().noneMatch(m->m.isAlive() && !m.isSpectator() && visitor(m) && inside(m.blockPosition().subtract(base)))) {
                latched=false; stage=0; wardrobe.clear(); setDirty();
            }
        } else if (pastDoor(local) && level.getBlockState(door)==WaterTrialHouse.prop(MOON_OPEN) && !gathering(p,base)) {
            WaterTrialHouse.door(level,base,false);
            level.playSound(null,door,SoundEvents.IRON_DOOR_CLOSE,SoundSource.BLOCKS,.8F,.85F);
            latched=true; setDirty();
            dressCoven(level,base);
        }
    }
    private void updateFlood(ServerLevel level,BlockPos base) {
        long remaining=deadline-level.getGameTime();
        int elapsed=stage==FLOODED ? 30 : (int)Math.clamp(30-Math.ceilDiv(remaining,20L),-1,30);
        if (elapsed>floodSecond) {
            TrialFlood.rise(level,base,coastal,floodSecond,elapsed);
            if (elapsed<30) TrialFlood.surge(level,base,coastal,elapsed);
            floodSecond=elapsed;
        }
        if (remaining<=0 && stage!=FLOODED) {
            stage=FLOODED;
            setDirty();
            for (var member:level.players()) if (visitor(member) && inside(member.blockPosition().subtract(base))) say(member,"failed");
        }
    }
    private void resetWhenEmpty(ServerLevel level,BlockPos base) {
        for (var member:level.players()) if (member.isAlive() && !member.isSpectator() && visitor(member)
                && inside(member.blockPosition().subtract(base))) return;
        TrialFlood.drain(level,base,coastal);
        WaterTrialHouse.tide(level,base,0);
        WaterTrialHouse.door(level,base,false);
        level.setBlock(base.offset(WaterTrialHouse.BASIN),WaterTrialHouse.prop(SINK),WaterTrialHouse.FLAGS);
        wardrobe.clear();
        stage=0; supplies=0; lastTide=-1; floodSecond=-1; deadline=0; latched=false; setDirty();
    }
    public static void onDeath(ServerPlayer p,net.minecraft.world.damagesource.DamageSource source) {
        if (!source.is(net.minecraft.world.damagesource.DamageTypes.DROWN) || !visitor(p)) return;
        var t=p.level().getDataStorage().computeIfAbsent(TYPE);
        if (t.porch.isEmpty() || !(t.timed() || t.stage==FLOODED) || !t.inside(p.blockPosition().subtract(t.porch.get()))
                || !p.level().getBlockState(BlockPos.containing(p.getEyePosition())).is(com.yashjit.scarlet.registry.ScarletBlocks.TRIAL_FLOOD.get())) return;
        p.addTag(DROWNED);
        Services.PLAYER_DATA.setDreamwalk(p,Services.PLAYER_DATA.dreamwalk(p).withRoadOrigin(Optional.empty()));
        t.resetWhenEmpty(p.level(),t.porch.get());
    }
    public static boolean keepsItems(ServerPlayer p) { return p.entityTags().contains(DROWNED); }
    public static void afterRespawn(ServerPlayer oldPlayer,ServerPlayer player) {
        if (!oldPlayer.removeTag(DROWNED)) return;
        player.removeTag(DROWNED);
        player.getInventory().replaceWith(oldPlayer.getInventory());
    }
    static void use(ServerPlayer p,BlockPos pos,WaterTrialBlock.Fixture fixture) {
        if (!visitor(p) || !p.isAlive() || p.isSpectator()) return;
        var level=p.level();
        var trial=level.getDataStorage().computeIfAbsent(TYPE);
        if (trial.porch.isEmpty()) return;
        var base=trial.porch.get();
        if (!trial.inside(pos.subtract(base))) return;
        if (trial.timed()) trial.updateFlood(level,base);
        if (trial.stage==FLOODED) return;
        trial.interact(p,base,fixture);
        trial.setDirty();
    }
    private void interact(ServerPlayer p,BlockPos base,WaterTrialBlock.Fixture fixture) {
        var level=p.level();
        if (fixture==MOON || fixture==MOON_TOP || fixture==MOON_OPEN || fixture==MOON_TOP_OPEN) {
            if ((latched && stage!=COMPLETE) || timed() || stage==ESCAPING) { say(p,"locked"); return; }
            if (fixture==MOON || fixture==MOON_TOP)
                level.playSound(null,base.above(),SoundEvents.WOODEN_DOOR_OPEN,SoundSource.BLOCKS,.8F,1);
            WaterTrialHouse.door(level,base,true);
            say(p,stage==COMPLETE ? "cleared" : "invited");
        } else if (fixture==INVITATION || fixture==WINE) {
            if ((!latched && !timed() && stage!=ESCAPING) || stage==COMPLETE || !pastDoor(p.blockPosition().subtract(base))) {
                say(p,"sealed_card");
                return;
            }
            if (fixture==INVITATION) {
                if (stage==0) stage=1;
                say(p,"riddle");
                return;
            }
            if (stage!=1) { say(p,stage==0 ? "card_first" : "empty_wine"); return; }
            if (gathering(p,base)) { say(p,"gather"); return; }
            stage=2;
            deadline=level.getGameTime()+DURATION;
            WaterTrialHouse.door(level,base,false);
            say(p,"poison");
            clue(p);
        } else if (fixture==OVEN || fixture==OVEN_OPEN || fixture==OVEN_HOOD) {
            say(p,stage==COMPLETE || stage==ESCAPING ? "escape" : "cold_oven");
        } else if (fixture==VIAL) {
            if (stage==8) { stage=9; say(p,"donor"); }
            else say(p,"vial");
        } else if (fixture==SINK || fixture==ANTIDOTE) {
            if (stage==READY) {
                stage=ESCAPING;
                TrialFlood.drain(level,base,coastal);
                floodSecond=-1;
                WaterTrialHouse.tide(level,base,4);
                level.playSound(null,base.offset(WaterTrialHouse.OVEN_POS),SoundEvents.IRON_DOOR_OPEN,SoundSource.BLOCKS,1,.7F);
                level.setBlock(base.offset(WaterTrialHouse.OVEN_POS),WaterTrialHouse.prop(OVEN_OPEN),WaterTrialHouse.FLAGS);
                level.sendParticles(ParticleTypes.SPLASH,base.getX()+3.5,base.getY()+2,base.getZ()+11,45,.5,.5,.5,.15);
                for (var player:level.players()) if (visitor(player) && inside(player.blockPosition().subtract(base))) say(player,"escape");
            } else if (stage>=2 && stage<=5) {
                int bit=1<<(stage-2);
                if ((supplies&bit)!=0) {
                    supplies&=~bit;
                    stage++;
                    say(p,"mixed");
                }
                clue(p);
            } else if (stage==6 || stage==7) {
                if (stage==7 && !p.isShiftKeyDown()) { clue(p); return; }
                stage++;
                clue(p);
            } else if (stage==9) {
                stage=READY;
                level.setBlock(base.offset(WaterTrialHouse.BASIN),WaterTrialHouse.prop(ANTIDOTE),WaterTrialHouse.FLAGS);
                level.sendParticles(ParticleTypes.END_ROD,base.getX()+.5,base.getY()+2,base.getZ()+8.5,18,.3,.1,.3,.025);
                say(p,"cerulean");
            } else if (stage==8) clue(p);
            else say(p,stage==COMPLETE ? "cleared" : "dry_sink");
        } else {
            if (stage<2 || stage>5) { say(p,"shelf"); return; }
            if (fixture!=INGREDIENTS[stage-2]) {
                deadline-=20*7;
                say(p,"wrong");
            } else {
                supplies|=1<<(stage-2);
                say(p,"take_"+fixture.getSerializedName());
            }
        }
    }
    private void clue(ServerPlayer p) { say(p,"clue_"+stage); }
}
