package com.yashjit.scarlet.magic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.platform.Services;
import com.yashjit.scarlet.registry.ScarletBlocks;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.*;
import net.minecraft.world.phys.*;
import static com.yashjit.scarlet.magic.SpiritCabin.*;
import static com.yashjit.scarlet.magic.SpiritProp.Part.*;

final class SpiritTrial extends SavedData {
    enum Step { ARRIVED, READY, FIRST_READING, FALSE_CONTACT, SECOND_CONTACT,
        SECOND_READING, ASK_INTENT, INTENT_READING, ASK_SUBJECT, SUBJECT_READING, POSSESSION,
        EVANORA_REVEALED, DRAIN, LAST_READING, NAME, FAREWELL, OPEN, COMPLETE }
    private Optional<BlockPos> site,formerSite;
    private Step step;
    private long deadline,beat;
    private int letter;
    private final Set<UUID> hands=new LinkedHashSet<>();
    private long nextSearch,lastTick=-1;
    private static final Codec<SpiritTrial> CODEC=RecordCodecBuilder.create(i->i.group(
            BlockPos.CODEC.optionalFieldOf("site").forGetter((SpiritTrial t)->t.site),
            Codec.STRING.fieldOf("step").xmap(name->switch(name) {
                case "CAMP","WATER_DRAWN","PURSUIT" -> Step.ARRIVED;
                default -> Step.valueOf(name);
            },Step::name).forGetter(t->t.step),
            Codec.LONG.fieldOf("deadline").forGetter(t->t.deadline),Codec.LONG.fieldOf("beat").forGetter(t->t.beat),
            Codec.INT.fieldOf("letter").forGetter(t->t.letter),UUIDUtil.CODEC.optionalFieldOf("reader").forGetter(t->t.hands.stream().findFirst()),
            BlockPos.CODEC.optionalFieldOf("former_site").forGetter(t->t.formerSite),
            UUIDUtil.CODEC.listOf().optionalFieldOf("hands",List.of()).forGetter(t->List.copyOf(t.hands))
    ).apply(i,SpiritTrial::new));
    private static final SavedDataType<SpiritTrial> TYPE=new SavedDataType<>(Scarlet.id("road_spirit_trial"),
            ()->new SpiritTrial(Optional.empty(),Step.ARRIVED,0,0,0,Optional.empty(),Optional.empty(),List.of()),CODEC,DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    private SpiritTrial(Optional<BlockPos> site,Step step,long deadline,long beat,int letter,Optional<UUID> reader,Optional<BlockPos> formerSite,List<UUID> hands) {
        this.formerSite=formerSite;
        this.site=site; this.step=step; this.deadline=deadline; this.beat=beat; this.letter=letter;
        if (!word().isEmpty()) {
            reader.ifPresent(this.hands::add);
            this.hands.addAll(hands);
        }
    }
    private static SpiritTrial get(ServerLevel l) { return l.getDataStorage().computeIfAbsent(TYPE); }
    static Optional<BlockPos> site(ServerLevel l) { return get(l).site; }
    static boolean protects(ServerLevel l,BlockPos p) {
        return site(l).filter(b -> AABB.encapsulatingFullBlocks(b.offset(-49,-1,-7),b.offset(-29,10,7))
                .contains(Vec3.atCenterOf(p))).isPresent();
    }
    static void restart(ServerLevel l) {
        var t=get(l);
        t.site.ifPresent(b->{ SpiritCabin.restore(l,b); t.reset(l,b); t.passageChecked=false; });
    }
    private static boolean visitor(ServerPlayer p) { return Services.PLAYER_DATA.dreamwalk(p).roadOrigin().isPresent(); }
    static boolean contains(ServerPlayer p) { return get(p.level()).site.map(b->inBranch(p,b)).orElse(false); }
    private static boolean inBranch(ServerPlayer p,BlockPos b) {
        return AABB.encapsulatingFullBlocks(b.offset(-50,-1,-10),b.offset(0,14,10)).contains(p.position());
    }
    private static void say(ServerPlayer p,String key,Object... args) { p.sendSystemMessage(Component.translatable("spirit."+key,args)); }
    private void announce(ServerLevel l,String key,Object... args) {
        for (var p:l.players()) if (visitor(p) && inBranch(p,site.orElseThrow())) say(p,key,args);
    }
    private void stage(Step next) { step=next; setDirty(); }
    private boolean timed() { return step.ordinal()>=Step.READY.ordinal() && step.ordinal()<=Step.FAREWELL.ordinal(); }
    private String word() {
        return switch(step) { case FIRST_READING->"MRS HART"; case SECOND_READING->"DEATH";
            case INTENT_READING->"PUNISH"; case SUBJECT_READING->"AGATHA";
            case LAST_READING->"NICHOLAS SCRATCH"; default->""; };
    }
    private boolean passageChecked;
    private final TrialDoors doors=new TrialDoors();
    static boolean prepareFromPiano(ServerLevel level,BlockPos heart,int end,BlockPos studio) {
        var t=get(level);
        if(!t.ensureCabin(level,heart,end,studio)) return false;
        t.prepareCabin(level,studio);
        return true;
    }
    private void prepareCabin(ServerLevel level,BlockPos studio) {
        if(!passageChecked) {
            var base=site.orElseThrow();
            var shaft=studio.offset(9,0,3);
            if(!level.getBlockState(shaft.below(7)).is(Blocks.POLISHED_DEEPSLATE))
                RoadStretch.CABIN.connect(level,shaft,base);
            for(var off:new BlockPos[]{GIRL,MOTHER,PROTECTOR,BOY,at(38,1,3),at(41,1,-4),at(36,1,-2)}) {
                var state=level.getBlockState(base.offset(off));
                if(state.is(ScarletBlocks.SPIRIT_PROP.get()) && switch(state.getValue(SpiritProp.PART)) {
                    case AGATHA,AGATHA_DRAIN,POSSESSED,EVANORA,ALICE,ALICE_CAST,ALICE_FALLEN,TEEN,JEN,RIO,LILIA -> true;
                    default -> false;
                }) clear(level,base,off);
            }
            loftPassage(level,base);
            loftHatch(level,base,step==Step.OPEN || step==Step.COMPLETE);
            if(step==Step.COMPLETE || step==Step.OPEN && beat==0) lowerStairs(level,base,20);
            passageChecked=true;
        }
    }
    private boolean ensureCabin(ServerLevel level,BlockPos heart,int end,BlockPos studio) {
        if(site.isPresent() && site.get().getZ()>studio.getZ()) return true;
        if(level.getGameTime()<nextSearch) return false;
        nextSearch=level.getGameTime()+100;
        var base=SpiritCabin.build(level,studio.south(12));
        if(base==null) return false;
        formerSite=site;
        if(formerSite.isPresent()) {
            var old=formerSite.get();
            RoadStretch.closeOldBranch(level,heart,end,old,-1);
            for(var off:new BlockPos[]{TABLE,FLOOR,GIRL,MOTHER,PROTECTOR,at(41,1,-1),at(42,1,2),at(44,1,1)}) {
                var state=level.getBlockState(old.offset(off));
                if(state.isAir() || state.is(ScarletBlocks.SPIRIT_PROP.get()) || state.is(ScarletBlocks.SPIRIT_BOARD.get()))
                    level.setBlock(base.offset(off),state,FLAGS);
            }
            for(var off:new BlockPos[]{POOL,REST,BROOM,BOY}) {
                var state=level.getBlockState(old.offset(off));
                if(state.is(ScarletBlocks.SPIRIT_PROP.get())) clear(level,old,off);
            }
            boolean open=step==Step.OPEN || step==Step.COMPLETE;
            lights(level,base,step.ordinal()<Step.POSSESSION.ordinal() || open);
            exit(level,base,open);
            if(open) { lowerStairs(level,base,20); beat=0; }
        }
        site=Optional.of(base); setDirty();
        return true;
    }
    static void tick(ServerPlayer p) {
        var l=p.level(); var t=get(l); long now=l.getGameTime();
        if(t.site.isEmpty()) return;
        var b=t.site.get();
        if(!t.passageChecked && inBranch(p,b)) {
            // Players can reload directly inside a cabin from an older save.
            var studio=ProtectionTrial.site(l);
            if(studio.isPresent()) t.prepareCabin(l,studio.get());
        }
        if(t.formerSite.isPresent() && inBranch(p,t.formerSite.get())) {
            var delta=b.subtract(t.formerSite.get());
            p.stopRiding();
            p.teleportTo(l,p.getX()+delta.getX(),p.getY()+delta.getY(),p.getZ()+delta.getZ(),Set.of(),p.getYRot(),p.getXRot(),false);
        }
        var local=p.blockPosition().subtract(b);
        t.doors.check(p,local.getX()<=-34 && local.getX()>=-46 && Math.abs(local.getZ())<=5 &&
                local.getY()>=1 && local.getY()<=6,b.offset(at(33,1,0)),1);
        if(!inBranch(p,b)) return;
        if (t.step==Step.OPEN || t.step==Step.COMPLETE) {
            DivinationTrial.prepare(l,b);
            if (t.step==Step.OPEN && t.beat!=0) {
                long elapsed=now-t.beat;
                lowerStairs(l,b,elapsed);
                if(elapsed>=20) { t.beat=0; t.setDirty(); }
            }
            if(t.step==Step.OPEN && t.beat==0 && local.getX()<=-48 && local.getX()>=-50 &&
                    local.getY()>=0 && local.getY()<=3 && local.getZ()>=5) {
                t.stage(Step.COMPLETE); say(p,"escaped");
            }
            return;
        }
        if (t.timed() && now>=t.deadline) { t.reset(l,b); return; }
        if (t.timed() && p.tickCount%20==0) {
            long sec=(t.deadline-now+19)/20;
            p.sendOverlayMessage(Component.translatable("spirit.watch",sec/60,String.format(Locale.ROOT,"%02d",sec%60)));
        }
        if(t.lastTick==now) return;
        t.lastTick=now;
        if (!t.word().isEmpty()) t.read(l,b,now);
    }
    private void read(ServerLevel l,BlockPos b,long now) {
        boolean last=step==Step.LAST_READING;
        var pos=b.offset(last?FLOOR:TABLE);
        if (hands.removeIf(id->{
            var player=l.getPlayerByUUID(id);
            return player==null || !player.isAlive() || player.isSpectator() || !visitor((ServerPlayer)player)
                    || player.position().distanceToSqr(Vec3.atCenterOf(pos))>9;
        })) setDirty();
        if(hands.isEmpty()) {
            pointer(l,pos,0);
            stage(switch(step) {
                case FIRST_READING -> Step.READY;
                case INTENT_READING -> Step.ASK_INTENT;
                case SUBJECT_READING -> Step.ASK_SUBJECT;
                case LAST_READING -> Step.DRAIN;
                default -> Step.SECOND_CONTACT;
            });
            l.sendParticles(ParticleTypes.SOUL, pos.getX()+.5,pos.getY()+.2,pos.getZ()+.5,6,.18,.23,.18,.025);
            deadline-=160; announce(l,"lost"); return;
        }
        if(now<beat) return;
        String text=word();
        if (letter<0 || letter>=text.length()) letter=0;
        char ch=text.charAt(letter++);
        if(ch!=' ') pointer(l,pos,ch-'A'+1);
        String spelled=text.substring(0,letter);
        for(var p:l.players()) if(visitor(p)&&inBranch(p,b)) p.sendOverlayMessage(Component.literal(spelled));
        l.playSound(null,pos,SoundEvents.WOODEN_BUTTON_CLICK_ON,SoundSource.BLOCKS,.55F,ch==' '?.6F:1.25F);
        beat=now+(ch==' '?13:6);
        if(letter==text.length()) {
            announce(l,"spelled",text); hands.clear();
            if(step==Step.FIRST_READING) { stage(Step.FALSE_CONTACT); announce(l,"hart"); }
            else if(step==Step.SECOND_READING) { stage(Step.ASK_INTENT); announce(l,"ask_intent"); }
            else if(step==Step.INTENT_READING) { stage(Step.ASK_SUBJECT); announce(l,"ask_subject"); }
            else if(step==Step.SUBJECT_READING) {
                stage(Step.POSSESSION); lights(l,b,false);
                clear(l,b,TABLE);
                pointer(l,b.offset(FLOOR),0);
                for(var off:new BlockPos[]{at(41,1,-1),at(42,1,2),at(44,1,1)}) set(l,b,off,PAPERS,Direction.EAST);
                l.playSound(null,b.offset(GIRL),SoundEvents.AMBIENT_CAVE.value(),SoundSource.BLOCKS,1,.7F);
                announce(l,"possessed");
            } else { stage(Step.NAME); announce(l,"name"); }
        }
        setDirty();
    }
    private static void pointer(ServerLevel l,BlockPos p,int letter) {
        l.setBlock(p,ScarletBlocks.SPIRIT_BOARD.get().defaultBlockState().setValue(SpiritBoard.POINTER,letter),FLAGS);
    }
    private void begin(ServerPlayer p,Step next) {
        hands.clear(); hands.add(p.getUUID());
        beat=p.level().getGameTime()+6; letter=0;
        stage(next); announce(p.level(),"touch");
    }
    static void board(ServerPlayer p,BlockPos pos,boolean farewell) {
        var t=get(p.level());
        if(!p.isAlive() || p.isSpectator() || !visitor(p)||t.site.isEmpty()) return;
        var b=t.site.get(); var l=p.level();
        if(t.timed() && l.getGameTime()>=t.deadline) { t.reset(l,b); return; }
        if(!t.word().isEmpty() && pos.equals(b.offset(t.step==Step.LAST_READING?FLOOR:TABLE))) {
            if (t.hands.add(p.getUUID())) t.setDirty();
            say(p,"touch"); return;
        }
        if(pos.equals(b.offset(TABLE))) {
            if(t.step==Step.READY) t.begin(p,Step.FIRST_READING);
            else if(t.step==Step.SECOND_CONTACT) t.begin(p,Step.SECOND_READING);
            else if(t.step==Step.ASK_INTENT) t.begin(p,Step.INTENT_READING);
            else if(t.step==Step.ASK_SUBJECT) t.begin(p,Step.SUBJECT_READING);
            else if(t.step==Step.FALSE_CONTACT) { t.stage(Step.SECOND_CONTACT); t.announce(l,"false"); }
            else if(!t.timed()) say(p,"box_hint");
        } else if(pos.equals(b.offset(FLOOR))) {
            if(t.step==Step.DRAIN) t.begin(p,Step.LAST_READING);
            else if(t.step==Step.FAREWELL && p.isShiftKeyDown() && farewell) {
                pointer(l,pos,27); lights(l,b,true); exit(l,b,true);
                t.beat=l.getGameTime(); t.stage(Step.OPEN); t.announce(l,"goodbye");
                l.playSound(null,pos,SoundEvents.NOTE_BLOCK_BELL.value(),SoundSource.BLOCKS,1,1.45F);
            } else if(t.step==Step.FAREWELL) say(p,"close");
            else if(t.step==Step.NAME) {
                for(var member:l.players()) if(visitor(member) && inBranch(member,b)) say(member,"calls_name",p.getDisplayName());
                t.stage(Step.FAREWELL); t.announce(l,"child"); t.announce(l,"close");
            }
            else if(t.step==Step.POSSESSION) { t.stage(Step.EVANORA_REVEALED); t.announce(l,"mother"); }
            else if(t.step==Step.EVANORA_REVEALED) { t.stage(Step.DRAIN); t.announce(l,"drain"); }
        }
    }
    static void use(ServerPlayer p,BlockPos pos,SpiritProp.Part part) {
        var l=p.level(); var t=get(l);
        if(!p.isAlive() || p.isSpectator() || !visitor(p)||t.site.isEmpty()) return;
        var b=t.site.get(); var local=pos.subtract(b);
        if(t.timed() && l.getGameTime()>=t.deadline) { t.reset(l,b); return; }
        if(part==RETURN_LANTERN && t.step==Step.COMPLETE && local.equals(at(49,2,-6))) {
            var landing=WitchesRoad.landing(l);
            if(landing!=null) {
                var feet=Vec3.atBottomCenterOf(landing.north());
                p.teleportTo(l,feet.x,feet.y,feet.z,Set.of(),90,0,false);
            }
        } else if(local.equals(GAME)) {
            if(t.step==Step.COMPLETE && p.isShiftKeyDown()) t.reset(l,b);
            if(t.step==Step.ARRIVED) {
                t.deadline=l.getGameTime()+20*180; t.stage(Step.READY);
                l.playSound(null,pos,SoundEvents.NOTE_BLOCK_PLING.value(),SoundSource.BLOCKS,.8F,1.8F);
                t.announce(l,"rules");
            } else say(p,t.timed()?"rules":t.step==Step.COMPLETE?"replay":"box_hint");
        }
    }
    private void reset(ServerLevel l,BlockPos b) {
        letter=0; deadline=0; beat=0;
        clear(l,b,FLOOR); clear(l,b,MOTHER);
        for(var off:new BlockPos[]{at(41,1,-1),at(42,1,2),at(44,1,1)}) clear(l,b,off);
        hands.clear();
        pointer(l,b.offset(TABLE),0); lights(l,b,true); exit(l,b,false);
        stage(Step.ARRIVED); announce(l,"reset");
    }
}
