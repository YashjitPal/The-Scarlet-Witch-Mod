package com.yashjit.scarlet.entity;

import com.yashjit.scarlet.magic.AgathaMagic;
import com.yashjit.scarlet.magic.Spell;
import com.yashjit.scarlet.magic.RoadWitch;
import com.yashjit.scarlet.magic.RoadMagic;
import com.yashjit.scarlet.magic.TrialClothing;
import com.yashjit.scarlet.network.WitchEffect;
import com.yashjit.scarlet.platform.Services;
import com.yashjit.scarlet.registry.ScarletDamageTypes;
import java.util.Comparator;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.*;

public final class WanderingWitch extends PathfinderMob {
    enum Order {
        FOLLOW, GUARD, HOME;
        String key() { return name().toLowerCase(Locale.ROOT); }
    }
    public enum Specialty {
        PROTECTION(Items.COPPER_INGOT), NATURE(Items.FLOWERING_AZALEA), POTIONS(Items.HONEY_BOTTLE), DIVINATION(Items.PAPER), GREEN(Items.WITHER_ROSE);
        final Item offering;
        Specialty(Item offering) { this.offering = offering; }
        Component label() { return Component.translatable("coven.scarlet." + name().toLowerCase(Locale.ROOT)); }
    }
    private static final EntityDataAccessor<Boolean> RECRUITED = SynchedEntityData.defineId(WanderingWitch.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> ROAD = SynchedEntityData.defineId(WanderingWitch.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> TRIAL_LOOK = SynchedEntityData.defineId(WanderingWitch.class, EntityDataSerializers.INT);
    private static final TrialClothing[] TRIAL_LOOKS=TrialClothing.values();
    public TrialClothing trialClothing() { return TRIAL_LOOKS[entityData.get(TRIAL_LOOK)]; }
    public void setTrialClothing(TrialClothing look) { entityData.set(TRIAL_LOOK,look.ordinal()); }
    public boolean following(UUID owner) { return owner.equals(patron) && order==Order.FOLLOW; }
    public static java.util.List<WanderingWitch> travelingWith(ServerPlayer p,BlockPos entrance) {
        return p.level().getEntitiesOfClass(WanderingWitch.class,new AABB(entrance).inflate(36),
                witch -> witch.isAlive() && witch.following(p.getUUID()));
    }
    private static final EntityDataAccessor<String> RIO_FORM = SynchedEntityData.defineId(WanderingWitch.class, EntityDataSerializers.STRING);
    public com.yashjit.scarlet.player.RioForm rioForm() { return com.yashjit.scarlet.player.RioForm.named(entityData.get(RIO_FORM)); }
    public RoadWitch identity() { return RoadWitch.byId(entityData.get(ROAD)); }
    public void identify(RoadWitch identity) { entityData.set(ROAD,identity==null ? "" : identity.id); }
    private UUID patron;
    private Order order = Order.FOLLOW;
    private BlockPos post;
    private int specialtyCooldown;
    private static final EntityDataAccessor<Integer> TIER = SynchedEntityData.defineId(WanderingWitch.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GOLD = SynchedEntityData.defineId(WanderingWitch.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CASTING = SynchedEntityData.defineId(WanderingWitch.class, EntityDataSerializers.BOOLEAN);
    private UUID coven;
    private long departure;
    private int cooldown, windup, pattern, art;
    private Vec3 mark;
    public WanderingWitch(EntityType<? extends WanderingWitch> type, Level level) { super(type, level); }
    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 28).add(Attributes.TEMPT_RANGE);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(TIER,1); data.define(GOLD,false); data.define(CASTING,false);
        data.define(RECRUITED,false);
        data.define(ROAD,"");
        data.define(TRIAL_LOOK,0);
        data.define(RIO_FORM,"green");
    }
    public int tier() { return entityData.get(TIER); }
    public boolean gold() { return entityData.get(GOLD); }
    public boolean casting() { return entityData.get(CASTING); }
    public Spell technique() { return tier()==3 ? Spell.RUNE_TRAP : tier()==2 ? Spell.ARC_BEAM : Spell.STARFIRE; }
    @Override protected void dropCustomDeathLoot(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, boolean playerKill) {
        super.dropCustomDeathLoot(level,source,playerKill);
        if (!playerKill || random.nextInt(3)!=0) return;
        var book = switch (tier()) {
            case 3 -> com.yashjit.scarlet.registry.ScarletItems.RUNE_GRIMOIRE;
            case 2 -> com.yashjit.scarlet.registry.ScarletItems.BEAM_GRIMOIRE;
            default -> com.yashjit.scarlet.registry.ScarletItems.ORB_GRIMOIRE;
        };
        spawnAtLocation(level,book.get());
    }
    public void join(UUID group, int tier, boolean gold, long until) {
        coven = group;
        entityData.set(TIER, Math.clamp(tier,1,3));
        entityData.set(GOLD,gold);
        departure = until;
    }
    public UUID patron() { return patron; }
    public boolean recruited() { return entityData.get(RECRUITED); }
    public Specialty specialty() {
        return switch(identity()) {
            case ALICE -> Specialty.PROTECTION;
            case JEN -> Specialty.POTIONS;
            case LILIA -> Specialty.DIVINATION;
            case RIO -> Specialty.GREEN;
            case null -> (getUUID().getLeastSignificantBits() & 1)==0 ? Specialty.PROTECTION : Specialty.NATURE;
        };
    }
    public boolean companion(Entity entity) {
        if (patron != null) return CovenRitual.allied(this, entity);
        return entity instanceof WanderingWitch w && coven!=null && coven.equals(w.coven);
    }
    @Override protected boolean considersEntityAsAlly(Entity other) { return companion(other) || super.considersEntityAsAlly(other); }
    @Override public boolean canAttack(LivingEntity target) { return !companion(target) && super.canAttack(target); }
    @Override public void setTarget(LivingEntity target) {
        if (target == null || identity() != RoadWitch.RIO || target == getLastHurtByMob()) super.setTarget(target);
    }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (identity() != RoadWitch.RIO || source.is(DamageTypes.GENERIC_KILL)) return super.hurtServer(level, source, amount);
        if (amount > 0 && source.getEntity() instanceof LivingEntity attacker && attacker != this && canAttack(attacker)) {
            setLastHurtByMob(attacker);
            setTarget(attacker);
        }
        return false;
    }
    @Override protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || (!recruited() && !stack.is(Items.AMETHYST_SHARD)
                && !stack.is(specialty().offering)))
            return super.mobInteract(player,hand);
        if (player instanceof ServerPlayer p) {
            if (!recruited()) CovenRitual.recruit(p,this,stack);
            else if (player.isShiftKeyDown()) CovenRitual.orders(p,this);
            else CovenRitual.tell(p,"inspect",getName(),specialty().label(),Component.translatable("coven.scarlet."+order.key()));
        }
        return InteractionResult.SUCCESS;
    }
    void recruit(ServerPlayer owner, boolean follow, BlockPos center) {
        patron = owner.getUUID();
        coven = null;
        departure = 0;
        entityData.set(RECRUITED,true);
        order = follow ? Order.FOLLOW : Order.GUARD;
        post = center;
        setPersistenceRequired();
        if (!hasCustomName()) setCustomName(ritualName());
        setTarget(null);
        getNavigation().stop();
        fx(WitchEffect.Kind.COVEN_OATH,Vec3.atBottomCenterOf(center),36);
        playSound(SoundEvents.AMETHYST_BLOCK_CHIME,1,0.85F);
    }
    Component ritualName() {
        if (identity()!=null && !hasCustomName()) return identity().nameLabel();
        if (hasCustomName()) return getName();
        String[] names = {"Mara","Fern","Iris","Hazel","Rowan","Briar","Wren","Sage"};
        return Component.literal(names[Math.floorMod(getUUID().hashCode(),names.length)]);
    }
    int order(ServerPlayer p, Order next) {
        var data = CovenData.get(p.level());
        if (next == Order.FOLLOW && !data.follow(getUUID(),patron)) return CovenRitual.tell(p,"full");
        if (next == Order.HOME) {
            var home = data.homes.get(patron);
            if (home == null || home.circle().dimension()!=p.level().dimension()) return CovenRitual.tell(p,"home_dimension");
            var center = home.circle().pos();
            p.level().getChunkAt(center);
            if (!moveBeside(p.level(),center)) return CovenRitual.tell(p,"unsafe");
        }
        if (next != Order.FOLLOW) data.stopFollowing(getUUID());
        order = next;
        post = blockPosition();
        setTarget(null);
        getNavigation().stop();
        CovenRitual.tell(p,"ordered",getName(),Component.translatable("coven.scarlet."+order.key()));
        return 1;
    }
    private boolean moveBeside(ServerLevel level, BlockPos pos) {
        return moveBeside(level,pos,at -> true);
    }
    public boolean moveBeside(ServerLevel level, BlockPos pos, java.util.function.Predicate<BlockPos> allowed) {
        for (int dy : new int[]{0,1,-1,2,-2}) for (int x=-2;x<=2;x++) for (int z=-2;z<=2;z++) {
            if (x==0 && z==0) continue;
            var at=pos.offset(x,dy,z);
            if (!allowed.test(at)) continue;
            var to=Vec3.atBottomCenterOf(at);
            if (!level.hasChunkAt(at) || !level.isInWorldBounds(at) || !level.getWorldBorder().isWithinBounds(at)
                    || !level.getBlockState(at.below()).isFaceSturdy(level,at.below(),Direction.UP)
                    || !level.getFluidState(at).isEmpty() || !level.getFluidState(at.above()).isEmpty()
                    || net.minecraft.world.level.pathfinder.WalkNodeEvaluator.getPathTypeStatic(this,at) != net.minecraft.world.level.pathfinder.PathType.WALKABLE
                    || !level.noCollision(this,getBoundingBox().move(to.subtract(position())))) continue;
            if (level()!=level) {
                var moved=teleport(new net.minecraft.world.level.portal.TeleportTransition(level,to,Vec3.ZERO,
                        getYRot(),getXRot(),net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING));
                if (moved==null) continue;
                moved.resetFallDistance();
                return true;
            }
            teleportTo(to.x,to.y,to.z);
            resetFallDistance();
            getNavigation().stop();
            return true;
        }
        return false;
    }
    @Override protected Component getTypeName() { return identity()!=null ? identity().nameLabel() : Component.translatable("entity.scarlet.wandering_witch." + tier()); }
    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        if (trialClothing()!=TrialClothing.NONE) out.store("TrialClothes",TrialClothing.CODEC,trialClothing());
        if (identity()!=null) out.putString("RoadWitch",identity().id);
        if (identity()==RoadWitch.RIO) out.putString("RioForm",rioForm().id);
        if (coven!=null) out.store("Coven", UUIDUtil.CODEC, coven);
        if (patron!=null) {
            out.store("CovenPatron",UUIDUtil.CODEC,patron);
            out.putString("CovenOrder",order.key());
            if (post!=null) out.store("CovenPost",BlockPos.CODEC,post);
            out.putInt("SpecialtyCooldown",specialtyCooldown);
        }
        out.putInt("Tier",tier()); out.putBoolean("Gold",gold()); out.putLong("Departure",departure);
    }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        setTrialClothing(in.read("TrialClothes",TrialClothing.CODEC).orElse(TrialClothing.NONE));
        identify(RoadWitch.byId(in.getStringOr("RoadWitch","")));
        entityData.set(RIO_FORM,com.yashjit.scarlet.player.RioForm.named(in.getStringOr("RioForm","green")).id);
        join(in.read("Coven",UUIDUtil.CODEC).orElse(null), in.getIntOr("Tier",1), in.getBooleanOr("Gold",false), in.getLongOr("Departure",0));
        patron=in.read("CovenPatron",UUIDUtil.CODEC).orElse(null);
        entityData.set(RECRUITED,patron!=null);
        order=switch(in.getStringOr("CovenOrder","follow")) { case "guard" -> Order.GUARD; case "home" -> Order.HOME; default -> Order.FOLLOW; };
        post=in.read("CovenPost",BlockPos.CODEC).orElse(blockPosition());
        specialtyCooldown=in.getIntOr("SpecialtyCooldown",0);
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(3,new TemptGoal(this,1.0,s -> s.is(Items.AMETHYST_SHARD),false) {
            @Override public boolean canUse() { return patron==null && getTarget()==null && super.canUse(); }
            @Override public boolean canContinueToUse() { return patron==null && getTarget()==null && super.canContinueToUse(); }
        });
        goalSelector.addGoal(5,new WaterAvoidingRandomStrollGoal(this,0.8) {
            @Override public boolean canUse() { return patron==null && super.canUse(); }
            @Override public boolean canContinueToUse() { return patron==null && super.canContinueToUse(); }
        });
        goalSelector.addGoal(6,new LookAtPlayerGoal(this,Player.class,8));
        goalSelector.addGoal(7,new RandomLookAroundGoal(this));
        targetSelector.addGoal(1,new HurtByTargetGoal(this,WanderingWitch.class) {
            @Override protected void alertOther(Mob other, LivingEntity enemy) {
                if (companion(other)) super.alertOther(other, enemy);
            }
        }.setAlertOthers());
    }
    @Override public boolean removeWhenFarAway(double distance) { return patron == null && departure == 0; }
    @Override public void onRemoval(RemovalReason reason) {
        if (patron!=null && reason.shouldDestroy() && level() instanceof ServerLevel level)
            CovenData.get(level).stopFollowing(getUUID());
        super.onRemoval(reason);
    }
    private void tendCoven(ServerLevel level) {
        if (specialtyCooldown>0) specialtyCooldown--;
        if ((tickCount+getId())%10!=0) return;
        var owner=level.getPlayerByUUID(patron);
        var center=order==Order.FOLLOW ? (owner!=null && owner.isAlive() ? owner.blockPosition() : null) : post;
        if (center==null) { setTarget(null); getNavigation().stop(); return; }
        double distance=blockPosition().distSqr(center);
        if (distance>256 && order==Order.FOLLOW && moveBeside(level,center)) distance=blockPosition().distSqr(center);
        if (distance>(order==Order.FOLLOW ? 100 : 16)) {
            setTarget(null);
            getNavigation().moveTo(center.getX()+0.5,center.getY(),center.getZ()+0.5,1.15);
            return;
        }
        if (getTarget()!=null && (!getTarget().blockPosition().closerThan(center,18) || !canAttack(getTarget()))) setTarget(null);
        if (getTarget()==null && identity()!=RoadWitch.RIO) {
            if (identity()==RoadWitch.JEN && specialtyCooldown==0 && !AgathaMagic.silenced(this)
                    && ((AgathaMagic.InnateMagic)(Object)this).scarlet$remainingMagic()!=0) {
                var patient=level.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(7),e -> companion(e)
                        && e.isAlive() && e.getHealth()+3<e.getMaxHealth() && hasLineOfSight(e)).stream()
                        .min(Comparator.comparingDouble(e -> e.getHealth()/e.getMaxHealth()));
                if (patient.isPresent()) {
                    RoadMagic.cast(level,this,Spell.HEALING_DRAUGHT,patient.get());
                    specialtyCooldown=120;
                }
            }
            LivingEntity enemy=null;
            if (owner!=null && owner.tickCount-owner.getLastHurtByMobTimestamp()<100) {
                var attacker=owner.getLastHurtByMob();
                if (attacker!=null && attacker.isAlive() && !(attacker instanceof Player) && canAttack(attacker)
                        && distanceToSqr(attacker)<256) enemy=attacker;
            }
            if (enemy==null) enemy=level.getEntitiesOfClass(Mob.class,getBoundingBox().inflate(14),
                    m -> m instanceof Enemy && m.isAlive() && canAttack(m) && hasLineOfSight(m))
                    .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
            setTarget(enemy);
        }
        if (getTarget()==null && distance>(order==Order.FOLLOW ? 9 : 1))
            getNavigation().moveTo(center.getX()+0.5,center.getY(),center.getZ()+0.5,1.0);
    }
    public boolean shieldReady() {
        return recruited() && specialty()==Specialty.PROTECTION && isAlive() && specialtyCooldown==0 && !AgathaMagic.silenced(this)
                && ((AgathaMagic.InnateMagic)(Object)this).scarlet$remainingMagic()!=0;
    }
    public void shield(Vec3 at, LivingEntity protectedMember) {
        specialtyCooldown=100-10*tier();
        fx(WitchEffect.Kind.COVEN_SHIELD,protectedMember,at,16);
        playSound(SoundEvents.AMETHYST_BLOCK_HIT,0.85F,1.3F);
    }
    @Override protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (trialClothing()!=TrialClothing.NONE && tickCount%10==0)
            com.yashjit.scarlet.magic.WaterTrial.checkWitchClothing(level,this);
        if (patron!=null) tendCoven(level);
        if (departure>0 && level.getGameTime()>=departure && !hasCustomName() && getTarget()==null) { discard(); return; }
        var target = getTarget();
        if (target==null || !target.isAlive() || !canAttack(target) || AgathaMagic.silenced(this)
                || identity() != RoadWitch.RIO && ((AgathaMagic.InnateMagic)(Object)this).scarlet$remainingMagic()==0) {
            windup=0; entityData.set(CASTING,false);
            if (target==null && coven!=null && (tickCount+getId())%40==0) {
                var leader=level.getEntitiesOfClass(WanderingWitch.class,getBoundingBox().inflate(32),this::companion)
                        .stream().min(Comparator.comparing(WanderingWitch::getUUID)).orElse(this);
                if (distanceToSqr(leader)>36) getNavigation().moveTo(leader,1.0);
            }
            return;
        }
        getLookControl().setLookAt(target,35,30);
        if (distanceToSqr(target)>18*18 || !hasLineOfSight(target)) {
            entityData.set(CASTING,false); windup=0;
            if (tickCount%10==0) getNavigation().moveTo(target,1);
            return;
        }
        getNavigation().stop();
        if (patron!=null && specialty()==Specialty.NATURE && specialtyCooldown==0 && target.onGround() && windup==0
                && AgathaMagic.intercept(level,this,getEyePosition(),target.position())==null) {
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,35+5*tier(),8),this);
            fx(WitchEffect.Kind.COVEN_ROOTS,target,target.position(),35+5*tier());
            playSound(SoundEvents.ROOTED_DIRT_PLACE,0.9F,0.8F);
            specialtyCooldown=130;
        }
        if (windup>0) {
            if (--windup==0) { release(level,target); entityData.set(CASTING,false); cooldown=45+random.nextInt(30); }
        } else if (--cooldown<=0) {
            if (identity()!=null) {
                windup=12;
                entityData.set(CASTING,true);
                return;
            }
            art = (tier()-1 + pattern++) % tier();
            windup = 14+art*6;
            mark = target.position();
            if (art==2) {
                var ground=level.clip(new ClipContext(mark.add(0,0.5,0),mark.add(0,-3,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this));
                if (ground.getType()==HitResult.Type.MISS) art=0;
                else mark=ground.getLocation().add(0,0.04,0);
            }
            if (art==2 && AgathaMagic.intercept(level,this,getEyePosition(),mark)!=null) { cooldown=55; windup=0; return; }
            entityData.set(CASTING,true);
            fx(art==2 ? WitchEffect.Kind.COVEN_RUNE : WitchEffect.Kind.COVEN_GATHER,mark,windup);
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME,0.65F,gold()?1.6F:1.15F);
        }
    }
    private void release(ServerLevel level, LivingEntity target) {
        var identity=identity();
        if (identity!=null) {
            var spell=identity.wheel.get(Math.floorMod(pattern++,identity.wheel.size()));
            LivingEntity aim=target;
            if (spell==Spell.HEALING_DRAUGHT || spell==Spell.WARDING_VERSE || spell==Spell.DEATH_REVERSED
                    || spell==Spell.CINDER_STEP || spell==Spell.QUICKSILVER || spell==Spell.WHEEL_OF_FORTUNE || spell==Spell.MOONWATER) {
                aim=level.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(8),e -> e.isAlive() && companion(e) && hasLineOfSight(e))
                        .stream().min(Comparator.comparingDouble(e -> e.getHealth()/e.getMaxHealth())).orElse(this);
            }
            RoadMagic.cast(level,this,spell,aim);
            return;
        }
        Vec3 start=getEyePosition(), end=target.getBoundingBox().getCenter();
        if (art==0) {
            Vec3 aim=end.subtract(start).normalize();
            ChaosBolt.fire(this, start.add(aim.scale(0.55)),aim);
        } else if (art==1) {
            var block=level.clip(new ClipContext(start,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this));
            var hit=ProjectileUtil.getEntityHitResult(this,start,block.getLocation(), new AABB(start,end).inflate(1),
                    e -> e instanceof LivingEntity living && e!=this && living.isAlive() && !e.isSpectator() && !companion(e),start.distanceToSqr(end));
            Vec3 stop=hit==null ? block.getLocation() : hit.getLocation();
            Vec3 ward=AgathaMagic.intercept(level,this,start,stop);
            fx(WitchEffect.Kind.COVEN_BEAM,ward==null ? stop : ward,8);
            if (ward==null && hit!=null) hurtWithMagic(level,(LivingEntity)hit.getEntity(),4);
        } else if (AgathaMagic.intercept(level,this,start,mark)==null && target.position().distanceToSqr(mark)<=2.2*2.2) {
            if (hurtWithMagic(level,target,3)) target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,38,3),this);
            fx(WitchEffect.Kind.COVEN_BURST,mark.add(0,0.6,0),10);
        }
    }
    private boolean hurtWithMagic(ServerLevel level,LivingEntity victim,float damage) {
        return victim.hurtServer(level,ScarletDamageTypes.spell(level,ScarletDamageTypes.CHAOS_BOLT,this),damage);
    }
    public void fx(WitchEffect.Kind kind, Vec3 position, int ticks) {
        fx(kind,null,position,ticks);
    }
    public void fx(WitchEffect.Kind kind, LivingEntity target, Vec3 position, int ticks) {
        Services.NETWORK.sendToTrackingAndSelf(this,new WitchEffect(getId(),target==null ? -1 : target.getId(),kind,position,ticks));
    }
}
