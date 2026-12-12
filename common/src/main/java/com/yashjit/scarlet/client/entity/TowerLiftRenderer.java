package com.yashjit.scarlet.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yashjit.scarlet.entity.TowerLift;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

public final class TowerLiftRenderer extends EntityRenderer<TowerLift,TowerLiftRenderer.State> {
    private enum Finish {
        WOOD(Blocks.STRIPPED_DARK_OAK_WOOD), PANEL(Blocks.STRIPPED_MANGROVE_WOOD),
        COPPER(Blocks.CUT_COPPER.waxed().unaffected()), BRASS(Blocks.RAW_GOLD_BLOCK), DARK(Blocks.POLISHED_BLACKSTONE),
        LIGHT(Blocks.OCHRE_FROGLIGHT), GLASS(Blocks.STAINED_GLASS.cyan());
        final Block block;
        Finish(Block block) { this.block=block; }
    }
    private final BlockModelRenderState[] models = new BlockModelRenderState[Finish.values().length];
    private final Font font;
    public TowerLiftRenderer(EntityRendererProvider.Context context) {
        super(context);
        font=context.getFont();
        for (var f : Finish.values()) {
            var model=new BlockModelRenderState();
            context.getBlockModelResolver().update(model,f.block.defaultBlockState(),DisplayRenderer.BLOCK_DISPLAY_CONTEXT);
            models[f.ordinal()]=model;
        }
    }
    public static final class State extends EntityRenderState {
        float opening;
        int target,calls,nearest;
    }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(TowerLift car,State s,float partial) {
        super.extractRenderState(car,s,partial);
        s.opening=car.opening(partial); s.target=car.target(); s.calls=car.calls();
        s.nearest=Math.clamp((int)Math.round((s.y-68)/10),0,3);
    }
    @Override protected AABB getBoundingBoxForCulling(TowerLift car,float partial) {
        return car.getBoundingBox().inflate(0.2).expandTowards(0,3.4,0);
    }
    @Override public void submit(State s,PoseStack ps,SubmitNodeCollector collector,CameraRenderState camera) {
        int light=LightCoordsUtil.max(s.lightCoords,LightCoordsUtil.pack(12,0));
        box(ps,collector,Finish.COPPER,light,-2.49F,-.20F,-2.49F,4.98F,.20F,5.94F);
        box(ps,collector,Finish.DARK,light,-2.26F,.002F,-2.23F,4.52F,.008F,5.40F);
        box(ps,collector,Finish.WOOD,light,-2.12F,.012F,-2.11F,4.24F,.008F,5.14F);
        box(ps,collector,Finish.WOOD,light,-2.48F,0,-2.5F,4.96F,3.12F,.13F);
        TowerLiftTrim.BACK.face(ps,collector,light,0,1.55F,-2.366F,4.88F,3.08F,0,0);
        TowerLiftTrim.RUG.face(ps,collector,light,0,.024F,.46F,4.24F,5.14F,0,-90);
        box(ps,collector,Finish.WOOD,light,-2.49F,3.02F,-2.5F,4.98F,.16F,5.94F);
        box(ps,collector,Finish.COPPER,light,-1.68F,2.95F,-1.75F,3.36F,.07F,4.35F);
        box(ps,collector,Finish.LIGHT,LightCoordsUtil.FULL_BRIGHT,-1.52F,2.92F,-1.59F,3.04F,.05F,4.03F);
        TowerLiftTrim.LAMP.face(ps,collector,LightCoordsUtil.FULL_BRIGHT,0,2.915F,.425F,3.04F,4.03F,0,90);
        for (int side : new int[]{-1,1}) {
            float wall=side<0 ? -2.47F : 2.32F;
            box(ps,collector,Finish.WOOD,light,wall,0,-2.42F,.15F,3.04F,5.83F);
            for(int bay=0;bay<3;bay++) {
                float z=-2.22F+bay*1.81F;
                box(ps,collector,Finish.COPPER,light,side<0 ? -2.33F : 2.25F,.32F,z,.08F,2.32F,1.53F);
                box(ps,collector,Finish.PANEL,light,side<0 ? -2.26F : 2.23F,.40F,z+.08F,.035F,2.16F,1.37F);
                TowerLiftTrim.SIDE.face(ps,collector,light,side<0 ? -2.219F : 2.224F,1.48F,z+.765F,
                        1.37F,2.16F,-90*side,0);
            }
            box(ps,collector,Finish.BRASS,light,side<0 ? -2.18F : 2.09F,.91F,-2.12F,.09F,.085F,5.05F);
            float dx=side<0 ? -1.50F-1.43F*s.opening : 1.43F*s.opening;
            box(ps,collector,Finish.COPPER,light,dx,.03F,3.27F,1.50F,2.95F,.12F);
            box(ps,collector,Finish.DARK,light,dx+.12F,.30F,3.25F,1.26F,2.46F,.16F);
            box(ps,collector,Finish.PANEL,light,dx+.19F,.38F,3.23F,1.12F,1.04F,.20F);
            box(ps,collector,Finish.GLASS,light,dx+.19F,1.53F,3.22F,1.12F,1.15F,.22F);
            box(ps,collector,Finish.BRASS,light,dx+.70F,1.55F,3.20F,.035F,1.12F,.25F);
            TowerLiftTrim.DOOR.face(ps,collector,light,dx+.75F,1.50F,3.194F,1.49F,2.92F,180,0);
            TowerLiftTrim.DOOR.face(ps,collector,light,dx+.75F,1.50F,3.456F,1.49F,2.92F,0,0);
        }
        box(ps,collector,Finish.COPPER,light,-2.05F,.96F,-2.38F,4.1F,.91F,.12F);
        box(ps,collector,Finish.DARK,light,-1.98F,1.02F,-2.27F,3.96F,.79F,.07F);
        TowerLiftTrim.PANEL.face(ps,collector,light,0,1.415F,-2.197F,3.96F,.79F,0,0);
        for (int f=0;f<4;f++) {
            float x=(f-1.5F)*.9F;
            boolean lit=(s.calls & 1<<f)!=0 || f==s.nearest;
            box(ps,collector,lit ? Finish.LIGHT : Finish.COPPER,light,x-.29F,1.18F,-2.21F,.58F,.49F,.09F);
            (lit ? TowerLiftTrim.LIT_KEY : TowerLiftTrim.KEY).face(ps,collector,lit ? LightCoordsUtil.FULL_BRIGHT : light,
                    x,1.425F,-2.117F,.58F,.49F,0,0);
            label(ps,collector,x,1.55F,-2.10F,f==0 ? "L" : Integer.toString(f),.030F,0xFF251D19);
        }
        box(ps,collector,Finish.DARK,light,-.92F,2.02F,-2.37F,1.84F,.52F,.12F);
        TowerLiftTrim.INDICATOR.face(ps,collector,light,0,2.28F,-2.247F,1.84F,.52F,0,0);
        String mark=s.nearest==0 ? "L" : Integer.toString(s.nearest);
        label(ps,collector,0,2.40F,-2.23F,(s.target>s.nearest ? "^  " : s.target<s.nearest ? "v  " : "")+mark,.036F,0xFFFFDA83);
        super.submit(s,ps,collector,camera);
    }
    private void label(PoseStack ps,SubmitNodeCollector c,float x,float y,float z,String text,float scale,int color) {
        ps.pushPose(); ps.translate(x,y,z); ps.scale(scale,-scale,scale);
        c.submitText(ps,-font.width(text)/2F,0,Component.literal(text).getVisualOrderText(),false,Font.DisplayMode.POLYGON_OFFSET,
                LightCoordsUtil.FULL_BRIGHT,color,0,0);
        ps.popPose();
    }
    private void box(PoseStack ps,SubmitNodeCollector c,Finish f,int light,float x,float y,float z,float w,float h,float d) {
        ps.pushPose(); ps.translate(x,y,z); ps.scale(w,h,d);
        models[f.ordinal()].submit(ps,c,light,OverlayTexture.NO_OVERLAY,0);
        ps.popPose();
    }
}
