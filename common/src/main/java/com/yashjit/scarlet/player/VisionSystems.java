package com.yashjit.scarlet.player;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.entity.CovenRitual;
import com.yashjit.scarlet.hex.HexRipples;
import com.yashjit.scarlet.hex.Hexes;
import com.yashjit.scarlet.magic.AgathaMagic;
import com.yashjit.scarlet.magic.Magic;
import com.yashjit.scarlet.network.VisionPowerPayload;
import com.yashjit.scarlet.network.VisionPulsePayload;
import com.yashjit.scarlet.network.VisionPulsePayload.Kind;
import com.yashjit.scarlet.platform.Services;
import com.yashjit.scarlet.player.VisionAppearance.Outfit;
import com.yashjit.scarlet.registry.ScarletDataComponents;
import java.util.ArrayList;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class VisionSystems {
    private static final Identifier STRENGTH = Scarlet.id("vision_strength"), HEARTS = Scarlet.id("vision_hearts");
    private static final String FLIGHT_GRANT = "scarlet.vision_flight";
    private static final Identifier SPRINT=Scarlet.id("vision_sprint");
    private static final WeakHashMap<ServerPlayer, Systems> ACTIVE = new WeakHashMap<>();

    private static final class Systems {
        int nextShot, nextPhase, nextSwitch, beamTicks;
        int nextPulse, nextGuard, guardUntil, nextStasis, suitChange, nextSuit;
        net.minecraft.world.item.ItemStack changingSuit;
        boolean flying;
        boolean descending;
        Vec3 sprintSample;
        VisionPhase passage;
        Outfit phaseOutfit;
        Outfit beamOutfit;
        ServerLevel level;
        final ArrayList<Blast> blasts = new ArrayList<>();
    }
    private record Blast(Vec3 from, Vec3 velocity, int life, Outfit outfit, int shot) {}
    private record Contact(Vec3 point, LivingEntity target, boolean impact) {}

    private VisionSystems() {}

    public static boolean grantsFlight(ServerPlayer p) { return p.entityTags().contains(FLIGHT_GRANT); }

    public static void tick(ServerPlayer p) {
        var form = p.isAlive() ? VisionForm.worn(p) : null;
        var outfit = form == null ? null : VisionAppearance.of(p, form).outfit();
        modifier(p, Attributes.ATTACK_DAMAGE, STRENGTH, outfit == null ? 0 : outfit.strength);
        modifier(p, Attributes.MAX_HEALTH, HEARTS, outfit == null ? 0 : outfit.bonusHealth);
        boolean sprint=outfit!=null && p.isSprinting() && !p.getAbilities().flying && !p.isPassenger() && !p.isInWater();
        var speed=p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (sprint && !speed.hasModifier(SPRINT))
            speed.addTransientModifier(new AttributeModifier(SPRINT,.65,AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        else if (!sprint && speed.hasModifier(SPRINT)) speed.removeModifier(SPRINT);
        if (outfit == null) {
            endPassage(p);
            ACTIVE.remove(p);
            releaseFlight(p);
            return;
        }
        if (p.tickCount % outfit.repairTicks == 0 && p.getHealth() < p.getMaxHealth()) {
            float before = p.getHealth();
            p.heal(1);
            if (p.getHealth() > before) bodyEffect(p, Kind.REPAIR, outfit, p.position());
        }
        var state = ACTIVE.computeIfAbsent(p, ignored -> new Systems());
        if (state.level != p.level() || state.changingSuit != p.getItemBySlot(EquipmentSlot.CHEST))
            state.changingSuit = null;
        if (state.changingSuit!=null && p.tickCount>=state.suitChange) {
            state.changingSuit.set(ScarletDataComponents.VISION_HUMAN.get(), !VisionPower.human(p));
            p.level().playSound(null,p.blockPosition(),SoundEvents.COPPER_TRAPDOOR_CLOSE,SoundSource.PLAYERS,.38F,
                    VisionPower.human(p) ? 1.20F : 1.65F);
            state.changingSuit=null;
        }
        if (!sprint || state.level != p.level()) state.sprintSample = null;
        else if (state.sprintSample == null || p.tickCount % 4 == 0) {
            if (state.sprintSample != null) {
                var travel = p.position().subtract(state.sprintSample);
                if (travel.horizontalDistanceSqr() > .04 && travel.lengthSqr() < 16)
                    bodyEffect(p, Kind.SURGE, outfit, state.sprintSample);
            }
            state.sprintSample = p.position();
        }
        if (!p.getAbilities().mayfly && (grantsFlight(p) || p.addTag(FLIGHT_GRANT))) {
            p.getAbilities().mayfly=true;
            p.onUpdateAbilities();
        }
        if (state.flying!=p.getAbilities().flying) {
            state.flying=p.getAbilities().flying;
            bodyEffect(p,state.flying ? Kind.LIFT : Kind.LAND,outfit,p.position());
        }
        if (p.getAbilities().flying && p.tickCount % 16 == 0) {
            bodyEffect(p, Kind.HOVER, outfit, p.position());
        }
        if (state.passage!=null && (state.level!=p.level() || outfit!=state.phaseOutfit || p.isPassenger()
                || p.tickCount>=state.passage.expires() || state.passage.crossed(p)
                || p.position().distanceToSqr(state.passage.entry())>36)) endPassage(p);
        if (state.level != p.level()) {
            state.blasts.clear();
            state.beamTicks = 0;
            state.guardUntil=0;
            state.level = p.level();
        }
        boolean descend = p.getXRot() > 55 && p.getLastClientInput().shift();
        if (!descend) state.descending = false;
        if (state.passage==null && !p.isPassenger() && !p.isSleeping() && p.tickCount>=state.nextPhase) {
            var intent=p.getLastClientMoveIntent();
            var input=p.getLastClientInput();
            if (p.getXRot()<-55 && input.jump()) intent=new Vec3(0,1,0);
            else if (descend && !state.descending) intent=new Vec3(0,-1,0);
            if (intent.lengthSqr()>.01) {
                var passage=VisionPhase.find(p,net.minecraft.core.Direction.getApproximateNearest(intent));
                if (passage!=null) {
                    state.descending = passage.direction()==net.minecraft.core.Direction.DOWN;
                    state.passage=passage;
                    state.phaseOutfit=outfit;
                    syncPassage(p,passage);
                    bodyEffect(p,Kind.PHASE,outfit,p.position());
                }
            }
        }
        if (state.passage!=null && p.tickCount%10==0) syncPassage(p,state.passage);
        if (state.beamTicks > 0) {
            if (state.beamOutfit != outfit || !p.getMainHandItem().isEmpty() || VisionPower.armed(p) != VisionPower.BEAM) {
                state.beamTicks = 0;
            } else if (--state.beamTicks % 2 == 0) {
                beam(p, outfit);
            }
        }
        for (int i = state.blasts.size() - 1; i >= 0; i--) {
            var blast = state.blasts.get(i);
            Vec3 end = blast.from.add(blast.velocity);
            if (!p.level().isPositionEntityTicking(BlockPos.containing(end))) {
                state.blasts.remove(i);
                continue;
            }
            var hit = trace(p, blast.from, end);
            pulse(p, blast.from, hit, blast.outfit, Kind.BLAST, blast.shot);
            if (hit.target != null && hit.target.hurtServer(p.level(), p.damageSources().indirectMagic(p, p), blast.outfit.blastDamage)) {
                hit.target.push(blast.velocity.normalize().scale(0.48));
                hit.target.syncVelocity = true;
            }
            if (hit.impact || blast.life <= 1) state.blasts.remove(i);
            else state.blasts.set(i, new Blast(end, blast.velocity, blast.life - 1, blast.outfit, blast.shot));
        }
    }

    private static void modifier(ServerPlayer p, Holder<Attribute> attribute, Identifier id, int amount) {
        var stat = p.getAttribute(attribute);
        if (stat == null) return;
        var old = stat.getModifier(id);
        if (old == null && amount == 0 || old != null && old.amount() == amount) return;
        if (amount == 0) stat.removeModifier(id);
        else stat.addOrUpdateTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
        if (attribute == Attributes.MAX_HEALTH && p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    public static void request(ServerPlayer p, VisionPowerPayload packet) {
        var form = VisionForm.worn(p);
        if (form == null || !p.isAlive() || p.isSleeping()) return;
        var outfit = VisionAppearance.of(p, form).outfit();
        var power = packet.power();
        if (outfit != packet.outfit()) return;
        if (power == VisionPower.MINDSPACE) {
            if (!packet.use()) Mindspace.toggle(p);
            return;
        }
        var state = ACTIVE.computeIfAbsent(p, ignored -> new Systems());
        if (state.level == null) state.level = p.level();
        var suit = p.getItemBySlot(EquipmentSlot.CHEST);
        if (!packet.use()) {
            if (power.aimable()) {
                suit.set(ScarletDataComponents.VISION_POWER.get(), power);
                p.sendOverlayMessage(Component.translatable("vision.armed", Component.translatable("vision.power." + power.id)));
            } else if (p.tickCount >= state.nextSwitch) {
                state.nextSwitch = p.tickCount + 5;
                if (power == VisionPower.DENSITY && p.tickCount>=state.nextPulse) {
                    state.nextPulse=p.tickCount+80;
                    densityPulse(p,outfit);
                }
                if (power==VisionPower.GUARD && p.tickCount>=state.nextGuard) {
                    state.guardUntil=p.tickCount+60;
                    state.nextGuard=p.tickCount+140;
                    bodyEffect(p,Kind.GUARD,outfit,p.position());
                }
                if (power==VisionPower.STASIS && p.tickCount>=state.nextStasis) {
                    state.nextStasis=p.tickCount+120;
                    stasis(p,outfit);
                }
            }
            return;
        }
        if (power != VisionPower.armed(p) || !p.getMainHandItem().isEmpty() || !p.getOffhandItem().isEmpty()) return;
        if (p.tickCount < state.nextShot) return;
        if (power == VisionPower.BEAM) {
            state.nextShot = p.tickCount + 30;
            state.beamOutfit = outfit;
            state.beamTicks = 7;
            beam(p, outfit);
        } else if (power == VisionPower.BLAST) {
            state.nextShot = p.tickCount + outfit.blastCooldown;
            state.blasts.add(new Blast(p.getEyePosition(), p.getLookAngle().scale(1.75), 20, outfit, p.tickCount));
        }
        p.level().playSound(null, p.blockPosition(), power == VisionPower.BEAM ? SoundEvents.BEACON_ACTIVATE : SoundEvents.AMETHYST_CLUSTER_HIT,
                SoundSource.PLAYERS, 0.7F, power == VisionPower.BEAM ? 1.8F : 1.25F);
    }

    private static void beam(ServerPlayer p, Outfit outfit) {
        Vec3 eye = p.getEyePosition();
        var hit = trace(p, eye, eye.add(p.getLookAngle().scale(36)));
        if (hit.target != null) hit.target.hurtServer(p.level(), p.damageSources().indirectMagic(p, p), outfit.beamDamage);
        pulse(p, eye, hit, outfit, Kind.BEAM, 0);
    }

    private static Contact trace(ServerPlayer p, Vec3 from, Vec3 to) {
        var level = p.level();
        var block = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 stop = block.getLocation();
        var hit = ProjectileUtil.getEntityHitResult(p, from, stop, new AABB(from, stop).inflate(1),
                e -> e instanceof LivingEntity && e != p && e.isAlive() && !e.isSpectator() && !p.isAlliedTo(e)
                        && !CovenRitual.allied(p, e) && (!(e instanceof Player other) || !other.isCreative() && p.canHarmPlayer(other)),
                from.distanceToSqr(stop));
        if (hit != null) stop = hit.getLocation();
        var hex = HexRipples.crossing(level, from, stop);
        var ward = AgathaMagic.intercept(level, p, from, hex == null ? stop : hex);
        if (ward != null) return new Contact(ward, null, true);
        if (hex != null) {
            HexRipples.ripple(level, hex, HexRipples.BLAST);
            return new Contact(hex, null, true);
        }
        return new Contact(stop, hit == null ? null : (LivingEntity)hit.getEntity(), hit != null || block.getType() != HitResult.Type.MISS);
    }

    private static void pulse(ServerPlayer p, Vec3 from, Contact hit, Outfit outfit, Kind kind, int shot) {
        Services.NETWORK.sendToTrackingAndSelf(p, new VisionPulsePayload(p.getId(), shot, kind, from, hit.point, outfit.color, hit.impact));
    }

    public static void endPassage(ServerPlayer p) {
        var systems=ACTIVE.get(p);
        if (systems==null || systems.passage==null) return;
        var passage=systems.passage;
        syncPassage(p,null);
        systems.passage=null;
        systems.nextPhase=p.tickCount+4;
        if (p.isAlive() && systems.level==p.level() && p.position().distanceToSqr(passage.entry())<36
                && !p.level().noBlockCollision(p,p.getBoundingBox().deflate(.00001))) {
            Vec3 at=passage.entry();
            p.teleportTo(p.level(),at.x,at.y,at.z,Set.of(),p.getYRot(),p.getXRot(),true);
            p.resetFallDistance();
        }
    }

    private static void syncPassage(ServerPlayer p, VisionPhase passage) {
        boolean active=passage!=null;
        var min=active ? passage.min() : BlockPos.ZERO;
        var max=active ? passage.max() : BlockPos.ZERO;
        ((VisionPhase.State)p).scarlet$setPassage(active ? min : null,active ? max : null);
        Services.NETWORK.sendToTrackingAndSelf(p,new com.yashjit.scarlet.network.VisionPhasePayload(p.getId(),active,min,max));
    }

    public static void savePassage(ServerPlayer p, net.minecraft.world.level.storage.ValueOutput output) {
        var s=ACTIVE.get(p);
        if (s!=null && s.passage!=null && s.level==p.level() && !p.level().noBlockCollision(null,p.getBoundingBox().deflate(.00001)))
            output.store("Pos",Vec3.CODEC,s.passage.entry());
    }

    static void toggleSuit(ServerPlayer p) {
        if (!p.isAlive() || p.isSleeping()) return;
        var state=ACTIVE.computeIfAbsent(p, ignored -> new Systems());
        if (p.tickCount<state.nextSuit) return;
        if (state.level==null) state.level=p.level();
        state.changingSuit=p.getItemBySlot(EquipmentSlot.CHEST);
        state.suitChange=p.tickCount+10;
        state.nextSuit=p.tickCount+22;
        var outfit=VisionAppearance.of(p,VisionForm.worn(p)).outfit();
        bodyEffect(p,VisionPower.human(p) ? Kind.SYNTHETIC : Kind.HUMAN,outfit,p.position());
        p.level().playSound(null,p.blockPosition(),SoundEvents.ARMOR_EQUIP_IRON.value(),SoundSource.PLAYERS,.48F,
                VisionPower.human(p) ? 1.35F : .93F);
    }

    public static boolean catchesProjectile(ServerPlayer p, net.minecraft.world.damagesource.DamageSource hit) {
        var state=ACTIVE.get(p);
        var form=VisionForm.worn(p);
        if (state==null || form==null || state.level!=p.level() || p.tickCount>=state.guardUntil
                || !(hit.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile projectile)
                || !hit.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE)) return false;
        pulse(p,p.getBoundingBox().getCenter(),new Contact(projectile.position(),null,true),VisionAppearance.of(p,form).outfit(),Kind.REFRACT,p.tickCount);
        return true;
    }

    private static void stasis(ServerPlayer p,Outfit outfit) {
        bodyEffect(p,Kind.STASIS,outfit,p.position());
        for (var mob : p.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class,p.getBoundingBox().inflate(6),
                mob -> mob.isAlive() && (mob instanceof net.minecraft.world.entity.monster.Enemy || mob.getTarget()==p)
                        && !mob.isAlliedTo(p) && !CovenRitual.allied(p,mob))) {
            if (p.distanceToSqr(mob)>36 || !p.hasLineOfSight(mob) || HexRipples.crossing(p.level(),p.position(),mob.position())!=null) continue;
            mob.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS,60,3,false,false),p);
            Services.NETWORK.sendToTrackingAndSelf(p,new VisionPulsePayload(p.getId(),mob.getId(),Kind.STASIS,p.position(),mob.position(),outfit.color,true));
        }
    }

    private static void densityPulse(ServerPlayer p, Outfit outfit) {
        double radius=4.5;
        for (var mob : p.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class,p.getBoundingBox().inflate(radius),
                mob -> mob.isAlive() && (mob instanceof net.minecraft.world.entity.monster.Enemy || mob.getTarget()==p)
                        && !mob.isAlliedTo(p) && !CovenRitual.allied(p,mob))) {
            Vec3 offset=mob.position().subtract(p.position());
            if (offset.lengthSqr()>radius*radius || !p.hasLineOfSight(mob)
                    || HexRipples.crossing(p.level(),p.position(),mob.position())!=null) continue;
            var outward=new Vec3(offset.x,0,offset.z).normalize();
            mob.push(outward.scale(1.25-.5*offset.length()/radius).add(0,.34,0));
            mob.syncVelocity=true;
        }
        bodyEffect(p,Kind.DENSITY,outfit,p.position());
        p.level().playSound(null,p.blockPosition(),SoundEvents.BEACON_POWER_SELECT,SoundSource.PLAYERS,.75F,.65F);
    }

    private static void bodyEffect(ServerPlayer p, Kind kind, Outfit outfit, Vec3 from) {
        Services.NETWORK.sendToTrackingAndSelf(p, new VisionPulsePayload(p.getId(), p.tickCount, kind, from, p.position(), outfit.color, false));
    }

    public static void meleeImpact(ServerPlayer p, LivingEntity target) {
        var form = VisionForm.worn(p);
        if (form == null) return;
        var eye = p.getEyePosition();
        var box = target.getBoundingBox();
        Vec3 contact = box.clip(eye, box.getCenter()).orElse(box.getCenter());
        var outfit = VisionAppearance.of(p, form).outfit();
        Services.NETWORK.sendToTrackingAndSelf(p, new VisionPulsePayload(p.getId(), target.getId(), Kind.STRIKE, eye, contact, outfit.color, true));
    }


    private static void releaseFlight(ServerPlayer p) {
        if (p.removeTag(FLIGHT_GRANT) && !p.isCreative() && !p.isSpectator() && !Magic.state(p).levitating() && !Hexes.isFounding(p)) {
            p.getAbilities().mayfly = p.getAbilities().flying = false;
            p.onUpdateAbilities();
        }
    }
}
