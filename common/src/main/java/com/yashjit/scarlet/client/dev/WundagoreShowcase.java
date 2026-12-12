package com.yashjit.scarlet.client.dev;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.entity.WundagoreGuardian;
import com.yashjit.scarlet.entity.ChaosBolt;
import com.yashjit.scarlet.registry.ScarletDamageTypes;
import com.yashjit.scarlet.registry.ScarletItems;
import com.yashjit.scarlet.darkhold.Darkhold;
import com.yashjit.scarlet.magic.Magic;
import com.yashjit.scarlet.magic.Spell;
import com.yashjit.scarlet.world.MountWundagore;
import java.util.Set;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;

final class WundagoreShowcase {
    private static BlockPos center;
    private static Rotation entrance;

    private WundagoreShowcase() {}

    static void locate(ServerPlayer player) {
        var level = player.level();
        var temple = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(Scarlet.id("darkhold_temple")).orElseThrow();
        var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(temple), player.blockPosition(), 100, false);
        if (found == null) throw new IllegalStateException("No natural Wundagore temple found");
        BlockPos at = found.getFirst();
        var starts = level.structureManager().startsForStructure(at.getX() >> 4, at.getZ() >> 4, temple.value());
        var piece = (PoolElementStructurePiece) starts.getFirst().getPieces().get(1);
        entrance = piece.getRotation();
        center = piece.getPosition().offset(new BlockPos(24, 20, 28).rotate(entrance));
        if (!level.getBlockState(center).is(Blocks.CRACKED_DEEPSLATE_TILES))
            throw new IllegalStateException("Missing temple floor at " + center);
        Scarlet.LOG.info("Wundagore summit at {} facing {}", center, entrance);
        view(player, 22, 36, 90, 166, -4);
    }

    static void inspectExterior(ServerPlayer player) {
        var level = player.level();
        // Both lower flanks should be visible all the way down to the first courses from the approach.
        for (int side : new int[]{-1, 1}) {
            for (int x = 8; x <= 19; x++) {
                for (int z = 13; z <= 38; z++) {
                    var sightline = center.offset(new BlockPos(side*x, 3, z).rotate(entrance));
                    if (!level.isEmptyBlock(sightline)) throw new IllegalStateException("Buried facade at " + sightline);
                }
            }
        }
        for (int z = -8; z <= 4; z++) {
            if (!level.isEmptyBlock(center.offset(new BlockPos(0, 68, z).rotate(entrance))))
                throw new IllegalStateException("Blocked crown aperture");
        }
        // Follow the walls, roof and underside of the burial chamber in its placed rotation.
        for (int x = -14; x <= 16; x++) {
            for (int z = -27; z <= -7; z++) {
                for (int y = -13; y <= -4; y++) {
                    if (x >= 8 && x <= 11 && z >= -9 && y >= -9) continue;
                    if (y > -12 && x > -13 && x < 15 && z > -26 && z < -8) continue;
                    var p = center.offset(new BlockPos(x, y, z).rotate(entrance));
                    if (!level.getBlockState(p).isSolid()) throw new IllegalStateException("Open tomb shell at " + p);
                }
                if (Math.abs(x) <= 9 && z <= -12) {
                    var roof = center.offset(new BlockPos(x, 25, z).rotate(entrance));
                    if (!level.getBlockState(roof).isSolid()) throw new IllegalStateException("Exposed vault at " + roof);
                }
            }
        }
        view(player, -54, 49, -65, -40, 10);
    }

    static void mountainRange(ServerPlayer player) {
        view(player, 96, 68, 145, 147, 14);
    }

    static void guardView(ServerPlayer player) {
        view(player, 3, 1, -6, -149, 0);
    }

    static void takeThrone(ServerPlayer player) {
        view(player, 0, 4, -16, 0, 0);
    }

    static void leaveThrone(ServerPlayer player) {
        view(player, 0, 1, -8, 0, 0);
    }

    static void checkBow(ServerPlayer player, boolean expected) {
        var watch = guards(player);
        if (watch.size() != 4) throw new IllegalStateException("Expected four guardians in the throne hall");
        for (var guard : watch) {
            if (guard.isBowing() != expected)
                throw new IllegalStateException("Unexpected bow at " + guard.blockPosition() + " for throne visitor " + player.position());
            if (expected) {
                var direction = player.position().subtract(guard.position()).multiply(1, 0, 1).normalize();
                if (net.minecraft.world.phys.Vec3.directionFromRotation(0, guard.yBodyRot).dot(direction) < 0.95)
                    throw new IllegalStateException("Kneeling guardian facing away from throne");
            }
        }
        Scarlet.LOG.info("Verified all four throne guardians {}", expected ? "bow facing Wanda" : "stand watch");
    }

    static void poseGuards(ServerPlayer player) {
        float yaw = 12 + 90 * entrance.rotate(0, 4);
        for (var guard : guards(player)) {
            guard.setYRot(yaw);
            guard.setYHeadRot(yaw);
            guard.setYBodyRot(yaw);
        }
    }

    private static List<WundagoreGuardian> guards(ServerPlayer player) {
        return player.level().getEntitiesOfClass(WundagoreGuardian.class, new net.minecraft.world.phys.AABB(center).inflate(32));
    }

    static void intrude(ServerPlayer player) {
        if (guards(player).size() != 4) throw new IllegalStateException("Expected four temple guardians, got " + guards(player).size());
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.setHealth(player.getMaxHealth());
        view(player, -5, 1, 5, 147, 0);
    }

    static void recognition(ServerPlayer player) {
        var watch = guards(player);
        if (player.getHealth() >= player.getMaxHealth() || watch.stream().noneMatch(g -> g.getTarget() == player))
            throw new IllegalStateException("Uncrowned intruder did not draw an attack");
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, ScarletItems.WITCH_TIARA.get().getDefaultInstance());
        for (var guard : watch) {
            if (guard.getTarget() != null || guard.doHurtTarget(player.level(), player)
                    || watch.stream().anyMatch(guard::canAttack))
                throw new IllegalStateException("Guardian admitted an invalid target");
        }
    }

    static void verifyWatch(ServerPlayer player) {
        var watch = guards(player);
        if (watch.size() != 4 || watch.stream().anyMatch(g -> g.getTarget() != null || !g.getHomePosition().closerToCenterThan(g.position(), 2)))
            throw new IllegalStateException("Guardians did not settle at their four posts: " + watch.stream()
                    .map(g -> g.getHomePosition().toShortString() + " -> " + g.position()).toList());
        Scarlet.LOG.info("Four Wundagore guardians verified: melee, tiara recognition, and return to guard posts");
    }

    static void rangedIntruder(ServerPlayer player) {
        view(player, 3, 1, -5, -153, -5);
        player.setHealth(player.getMaxHealth());
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.item.ItemStack.EMPTY);
        for (var guard : guards(player)) guard.setTarget(player);
    }

    static void verifyChaosHit(ServerPlayer player) {
        var hit = player.getLastDamageSource();
        if (hit == null || !hit.is(ScarletDamageTypes.CHAOS_BOLT) || !(hit.getEntity() instanceof WundagoreGuardian))
            throw new IllegalStateException("Expected a guardian's chaos ball to hit the ranged intruder, got " + hit);
        // The next ball passes through the newly crowned player's body and bursts against the floor at their feet.
        var guard = guards(player).getFirst();
        ChaosBolt.fire(guard, player.position().add(0, 5, 0), new net.minecraft.world.phys.Vec3(0,-1,0));
        player.setInvulnerableTime(0);
        player.setHealth(player.getMaxHealth());
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, ScarletItems.WITCH_TIARA.get().getDefaultInstance());
    }

    static void verifyChaosImmunity(ServerPlayer player) {
        if (player.getHealth() != player.getMaxHealth() || guards(player).stream().anyMatch(g -> g.throwAge(0) >= 0))
            throw new IllegalStateException("Crowned player took spell damage or a guardian kept casting");
        Scarlet.LOG.info("Guardian ranged hit and mid-flight tiara immunity verified in Wundagore");
    }

    static void throne(ServerPlayer player) {
        view(player, 0, 4, 0, 180, -13);
        var panel = center.offset(new BlockPos(0, 11, -18).rotate(entrance));
        var paintings = player.level().getEntitiesOfClass(net.minecraft.world.entity.decoration.painting.Painting.class,
                new net.minecraft.world.phys.AABB(panel).inflate(6));
        if (paintings.stream().noneMatch(p -> p.getVariant().value().assetId().equals(Scarlet.id("wundagore_relief")) && p.survives()))
            throw new IllegalStateException("Missing or unsupported Wanda relief at " + panel);
        if (!player.level().getBiome(player.blockPosition()).is(MountWundagore.BIOME))
            throw new IllegalStateException("Throne outside Wundagore biome");
    }

    static void leave(ServerPlayer player) {
        if (!Darkhold.awakened(player) || Darkhold.carries(player)) throw new IllegalStateException("Missing bookless Darkhold unlock");
        player.level().setBlockAndUpdate(new BlockPos(0, 199, 0), Blocks.STONE.defaultBlockState());
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.teleportTo(player.level(), 0.5, 200, 0.5, Set.of(), 0, 0, false);
    }

    static void tomb(ServerPlayer player) {
        view(player, 7, -7, -10, 144, 10);
        BlockPos lid = center.offset(new BlockPos(0, -6, -17).rotate(entrance));
        if (!player.level().getBlockState(lid).is(Blocks.CHISELED_TUFF))
            throw new IllegalStateException("Missing tomb lid");
    }

    static void verify(ServerPlayer player) {
        if (player.level().getBiome(player.blockPosition()).is(MountWundagore.BIOME))
            throw new IllegalStateException("Test destination is still in Wundagore");
        var refusal = Magic.check(player, Spell.DREAMWALK, player.level().getGameTime());
        if (refusal != Magic.Refusal.NONE) throw new IllegalStateException("Dreamwalking refused outside Wundagore: " + refusal);
        Scarlet.LOG.info("Wundagore rank I Dreamwalking verified away from the mountain");
    }

    private static void view(ServerPlayer player, int x, int y, int z, float yaw, float pitch) {
        BlockPos at = center.offset(new BlockPos(x, y, z).rotate(entrance));
        int turns = entrance.rotate(0, 4);
        player.teleportTo(player.level(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), yaw + 90 * turns, pitch, false);
    }
}
