package com.yashjit.scarlet.client.dev;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.entity.CovenRitual;
import com.yashjit.scarlet.entity.WanderingWitch;
import com.yashjit.scarlet.registry.ScarletEntities;
import com.yashjit.scarlet.network.WitchEffect;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.phys.Vec3;

/** Exercises the candle, interaction, command, AI and projectile paths in a development world. */
final class CovenShowcase {
    private static WanderingWitch protection, nature;
    private static Zombie hostile;
    private static Arrow arrow;
    private static float before;

    static void stageEffects(ServerPlayer p) {
        var level = p.level();
        var center = p.blockPosition().offset(0,0,5);
        for (var side : Direction.Plane.HORIZONTAL)
            level.setBlockAndUpdate(center.relative(side,2), Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.LIT,true));
        for (int i=0; i<2; i++) {
            var witch = ScarletEntities.WANDERING_WITCH.get().create(level,EntitySpawnReason.EVENT);
            witch.setUUID(new UUID(0x73b83161L, 0x4a02L+i));
            witch.join(null,2,i==1,0);
            witch.setNoAi(true);
            witch.snapTo(Vec3.atBottomCenterOf(center).add(i==0 ? -1.15 : 0.75,0,i==0 ? 0.5 : 0),162,0);
            witch.setYHeadRot(162);
            witch.setYBodyRot(162);
            witch.addTag("scarlet_effect_study");
            level.addFreshEntity(witch);
            if (i==0) protection=witch; else nature=witch;
        }
    }

    static void showOath(ServerPlayer p) {
        nature.fx(WitchEffect.Kind.COVEN_OATH,Vec3.atBottomCenterOf(p.blockPosition().offset(0,0,5)),36);
    }

    static void showShield(ServerPlayer p) {
        protection.shield(nature.getBoundingBox().getCenter().add(0,0,-0.34),nature);
    }

    static void showRoots(ServerPlayer p) {
        protection.fx(WitchEffect.Kind.COVEN_ROOTS,nature,nature.position(),45);
    }

    static void showBolts(ServerPlayer p) {
        var direction = new Vec3(0, 0.05, 1).normalize();
        for (var witch : java.util.List.of(protection, nature)) {
            com.yashjit.scarlet.entity.ChaosBolt.fire(witch, witch.getEyePosition().add(0, 0, 0.6), direction);
        }
    }

    static void wakeWitches(ServerPlayer p) {
        p.setItemInHand(InteractionHand.MAIN_HAND, Items.AMETHYST_SHARD.getDefaultInstance());
        protection.setNoAi(false);
        nature.setNoAi(false);
    }

    static void recruit(ServerPlayer p) {
        var level=p.level();
        for (var side: Direction.Plane.HORIZONTAL)
            level.setBlockAndUpdate(p.blockPosition().relative(side,2),Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.LIT,true));
        for (int i=0;i<2;i++) {
            var w=ScarletEntities.WANDERING_WITCH.get().create(level,EntitySpawnReason.EVENT);
            var uuid=UUID.randomUUID();
            w.setUUID(new UUID(uuid.getMostSignificantBits(),(uuid.getLeastSignificantBits() & ~1L) | i));
            w.snapTo(p.position().add(i==0 ? -1 : 1,0,1),0,0);
            w.addTag("scarlet_oath_test");
            level.addFreshEntity(w);
            p.setItemInHand(InteractionHand.MAIN_HAND,(i==0 ? Items.COPPER_INGOT : Items.FLOWERING_AZALEA).getDefaultInstance());
            w.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
            check(p.getUUID().equals(w.patron()) && w.companion(p),"ritual and alliance");
            if (i==0) protection=w; else nature=w;
        }
        var commands=level.getServer().getCommands();
        commands.performPrefixedCommand(p.createCommandSourceStack(),"coven guard "+protection.getUUID());
        protection.snapTo(p.position().add(0,0,6),0,0);
        commands.performPrefixedCommand(p.createCommandSourceStack(),"coven home "+protection.getUUID());
        check(protection.distanceToSqr(p)<20,"return home across short grass");
        commands.performPrefixedCommand(p.createCommandSourceStack(),"coven follow "+protection.getUUID());
        check(protection.shieldReady(),"protection available");
        testInvite(p);
        Scarlet.LOG.info("Coven oath test: two specialties recruited");
    }

    private static void testInvite(ServerPlayer host) {
        withGuest(host, "OathGuest", guest -> {
            guest.snapTo(host.position(),0,0);
            var commands=host.level().getServer().getCommands();
            commands.performPrefixedCommand(host.createCommandSourceStack(),"coven invite OathGuest");
            check(!CovenRitual.allied(host,guest),"invitation requires acceptance");
            commands.performPrefixedCommand(guest.createCommandSourceStack(),"coven accept");
            check(CovenRitual.allied(host,guest) && protection.companion(guest),"player acceptance");
            commands.performPrefixedCommand(guest.createCommandSourceStack(),"coven leave");
            check(!CovenRitual.allied(host,guest),"player departure");
        });
        Scarlet.LOG.info("Coven invitation test passed: invite, accept and leave");
    }

    static void withGuest(ServerPlayer host, String name, java.util.function.Consumer<ServerPlayer> check) {
        var server=host.level().getServer();
        var cookie=net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(UUID.randomUUID(),name),false);
        var guest=new ServerPlayer(server,host.level(),cookie.gameProfile(),cookie.clientInformation());
        var connection=new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        var channel=new io.netty.channel.embedded.EmbeddedChannel(connection);
        com.yashjit.scarlet.platform.Services.NETWORK.configureTestGuest(connection);
        server.getPlayerList().placeNewPlayer(connection,guest,cookie);
        try {
            check.accept(guest);
        } finally {
            server.getPlayerList().remove(guest);
            channel.finishAndReleaseAll();
        }
    }

    static void combat(ServerPlayer p) {
        var level=p.level();
        var at=p.position().add(0,0,4);
        protection.snapTo(at.add(-1,0,0),0,0);
        nature.snapTo(at.add(1,0,0),0,0);
        hostile=EntityTypes.ZOMBIE.create(level,EntitySpawnReason.EVENT);
        hostile.snapTo(at.add(1,0,5),0,0);
        hostile.addTag("scarlet_oath_test");
        hostile.setNoAi(true);
        hostile.setPersistenceRequired();
        level.addFreshEntity(hostile);
        hostile.setOnGround(true);
        nature.setTarget(hostile);
        before=nature.getHealth();
        var aim=nature.getBoundingBox().getCenter();
        arrow=new Arrow(level,aim.x+2,aim.y,aim.z,Items.ARROW.getDefaultInstance(),null);
        arrow.setDeltaMovement(-1.5,0,0);
        arrow.setOwner(hostile);
        level.addFreshEntity(arrow);
    }

    static void verify(ServerPlayer p) {
        check(arrow.isRemoved() && !protection.shieldReady() && nature.getHealth()==before,"arrow blocked");
        check(hostile.hasEffect(MobEffects.SLOWNESS),"nature roots");
        Scarlet.LOG.info("Coven oath test passed: recruitment, shield and roots");
    }

    private static void check(boolean ok,String step) {
        if (!ok) throw new IllegalStateException("Coven oath test failed: "+step);
    }
}
