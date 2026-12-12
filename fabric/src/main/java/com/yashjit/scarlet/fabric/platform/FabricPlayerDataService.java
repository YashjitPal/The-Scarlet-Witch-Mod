package com.yashjit.scarlet.fabric.platform;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.darkhold.Corruption;
import com.yashjit.scarlet.darkhold.DreamwalkState;
import com.yashjit.scarlet.magic.MagicState;
import com.yashjit.scarlet.magic.TrialClothing;
import com.yashjit.scarlet.platform.PlayerDataService;
import com.yashjit.scarlet.player.ScarletPlayerData;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.world.entity.player.Player;

public final class FabricPlayerDataService implements PlayerDataService {
    private static final AttachmentType<TrialClothing> TRIAL_CLOTHING=AttachmentRegistry.create(Scarlet.id("trial_clothing"),
            builder -> builder.persistent(TrialClothing.CODEC).syncWith(TrialClothing.STREAM_CODEC,AttachmentSyncPredicate.all()));
    @Override public TrialClothing trialClothing(Player p) { return p.getAttachedOrElse(TRIAL_CLOTHING,TrialClothing.NONE); }
    @Override public void setTrialClothing(Player p,TrialClothing look) { p.setAttached(TRIAL_CLOTHING,look); }

    private static final AttachmentType<ScarletPlayerData> PLAYER_DATA = AttachmentRegistry.create(Scarlet.id("player_data"),
            builder -> builder
                    .persistent(ScarletPlayerData.CODEC)
                    .initializer(() -> ScarletPlayerData.DEFAULT)
                    .syncWith(ScarletPlayerData.STREAM_CODEC, AttachmentSyncPredicate.all()));

    private static final AttachmentType<MagicState> MAGIC = AttachmentRegistry.create(Scarlet.id("magic"),
            builder -> builder
                    .persistent(MagicState.CODEC)
                    .initializer(() -> MagicState.DEFAULT)
                    .syncWith(MagicState.STREAM_CODEC, AttachmentSyncPredicate.all()));

    private static final AttachmentType<Corruption> CORRUPTION = AttachmentRegistry.create(Scarlet.id("corruption"),
            builder -> builder
                    .persistent(Corruption.CODEC)
                    .initializer(() -> Corruption.NONE)
                    .syncWith(Corruption.STREAM_CODEC, AttachmentSyncPredicate.all())
                    .copyOnDeath());

    private static final AttachmentType<DreamwalkState> DREAMWALK = AttachmentRegistry.create(Scarlet.id("dreamwalk"),
            builder -> builder
                    .persistent(DreamwalkState.CODEC)
                    .initializer(() -> DreamwalkState.NONE)
                    .copyOnDeath());

    /**
     * Attachment types must exist on both sides before any world loads.
     */
    public static void bootstrap() {
    }

    @Override
    public ScarletPlayerData get(Player player) {
        return player.getAttachedOrElse(PLAYER_DATA, ScarletPlayerData.DEFAULT);
    }

    @Override
    public void set(Player player, ScarletPlayerData data) {
        player.setAttached(PLAYER_DATA, data);
    }

    @Override
    public MagicState magic(Player player) {
        return player.getAttachedOrElse(MAGIC, MagicState.DEFAULT);
    }

    @Override
    public void setMagic(Player player, MagicState state) {
        player.setAttached(MAGIC, state);
    }

    @Override
    public Corruption corruption(Player player) {
        return player.getAttachedOrElse(CORRUPTION, Corruption.NONE);
    }

    @Override
    public void setCorruption(Player player, Corruption corruption) {
        player.setAttached(CORRUPTION, corruption);
    }

    @Override
    public DreamwalkState dreamwalk(Player player) {
        return player.getAttachedOrElse(DREAMWALK, DreamwalkState.NONE);
    }

    @Override
    public void setDreamwalk(Player player, DreamwalkState state) {
        player.setAttached(DREAMWALK, state);
    }
}
