package com.yashjit.scarlet.fabric.test;

import com.mojang.blaze3d.platform.InputConstants;
import com.yashjit.scarlet.client.config.SettingsScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;

public final class TitleOptionsTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        context.waitForScreen(TitleScreen.class);
        context.runOnClient(client -> {
            if (client.level != null || client.player != null) {
                throw new AssertionError("Title-screen settings must work before joining a world");
            }
        });
        context.clickScreenButton("menu.options");
        context.waitForScreen(OptionsScreen.class);
        context.takeScreenshot("title-options");

        context.clickScreenButton("settings.scarlet.open");
        context.waitForScreen(SettingsScreen.class);
        context.takeScreenshot("title-scarlet-settings");

        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitForScreen(OptionsScreen.class);
        context.clickScreenButton("gui.done");
        context.waitForScreen(TitleScreen.class);
    }
}
