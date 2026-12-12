package com.yashjit.scarlet.client.costume;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/**
 * Posed exactly like the player. The head stays bare so the face and crown show, and the costume's outer layer is
 * always drawn regardless of the player's skin customization settings.
 */
public final class CostumeModel extends PlayerModel {
    private final boolean roadOutfit;

    public CostumeModel(ModelPart root, boolean slim) {
        this(root, slim, false);
    }

    CostumeModel(ModelPart root, boolean slim, boolean roadOutfit) {
        super(root, slim);
        this.roadOutfit = roadOutfit;
        if (roadOutfit) {
            for (int i = 0; i < 3; i++) head.getChild("quiff_" + i).skipDraw = true;
        }
    }

    @Override
    public void setupAnim(AvatarRenderState state) {
        super.setupAnim(state);
        var speed = (SpeedLook.Pose) state;
        this.head.visible = roadOutfit || (speed.scarlet$speedSuit() && speed.scarlet$speedAppearance().hair());
        this.hat.visible = this.head.visible;
        this.jacket.visible = true;
        this.leftSleeve.visible = true;
        this.rightSleeve.visible = true;
        this.leftPants.visible = true;
        this.rightPants.visible = true;
    }
}
