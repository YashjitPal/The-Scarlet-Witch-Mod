package com.yashjit.scarlet.magic;

import com.yashjit.scarlet.entity.CovenRitual;
import com.yashjit.scarlet.entity.ChaosBolt;
import com.yashjit.scarlet.entity.WanderingWitch;
import com.yashjit.scarlet.network.RoadCastPayload;
import com.yashjit.scarlet.platform.Services;
import com.yashjit.scarlet.registry.ScarletDamageTypes;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class RoadMagic {
    private static final Map<LivingEntity,Long> REPRIEVES=new WeakHashMap<>();
    private static final Map<LivingEntity,Long> VERSES=new WeakHashMap<>();
    private RoadMagic() {}

    public static boolean castPlayer(ServerPlayer player, Spell spell) {
        var hit=SpellCasts.aim(player,18,e -> e instanceof LivingEntity && e!=player && e.isAlive() && !e.isSpectator());
        LivingEntity target=hit instanceof EntityHitResult contact ? (LivingEntity)contact.getEntity() : null;
        if (cast(player.level(),player,spell,target)) return true;
        player.sendOverlayMessage(Component.translatable("road.scarlet.need_target"));
        return false;
    }

    private static boolean ally(LivingEntity caster, LivingEntity other) {
        return other==caster || caster.isAlliedTo(other) || CovenRitual.allied(caster,other)
                || other instanceof OwnableEntity pet && pet.getOwner()==caster;
    }

    public static boolean enemy(LivingEntity caster, LivingEntity target) {
        if (!target.isAlive() || target.isSpectator() || ally(caster,target)) return false;
        if (caster instanceof WanderingWitch witch && witch.identity()==RoadWitch.RIO && target!=witch.getTarget()) return false;
        if (target instanceof Player p) {
            if (p.isCreative()) return false;
            if (caster instanceof Player owner) return owner.canHarmPlayer(p);
            if (caster instanceof WanderingWitch witch && witch.recruited() && witch.identity()!=RoadWitch.RIO) return false;
        }
        return true;
    }

    private static List<LivingEntity> near(ServerLevel level, LivingEntity center, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class,center.getBoundingBox().inflate(radius),
                e -> e.isAlive() && !e.isSpectator() && e.distanceToSqr(center)<=radius*radius && (e==center || center.hasLineOfSight(e)));
    }

    private static void buff(LivingEntity target, Holder<MobEffect> effect, int ticks, int strength, LivingEntity source) {
        target.addEffect(new MobEffectInstance(effect,ticks,strength),source);
    }

    private static boolean hurt(ServerLevel level, LivingEntity caster, LivingEntity target, float amount) {
        return target.hurtServer(level,ScarletDamageTypes.spell(level,ScarletDamageTypes.CHAOS_BOLT,caster),amount);
    }

    static void cleanse(LivingEntity target) {
        AgathaMagic.liftCurse(target);
        for (var effect : List.copyOf(target.getActiveEffects()))
            if (effect.getEffect().value().getCategory()==MobEffectCategory.HARMFUL) target.removeEffect(effect.getEffect());
    }

    public static boolean reprieve(LivingEntity target, DamageSource hit) {
        if (hit.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !(target.level() instanceof ServerLevel level)) return false;
        Long until=REPRIEVES.remove(target);
        if (until==null || until<=level.getGameTime()) return false;
        target.setHealth(Math.min(8, target.getMaxHealth()));
        buff(target,MobEffects.REGENERATION,100,1,target);
        buff(target,MobEffects.RESISTANCE,50,1,target);
        emit(target,Spell.DEATH_REVERSED,target);
        return true;
    }

    public static boolean catchesProjectile(LivingEntity target, DamageSource hit) {
        if (!hit.is(DamageTypeTags.IS_PROJECTILE) || hit.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        Long until = VERSES.remove(target);
        if (until == null || until <= target.level().getGameTime()) return false;
        emit(target,Spell.WARDING_VERSE,target);
        return true;
    }

    public static boolean cast(ServerLevel level, LivingEntity caster, Spell spell, LivingEntity aimed) {
        var witch=RoadWitch.ofSpell(spell);
        if (spell == Spell.GRAVE_LIGHT) {
            if (aimed == null || !enemy(caster, aimed) || !caster.hasLineOfSight(aimed) || caster.distanceToSqr(aimed) > 30 * 30) return false;
            Vec3 direction = aimed.getBoundingBox().getCenter().subtract(caster.getEyePosition()).normalize();
            Vec3 hand = caster.getEyePosition().add(direction.scale(0.55));
            ChaosBolt.fire(caster, hand, direction, spell);
            caster.playSound(SoundEvents.BREEZE_SHOOT, 0.4F, 1.5F);
            return true;
        }
        boolean strike=switch(spell) {
            case EMBER_CHORD, CAUSTIC_SPLASH, SLEEPING_MIST, ACE_OF_SWORDS, REVERSED_TOWER,
                    THORN_KNIFE, GREEN_BIND, REAPING_TOUCH -> true;
            default -> false;
        };
        if (strike && (aimed==null || !enemy(caster,aimed) || !caster.hasLineOfSight(aimed) || caster.distanceToSqr(aimed)>19*19)) return false;
        if (strike && AgathaMagic.intercept(level,caster,caster.getEyePosition(),aimed.getBoundingBox().getCenter())!=null) return false;
        boolean centered=switch(spell) {
            case RING_OF_FIRE, BALLAD_WARD, UNBINDING_BATH, HIGH_PRIESTESS, THREE_OF_PENTACLES,
                    GRAVE_BLOOM, WILD_GROWTH, DEATHS_HARVEST -> true;
            default -> false;
        };
        LivingEntity target=!centered && (strike || aimed!=null && ally(caster,aimed)) ? aimed : caster;
        switch (witch) {
            case ALICE -> alice(level,caster,spell,target);
            case JEN -> jen(level,caster,spell,target);
            case LILIA -> lilia(level,caster,spell,target);
            case RIO -> rio(level,caster,spell,target);
        }
        if(caster instanceof ServerPlayer player) EarthTrial.cast(player,spell,target);
        emit(caster,spell,target);
        return true;
    }

    private static void alice(ServerLevel level, LivingEntity caster, Spell spell, LivingEntity target) {
        switch (spell) {
            case EMBER_CHORD -> {
                if (hurt(level,caster,target,target.isOnFire() ? 10 : 7)) target.igniteForSeconds(3);
            }
            case WARDING_VERSE -> {
                buff(target,MobEffects.ABSORPTION,180,1,caster);
                VERSES.put(target,level.getGameTime()+180);
            }
            case CINDER_STEP -> {
                buff(target,MobEffects.SPEED,90,1,caster);
                buff(target,MobEffects.FIRE_RESISTANCE,150,0,caster);
                target.clearFire();
                var forward=target.getLookAngle().multiply(1,0,1).normalize();
                target.push(forward.x*0.8,0.18,forward.z*0.8);
                target.syncVelocity=true;
            }
            case COUNTERMELODY -> {
                cleanse(target); target.clearFire();
                for (var foe : near(level,target,4)) if (enemy(caster,foe)
                        && AgathaMagic.intercept(level,caster,target.getEyePosition(),foe.getEyePosition()) == null)
                    AgathaMagic.interrupt(foe,level.getGameTime(),35);
            }
            case RING_OF_FIRE -> {
                for (var foe:near(level,caster,5)) if (enemy(caster,foe) && hurt(level,caster,foe,8)) {
                    foe.igniteForSeconds(3);
                    var away=foe.position().subtract(caster.position()).multiply(1,0,1).normalize();
                    foe.push(away.x*0.8,0.25,away.z*0.8);
                }
            }
            case BALLAD_WARD -> {
                for (var member:near(level,caster,7)) if (ally(caster,member)) {
                    buff(member,MobEffects.RESISTANCE,180,1,caster);
                    buff(member,MobEffects.FIRE_RESISTANCE,220,0,caster);
                    buff(member,MobEffects.ABSORPTION,160,0,caster);
                    VERSES.put(member,level.getGameTime()+180);
                }
            }
            default -> throw new IllegalArgumentException(spell.id());
        }
    }

    private static void jen(ServerLevel level, LivingEntity caster, Spell spell, LivingEntity target) {
        switch (spell) {
            case CAUSTIC_SPLASH -> {
                for (var foe:near(level,target,2.5)) if (enemy(caster,foe)) {
                    boolean sleeping = foe.hasEffect(Incantations.SLUMBER.get());
                    if (hurt(level,caster,foe,sleeping ? 10 : 6)) {
                        buff(foe,MobEffects.POISON,85,0,caster);
                        if (sleeping) buff(foe,MobEffects.WEAKNESS,100,1,caster);
                    }
                }
            }
            case HEALING_DRAUGHT -> {
                target.removeEffect(MobEffects.POISON);
                target.heal(target.getHealth() < target.getMaxHealth()/2 ? 9 : 6);
                buff(target,MobEffects.REGENERATION,80,0,caster);
            }
            case MOONWATER -> {
                target.clearFire(); target.removeEffect(MobEffects.POISON);
                buff(target,MobEffects.WATER_BREATHING,360,0,caster);
                buff(target,MobEffects.DOLPHINS_GRACE,360,0,caster);
                buff(target,MobEffects.FIRE_RESISTANCE,120,0,caster);
            }
            case SLEEPING_MIST -> {
                for (var foe:near(level,target,3)) if (enemy(caster,foe)) {
                    buff(foe,Incantations.SLUMBER.get(),100,0,caster);
                    buff(foe,MobEffects.SLOWNESS,100,4,caster);
                    if (foe instanceof Mob mob) { mob.setTarget(null); mob.getNavigation().stop(); }
                }
            }
            case QUICKSILVER -> {
                buff(target,MobEffects.SPEED,180,1,caster);
                buff(target,MobEffects.HASTE,180,1,caster);
                target.removeEffect(MobEffects.SLOWNESS);
                buff(target,MobEffects.JUMP_BOOST,180,1,caster);
            }
            case UNBINDING_BATH -> {
                for (var member:near(level,caster,6)) if (ally(caster,member)) {
                    cleanse(member); member.clearFire(); member.heal(6);
                    buff(member,MobEffects.REGENERATION,120,1,caster);
                    buff(member,MobEffects.ABSORPTION,120,0,caster);
                }
            }
            default -> throw new IllegalArgumentException(spell.id());
        }
    }

    private static void lilia(ServerLevel level, LivingEntity caster, Spell spell, LivingEntity target) {
        switch (spell) {
            case ACE_OF_SWORDS -> {
                boolean revealed = target.hasEffect(MobEffects.GLOWING);
                if (hurt(level,caster,target,revealed ? 11 : 7)) buff(target,MobEffects.GLOWING,100,0,caster);
            }
            case HIGH_PRIESTESS -> {
                for (var e:level.getEntitiesOfClass(LivingEntity.class,caster.getBoundingBox().inflate(24),
                        e -> e.distanceToSqr(caster) <= 24*24 && enemy(caster,e)
                                && (e instanceof net.minecraft.world.entity.monster.Enemy || e instanceof WanderingWitch
                                || e instanceof Player p && Magic.canCast(p)))) buff(e,MobEffects.GLOWING,180,0,caster);
            }
            case THREE_OF_PENTACLES -> {
                for (var member:near(level,caster,7)) if (ally(caster,member)) {
                    buff(member,MobEffects.STRENGTH,180,0,caster);
                    buff(member,MobEffects.HASTE,180,1,caster);
                    buff(member,MobEffects.ABSORPTION,180,0,caster);
                }
            }
            case REVERSED_TOWER -> {
                for (var foe : near(level,target,4)) {
                    if (foe != target && (!foe.hasEffect(MobEffects.GLOWING) || !enemy(caster,foe)
                            || AgathaMagic.intercept(level,caster,target.getEyePosition(),foe.getEyePosition()) != null)) continue;
                    if (hurt(level,caster,foe,7)) {
                        foe.push(0,0.8,0);
                        buff(foe,MobEffects.LEVITATION,35,1,caster);
                    }
                }
            }
            case WHEEL_OF_FORTUNE -> {
                if (target.getHealth() < target.getMaxHealth()/2) {
                    target.heal(4);
                    buff(target,MobEffects.REGENERATION,160,1,caster);
                } else if (target.getLastHurtByMob() != null && target.tickCount-target.getLastHurtByMobTimestamp() < 100) {
                    buff(target,MobEffects.RESISTANCE,160,1,caster);
                } else buff(target,MobEffects.SPEED,200,1,caster);
            }
            case DEATH_REVERSED -> REPRIEVES.put(target,level.getGameTime()+300);
            default -> throw new IllegalArgumentException(spell.id());
        }
    }

    private static void rio(ServerLevel level, LivingEntity caster, Spell spell, LivingEntity target) {
        switch (spell) {
            case THORN_KNIFE -> { if (hurt(level,caster,target,14)) buff(target,MobEffects.WEAKNESS,45,0,caster); }
            case GREEN_BIND -> {
                buff(target,MobEffects.SLOWNESS,85,5,caster);
                if (target instanceof Mob mob) mob.getNavigation().stop();
            }
            case GRAVE_BLOOM -> {
                for (var foe:near(level,caster,5)) if (enemy(caster,foe)) buff(foe,MobEffects.WITHER,85,0,caster);
            }
            case REAPING_TOUCH -> {
                float before=target.getHealth();
                if (hurt(level,caster,target,16)) caster.heal(Math.clamp((before-target.getHealth())*0.65F,0,8));
            }
            case WILD_GROWTH -> {
                for (var member:near(level,caster,6)) if (ally(caster,member)) {
                    buff(member,MobEffects.REGENERATION,110,1,caster);
                    member.removeEffect(MobEffects.WITHER);
                }
            }
            case DEATHS_HARVEST -> {
                for (var foe:near(level,caster,6)) if (enemy(caster,foe)) {
                    float damage=foe.getHealth() < foe.getMaxHealth() / 2 ? 32 : 18;
                    if (hurt(level,caster,foe,damage)) caster.heal(foe.isAlive() ? 2 : 6);
                }
            }
            default -> throw new IllegalArgumentException(spell.id());
        }
    }

    private static void emit(LivingEntity caster, Spell spell, LivingEntity target) {
        var sound=switch(spell) {
            case EMBER_CHORD,COUNTERMELODY -> SoundEvents.NOTE_BLOCK_HARP.value();
            case RING_OF_FIRE,CINDER_STEP -> SoundEvents.FIRECHARGE_USE;
            case WARDING_VERSE,BALLAD_WARD -> SoundEvents.AMETHYST_BLOCK_RESONATE;
            case CAUSTIC_SPLASH,SLEEPING_MIST -> SoundEvents.SPLASH_POTION_BREAK;
            case HEALING_DRAUGHT,QUICKSILVER -> SoundEvents.BREWING_STAND_BREW;
            case UNBINDING_BATH,MOONWATER -> SoundEvents.BOTTLE_FILL;
            case ACE_OF_SWORDS,REVERSED_TOWER -> SoundEvents.BOOK_PAGE_TURN;
            case HIGH_PRIESTESS,THREE_OF_PENTACLES -> SoundEvents.NOTE_BLOCK_CHIME.value();
            case WHEEL_OF_FORTUNE,DEATH_REVERSED -> SoundEvents.BELL_RESONATE;
            default -> SoundEvents.ROOTED_DIRT_PLACE;
        };
        caster.level().playSound(null,caster.blockPosition(),sound,SoundSource.PLAYERS,0.65F,1.0F+spell.rank()*0.045F);
        Services.NETWORK.sendToTrackingAndSelf(caster,new RoadCastPayload(caster.getId(),target.getId(),spell.ordinal(),
                caster.getEyePosition(),target.position()));
    }
}
