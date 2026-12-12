package com.yashjit.scarlet.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.yashjit.scarlet.client.entity.RoadPortalView;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class RoadConnectionMixin {
    @Shadow private ClientLevel.ClientLevelData levelData;
    @Shadow private net.minecraft.client.multiplayer.LevelLoadTracker levelLoadTracker;
    @Shadow protected abstract void notifyPlayerLoaded();
    @WrapOperation(method = "handleRespawn", at = @At(value = "NEW", target = "net/minecraft/client/multiplayer/ClientLevel"))
    private ClientLevel scarlet$useWarmWorld(ClientPacketListener listener, ClientLevel.ClientLevelData data,
            net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension,
            net.minecraft.core.Holder<net.minecraft.world.level.dimension.DimensionType> type, int radius, int simulation,
            net.minecraft.client.renderer.extract.LevelExtractor extractor, boolean debug, long seed, int seaLevel,
            Operation<ClientLevel> original, @Share("road") LocalBooleanRef crossing) {
        var warm = RoadPortalView.promote(dimension);
        if (warm == null) return original.call(listener,data,dimension,type,radius,simulation,extractor,debug,seed,seaLevel);
        crossing.set(true);
        levelData = warm.getLevelData();
        levelData.setDifficulty(data.getDifficulty());
        levelData.setDifficultyLocked(data.isDifficultyLocked());
        warm.getChunkSource().updateViewRadius(radius);
        warm.setServerSimulationDistance(simulation);
        return warm;
    }

    @Group(name="roadTerrain", min=1, max=1)
    @WrapWithCondition(method = "handleRespawn", require=0, at = @At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/ClientPacketListener;startWaitingForNewLevel(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/client/gui/screens/LevelLoadingScreen$Reason;)V"))
    private boolean scarlet$needsTerrain(ClientPacketListener listener, LocalPlayer player, ClientLevel level,
            LevelLoadingScreen.Reason reason, @Share("road") LocalBooleanRef crossing) {
        return !crossing.get();
    }

    // NeoForge passes the origin and destination to its dimension loading-screen event.
    @Group(name="roadTerrain", min=1, max=1)
    @WrapWithCondition(method = "handleRespawn", require=0, at = @At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/ClientPacketListener;startWaitingForNewLevel(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/client/gui/screens/LevelLoadingScreen$Reason;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/resources/ResourceKey;)V"))
    private boolean scarlet$needsNeoForgeTerrain(ClientPacketListener listener, LocalPlayer player, ClientLevel level,
            LevelLoadingScreen.Reason reason, net.minecraft.resources.ResourceKey<?> origin,
            net.minecraft.resources.ResourceKey<?> destination, @Share("road") LocalBooleanRef crossing) {
        return !crossing.get();
    }

    @Inject(method = "handleRespawn", at = @At("RETURN"))
    private void scarlet$finishCrossing(ClientboundRespawnPacket packet, CallbackInfo ci, @Share("road") LocalBooleanRef crossing) {
        if (crossing.get()) {
            RoadPortalView.placeVisitor(net.minecraft.client.Minecraft.getInstance().player);
            levelLoadTracker = null;
            notifyPlayerLoaded();
        }
    }
}
