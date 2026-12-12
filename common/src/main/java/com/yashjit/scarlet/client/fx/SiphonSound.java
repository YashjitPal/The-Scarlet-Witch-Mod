package com.yashjit.scarlet.client.fx;

import com.yashjit.scarlet.magic.Magic;
import com.yashjit.scarlet.magic.Spell;
import com.yashjit.scarlet.registry.ScarletSounds;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/** One recording for each drain. Other players hear its positional mono mix. */
public final class SiphonSound extends AbstractTickableSoundInstance {
    private static final Map<Player, SiphonSound> VOICES = new IdentityHashMap<>();
    private static final float PLAY_VOLUME = 0.85F;
    private static final int RELEASE_TICKS = 24;
    private final Player caster;
    private int releaseTicks;

    private SiphonSound(Player caster, boolean own) {
        super((own ? ScarletSounds.AGATHA_SIPHON_STEREO : ScarletSounds.AGATHA_SIPHON).get(),
                SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.caster = caster;
        relative = own;
        if (own) attenuation = SoundInstance.Attenuation.NONE;
        volume = PLAY_VOLUME;
        follow();
    }

    public static void update(Minecraft minecraft) {
        var manager = minecraft.getSoundManager();
        VOICES.values().removeIf(sound -> {
            if (sound.caster.level() != minecraft.level || sound.caster.isRemoved()) {
                sound.stop();
                manager.stop(sound);
                return true;
            }
            return sound.isStopped() || !manager.isActive(sound) && !sound.draining();
        });
        if (minecraft.level == null || minecraft.isPaused()) return;
        for (Player player : minecraft.level.players()) {
            if (!VOICES.containsKey(player) && player.isAlive() && Magic.state(player).channeling(Spell.SIPHON)) {
                SiphonSound sound = new SiphonSound(player, player == minecraft.getCameraEntity());
                VOICES.put(player, sound);
                manager.play(sound);
            }
        }
    }

    private boolean draining() {
        return caster.isAlive() && Magic.state(caster).channeling(Spell.SIPHON);
    }

    private void follow() {
        if (relative) return;
        x = caster.getX();
        y = caster.getEyeY() - 0.25;
        z = caster.getZ();
    }

    @Override
    public void tick() {
        follow();
        if (!draining()) {
            float remaining = 1F - ++releaseTicks / (float) RELEASE_TICKS;
            volume = PLAY_VOLUME * remaining * remaining * (3F - 2F * remaining);
            if (releaseTicks >= RELEASE_TICKS) stop();
        }
    }
}
