package com.yashjit.scarlet.fabric;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.command.ScarletCommands;
import com.yashjit.scarlet.event.ScarletEvents;
import com.yashjit.scarlet.fabric.platform.FabricPlayerDataService;
import com.yashjit.scarlet.network.ScarletNetwork;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public final class ScarletFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        Scarlet.init();
        net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.modifyOutputEvent(net.minecraft.world.item.CreativeModeTabs.SPAWN_EGGS)
                .register(output -> com.yashjit.scarlet.registry.ScarletItems.WITCH_EGGS.forEach(egg -> output.accept(egg.get())));
        FabricPlayerDataService.bootstrap();
        ScarletNetwork.registerPayloads(new FabricPayloadRegistry());

        ServerTickEvents.START_SERVER_TICK.register(ScarletEvents::onServerTickStart);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ScarletEvents.onServerTick(server);
            server.getPlayerList().getPlayers().forEach(ScarletEvents::onPlayerTick);
        });
        ServerEntityEvents.EQUIPMENT_CHANGE.register(ScarletEvents::onEquipmentChange);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(ScarletEvents::allowDamage);
        CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> ScarletCommands.register(dispatcher));
    }
}
