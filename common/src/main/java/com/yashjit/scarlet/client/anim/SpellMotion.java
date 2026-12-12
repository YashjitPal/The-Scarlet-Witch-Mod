package com.yashjit.scarlet.client.anim;

import com.yashjit.scarlet.magic.Magic;
import com.yashjit.scarlet.magic.MagicState;
import com.yashjit.scarlet.magic.Spell;
import net.minecraft.world.entity.player.Player;

/** Resolve the spell that actually fired, even when the player has since switched wheel slots. */
public enum SpellMotion {
    REST, TRACE, SHELTER, INVOKE, DEAL, POUR, STRUM;

    private static final Spell[] TAPS = java.util.Arrays.stream(Spell.values()).filter(s -> s.input() == Spell.Input.TAP).toArray(Spell[]::new);

    public static SpellMotion of(Player player, double now) {
        MagicState state = Magic.state(player);
        if (pulse(state, now) <= 0) return REST;
        for (Spell spell : TAPS) {
            if (state.readyAt(spell) - spell.cooldown() != state.lastCastAt()) continue;
            return switch (spell) {
                case ACE_OF_SWORDS, HIGH_PRIESTESS, THREE_OF_PENTACLES, REVERSED_TOWER, WHEEL_OF_FORTUNE, DEATH_REVERSED -> DEAL;
                case CAUSTIC_SPLASH, HEALING_DRAUGHT, MOONWATER, SLEEPING_MIST, QUICKSILVER, UNBINDING_BATH -> POUR;
                case EMBER_CHORD, COUNTERMELODY, RING_OF_FIRE, CINDER_STEP -> STRUM;
                case WARDING_VERSE, BALLAD_WARD -> SHELTER;
                case THORN_KNIFE, REAPING_TOUCH, GREEN_BIND -> TRACE;
                case GRAVE_BLOOM, WILD_GROWTH, DEATHS_HARVEST -> INVOKE;
                case WEAVE, RUNE_TRAP, WITCH_RUNE, TRANSMUTE, MEND, GROUND_INTO_GLUE, STOP_MOVING, GO_TO_SLEEP, BINDING, MALEDICTION -> TRACE;
                case AEGIS, FATE, GLAMOUR, DOUBLE, DREAMBIND -> SHELTER;
                case WAYGATE, DEMIURGE, RUNIC_DOMAIN, WITCHES_ROAD, FAMILIAR, NIGHTMARE, SECOND_SIGHT, WITCH_SIGHT -> INVOKE;
                default -> REST;
            };
        }
        return REST;
    }

    public static float pulse(MagicState state, double now) {
        float age = (float) (now - state.lastCastAt());
        return Ease.pulse(age / 16F, 0, 1);
    }
}
