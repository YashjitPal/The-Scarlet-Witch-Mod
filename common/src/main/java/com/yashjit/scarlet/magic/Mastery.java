package com.yashjit.scarlet.magic;

import com.yashjit.scarlet.crown.CrownItem;
import com.yashjit.scarlet.registry.ScarletDataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Mastery grows with use and lives on the crown. Ranks unlock spells and raise energy.
 */
public final class Mastery {

    /**
     * Total experience needed for each rank, starting at rank 1.
     */
    private static final int[] RANK_XP = {0, 120, 360, 720, 1200, 1800, 2600, 3600, 4800, 6400};

    public static final int MAX_RANK = RANK_XP.length;

    private Mastery() {
    }

    public static int xp(ItemStack crown) {
        return crown.getOrDefault(ScarletDataComponents.MASTERY.get(), 0);
    }

    public static int rankForXp(int xp) {
        int rank = 1;
        while (rank < MAX_RANK && xp >= RANK_XP[rank]) {
            rank++;
        }
        return rank;
    }

    /**
     * How far through the current rank, 0 to 1. Always 1 at the top rank.
     */
    public static float progress(int xp) {
        int rank = rankForXp(xp);
        if (rank >= MAX_RANK) {
            return 1.0F;
        }
        int from = RANK_XP[rank - 1];
        return (xp - from) / (float) (RANK_XP[rank] - from);
    }

    /**
     * The rank of the crown the entity wears, or 0 without one. In creative a crown has every power at once, as the
     * creative inventory has every block.
     */
    public static int rank(LivingEntity entity) {
        ItemStack head = entity.getItemBySlot(EquipmentSlot.HEAD);
        if (entity instanceof Player witch && com.yashjit.scarlet.player.AgathaForm.worn(witch))
            return witch.isCreative() ? MAX_RANK : rankForXp(xp(witch.getOffhandItem()));
        if (entity instanceof Player p && RoadWitch.worn(p)!=null) return p.isCreative() ? MAX_RANK : rankForXp(xp(p.getOffhandItem()));
        if (!(head.getItem() instanceof CrownItem)) {
            return 0;
        }
        return entity instanceof Player player && player.isCreative() ? MAX_RANK : rankForXp(xp(head));
    }

    /**
     * Mastery won by casting. None is won in creative, where every power is there already, so a crown taken back to
     * survival holds only what was earned in it.
     */
    public static void grant(LivingEntity entity, int amount) {
        if (entity instanceof Player player && player.isCreative()) {
            return;
        }
        ItemStack head = entity.getItemBySlot(EquipmentSlot.HEAD);
        if (entity instanceof Player p && RoadWitch.worn(p)!=null) {
            if (RoadWitch.worn(p) == RoadWitch.RIO) return;
            var focus=p.getOffhandItem();
            focus.set(ScarletDataComponents.MASTERY.get(),xp(focus)+amount);
        } else if (head.getItem() instanceof CrownItem) {
            head.set(ScarletDataComponents.MASTERY.get(), xp(head) + amount);
        }
    }

    /** Vanilla calls the credited player's kill score once for a mob or player death. */
    public static void shareDeath(ServerPlayer killer, Entity victim) {
        if (victim == killer || !(victim instanceof LivingEntity)) return;
        int cap = RANK_XP[MAX_RANK - 1];
        for (var wearer : killer.level().getServer().getPlayerList().getPlayers()) {
            if (wearer.isCreative() || RoadWitch.worn(wearer) != RoadWitch.RIO) continue;
            var flower = wearer.getOffhandItem();
            int current = xp(flower);
            if (current < cap) flower.set(ScarletDataComponents.MASTERY.get(), Math.min(cap, current + 12));
        }
    }

    public static float maxEnergy(int rank) {
        return 100.0F + Math.max(0, rank - 1) * 10.0F;
    }

    public static String numeral(int rank) {
        return switch (rank) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            case 6 -> "VI";
            case 7 -> "VII";
            case 8 -> "VIII";
            case 9 -> "IX";
            case 10 -> "X";
            default -> Integer.toString(rank);
        };
    }
}
