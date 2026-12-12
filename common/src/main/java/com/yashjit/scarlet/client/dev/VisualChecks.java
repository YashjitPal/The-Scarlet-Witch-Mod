package com.yashjit.scarlet.client.dev;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.yashjit.scarlet.client.anim.CastGestures;
import com.yashjit.scarlet.client.anim.PoseBlends;
import com.yashjit.scarlet.client.costume.CostumeView;
import com.yashjit.scarlet.client.fx.ShockwaveFx;
import com.yashjit.scarlet.client.magic.Hands;
import com.yashjit.scarlet.client.render.PixelSprite;
import com.yashjit.scarlet.client.render.Pixels;
import com.yashjit.scarlet.crown.CrownStyle;
import com.yashjit.scarlet.network.MagicEventPayload;
import com.yashjit.scarlet.platform.Services;
import com.yashjit.scarlet.player.ScarletPlayerData;
import com.yashjit.scarlet.registry.ScarletItems;
import com.yashjit.scarlet.player.VisionForm;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import org.joml.Vector3f;

final class VisualChecks {
    private static Player previousCaster;
    private static double sampleTime;
    private VisualChecks() {}

    static void craftVision(ServerPlayer player, VisionForm form) {
        var core = switch (form) {
            case MIND -> ScarletItems.MIND_STONE.get();
            case WHITE -> Items.QUARTZ;
            case QUEST -> ScarletItems.HORTON_SOURCE_CODE.get();
        };
        var lining = switch (form) {
            case MIND, QUEST -> Items.WOOL.yellow();
            case WHITE -> Items.WOOL.white();
        };
        var v = new ItemStack(ScarletItems.VIBRANIUM_INGOT.get());
        var grid = CraftingInput.of(3, 3, List.of(v, new ItemStack(core), v, v, new ItemStack(lining), v,
                ItemStack.EMPTY, v, ItemStack.EMPTY));
        var recipe = player.level().recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, player.level()).orElseThrow();
        player.setItemSlot(EquipmentSlot.CHEST, recipe.value().assemble(grid));
        require(VisionForm.worn(player) == form, form.id);
    }

    static void startPortalCast(Minecraft mc) {
        previousCaster = mc.player;
        sampleTime = mc.level.getGameTime() + 4;
        ShockwaveFx.onEvent(new MagicEventPayload(previousCaster.getId(), MagicEventPayload.SHOCKWAVE_GATHER, previousCaster.position()));
        require(ShockwaveFx.gather(previousCaster, sampleTime) > 0, "shockwave charging before portal");
    }

    static void finishPortalCast(Minecraft mc) {
        require(previousCaster.level() != mc.level && ShockwaveFx.gather(previousCaster, sampleTime) == 0, "old shockwave after portal");
        previousCaster = null;
    }

    static void equipment(Minecraft mc, boolean brooch, boolean wings) {
        var state = (AvatarRenderState) mc.getEntityRenderDispatcher().extractEntity(mc.player, 1);
        require(state.headEquipment.is(Items.IRON_HELMET), "helmet");
        require(wings ? state.chestEquipment.is(Items.ELYTRA)
                : brooch ? state.chestEquipment.isEmpty() : state.chestEquipment.is(Items.IRON_CHESTPLATE), "chest");
        require(brooch ? state.legsEquipment.isEmpty() : state.legsEquipment.is(Items.IRON_LEGGINGS), "leggings");
        require(brooch ? state.feetEquipment.isEmpty() : state.feetEquipment.is(Items.IRON_BOOTS), "boots");
    }

    static void crown(Minecraft mc, boolean visible) {
        var state = (AvatarRenderState) mc.getEntityRenderDispatcher().extractEntity(mc.player, 1);
        require(com.yashjit.scarlet.crown.CrownItem.isWearingCrown(mc.player) == visible, "crown equipment");
        require(state.headItem.isEmpty() != visible, "equipped crown visibility=" + visible);
    }

    static void bladeHand(Minecraft mc, boolean equipped) {
        var state = (AvatarRenderState) mc.getEntityRenderDispatcher().extractEntity(mc.player, 1);
        var held = mc.player.getMainArm() == HumanoidArm.RIGHT ? state.rightHandItemStack : state.leftHandItemStack;
        require(equipped ? held.is(ScarletItems.THORN_BLADE.get()) : held.isEmpty(), "Rio hand with blade equipped=" + equipped);
    }

    static void hand(Minecraft mc) {
        require(Hands.drawnPalm(mc.player, HumanoidArm.RIGHT) != null, "freshly rendered palm");
        var replacement = new ArmorStand(mc.level, mc.player.getX(), mc.player.getY(), mc.player.getZ());
        replacement.setId(mc.player.getId());
        require(Hands.drawnPalm(replacement, HumanoidArm.RIGHT) == null, "reused entity ID");
        require(CostumeView.handColor(mc.player, CostumeView.of(mc.player, 1)) == Pixels.Ramp.ROSE, "Jen's hand color");
    }

    static void spellDepth(Minecraft mc) {
        var pose = new PoseStack().last();
        var forward = mc.gameRenderer.mainCamera().forwardVector();
        for (float distance : new float[]{-1, 0.75F, 5}) {
            Vector3f point = new Vector3f(forward).mul(distance);
            PixelSprite sprite = PixelSprite.inWorld(pose, point.x, point.y, point.z);
            sprite.cell(0, 0, -1, 1);
            if (distance < 0) {
                require(sprite.count() == 0, "sprite behind camera");
                continue;
            }
            try (var bytes = new ByteBufferBuilder(128)) {
                var quads = new BufferBuilder(bytes, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_COLOR);
                sprite.draw(quads);
                try (var mesh = quads.buildOrThrow()) {
                    var data = mesh.vertexBuffer();
                    var vertex = new Vector3f(data.getFloat(0), data.getFloat(4), data.getFloat(8));
                    require(Math.abs(vertex.dot(forward) - distance) < 0.001F, "sprite depth " + distance);
                }
            }
        }
        var camera = mc.gameRenderer.mainCamera();
        var right = new Vector3f(camera.leftVector()).negate();
        Vector3f inside = new Vector3f(forward).mul(2).fma(0.035F, right).fma(0.02F, camera.upVector());
        Vector3f outside = new Vector3f(forward).mul(-1).fma(0.035F, right).fma(-0.01F, camera.upVector());
        for (boolean reverse : new boolean[]{false, true}) {
            PixelSprite sprite = PixelSprite.inWorld(pose, 0, 0, 0);
            sprite.line(reverse ? outside : inside, reverse ? inside : outside, -1, 1, 1);
            int width = sprite.count();
            require(width >= 30 && width <= 36, "continuous clipped line, reverse=" + reverse + ", cells=" + width);
            sprite.line(reverse ? inside : outside, reverse ? outside : inside, -1, 1, 1);
            require(sprite.count() == width, "same cells in either direction");
            try (var bytes = new ByteBufferBuilder(4096)) {
                var quads = new BufferBuilder(bytes, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_COLOR);
                sprite.draw(quads);
                try (var mesh = quads.buildOrThrow()) {
                    var data = mesh.vertexBuffer();
                    float closest = Float.MAX_VALUE, farthest = 0;
                    for (int i = 0; i < width; i++) {
                        int offset = 4 * i * DefaultVertexFormat.POSITION_COLOR.getVertexSize();
                        float z = new Vector3f(data.getFloat(offset), data.getFloat(offset+4), data.getFloat(offset+8)).dot(forward);
                        closest = Math.min(closest, z);
                        farthest = Math.max(farthest, z);
                    }
                    require(Math.abs(closest - Camera.PROJECTION_Z_NEAR) < 0.001F && farthest > 0.5F, "clipped line depth");
                }
            }
        }
        PixelSprite hidden = new PixelSprite(pose, outside.x, outside.y, outside.z);
        hidden.line(outside, new Vector3f(outside).mul(2), -1, 1, 1);
        require(hidden.count() == 0, "line entirely behind camera");
        hidden.line(new Vector3f(outside).fma(10000, right), inside, -1, 1, 1);
        require(hidden.count() > 0 && hidden.count() <= 513, "bounded camera crossing");
    }

    static void replacement(Minecraft mc) {
        var previous = new RemotePlayer(mc.level, mc.player.getGameProfile());
        var replacement = new RemotePlayer(mc.level, mc.player.getGameProfile());
        previous.setId(Integer.MAX_VALUE - 1);
        replacement.setId(previous.getId());
        var arm = HumanoidArm.RIGHT;
        long now = mc.level.getGameTime();
        PoseBlends.of(previous).lean = 60;
        CastGestures.predict(previous, arm, now);
        require(CastGestures.extension(previous, arm, now + 3) > 0.9F, "original casting gesture");
        require(PoseBlends.of(replacement).lean == 0, "fresh flight pose after replacement");
        require(CastGestures.extension(replacement, arm, now + 3) == 0, "fresh casting pose after replacement");
        previous.setItemSlot(EquipmentSlot.HEAD, ScarletItems.WICCAN_CROWN.get().getDefaultInstance());
        Services.PLAYER_DATA.set(previous, ScarletPlayerData.DEFAULT.withSuited(true, now - 100));
        require(CostumeView.of(previous, 1).style() == CrownStyle.WICCAN, "original costume");
        Services.PLAYER_DATA.set(replacement, ScarletPlayerData.DEFAULT.withSuited(true, now - 100));
        require(CostumeView.of(replacement, 1).style() == CrownStyle.WITCH, "fresh costume after replacement");
    }

    private static void require(boolean pass, String detail) {
        if (!pass) throw new IllegalStateException("Visual regression: " + detail);
    }
}
