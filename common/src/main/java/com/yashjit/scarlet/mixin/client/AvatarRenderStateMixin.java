package com.yashjit.scarlet.mixin.client;

import com.yashjit.scarlet.client.anim.CastPoseState;
import com.yashjit.scarlet.client.anim.SpellMotion;
import com.yashjit.scarlet.client.costume.SpeedLook;
import com.yashjit.scarlet.client.costume.WandaDetails;
import com.yashjit.scarlet.player.WandaAppearance;
import com.yashjit.scarlet.client.costume.WiccanWardrobe;
import com.yashjit.scarlet.player.WiccanOutfit;
import com.yashjit.scarlet.player.SpeedAppearance;
import com.yashjit.scarlet.player.VisionAppearance;
import com.yashjit.scarlet.player.RoadAppearance;
import com.yashjit.scarlet.client.costume.RoadWardrobe;
import org.jspecify.annotations.Nullable;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AvatarRenderState.class)
abstract class AvatarRenderStateMixin implements CastPoseState, SpeedLook.Pose, com.yashjit.scarlet.client.costume.AgathaLook.Pose,
        com.yashjit.scarlet.client.costume.CostumeRendering.VisionState, RoadWardrobe.State, WandaDetails.State, WiccanWardrobe.Preview {
    @Unique private @Nullable RoadAppearance scarlet$road;
    @Override public @Nullable RoadAppearance scarlet$roadAppearance() { return scarlet$road; }
    @Override public void scarlet$setRoadAppearance(@Nullable RoadAppearance value) { scarlet$road = value; }
    @Unique private @Nullable WiccanOutfit scarlet$wiccanPreview;
    @Override public @Nullable WiccanOutfit scarlet$wiccanPreview() { return scarlet$wiccanPreview; }
    @Override public void scarlet$setWiccanPreview(WiccanOutfit outfit) { scarlet$wiccanPreview = outfit; }
    @Unique private @Nullable WandaAppearance scarlet$preview;
    @Unique private boolean scarlet$wandaHair;
    @Override public @Nullable WandaAppearance scarlet$preview() { return scarlet$preview; }
    @Override public void scarlet$setPreview(WandaAppearance value) { scarlet$preview = value; }
    @Override public boolean scarlet$wandaHair() { return scarlet$wandaHair; }
    @Override public void scarlet$setWandaHair(boolean value) { scarlet$wandaHair = value; }
    @Unique private @Nullable VisionAppearance scarlet$vision;
    @Override public @Nullable VisionAppearance scarlet$visionAppearance() { return scarlet$vision; }
    @Override public void scarlet$setVisionAppearance(@Nullable VisionAppearance value) { scarlet$vision = value; }
    @Unique private boolean scarlet$agathaHair;
    @Unique private SpellMotion scarlet$motion = SpellMotion.REST;
    @Unique private float scarlet$gesture, scarlet$weaving, scarlet$spin;
    @Override public SpellMotion scarlet$motion() { return scarlet$motion; }
    @Override public float scarlet$gesture() { return scarlet$gesture; }
    @Override public float scarlet$weaving() { return scarlet$weaving; }
    @Override public float scarlet$spin() { return scarlet$spin; }
    @Override public void scarlet$setSorcery(SpellMotion motion, float gesture, float weaving, float spin) {
        scarlet$motion = motion;
        scarlet$gesture = gesture;
        scarlet$weaving = weaving;
        scarlet$spin = spin;
    }
    @Override public boolean scarlet$agathaHair() { return scarlet$agathaHair; }
    @Override public void scarlet$setAgathaHair(boolean visible) { scarlet$agathaHair = visible; }
    @Unique private float scarlet$goggles;
    @Unique private float scarlet$goggleReach;
    @Unique private float scarlet$stride;
    @Unique private boolean scarlet$speedSuit;
    @Unique private SpeedAppearance scarlet$speedAppearance = SpeedAppearance.DEFAULT;
    @Override public SpeedAppearance scarlet$speedAppearance() { return scarlet$speedAppearance; }
    @Override public void scarlet$setSpeedAppearance(SpeedAppearance appearance) { scarlet$speedAppearance = appearance; }

    @Override public float scarlet$goggles() { return scarlet$goggles; }
    @Override public float scarlet$goggleReach() { return scarlet$goggleReach; }
    @Override public float scarlet$stride() { return scarlet$stride; }
    @Override public boolean scarlet$speedSuit() { return scarlet$speedSuit; }

    @Override
    public void scarlet$setSpeed(float goggles, float reach, float stride, boolean dressed) {
        scarlet$goggles = goggles;
        scarlet$goggleReach = reach;
        scarlet$stride = stride;
        scarlet$speedSuit = dressed;
    }

    @Unique
    private float scarlet$rightStrike;

    @Unique
    private float scarlet$leftStrike;

    @Unique
    private float scarlet$shield;

    @Unique
    private float scarlet$recoil;

    @Unique
    private float scarlet$levitate;

    @Unique
    private float scarlet$lean;

    @Unique
    private float scarlet$burst;

    @Unique
    private float scarlet$gather;

    @Unique
    private float scarlet$hold;

    @Unique
    private float scarlet$tear;

    @Unique
    private float scarlet$spread;

    @Unique
    private float scarlet$found;

    @Unique
    private float scarlet$control;

    @Unique
    private float scarlet$beam;

    @Unique
    private boolean scarlet$beamRight;

    @Unique
    private float scarlet$raise;

    @Unique
    private float scarlet$read;

    @Unique
    private float scarlet$sit;

    @Unique
    private float scarlet$lift;

    @Unique
    private float scarlet$meditationOffset;

    @Unique
    private float scarlet$seatHip;

    @Override
    public float scarlet$seatHip() {
        return scarlet$seatHip;
    }

    @Override
    public void scarlet$setSeatHip(float hip) {
        scarlet$seatHip = hip;
    }

    @Override
    public float scarlet$sit() {
        return scarlet$sit;
    }

    @Override
    public float scarlet$lift() {
        return scarlet$lift;
    }

    @Override
    public float scarlet$meditationOffset() {
        return scarlet$meditationOffset;
    }

    @Override
    public void scarlet$setMeditation(float sit, float lift, float offset) {
        scarlet$sit = sit;
        scarlet$lift = lift;
        scarlet$meditationOffset = offset;
    }

    @Override
    public float scarlet$read() {
        return scarlet$read;
    }

    @Override
    public void scarlet$setRead(float read) {
        scarlet$read = read;
    }

    @Override
    public float scarlet$beam() {
        return scarlet$beam;
    }

    @Override
    public boolean scarlet$beamRight() {
        return scarlet$beamRight;
    }

    @Override
    public float scarlet$raise() {
        return scarlet$raise;
    }

    @Override
    public void scarlet$setBeam(float beam, boolean right, float raise) {
        scarlet$beam = beam;
        scarlet$beamRight = right;
        scarlet$raise = raise;
    }

    @Override
    public float scarlet$found() {
        return scarlet$found;
    }

    @Override
    public float scarlet$control() {
        return scarlet$control;
    }

    @Override
    public void scarlet$setControl(float control) {
        scarlet$control = control;
    }

    @Override
    public void scarlet$setFound(float found) {
        scarlet$found = found;
    }

    @Override
    public float scarlet$tear() {
        return scarlet$tear;
    }

    @Override
    public float scarlet$spread() {
        return scarlet$spread;
    }

    @Override
    public float scarlet$burst() {
        return scarlet$burst;
    }

    @Override
    public float scarlet$gather() {
        return scarlet$gather;
    }

    @Override
    public float scarlet$hold() {
        return scarlet$hold;
    }

    @Override
    public float scarlet$rightStrike() {
        return scarlet$rightStrike;
    }

    @Override
    public float scarlet$leftStrike() {
        return scarlet$leftStrike;
    }

    @Override
    public float scarlet$shield() {
        return scarlet$shield;
    }

    @Override
    public float scarlet$recoil() {
        return scarlet$recoil;
    }

    @Override
    public float scarlet$levitate() {
        return scarlet$levitate;
    }

    @Override
    public float scarlet$lean() {
        return scarlet$lean;
    }

    @Override
    public void scarlet$set(float rightStrike, float leftStrike, float shield, float recoil, float levitate, float lean, float burst, float gather,
                            float hold, float tear, float spread) {
        scarlet$hold = hold;
        scarlet$tear = tear;
        scarlet$spread = spread;
        scarlet$rightStrike = rightStrike;
        scarlet$leftStrike = leftStrike;
        scarlet$shield = shield;
        scarlet$recoil = recoil;
        scarlet$levitate = levitate;
        scarlet$lean = lean;
        scarlet$burst = burst;
        scarlet$gather = gather;
    }
}
