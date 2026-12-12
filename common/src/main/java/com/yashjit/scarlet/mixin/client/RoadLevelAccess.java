package com.yashjit.scarlet.mixin.client;

import java.util.Deque;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.prediction.BlockStatePredictionHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientLevel.class)
public interface RoadLevelAccess {
    @Accessor("lightUpdateQueue") Deque<Runnable> scarlet$lightUpdates();
    @Accessor("blockStatePredictionHandler") BlockStatePredictionHandler scarlet$predictions();
}
