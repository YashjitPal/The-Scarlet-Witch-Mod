package com.yashjit.scarlet.player;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.yashjit.scarlet.magic.RoadWitch;
import com.yashjit.scarlet.registry.ScarletDataComponents;
import java.util.List;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public record RoadAppearance(Outfit outfit, boolean skull) {
    public enum Outfit implements StringRepresentable {
        JEN(RoadWitch.JEN, "jen"), APRON(RoadWitch.JEN, "apron"), MOONWATER(RoadWitch.JEN, "moonwater"),
        ALICE(RoadWitch.ALICE, "alice"), TOUR(RoadWitch.ALICE, "tour"), FIREWATCH(RoadWitch.ALICE, "firewatch"),
        LILIA(RoadWitch.LILIA, "lilia"), SALON(RoadWitch.LILIA, "salon"), STARGAZER(RoadWitch.LILIA, "stargazer"),
        GREEN(RoadWitch.RIO, "rio"), CROWNED(RoadWitch.RIO, "rio_crowned"), VEILED(RoadWitch.RIO, "rio_veiled"),
        TAILCOAT(RoadWitch.RIO, "tailcoat");

        public final RoadWitch witch;
        private final String id;
        Outfit(RoadWitch witch, String id) { this.witch = witch; this.id = id; }
        @Override public String getSerializedName() { return id; }

        public static List<Outfit> choices(RoadWitch witch) {
            return switch (witch) {
                case JEN -> List.of(JEN, APRON, MOONWATER);
                case ALICE -> List.of(ALICE, TOUR, FIREWATCH);
                case LILIA -> List.of(LILIA, SALON, STARGAZER);
                case RIO -> List.of(GREEN, CROWNED, VEILED, TAILCOAT);
            };
        }
    }

    public static final Codec<RoadAppearance> CODEC = RecordCodecBuilder.create(i -> i.group(
            StringRepresentable.fromEnum(Outfit::values).fieldOf("outfit").forGetter(RoadAppearance::outfit),
            Codec.BOOL.optionalFieldOf("skull", false).forGetter(RoadAppearance::skull)
    ).apply(i, RoadAppearance::new));

    public static RoadAppearance of(ItemStack focus, RoadWitch witch) {
        var saved = focus.get(ScarletDataComponents.ROAD_APPEARANCE.get());
        if (saved != null && saved.outfit.witch == witch) return saved;
        if (witch == RoadWitch.RIO) {
            return switch (focus.getOrDefault(ScarletDataComponents.RIO_FORM.get(), RioForm.GREEN)) {
                case GREEN -> new RoadAppearance(Outfit.GREEN, false);
                case CROWNED -> new RoadAppearance(Outfit.CROWNED, false);
                case VEILED -> new RoadAppearance(Outfit.VEILED, true);
            };
        }
        return new RoadAppearance(Outfit.choices(witch).getFirst(), false);
    }

    public static boolean equipped(ItemStack focus) {
        return focus.getOrDefault(ScarletDataComponents.ROAD_DRESSED.get(), true);
    }

    public static @Nullable RoadAppearance worn(Player player) {
        var witch = RoadWitch.worn(player);
        return witch != null && equipped(player.getOffhandItem()) ? of(player.getOffhandItem(), witch) : null;
    }

    public String texture() {
        return switch (outfit) {
            case GREEN -> skull ? "rio_death" : "rio";
            case VEILED -> skull ? "rio_veiled" : "rio_veiled_open";
            case CROWNED, TAILCOAT -> outfit.id + (skull ? "_skull" : "");
            default -> outfit.id;
        };
    }
}
