package com.yashjit.scarlet.mixin;

import com.yashjit.scarlet.magic.AgathaMagic;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerEntity.class)
abstract class ServerEntityMixin {
    @Shadow @Final private Entity entity;

    @Inject(method="addPairing",at=@At("TAIL"))
    private void scarlet$showLingeringAsh(ServerPlayer viewer, CallbackInfo ci) {
        AgathaMagic.syncAsh(entity,viewer);
    }
}
