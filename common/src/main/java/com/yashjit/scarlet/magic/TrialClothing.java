package com.yashjit.scarlet.magic;

import com.yashjit.scarlet.crown.CrownItem;
import com.yashjit.scarlet.player.AgathaForm;
import com.yashjit.scarlet.platform.Services;
import com.yashjit.scarlet.entity.WanderingWitch;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;

/** The water trial dresses the wearer without replacing equipped items. */
public enum TrialClothing implements StringRepresentable {
    NONE, BILLY, AGATHA, JEN, ALICE, LILIA, SHARON, PEACOAT, BOTANICAL, FERN_WRAP, SAILOR, LAVENDER, CHAMBRAY, MARIGOLD,
    GLINDA, MALEFICENT, WICKED, HAG, MORGUE;

    public static final List<TrialClothing> STORYBOOK=List.of(GLINDA,MALEFICENT,WICKED,HAG);
    public static final List<TrialClothing> CRAFTABLE=java.util.Arrays.stream(values()).filter(look->look!=NONE).toList();
    public boolean storybook() { return STORYBOOK.contains(this); }
    static TrialClothing castleRole(LivingEntity member) {
        RoadWitch identity;
        if(member instanceof Player p) {
            if(CrownItem.isWiccan(p)) return MALEFICENT;
            if(AgathaForm.worn(p)) return WICKED;
            identity=RoadWitch.worn(p);
        } else identity=((WanderingWitch)member).identity();
        if(identity==RoadWitch.LILIA) return GLINDA;
        if(identity==RoadWitch.JEN) return HAG;
        return NONE;
    }

    private static final List<TrialClothing> ROTATION=List.of(SAILOR,LAVENDER,CHAMBRAY,MARIGOLD,BOTANICAL,PEACOAT,FERN_WRAP,
            SHARON,ALICE,JEN,LILIA,AGATHA,BILLY);

    public static final com.mojang.serialization.Codec<TrialClothing> CODEC=StringRepresentable.fromEnum(TrialClothing::values);
    public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf,TrialClothing> STREAM_CODEC=
            net.minecraft.network.codec.ByteBufCodecs.fromCodec(CODEC);
    @Override public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
    public static TrialClothing of(Player p) { return Services.PLAYER_DATA.trialClothing(p); }

    public static final class Costume extends Item {
        private final TrialClothing look;

        public Costume(Properties properties, TrialClothing look) {
            super(properties);
            this.look=look;
        }
    }

    /** Trial assignments temporarily cover a costume the player has equipped. */
    public static TrialClothing visibleOn(Player player) {
        var assigned=of(player);
        if(assigned!=NONE) return assigned;
        return player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof Costume costume ? costume.look : NONE;
    }

    private static TrialClothing signature(LivingEntity member) {
        if (member instanceof WanderingWitch witch) return switch (witch.specialty()) {
            case PROTECTION -> witch.identity()==RoadWitch.ALICE ? ALICE : PEACOAT;
            case NATURE -> BOTANICAL;
            case GREEN -> FERN_WRAP;
            case DIVINATION -> LILIA;
            case POTIONS -> JEN;
        };
        Player p=(Player)member;
        if (CrownItem.isWiccan(p)) return BILLY;
        if (AgathaForm.worn(p)) return AGATHA;
        return switch (RoadWitch.worn(p)) {
            case ALICE -> ALICE;
            case LILIA -> LILIA;
            case JEN -> JEN;
            case RIO -> FERN_WRAP;
            case null -> SHARON;
        };
    }

    /** Give every signature its first choice before dealing the remaining looks. */
    static boolean dress(List<LivingEntity> members, Map<UUID,TrialClothing> assignments) {
        int before=assignments.size();
        int[] worn=new int[values().length];
        for (var look:assignments.values()) worn[look.ordinal()]++;
        members.sort(java.util.Comparator.comparing(LivingEntity::getUUID));
        for (var member:members) {
            var preferred=signature(member);
            if (!assignments.containsKey(member.getUUID()) && worn[preferred.ordinal()]==0) {
                assignments.put(member.getUUID(),preferred);
                worn[preferred.ordinal()]++;
            }
        }
        for (var member:members) {
            var look=assignments.get(member.getUUID());
            if (look==null) {
                look=signature(member);
                for (var candidate:ROTATION) if (worn[candidate.ordinal()]<worn[look.ordinal()]) look=candidate;
                assignments.put(member.getUUID(),look);
                worn[look.ordinal()]++;
            }
            if (member instanceof WanderingWitch witch) witch.setTrialClothing(look);
            else if (member instanceof Player p && of(p)!=look) Services.PLAYER_DATA.setTrialClothing(p,look);
        }
        return before!=assignments.size();
    }

    static void clear(Player p) {
        if (of(p)!=NONE) Services.PLAYER_DATA.setTrialClothing(p,NONE);
    }
}
