package com.yashjit.scarlet.client.magic;

import com.yashjit.scarlet.client.anim.CastGestures;
import com.yashjit.scarlet.client.anim.Meditation;
import com.yashjit.scarlet.client.anim.PoseBlends;
import com.yashjit.scarlet.client.costume.CostumeView;
import com.yashjit.scarlet.client.hex.Founding;
import com.yashjit.scarlet.client.anim.SpellMotion;
import com.yashjit.scarlet.magic.Magic;
import com.yashjit.scarlet.magic.MagicState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;

/**
 * How strongly magic shows on a player's arms: the costume's steady glow, flaring on every strike, burning while the
 * shield is held or a mind is, smoldering while levitating and pouring out while founding a Hex or sat dreamwalking.
 * Magic only appears while it is being used, so a crown alone shows nothing until you cast.
 */
public final class MagicVisuals {

    /** How strongly magic wreathes the hands of someone sat dreamwalking, and of the body they leave. */
    public static final float MEDITATING = 0.7F;

    private MagicVisuals() {
    }

    public static float casting(Player player, float partial) {
        MagicState state = Magic.state(player);
        double now = player.level().getGameTime() + partial;
        float recent = SpellMotion.pulse(state, now);
        float held = state.channeling() ? Math.clamp((float) (now - state.channelStart() + 1) / 4, 0, 1) : 0;
        return Math.max(Math.max(recent, held), Math.max(Founding.lift(player, now), CastGestures.flare(player, player.getMainArm(), now)));
    }

    public static float armIntensity(Player player, HumanoidArm arm, float partialTick) {
        CostumeView view = CostumeView.of(player, partialTick);
        float costume = view != null ? view.magicIntensity() : 0.0F;
        if (com.yashjit.scarlet.magic.WiccanSpells.ascended(player))
            costume = view != null && view.transforming() ? view.magicIntensity() : 0.19F + 0.62F * casting(player, partialTick);
        else if (com.yashjit.scarlet.magic.Magic.state(player).channeling(com.yashjit.scarlet.magic.Spell.ARC_BEAM)) costume = 0.9F;
        double now = player.level().getGameTime() + partialTick;
        if (com.yashjit.scarlet.magic.Magic.state(player).channeling(com.yashjit.scarlet.magic.Spell.SIPHON)) costume = 0.92F;
        float reach = Math.clamp(CastGestures.extension(player, arm, now), 0.0F, 1.0F);
        float cast = 0.35F * reach + CastGestures.flare(player, arm, now);
        PoseBlends.Blend blend = PoseBlends.of(player);
        float held = Math.max(Math.max(0.85F * blend.shield, 0.5F * blend.levitate), Math.max(0.9F * Founding.lift(player, now), 0.8F * blend.control));
        held = Math.max(held, MEDITATING * Meditation.sit(player, now));
        return Math.min(1.0F, Math.max(costume, Math.max(cast, held)));
    }
}
