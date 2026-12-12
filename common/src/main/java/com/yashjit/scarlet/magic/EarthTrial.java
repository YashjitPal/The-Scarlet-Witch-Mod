package com.yashjit.scarlet.magic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.crown.CrownItem;
import com.yashjit.scarlet.entity.WanderingWitch;
import com.yashjit.scarlet.platform.Services;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.Mannequin;
import com.yashjit.scarlet.registry.ScarletItems;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.util.Prediction;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import static com.yashjit.scarlet.magic.DivinationBlock.Part.*;

public final class EarthTrial extends SavedData {
    private enum Stage { WARD, UNBIND, SCRY, BANISH, LOCKET, PLANT, BLOOM, WAKE, RECLAIM, BREATH, TEAR, GROW }
    private static final int LAYOUT_VERSION=4;
    private static final Codec<EarthTrial> CODEC=RecordCodecBuilder.create(i->i.group(
            BlockPos.CODEC.optionalFieldOf("room").forGetter((EarthTrial t)->t.room),
            Codec.STRING.xmap(Stage::valueOf,Stage::name).fieldOf("stage").forGetter(t->t.stage),
            Codec.intRange(0,2).fieldOf("anchor").forGetter(t->t.anchor),
            Codec.INT.fieldOf("elapsed").forGetter(t->t.elapsed),
            UUIDUtil.CODEC.listOf().fieldOf("returned").forGetter(t->List.copyOf(t.returned)),
            UUIDUtil.CODEC.optionalFieldOf("bound").forGetter(t->t.bound),
            Codec.INT.optionalFieldOf("set_version",0).forGetter(t->t.layout),
            Codec.INT.optionalFieldOf("beat",0).forGetter(t->t.beat)
    ).apply(i,EarthTrial::new));
    private static final SavedDataType<EarthTrial> TYPE=new SavedDataType<>(Scarlet.id("road_earth_trial"),
            ()->new EarthTrial(Optional.empty(),Stage.WAKE,0,0,List.of(),Optional.empty(),LAYOUT_VERSION,0),CODEC,DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    private Optional<BlockPos> room;
    private Stage stage;
    private int anchor,elapsed,layout,beat;
    private final Set<UUID> returned;
    private Optional<UUID> bound;
    private long lastTick=-1, nextBuild;
    private final Map<ServerPlayer,Integer> steps=new WeakHashMap<>();
    private final Map<ServerPlayer,Long> hints=new WeakHashMap<>();
    private boolean shoesPlaced;

    private EarthTrial(Optional<BlockPos> room,Stage stage,int anchor,int elapsed,List<UUID> returned,Optional<UUID> bound,int layout,int beat) {
        this.room=room; this.stage=stage; this.anchor=anchor; this.elapsed=elapsed;
        this.returned=new HashSet<>(returned); this.bound=bound;
        this.layout=layout; this.beat=beat;
    }
    private static EarthTrial get(ServerLevel l) { return l.getDataStorage().computeIfAbsent(TYPE); }
    private static boolean visitor(ServerPlayer p) {
        return p.level().dimension()==WiccanMagic.ROAD && p.isAlive() && !p.isSpectator()
                && Services.PLAYER_DATA.dreamwalk(p).roadOrigin().isPresent();
    }
    private boolean inside(ServerPlayer p) {
        return returned.contains(p.getUUID()) && visitor(p) && room.filter(b->EarthChamber.bounds(b).contains(p.position())).isPresent();
    }
    private static void tell(ServerPlayer p,String key,Object... args) {
        p.sendSystemMessage(Component.translatable("earth."+key,args));
    }
    private void announce(ServerLevel l,String key,Object... args) {
        for(var p:l.players()) if(inside(p)) tell(p,key,args);
    }
    private void hint(ServerPlayer p,String key) {
        long now=p.level().getGameTime();
        if(now>=hints.computeIfAbsent(p,k->now+200)) {
            tell(p,key); hints.put(p,now+400);
        }
    }
    private static void placeShoes(ServerLevel l,BlockPos h) {
        for(int x:new int[]{-1,2}) {
            var at=h.offset(x,1,7);
            if(l.isEmptyBlock(at)) DivinationCastle.set(l,at,ROAD_SHOES.state());
        }
    }
    static void tick(ServerPlayer p,BlockPos heart) {
        if(!visitor(p)) return;
        var l=p.level(); var t=get(l);
        if(t.layout<2) t.upgrade(l);
        if(t.layout==2 || t.layout==3) {
            t.room.ifPresent(b->{
                if(t.layout==2) {
                    EarthChamber.ceiling(l,b);
                    EarthChamber.lights(l,b,t.stage==Stage.BLOOM?46:EarthChamber.spent(t.elapsed));
                }
                if(t.stage==Stage.BLOOM) EarthChamber.gate(l,b,true);
            });
            t.layout=LAYOUT_VERSION;
            t.setDirty();
        }
        if(!t.shoesPlaced) { placeShoes(l,heart); t.shoesPlaced=true; }
        if(t.inside(p)) { t.roomTick(p,t.room.orElseThrow()); return; }
        if(TrialClothing.of(p)==TrialClothing.MORGUE) TrialClothing.clear(p);
        if(!DivinationTrial.maidenOpen(l)) return;
        var at=p.blockPosition(); var castle=DivinationTrial.site(l).orElseThrow();
        var off=at.subtract(castle);
        if(Math.abs(off.getX())<=2 && off.getY()>=0 && off.getY()<=4 && off.getZ()>=20 && off.getZ()<=24) {
            if(move(p,heart.offset(4,1,14),180)) {
                t.returned.add(p.getUUID()); t.steps.put(p,14);
                t.hints.put(p,l.getGameTime()+160); tell(p,"loop"); t.setDirty();
            }
            return;
        }
        if(!t.returned.contains(p.getUUID())) {
            if(at.closerThan(castle,26)) t.hint(p,"maiden_hint");
            return;
        }
        var local=at.subtract(heart);
        if(Math.abs(local.getX())>8 || local.getY()<0 || local.getY()>4 || local.getZ()>27) {
            t.steps.remove(p); return;
        }
        Integer before=t.steps.put(p,local.getZ());
        if(before!=null && before>=8 && local.getZ()<=7 && Math.abs(local.getX())<=5) {
            t.enter(p,heart);
        } else t.hint(p,"line_hint");
    }
    private void enter(ServerPlayer p,BlockPos heart) {
        var l=p.level();
        if(room.isEmpty() && l.getGameTime()>=nextBuild) {
            nextBuild=l.getGameTime()+100;
            room=Optional.ofNullable(EarthChamber.build(l,heart));
            anchor=l.getRandom().nextInt(3); setDirty();
        }
        if(room.isPresent() && move(p,room.get().offset(EarthChamber.ARRIVAL),180)) {
            steps.remove(p); hints.put(p,l.getGameTime()+200);
            if(stage==Stage.WAKE) p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,22,0,false,false));
            tell(p,stage==Stage.WAKE?"arrival":nextHint()); return;
        }
        tell(p,"retry_line");
    }
    private static boolean move(ServerPlayer p,BlockPos at,float yaw) {
        var l=p.level(); l.getChunkAt(at);
        var followers=WanderingWitch.travelingWith(p,p.blockPosition());
        for(int dx:new int[]{0,1,-1,2,-2}) {
            var feet=at.offset(dx,0,0);
            var to=Vec3.atBottomCenterOf(feet);
            if(!l.getBlockState(feet.below()).isFaceSturdy(l,feet.below(),net.minecraft.core.Direction.UP)
                    || !l.noCollision(p,p.getBoundingBox().move(to.subtract(p.position())))) continue;
            if(!p.teleportTo(l,to.x,to.y,to.z,Set.of(),yaw,4,true)) return false;
            p.resetFallDistance();
            for(var witch:followers) witch.moveBeside(l,feet,pos->true);
            return true;
        }
        return false;
    }
    private String nextHint() { return "hint."+stage.name().toLowerCase(Locale.ROOT); }
    private boolean reflections() { return stage==Stage.WARD || stage==Stage.UNBIND || stage==Stage.SCRY || stage==Stage.BANISH; }
    private void upgrade(ServerLevel l) {
        room.ifPresent(b->{
            EarthChamber.furnish(l,b);
            EarthChamber.bags(l,b,stage!=Stage.WAKE);
            if(reflections()) EarthChamber.ritual(l,b);
            else if(stage==Stage.RECLAIM) DivinationCastle.set(l,b.offset(EarthChamber.THREAD),WRIST_BINDING.state());
            else if(stage!=Stage.BREATH && stage!=Stage.WAKE) EarthChamber.crack(l,b);
            if(stage==Stage.PLANT || stage==Stage.TEAR || stage==Stage.GROW || stage==Stage.BLOOM)
                DivinationCastle.set(l,b.offset(EarthChamber.LOCKET),OPEN_LOCKET.state());
            if(stage==Stage.BLOOM) {
                DivinationCastle.set(l,b.offset(EarthChamber.BED),WITHERED.state()); EarthChamber.gate(l,b,true);
            }
            EarthChamber.lights(l,b,stage==Stage.BLOOM?46:EarthChamber.spent(elapsed));
            for(var p:l.players()) if(inside(p) && !l.noCollision(p)) move(p,b.offset(EarthChamber.ARRIVAL),180);
        });
        if(room.isEmpty()) stage=Stage.WAKE;
        layout=LAYOUT_VERSION; setDirty();
    }
    private void roomTick(ServerPlayer p,BlockPos b) {
        var l=p.level();
        if(TrialClothing.of(p)!=TrialClothing.MORGUE) Services.PLAYER_DATA.setTrialClothing(p,TrialClothing.MORGUE);
        if(stage==Stage.WAKE && p.tickCount%12==0) EarthChamber.deliver(l,b);
        if(stage==Stage.BLOOM) {
            var hatch=b.offset(EarthChamber.HATCH);
            boolean open=l.getBlockState(hatch)==RETURN_HATCH_OPEN.state();
            var feet=p.blockPosition();
            if(open && feet.getX()==hatch.getX() && feet.getZ()==hatch.getZ()
                    && p.getY()>=hatch.getY()-.125) finish(p,"home");
            else hint(p,open?"climb":nextHint());
            return;
        }
        hint(p,nextHint());
        if(lastTick==l.getGameTime()) return;
        lastTick=l.getGameTime();
        if(stage==Stage.GROW) {
            beat+=4;
            if(beat==32) {
                DivinationCastle.set(l,b.offset(EarthChamber.BED),BLOSSOM.state());
                announce(l,"flower"); dust(l,Vec3.atCenterOf(b.offset(EarthChamber.BED)),0xfad47d,12);
            } else if(beat>=112) {
                DivinationCastle.set(l,b.offset(EarthChamber.BED),WITHERED.state());
                EarthChamber.gate(l,b,true);
                EarthChamber.lights(l,b,46);
                l.playSound(null,b,SoundEvents.DEEPSLATE_BREAK,SoundSource.BLOCKS,1.4F,.5F);
                advance(l,Stage.BLOOM,"bloom");
            } else if(beat>=64 && beat%8==0) {
                var at=b.offset(l.getRandom().nextInt(11)-5,5,l.getRandom().nextInt(9)-5);
                l.sendParticles(ParticleTypes.ELECTRIC_SPARK,at.getX()+.5,at.getY(),at.getZ()+.5,10,.2,.45,.2,.02);
                l.sendParticles(ParticleTypes.ASH,at.getX(),at.getY(),at.getZ(),15,.5,.3,.5,0);
            }
            setDirty(); return;
        }
        if(stage==Stage.BREATH && beat>0) {
            var witness=l.players().stream().filter(w->inside(w) && w.isShiftKeyDown() &&
                    w.blockPosition().closerThan(b.offset(EarthChamber.MEMORY),4)).findFirst();
            if(witness.isPresent()) {
                beat+=4;
                if(beat%16==5) {
                    dust(l,witness.get().getEyePosition(),0x829fdd,5);
                    l.playSound(null,b.offset(EarthChamber.MEMORY),SoundEvents.WARDEN_HEARTBEAT,SoundSource.BLOCKS,.62F,.82F+beat*.004F);
                }
                if(beat>=64) {
                    EarthChamber.crack(l,b); l.playSound(null,b,SoundEvents.DEEPSLATE_BREAK,SoundSource.BLOCKS,.9F,.7F);
                    advance(l,Stage.LOCKET,"tommy");
                    inviteDeparture(l,true);
                }
            } else beat=1;
            setDirty();
        }
        if(stage!=Stage.WAKE) {
            if(reflections() && elapsed%20==0) EarthReflections.update(l,b,l.players().stream().filter(this::inside).toList());
            int previous=EarthChamber.spent(elapsed);
            elapsed+=4;
            if(EarthChamber.spent(elapsed)!=previous) {
                EarthChamber.lights(l,b,EarthChamber.spent(elapsed));
                l.playSound(null,b.above(5),SoundEvents.LEVER_CLICK,SoundSource.BLOCKS,.38F,.65F);
            }
            if(elapsed%EarthChamber.CIRCUIT==0) {
                int row=elapsed/EarthChamber.CIRCUIT;
                l.playSound(null,b.above(8),SoundEvents.BEACON_DEACTIVATE,SoundSource.BLOCKS,.65F,1.45F);
                if(row==5) {
                    announce(l,"blackout"); if(reflections()) stage=Stage.WARD; elapsed=0; bound=Optional.empty();
                    anchor=l.getRandom().nextInt(3); EarthChamber.lights(l,b,0);
                } else announce(l,"lights",EarthChamber.TUBES-EarthChamber.spent(elapsed));
            }
            if(stage==Stage.UNBIND && elapsed%20==0) {
                var trapped=target(l,p);
                trapped.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,26,1,false,false));
                dust(l,trapped.position().add(0,.6,0),0x904472,8);
                if(CrownItem.isWiccan(trapped)) EarthReflections.tug(l,b,trapped);
            }
            if(stage==Stage.BANISH && elapsed%16==0) pulse(l,b);
            setDirty();
        }
        if(stage!=Stage.WARD && reflections() && l.getGameTime()%8==0) {
            var center=Vec3.atBottomCenterOf(b.offset(-3,1,-1));
            for(int n=0;n<12;n++) {
                double angle=Math.PI*n/6;
                dust(l,center.add(1.5*Math.cos(angle),.08,1.5*Math.sin(angle)),0xbc946f,1);
            }
        }
    }
    private ServerPlayer target(ServerLevel l,ServerPlayer fallback) {
        return bound.map(l.getServer().getPlayerList()::getPlayer).filter(this::inside).orElseGet(()->{
            bound=Optional.of(fallback.getUUID()); setDirty(); return fallback;
        });
    }
    static void dust(ServerLevel l,Vec3 at,int color,int count) {
        l.sendParticles(new DustParticleOptions(color,.8F),at.x,at.y,at.z,count,.16,.12,.16,.01);
    }
    private void pulse(ServerLevel l,BlockPos b) {
        dust(l,Vec3.atCenterOf(b.offset(EarthChamber.ANCHORS[anchor])).add(0,.3,0),0xf4cf79,6);
    }
    private void advance(ServerLevel l,Stage next,String message,Object... args) {
        stage=next; announce(l,message,args);
        for(var p:l.players()) if(inside(p)) hints.put(p,l.getGameTime()+220);
        l.playSound(null,room.orElseThrow(),SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,.8F,.65F+.12F*next.ordinal());
        setDirty();
    }
    private void inviteDeparture(ServerLevel l,boolean billy) {
        var coven=l.players().stream().filter(this::inside).toList();
        if(coven.size()<2) return;
        for(var p:coven) if(billy?CrownItem.isWiccan(p):RoadWitch.worn(p)==RoadWitch.JEN)
            tell(p,billy?"billy_exit":"jen_exit");
    }
    private void ward(ServerPlayer p) {
        var l=p.level();
        var who=l.players().stream().filter(other->other!=p && inside(other)).findFirst().orElse(p);
        bound=Optional.of(who.getUUID()); advance(l,Stage.UNBIND,"bound",who.getDisplayName());
    }
    private void cleanse(ServerPlayer p) {
        var who=target(p.level(),p);
        dust(p.level(),who.getEyePosition(),0xa1ebcf,18);
        bound=Optional.empty(); advance(p.level(),Stage.SCRY,"cleansed",who.getDisplayName());
    }
    private void scry(ServerPlayer p) {
        pulse(p.level(),room.orElseThrow());
        advance(p.level(),Stage.BANISH,"vision",Component.translatable("earth.anchor."+anchor));
    }
    static void cast(ServerPlayer p,Spell spell,LivingEntity aimed) {
        if(!visitor(p)) return;
        var t=get(p.level());
        if(!t.inside(p)) return;
        switch(spell) {
            case WARDING_VERSE,BALLAD_WARD -> { if(t.stage==Stage.WARD) t.ward(p); }
            case COUNTERMELODY,MOONWATER,UNBINDING_BATH -> {
                if(t.stage!=Stage.UNBIND) return;
                var who=t.target(p.level(),p);
                if(aimed==who || spell==Spell.UNBINDING_BATH && p.distanceToSqr(who)<=36) t.cleanse(p);
                else tell(p,"aim",who.getDisplayName());
            }
            case HIGH_PRIESTESS -> { if(t.stage==Stage.SCRY || t.stage==Stage.BANISH) t.scry(p); }
            default -> {}
        }
    }
    static boolean useCarrier(ServerPlayer p,BlockPos nose,boolean empty) {
        if(!visitor(p)) return false;
        var t=get(p.level());
        if(!t.inside(p)) return false;
        var off=nose.subtract(t.room.orElseThrow());
        if(off.getY()!=1 || off.getZ()!=-7 || Math.abs(off.getX())!=5 && off.getX()!=0) return false;
        use(p,nose,empty?EMPTY_TRAY:BODY_BAG); return true;
    }
    static void use(ServerPlayer p,BlockPos at,DivinationBlock.Part part) {
        if(!visitor(p)) return;
        var l=p.level(); var t=get(l);
        if(part==ROAD_SHOES) {
            var landing=WitchesRoad.landing(l);
            if(t.returned.contains(p.getUUID()) && DivinationTrial.maidenOpen(l) && landing!=null)
                t.enter(p,landing.offset(0,-18,2));
            else tell(p,"shoes");
            return;
        }
        if(!t.inside(p)) return;
        var b=t.room.orElseThrow(); var off=at.subtract(b);
        if(part==RETURN_HATCH || part==RETURN_HATCH_OPEN) {
            if(t.stage==Stage.BLOOM && off.equals(EarthChamber.HATCH)) {
                if(part==RETURN_HATCH) {
                    DivinationCastle.set(l,at,RETURN_HATCH_OPEN.state());
                    l.playSound(null,at,SoundEvents.IRON_TRAPDOOR_OPEN,SoundSource.BLOCKS,.9F,.78F);
                }
                tell(p,"climb");
            }
            return;
        }
        if(part==EMPTY_TRAY && p.isShiftKeyDown() && off.getY()==1 && off.getZ()==-7 &&
                l.players().stream().anyMatch(other->other!=p && t.inside(other))) {
            boolean afterMemory=t.stage==Stage.LOCKET || t.stage==Stage.TEAR || t.stage==Stage.PLANT || t.stage==Stage.GROW;
            boolean jen=off.getX()==-5 && RoadWitch.worn(p)==RoadWitch.JEN && (t.stage==Stage.BREATH || afterMemory);
            boolean billy=off.getX()==5 && CrownItem.isWiccan(p) && afterMemory;
            if(jen || billy) {
                finish(p,"wish");
                return;
            }
        }
        if(part==BODY_BAG && t.stage==Stage.WAKE) {
            EarthChamber.bags(l,b,true);
            DivinationCastle.set(l,b.offset(EarthChamber.THREAD),WRIST_BINDING.state());
            t.advance(l,Stage.RECLAIM,"unzipped");
        } else if(part==WRIST_BINDING && off.equals(EarthChamber.THREAD) && t.stage==Stage.RECLAIM) {
            dust(l,p.getEyePosition(),0xe5a8d1,18);
            DivinationCastle.set(l,at,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            t.advance(l,Stage.BREATH,"reclaimed");
            t.inviteDeparture(l,false);
        } else if(part==EMPTY_TRAY && t.stage==Stage.BREATH && off.equals(EarthChamber.MEMORY)) {
            l.playSound(null,at,SoundEvents.PLAYER_SPLASH,SoundSource.BLOCKS,.48F,.68F);
            t.beat=1; tell(p,"hold"); t.setDirty();
        } else if(part==CHALK && off.equals(EarthChamber.CHALK_POS) && (t.stage==Stage.WARD || t.stage==Stage.RECLAIM)) {
            EarthChamber.ritual(l,b); t.ward(p);
        }
        else if(part==WASHBOWL && off.equals(EarthChamber.BOWL) && t.stage==Stage.UNBIND) t.cleanse(p);
        else if(part==SCRYING_GLASS && off.equals(EarthChamber.GLASS) && (t.stage==Stage.SCRY || t.stage==Stage.BANISH)) t.scry(p);
        else if(part==SPIRIT_ANCHOR && t.stage==Stage.BANISH && Arrays.asList(EarthChamber.ANCHORS).contains(off)) {
            if(off.equals(EarthChamber.ANCHORS[t.anchor])) {
                EarthReflections.clear(l,b); EarthChamber.crack(l,b); t.advance(l,Stage.LOCKET,"banished");
            } else { t.advance(l,Stage.SCRY,"false_anchor"); dust(l,Vec3.atCenterOf(at),0x77428e,16); }
        } else if(part==SEED_LOCKET && off.equals(EarthChamber.LOCKET) && t.stage==Stage.LOCKET) {
            DivinationCastle.set(l,at,OPEN_LOCKET.state()); t.advance(l,Stage.TEAR,"seed");
        } else if(part==OPEN_LOCKET && off.equals(EarthChamber.LOCKET) && t.stage==Stage.TEAR) {
            var drop=Vec3.atCenterOf(at); l.sendParticles(ParticleTypes.FALLING_WATER,drop.x,drop.y+.4,drop.z,1,0,0,0,0);
            t.advance(l,Stage.PLANT,"tear");
        } else if(part==EARTH_BED && off.equals(EarthChamber.BED) && t.stage==Stage.PLANT) {
            t.beat=0; t.advance(l,Stage.GROW,"planted");
        } else tell(p,t.nextHint());
    }
    private static void finish(ServerPlayer p,String message) {
        var origin=Services.PLAYER_DATA.dreamwalk(p).roadOrigin();
        if(origin.isEmpty() || !WiccanMagic.leaveRoad(p)) return;
        TrialClothing.clear(p);
        tell(p,message);
        var completion=p.level().getServer().getAdvancements().get(Scarlet.id("walked_the_road"));
        if(completion!=null && p.getAdvancements().award(completion,"returned")) {
            var compass=ScarletItems.DANDELION_COMPASS.get().getDefaultInstance();
            compass.set(DataComponents.LORE,new ItemLore(List.of(Component.translatable("earth.compass.lore"))));
            compass.set(DataComponents.LODESTONE_TRACKER,new LodestoneTracker(origin,false));
            p.getInventory().placeItemBackInInventory(compass,Prediction.SERVER_ONLY);
            tell(p,"reward");
        }
    }
    public static boolean reflect(ServerLevel l,Mannequin mirror,DamageSource source,float amount) {
        if(!mirror.entityTags().contains(EarthReflections.TAG)) return false;
        if(source.getEntity() instanceof LivingEntity attacker && !(attacker instanceof Mannequin) && amount>0) {
            attacker.hurtServer(l,l.damageSources().magic(),Math.clamp(amount,1F,8F));
            dust(l,attacker.getEyePosition(),0x9766dd,12);
            if(attacker instanceof ServerPlayer p) tell(p,"rebound");
        }
        return true;
    }
    static void resetRun(ServerLevel l) {
        var t=get(l);
        t.room.ifPresent(b->{
            EarthReflections.clear(l,b); EarthChamber.furnish(l,b);
        });
        t.stage=Stage.WAKE; t.anchor=l.getRandom().nextInt(3); t.elapsed=t.beat=0; t.layout=LAYOUT_VERSION; t.bound=Optional.empty();
        t.returned.clear(); t.steps.clear(); t.hints.clear(); t.shoesPlaced=false; t.setDirty();
    }
}
