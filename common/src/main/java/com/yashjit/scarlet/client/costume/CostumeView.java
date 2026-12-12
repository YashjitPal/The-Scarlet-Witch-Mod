package com.yashjit.scarlet.client.costume;

import com.yashjit.scarlet.client.anim.Ease;
import com.yashjit.scarlet.client.render.Pixels;
import com.yashjit.scarlet.config.ScarletClientConfig;
import com.yashjit.scarlet.crown.CrownItem;
import com.yashjit.scarlet.crown.CrownStyle;
import com.yashjit.scarlet.entity.DreamBody;
import com.yashjit.scarlet.magic.Magic;
import com.yashjit.scarlet.magic.Spell;
import com.yashjit.scarlet.magic.WiccanSpells;
import com.yashjit.scarlet.platform.Services;
import com.yashjit.scarlet.player.ScarletPlayerData;
import com.yashjit.scarlet.player.SuitUp;
import com.yashjit.scarlet.player.Speed;
import com.yashjit.scarlet.player.WandaAppearance;
import com.yashjit.scarlet.player.WiccanOutfit;
import com.google.common.collect.MapMaker;
import java.util.Map;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

/**
 * How a player's costume looks on this frame, derived from synced state so every client animates the same way.
 *
 * @param progress how much of the costume is manifested, 0 to 1, eased
 * @param phase    how far through the current transformation, 0 to 1 (1 once settled)
 * @param suited   whether the costume is manifesting (true) or being dismissed (false)
 */
public record CostumeView(CrownStyle style, float progress, float phase, boolean suited, WandaAppearance wanda, WiccanOutfit wiccan) {

    private static final Map<Player, CrownStyle> LAST_STYLE = new MapMaker().weakKeys().makeMap();
    private static final Map<Player, WandaAppearance> LAST_WANDA = new MapMaker().weakKeys().makeMap();
    private static final Map<Player, WiccanOutfit> LAST_WICCAN = new MapMaker().weakKeys().makeMap();

    public static @Nullable CostumeView of(Player player, float partialTick) {
        if (Speed.wearsGoggles(player)) return null;
        ScarletPlayerData data = Services.PLAYER_DATA.get(player);
        CrownStyle worn = CrownItem.wornStyle(player);
        if (worn != null) {
            LAST_STYLE.put(player, worn);
            if (worn == CrownStyle.WITCH) LAST_WANDA.put(player, WandaAppearance.of(player));
            if (worn == CrownStyle.WICCAN) LAST_WICCAN.put(player, WiccanOutfit.of(player));
        }
        double elapsed = player.level().getGameTime() + partialTick - data.suitChangedAt();
        boolean suited = data.suited();
        if (WiccanSpells.ascended(player)) {
            long began = Magic.state(player).readyAt(Spell.DEMIURGE) - Spell.DEMIURGE.cooldown();
            if (began > data.suitChangedAt()) {
                suited = true;
                elapsed = player.level().getGameTime() - began + partialTick;
            }
        }
        float phase = ScarletClientConfig.get().instantTransformations ? 1.0F : (float) Math.clamp(elapsed / SuitUp.TRANSFORM_TICKS, 0.0, 1.0);
        float progress = suited ? Ease.inOutCubic(phase) : 1.0F - Ease.inOutCubic(phase);
        if (progress <= 0.001F) {
            return null;
        }
        // While dismissing after the crown was taken off, keep showing the costume it was.
        CrownStyle style = worn != null ? worn : LAST_STYLE.getOrDefault(player, CrownStyle.WITCH);
        return new CostumeView(style, progress, phase, suited, style == CrownStyle.WITCH
                ? LAST_WANDA.getOrDefault(player, WandaAppearance.DEFAULT) : WandaAppearance.DEFAULT,
                style == CrownStyle.WICCAN ? LAST_WICCAN.getOrDefault(player, WiccanOutfit.CLASSIC) : WiccanOutfit.CLASSIC);
    }

    /**
     * A dreamwalker's body wears the costume its owner had on, settled.
     */
    public static @Nullable CostumeView of(DreamBody body) {
        CrownStyle worn = CrownItem.wornStyle(body);
        return body.suited() && worn != null ? new CostumeView(worn, 1, 1, true, WandaAppearance.of(body), WiccanOutfit.of(body)) : null;
    }

    public boolean transforming() {
        return phase < 1.0F;
    }

    public boolean hexMantle(Player player) {
        if (!suited || style != CrownStyle.WITCH) return false;
        for (var hex : com.yashjit.scarlet.hex.Hexes.clientHexes()) {
            if (hex.caster().equals(player.getUUID()) && com.yashjit.scarlet.hex.HexShape.contains(hex.center(), hex.radius(), player.position())) return true;
        }
        return false;
    }

    public static Pixels.Ramp ramp(@Nullable CostumeView view) {
        return view == null ? Pixels.Ramp.CHAOS : Pixels.Ramp.of(view.style());
    }

    public static Pixels.Ramp handColor(Entity caster, @Nullable CostumeView view) {
        if (view == null || caster instanceof Player p && com.yashjit.scarlet.magic.RoadWitch.worn(p) != null) {
            return Pixels.Ramp.ofCaster(caster);
        }
        return ramp(view);
    }

    /**
     * How strongly magic wreathes the arms: a steady glow while suited, flaring through the transformation.
     */
    public float magicIntensity() {
        float settled = suited ? 0.55F : 0.0F;
        float flare = Ease.pulse(phase, 0.0F, 1.0F) * 0.6F;
        return Math.min(1.0F, progress * settled + flare);
    }
}
