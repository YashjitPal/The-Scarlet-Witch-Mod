package com.yashjit.scarlet.neoforge.platform;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.darkhold.Corruption;
import com.yashjit.scarlet.darkhold.DreamwalkState;
import com.yashjit.scarlet.magic.MagicState;
import com.yashjit.scarlet.magic.TrialClothing;
import com.yashjit.scarlet.platform.PlayerDataService;
import com.yashjit.scarlet.player.ScarletPlayerData;
import java.util.function.Supplier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class NeoForgePlayerDataService implements PlayerDataService {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Scarlet.MOD_ID);
    private static final Supplier<AttachmentType<TrialClothing>> TRIAL_CLOTHING=ATTACHMENTS.register("trial_clothing",
            () -> AttachmentType.builder(() -> TrialClothing.NONE).serialize(TrialClothing.CODEC.fieldOf("look")).sync(TrialClothing.STREAM_CODEC).build());
    @Override public TrialClothing trialClothing(Player p) { return p.getData(TRIAL_CLOTHING); }
    @Override public void setTrialClothing(Player p,TrialClothing look) { p.setData(TRIAL_CLOTHING,look); }

    private static final Supplier<AttachmentType<ScarletPlayerData>> PLAYER_DATA = ATTACHMENTS.register("player_data",
            () -> AttachmentType.builder(() -> ScarletPlayerData.DEFAULT)
                    .serialize(ScarletPlayerData.MAP_CODEC)
                    .sync(ScarletPlayerData.STREAM_CODEC)
                    .build());

    private static final Supplier<AttachmentType<MagicState>> MAGIC = ATTACHMENTS.register("magic",
            () -> AttachmentType.builder(() -> MagicState.DEFAULT)
                    .serialize(MagicState.MAP_CODEC)
                    .sync(MagicState.STREAM_CODEC)
                    .build());

    private static final Supplier<AttachmentType<Corruption>> CORRUPTION = ATTACHMENTS.register("corruption",
            () -> AttachmentType.builder(() -> Corruption.NONE)
                    .serialize(Corruption.MAP_CODEC)
                    .sync(Corruption.STREAM_CODEC)
                    .copyOnDeath()
                    .build());

    private static final Supplier<AttachmentType<DreamwalkState>> DREAMWALK = ATTACHMENTS.register("dreamwalk",
            () -> AttachmentType.builder(() -> DreamwalkState.NONE)
                    .serialize(DreamwalkState.MAP_CODEC)
                    .copyOnDeath()
                    .build());

    @Override
    public ScarletPlayerData get(Player player) {
        return player.getData(PLAYER_DATA);
    }

    @Override
    public void set(Player player, ScarletPlayerData data) {
        player.setData(PLAYER_DATA, data);
    }

    @Override
    public MagicState magic(Player player) {
        return player.getData(MAGIC);
    }

    @Override
    public void setMagic(Player player, MagicState state) {
        player.setData(MAGIC, state);
    }

    @Override
    public Corruption corruption(Player player) {
        return player.getData(CORRUPTION);
    }

    @Override
    public void setCorruption(Player player, Corruption corruption) {
        player.setData(CORRUPTION, corruption);
    }

    @Override
    public DreamwalkState dreamwalk(Player player) {
        return player.getData(DREAMWALK);
    }

    @Override
    public void setDreamwalk(Player player, DreamwalkState state) {
        player.setData(DREAMWALK, state);
    }
}
