package com.yashjit.scarlet.mixin.client;

import com.yashjit.scarlet.registry.ScarletBlocks;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AtmosphericFogEnvironment.class)
abstract class RoadFogMixin {
    @Unique private BlockPos scarlet$lastPos;
    @Unique private ClientLevel scarlet$level;
    @Unique private long scarlet$sampleTime;
    @Unique private float scarlet$mist;
    @Unique private float scarlet$warm;
    @Unique private float scarlet$coast;

    @Inject(method="setupFog",at=@At("RETURN"))
    private void scarlet$forestMist(FogData fog, Camera camera, ClientLevel level, float distance, DeltaTracker delta, CallbackInfo ci) {
        if(level.dimension()!=com.yashjit.scarlet.magic.WiccanMagic.ROAD) return;
        if(com.yashjit.scarlet.client.fx.DivinationWeather.fog(fog,level,camera.position())) return;
        var pos=camera.blockPosition();
        long time=level.getGameTime();
        if(time!=scarlet$sampleTime || scarlet$level!=level) {
            boolean reset=scarlet$level!=level || scarlet$lastPos==null || !scarlet$lastPos.closerThan(pos,36);
            scarlet$lastPos=pos.immutable(); scarlet$level=level; scarlet$sampleTime=time;
            int base=level.getMinY()+16;
            float violet=0,blue=0,coast=0;
            var sample=new BlockPos.MutableBlockPos();
            if(Math.abs(pos.getY()-base)<34) {
                for(int dx=-24;dx<=24;dx+=4) for(int dz=-24;dz<=24;dz+=4) {
                    float weight=(float)Math.max(0,1-Math.hypot(dx,dz)/25);
                    var floor=level.getBlockState(sample.set(pos.getX()+dx,base,pos.getZ()+dz));
                    if(floor.is(ScarletBlocks.ROAD_EMBER_LEAVES.get())) violet+=weight;
                    if(floor.is(ScarletBlocks.ROAD_INDIGO_LEAVES.get())) blue+=weight;
                    if(floor.is(ScarletBlocks.ROAD_VIOLET_LEAVES.get())) { violet+=weight*.7F; blue+=weight*.3F; }
                    if(level.getBlockState(sample.move(0,-1,0)).is(ScarletBlocks.DUNE_SAND.get())) coast+=weight;
                }
            }
            float ease=reset?1:.12F;
            float canopy=Math.clamp((violet+blue)/3F,0,1);
            scarlet$mist+=(canopy-scarlet$mist)*ease;
            scarlet$warm+=(violet/Math.max(.01F,violet+blue)-scarlet$warm)*ease;
            scarlet$coast+=(Math.clamp(coast/24F,0,1)-scarlet$coast)*ease;
        }
        float c=scarlet$coast,m=scarlet$mist*(1-c),weight=c+m;
        if(weight<.001F) return;
        fog.environmentalStart=fog.environmentalStart*(1-weight)+4*m+104*c;
        fog.environmentalEnd=fog.environmentalEnd*(1-weight)+27*m+152*c;
        fog.color.set(fog.color.x*(1-weight)+(.108F+.06F*scarlet$warm)*m+.808F*c,
                fog.color.y*(1-weight)+.125F*m+.575F*c,
                fog.color.z*(1-weight)+(.20F-.02F*scarlet$warm)*m+.37F*c,1);
    }
}
