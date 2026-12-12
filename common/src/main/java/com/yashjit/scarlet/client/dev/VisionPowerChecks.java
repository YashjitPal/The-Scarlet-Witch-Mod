package com.yashjit.scarlet.client.dev;

import com.yashjit.scarlet.network.VisionOutfitPayload;
import com.yashjit.scarlet.network.VisionPowerPayload;
import com.yashjit.scarlet.player.VisionAppearance;
import com.yashjit.scarlet.player.VisionAppearance.Outfit;
import com.yashjit.scarlet.player.VisionForm;
import com.yashjit.scarlet.player.VisionPower;
import com.yashjit.scarlet.player.VisionSystems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class VisionPowerChecks {
    private static LivingEntity target;
    private static int farWallZ;
    private VisionPowerChecks() {}

    static void cast(ServerPlayer p, VisionPower power) {
        var outfit = VisionAppearance.of(p, VisionForm.worn(p)).outfit();
        request(p, outfit, power, false);
        if (power.aimable()) request(p, outfit, power, true);
    }

    static void armedBlast(ServerPlayer p) {
        require(VisionPower.armed(p) == VisionPower.BLAST, "select blasts through the panel");
        require(p.hasEffect(MobEffects.NIGHT_VISION) && p.getMaxHealth() == 36, "Mind Stone passives");
        var stand = EntityTypes.IRON_GOLEM.create(p.level(), EntitySpawnReason.EVENT);
        stand.setNoAi(true);
        stand.snapTo(p.position().add(0, 0, 5), 180, 0);
        p.level().addFreshEntity(stand);
        target = stand;
    }

    static void blastHit(ServerPlayer p) {
        require(target.getHealth() < target.getMaxHealth(), "travelling blast hit");
    }

    static void bodyTarget(ServerPlayer p) {
        var golem = EntityTypes.IRON_GOLEM.create(p.level(), EntitySpawnReason.EVENT);
        golem.setNoAi(true);
        golem.snapTo(p.position().add(p.getLookAngle().scale(2.1)), 180, 0);
        p.level().addFreshEntity(golem);
        target = golem;
    }

    static void bodyPunch(ServerPlayer p) {
        p.attack(target);
        require(target.getHealth() < target.getMaxHealth(), "strength contact");
    }

    static void removeTarget(ServerPlayer p) {
        target.discard();
        target = null;
    }

    static void beamAndPhase(ServerPlayer p) {
        request(p, Outfit.MIND, VisionPower.BEAM, false);
        float hp = target.getHealth();
        request(p, Outfit.MIND, VisionPower.BEAM, true);
        require(hp - target.getHealth() == Outfit.MIND.beamDamage, "Mind Stone beam damage");
        target.discard();
        target = null;
        var wall = p.blockPosition().offset(0, 0, 2);
        for (int y = 0; y < 3; y++) p.level().setBlockAndUpdate(wall.above(y), Blocks.STONE.defaultBlockState());
        p.move(net.minecraft.world.entity.MoverType.SELF,new Vec3(0,0,1.25));
        Vec3 beforePhase = p.position();
        p.level().setBlockAndUpdate(wall.south(),Blocks.STONE.defaultBlockState());
        require(com.yashjit.scarlet.player.VisionPhase.find(p,net.minecraft.core.Direction.SOUTH)==null,"two-layer wall rejected");
        p.level().removeBlock(wall.south(),false);
        p.setLastClientInput(new net.minecraft.world.entity.player.Input(true,false,false,false,false,false,false));
        var headBlock = wall.above();
        p.level().setBlockAndUpdate(headBlock,Blocks.BEDROCK.defaultBlockState());
        VisionSystems.tick(p);
        require(!com.yashjit.scarlet.player.VisionPhase.active(p),"bedrock at head height blocks the passage");
        p.level().setBlockAndUpdate(headBlock,Blocks.STONE.defaultBlockState());
        VisionSystems.tick(p);
        require(beforePhase.equals(p.position()) && com.yashjit.scarlet.player.VisionPhase.active(p),"stationary phase activation");
        require(!p.level().noBlockCollision(null,new net.minecraft.world.phys.AABB(wall).deflate(.01)),"solid for other entities");
        p.level().setBlockAndUpdate(headBlock,Blocks.BEDROCK.defaultBlockState());
        require(!p.level().noBlockCollision(p,new net.minecraft.world.phys.AABB(headBlock).deflate(.01)),
                "bedrock placed in an open passage stays solid for Vision");
        p.level().setBlockAndUpdate(headBlock,Blocks.STONE.defaultBlockState());
        for (int step=0;step<40 && p.getZ()<wall.getZ()+1.4;step++) {
            p.move(net.minecraft.world.entity.MoverType.SELF,new Vec3(0,0,.1));
            VisionSystems.tick(p);
        }
        require(p.getZ()>wall.getZ()+1.3 && !com.yashjit.scarlet.player.VisionPhase.active(p),"walk through and rematerialize");
        p.setLastClientInput(net.minecraft.world.entity.player.Input.EMPTY);
        p.teleportTo(p.level(),p.getX(),p.getY(),p.getZ(),java.util.Set.of(),p.getYRot(),p.getXRot(),true);
    }

    static void startWalk(ServerPlayer p) {
        farWallZ=p.blockPosition().getZ()+3;
        require(VisionPower.armed(p)==VisionPower.BEAM,"beam stays selected during passive phase");
        require(!com.yashjit.scarlet.player.VisionPhase.active(p),"stationary player is solid");
    }
    static void finishWalk(ServerPlayer p) {
        require(p.getBoundingBox().minZ>=farWallZ-.001 && !com.yashjit.scarlet.player.VisionPhase.active(p),
                "client walk past z="+farWallZ+" ended at "+p.position()+"; phased="+com.yashjit.scarlet.player.VisionPhase.active(p));
    }

    static void flight(ServerPlayer p) {
        require(p.getAbilities().mayfly && !p.getAbilities().flying,"survival flight permission while grounded");
        toggleFlight(p);
        require(p.getAbilities().flying,"native flight");
        var hostile=EntityTypes.ZOMBIE.create(p.level(),EntitySpawnReason.EVENT);
        hostile.setNoAi(true);
        hostile.snapTo(p.position().add(2,0,0),0,0);
        require(p.level().addFreshEntity(hostile) && p.hasLineOfSight(hostile),"visible pulse target");
        target=hostile;
        var before=target.getDeltaMovement();
        request(p,Outfit.MIND,VisionPower.DENSITY,false);
        require(target.getDeltaMovement().subtract(before).horizontalDistance()>.2,"density pulse repelled hostile at "+target.position()+" from "+p.position());
        before=target.getDeltaMovement();
        request(p,Outfit.MIND,VisionPower.DENSITY,false);
        require(target.getDeltaMovement().equals(before),"density pulse cooldown");
        removeTarget(p);
    }

    static void toggleFlight(ServerPlayer p) {
        require(p.getAbilities().mayfly,"suit flight permission");
        p.getAbilities().flying=!p.getAbilities().flying;
        p.onUpdateAbilities();
        VisionSystems.tick(p);
    }

    static void guard(ServerPlayer p) {
        var look = p.getLookAngle();
        var at = p.getEyePosition().add(look);
        var arrow = new net.minecraft.world.entity.projectile.arrow.Arrow(p.level(), at.x, at.y, at.z,
                net.minecraft.world.item.Items.ARROW.getDefaultInstance(), null);
        cast(p, VisionPower.GUARD);
        float health = p.getHealth();
        require(!p.hurtServer(p.level(),p.damageSources().arrow(arrow,null),4) && p.getHealth()==health,"guard caught arrow");
        require(p.hurtServer(p.level(),p.damageSources().generic(),2) && p.getHealth()<health,"guard permits contact damage");
        arrow.discard();
    }

    static void stasis(ServerPlayer p) {
        var mob = EntityTypes.HUSK.create(p.level(),EntitySpawnReason.EVENT);
        mob.setNoAi(true);
        mob.snapTo(p.position().add(1.75,0,0),0,0);
        require(p.level().addFreshEntity(mob),"stasis target spawned");
        target = mob;
        cast(p,VisionPower.STASIS);
        var slow = mob.getEffect(MobEffects.SLOWNESS);
        require(slow!=null && slow.getAmplifier()==3 && slow.getDuration()==60,"stasis slowed target");
    }

    static void sprint(ServerPlayer p) {
        if (p.getAbilities().flying) toggleFlight(p);
        p.setSprinting(true);
        VisionSystems.tick(p);
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        double boosted = speed.getValue();
        require(speed.hasModifier(com.yashjit.scarlet.Scarlet.id("vision_sprint")), "sprint boost");
        p.setSprinting(false);
        VisionSystems.tick(p);
        require(speed.getValue()<boosted && !speed.hasModifier(com.yashjit.scarlet.Scarlet.id("vision_sprint")), "sprint boost released");
    }

    static void siphon(ServerPlayer p) {
        CovenShowcase.withGuest(p,"SiphonGuest",agatha -> {
            agatha.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
            agatha.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            agatha.snapTo(p.position().add(0,0,3),180,0);
            agatha.setItemSlot(EquipmentSlot.OFFHAND,com.yashjit.scarlet.registry.ScarletItems.AGATHA_BROOCH.get().getDefaultInstance());
            require(agatha.hurtServer(p.level(),p.damageSources().indirectMagic(p,p),2),"Vision hit Agatha");
            require(com.yashjit.scarlet.magic.AgathaMagic.charge(agatha)==0,"Vision's energy gives no siphon charge");
            com.yashjit.scarlet.magic.Magic.handleCast(agatha,true,com.yashjit.scarlet.magic.Spell.SIPHON.ordinal());
            require(!com.yashjit.scarlet.magic.Magic.state(agatha).channeling(),"Vision resists siphon");
        });
    }

    static void human(ServerPlayer p) {
        require(VisionPower.human(p) && p.hasEffect(MobEffects.NIGHT_VISION), "human disguise with systems online");
    }

    static void forms(ServerPlayer p) {
        new VisionOutfitPayload(new VisionAppearance(Outfit.SYNTHEZOID, false)).apply(p);
        VisionSystems.tick(p);
        require(p.getMaxHealth() == 38 && VisionPower.human(p), "wardrobe profile");
        for (var form : new VisionForm[]{VisionForm.WHITE, VisionForm.QUEST}) {
            VisualChecks.craftVision(p, form);
            VisionSystems.tick(p);
            var outfit = form.defaultAppearance.outfit();
            require(!VisionPower.human(p) && p.getMaxHealth() == 20 + outfit.bonusHealth
                    && p.getAttributeValue(Attributes.ATTACK_DAMAGE) == 1 + outfit.strength, "suit-specific attributes " + form);
        }
        p.setHealth(6);
    }

    static void removed(ServerPlayer p) {
        require(p.getHealth() >= 7, "self regeneration");
        p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        VisionSystems.tick(p);
        require(!p.hasEffect(MobEffects.NIGHT_VISION) && p.getMaxHealth() == 20 && !p.getAbilities().mayfly
                && p.getAttributeValue(Attributes.ATTACK_DAMAGE) == 1, "unequip cleanup");
    }

    private static void request(ServerPlayer p, Outfit outfit, VisionPower power, boolean use) {
        VisionSystems.request(p, new VisionPowerPayload(outfit, power, use));
    }

    private static void require(boolean ok, String reason) {
        if (!ok) throw new IllegalStateException("Vision systems check failed: " + reason);
    }
}
