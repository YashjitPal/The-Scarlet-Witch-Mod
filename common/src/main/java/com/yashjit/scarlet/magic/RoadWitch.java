package com.yashjit.scarlet.magic;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import com.yashjit.scarlet.crown.CrownItem;
import com.yashjit.scarlet.entity.WanderingWitch;
import com.yashjit.scarlet.player.Speed;
import org.jspecify.annotations.Nullable;
import static com.yashjit.scarlet.magic.Spell.*;

public enum RoadWitch {
    ALICE("alice", List.of(EMBER_CHORD, WARDING_VERSE, CINDER_STEP, COUNTERMELODY, RING_OF_FIRE, BALLAD_WARD)),
    JEN("jen", List.of(CAUSTIC_SPLASH, HEALING_DRAUGHT, MOONWATER, SLEEPING_MIST, QUICKSILVER, UNBINDING_BATH)),
    LILIA("lilia", List.of(ACE_OF_SWORDS, HIGH_PRIESTESS, THREE_OF_PENTACLES, REVERSED_TOWER, WHEEL_OF_FORTUNE, DEATH_REVERSED)),
    RIO("rio", List.of(GRAVE_LIGHT, THORN_KNIFE, GREEN_BIND, GRAVE_BLOOM, REAPING_TOUCH, WILD_GROWTH, DEATHS_HARVEST));

    private static final RoadWitch[] IDENTITIES=values();
    public static final List<RoadWitch> NATURAL_VISITORS = List.of(ALICE, JEN, LILIA);
    public final String id;
    public final List<Spell> wheel;
    RoadWitch(String id, List<Spell> wheel) { this.id=id; this.wheel=wheel; }
    public Component nameLabel() { return Component.translatable("road.scarlet."+id); }

    public static final class Focus extends Item {
        public final RoadWitch witch;
        public Focus(Properties properties, RoadWitch witch) { super(properties); this.witch=witch; }
    }

    public static @Nullable RoadWitch worn(Player p) {
        if (!(p.getOffhandItem().getItem() instanceof Focus focus) || p.isSpectator()
                || CrownItem.isWearingCrown(p) || Speed.wearsGoggles(p)) return null;
        return focus.witch;
    }

    public static boolean isRio(LivingEntity entity) {
        return entity instanceof Player player && worn(player) == RIO
                || entity instanceof WanderingWitch witch && witch.identity() == RIO;
    }

    public static @Nullable RoadWitch byId(String id) {
        if (id.isEmpty()) return null;
        for (var witch : IDENTITIES) if (witch.id.equals(id)) return witch;
        return null;
    }

    public static RoadWitch ofSpell(Spell spell) {
        for (var witch : IDENTITIES) if (witch.wheel.contains(spell)) return witch;
        throw new IllegalArgumentException(spell.id());
    }
}
