package com.yashjit.scarlet.client.costume;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.magic.TrialClothing;
import java.util.EnumMap;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Headpieces and overgowns share the player and coven witch skeleton. */
public final class StorybookAttire extends HumanoidModel<HumanoidRenderState> {
    public final Identifier texture;
    private final ModelPart train;
    private StorybookAttire(TrialClothing look,LayerDefinition layer) {
        super(layer.bakeRoot());
        train=body.getChild("train");
        texture=Scarlet.id("textures/entity/costume/coastal/"+look.getSerializedName()+"_details.png");
    }
    public static EnumMap<TrialClothing,StorybookAttire> bake() {
        var result=new EnumMap<TrialClothing,StorybookAttire>(TrialClothing.class);
        for(var look:TrialClothing.CRAFTABLE) {
            if (look.storybook() || look==TrialClothing.MORGUE) result.put(look,new StorybookAttire(look,layer(look)));
        }
        return result;
    }
    private static CubeListBuilder box(int band,float x,float y,float z,float w,float h,float d) {
        return CubeListBuilder.create().texOffs(0,band*24).addBox(x,y,z,w,h,d);
    }
    private static LayerDefinition layer(TrialClothing look) {
        var mesh=HumanoidModel.createMesh(CubeDeformation.NONE,0);
        var root=mesh.getRoot().clearRecursively();
        var head=root.getChild("head");
        var body=root.getChild("body");
        var train=body.addOrReplaceChild("train",CubeListBuilder.create(),PartPose.offset(0,.6F,2.9F));
        switch(look) {
            case MORGUE -> {
                body.addOrReplaceChild("overlap",box(0,-4.25F,1.2F,-2.55F,8.5F,10.6F,.65F),PartPose.ZERO);
                body.addOrReplaceChild("neck_binding",box(1,-2.4F,.15F,-2.8F,4.8F,.75F,.6F),PartPose.ZERO);
                for(int side:new int[]{-1,1}) {
                    var arm=root.getChild(side<0?"right_arm":"left_arm");
                    arm.addOrReplaceChild("loose_sleeve",box(0,side<0?-3.45F:-1.2F,-1.75F,-2.4F,4.65F,5.9F,4.8F),PartPose.ZERO);
                    arm.addOrReplaceChild("cuff",box(1,side<0?-3.55F:-1.3F,3.65F,-2.5F,4.85F,1,5),PartPose.ZERO);
                    var leg=root.getChild(side<0?"right_leg":"left_leg");
                    leg.addOrReplaceChild("skirt",box(0,-2.25F,-.2F,-2.55F,4.5F,6.9F,5.15F),PartPose.ZERO);
                    leg.addOrReplaceChild("hem",box(1,-2.35F,6.2F,-2.62F,4.7F,.9F,5.3F),PartPose.ZERO);
                    body.addOrReplaceChild("waist_tie"+side,box(2,-1.7F,-.5F,0,3.4F,1,1),
                            PartPose.offsetAndRotation(side*1.5F,7.7F,2.25F,0,0,side*.23F));
                }
                body.addOrReplaceChild("knot",box(2,-.8F,7.25F,2.35F,1.6F,1.45F,1.05F),PartPose.ZERO);
                body.addOrReplaceChild("pocket",box(3,1,6,-2.95F,2.7F,3.2F,.65F),PartPose.ZERO);
            }
            case GLINDA -> {
                head.addOrReplaceChild("circlet",box(1,-4.65F,-8.7F,-4.65F,9.3F,1.7F,9.3F),PartPose.ZERO);
                for(int i=0;i<8;i++) {
                    float a=(float)(i*Math.PI/4);
                    var point=head.addOrReplaceChild("crown_point"+i,CubeListBuilder.create(),PartPose.offsetAndRotation(
                            (float)Math.sin(a)*4.35F,-8,(float)Math.cos(a)*4.35F,-.15F,a,0));
                    float height=(i%2==0?4.7F:3.3F)+(i==4?.9F:0);
                    for(int side:new int[]{-1,1}) {
                        point.addOrReplaceChild("filigree"+side,box(1,-.34F,-height,0,.68F,height,.7F),
                                PartPose.offsetAndRotation(side*.98F,0,0,0,0,-side*.20F));
                    }
                    point.addOrReplaceChild("crystal",box(3,-.65F,-.65F,-.36F,1.3F,1.3F,.85F),
                            PartPose.offsetAndRotation(0,-height,0,0,0,.785F));
                }
                // Broad overlapping folds give the hem cut corners in plan view.
                for(int i=0;i<5;i++) {
                    float w=4.25F+i*.63F,d=2.8F+i*.46F,y=9.2F+i*2.7F;
                    int band=i==4?2:0;
                    body.addOrReplaceChild("petticoat"+i,box(band,-w,y,-d+.98F,w*2,2.85F,d*2-1.96F)
                            .addBox(1.15F-w,y+.04F,-d,w*2-2.3F,2.79F,d*2),PartPose.ZERO);
                }
                for(int side:new int[]{-1,1}) {
                    body.addOrReplaceChild("petal"+side,box(0,-1.45F,0,-.42F,2.9F,8.5F,.84F)
                            .texOffs(0,24).addBox(-.8F,8.45F,-.4F,1.6F,1.15F,.8F),
                            PartPose.offsetAndRotation(side*2.25F,10,-2.82F,-.19F,side*.12F,-side*.18F));
                }
                body.addOrReplaceChild("star_brooch",box(3,-.8F,-.8F,-.45F,1.6F,1.6F,.9F),
                        PartPose.offsetAndRotation(0,3.2F,-2.58F,0,0,.785F));
                train.addOrReplaceChild("bow",box(1,-2.65F,0,0,5.3F,1.5F,1.3F)
                        .texOffs(0,48).addBox(-1.55F,1,.2F,3.1F,10.5F,.75F),PartPose.offsetAndRotation(0,9,.55F,.13F,0,0));
                for(int side:new int[]{-1,1}) root.getChild(side<0?"right_arm":"left_arm").addOrReplaceChild("puff",
                        box(0,-2.6F,-2.5F,-2.6F,5.2F,3.8F,5.2F),PartPose.offset(side*.8F,0,0));
            }
            case MALEFICENT -> {
                head.addOrReplaceChild("cap",box(0,-4.45F,-8.6F,-4.45F,8.9F,2.4F,8.9F),PartPose.ZERO);
                for(int side:new int[]{-1,1}) {
                    var horn=head.addOrReplaceChild("horn"+side,box(0,-1.65F,-4,-1.55F,3.3F,4.5F,3.1F),
                            PartPose.offsetAndRotation(side*3,-7.8F,.4F,-.25F,0,side*.48F));
                    var ridge=horn.addOrReplaceChild("ridge",box(1,-1.35F,-3.6F,-1.25F,2.7F,3.9F,2.5F),
                            PartPose.offsetAndRotation(0,-3.7F,0,.52F,0,-side*.68F));
                    ridge.addOrReplaceChild("tip",box(0,-.8F,-3.5F,-.75F,1.6F,3.8F,1.5F),
                            PartPose.offsetAndRotation(0,-3.3F,0,-.48F,0,-side*.22F));
                    horn.addOrReplaceChild("ribs",box(1,-1.76F,-1.4F,-1.65F,3.52F,.55F,3.3F)
                            .addBox(-1.72F,-3.1F,-1.61F,3.44F,.52F,3.22F),PartPose.ZERO);
                    ridge.addOrReplaceChild("ridge_ring",box(0,-1.45F,-2.2F,-1.36F,2.9F,.5F,2.72F),PartPose.ZERO);
                    body.addOrReplaceChild("collar"+side,box(2,-1.8F,-5,-.55F,3.6F,6,1.1F),
                            PartPose.offsetAndRotation(3.4F*side,1,1.4F,-.22F,0,side*.48F));
                    body.addOrReplaceChild("wing"+side,box(0,-2,-6,0,4,6.2F,.9F)
                            .texOffs(0,48).addBox(-1.5F,-5.3F,-.24F,3,5.1F,.35F),
                            PartPose.offsetAndRotation(side*3.7F,.4F,1.8F,-.34F,side*.27F,side*.44F));
                    train.addOrReplaceChild("wing_fold"+side,box(0,-2.9F,0,0,5.8F,13,.95F)
                            .texOffs(0,48).addBox(-2.5F,12.95F,0,5,5,.85F)
                            .texOffs(0,0).addBox(-1.5F,17.9F,.1F,3,2.8F,.72F),
                            PartPose.offsetAndRotation(side*1.9F,0,0,.09F,side*.10F,-side*.11F));
                }
                body.addOrReplaceChild("throat_jewel",box(3,-.85F,-.85F,-.55F,1.7F,1.7F,1.1F),
                        PartPose.offsetAndRotation(0,3.6F,-2.7F,0,0,.785F));
            }
            case WICKED -> {
                head.addOrReplaceChild("brim",box(0,-7.3F,-.55F,-4.8F,14.6F,.9F,9.6F)
                        .addBox(-5.8F,-.51F,-6.4F,11.6F,.82F,12.8F)
                        .addBox(-3.9F,-.48F,-7,7.8F,.76F,14),PartPose.offsetAndRotation(0,-7.2F,0,.065F,0,-.105F));
                var cone=head.addOrReplaceChild("cone",box(0,-4,-5,-3.8F,8,5.2F,7.6F)
                        .texOffs(0,24).addBox(-4.1F,-1.2F,-3.9F,8.2F,1.4F,7.8F),PartPose.offset(0,-7.6F,0));
                var bend=cone.addOrReplaceChild("bend",box(0,-2.65F,-4,-2.6F,5.3F,4.4F,5.2F),
                        PartPose.offsetAndRotation(0,-4.8F,0,-.08F,0,.20F));
                bend.addOrReplaceChild("tip",box(0,-1.3F,-3.6F,-1.3F,2.6F,3.9F,2.6F),
                        PartPose.offsetAndRotation(0,-3.8F,0,.12F,0,.44F));
                cone.addOrReplaceChild("buckle",box(3,-1.1F,-.95F,-.28F,2.2F,1.9F,.56F)
                        .texOffs(0,24).addBox(-.59F,-.48F,-.35F,1.18F,.96F,.15F),PartPose.offset(.65F,-.58F,-4));
                for(int side:new int[]{-1,1}) {
                    body.addOrReplaceChild("lapel"+side,box(2,-.58F,0,-.3F,1.16F,6,.6F),
                            PartPose.offsetAndRotation(side*2.6F,.3F,-2.56F,0,0,side*.32F));
                    train.addOrReplaceChild("riding_tail"+side,box(0,-2.3F,0,0,4.6F,8,1)
                            .addBox(-1.9F,7.9F,0,3.8F,3.8F,.85F),
                            PartPose.offsetAndRotation(side*2.2F,9.2F,0,.12F,side*.14F,-side*.11F));
                    var leg=root.getChild(side<0?"right_leg":"left_leg");
                    leg.addOrReplaceChild("boot_cuff",box(1,-2.26F,5.8F,-2.26F,4.52F,1.15F,4.52F),PartPose.ZERO);
                }
                body.addOrReplaceChild("waistcoat",box(1,-4.28F,8.8F,-2.4F,8.56F,1.3F,4.8F)
                        .texOffs(0,72).addBox(-.95F,8.75F,-2.65F,1.9F,1.45F,.5F),PartPose.ZERO);
            }
            case HAG -> {
                head.addOrReplaceChild("hood",box(0,-4.95F,-9.1F,-4.95F,9.9F,1.8F,10)
                        .addBox(-4.95F,-7.4F,3.4F,9.9F,8.2F,1.7F),PartPose.ZERO);
                for(int side:new int[]{-1,1}) {
                    head.addOrReplaceChild("cowl"+side,box(0,-.7F,-7.4F,-4.85F,1.4F,8.5F,9.2F),
                            PartPose.offset(side*4.35F,0,0));
                    head.addOrReplaceChild("silver_lock"+side,box(1,-.65F,-3.4F,-4.75F,1.3F,7.1F,1.25F),
                            PartPose.offsetAndRotation(side*3.4F,0,0,0,0,-side*.09F));
                }
                body.addOrReplaceChild("shawl",box(0,-5,-.5F,-2.7F,10,4.5F,5.4F),PartPose.ZERO);
                head.addOrReplaceChild("hood_peak",box(0,-2.8F,-1,-2.7F,5.6F,1.5F,5.4F)
                        .addBox(-1.65F,-1.8F,-1.1F,3.3F,1.15F,3.7F),PartPose.offsetAndRotation(.5F,-8.8F,1.1F,.16F,0,.11F));
                for(int side:new int[]{-1,1}) {
                    body.addOrReplaceChild("shawl_edge"+side,box(2,-1.9F,0,-.5F,3.8F,5.3F,1),
                            PartPose.offsetAndRotation(side*3,.45F,-2.9F,-.10F,side*.12F,side*.45F));
                    train.addOrReplaceChild("wool_fold"+side,box(0,-2.65F,0,0,5.3F,14.5F,1)
                            .texOffs(0,48).addBox(-2,14.4F,0,4,3,.8F)
                            .texOffs(0,0).addBox(-1.6F,17.3F,.1F,2.4F,side<0?2:3.5F,.7F),
                            PartPose.offsetAndRotation(side*2.3F,0,0,.12F,side*.07F,-side*.07F));
                }
                body.addOrReplaceChild("strap",box(3,-.55F,0,-.4F,1.1F,11.2F,.8F),
                        PartPose.offsetAndRotation(3.5F,1,-2.9F,0,0,.62F));
                body.addOrReplaceChild("pouch",box(3,-2.15F,0,-1.3F,4.3F,3.4F,2.6F)
                        .texOffs(0,48).addBox(-2.25F,-.25F,-1.48F,4.5F,1.5F,2.85F)
                        .texOffs(0,24).addBox(-.35F,1,-1.6F,.7F,.8F,.4F),PartPose.offsetAndRotation(-3.7F,9.5F,-1.9F,.04F,.22F,.12F));
            }
            default -> throw new IllegalArgumentException(look.name());
        }
        return LayerDefinition.create(mesh,64,96);
    }

    @Override public void setupAnim(HumanoidRenderState state) {
        super.setupAnim(state);
        float stride=Math.min(1,state.walkAnimationSpeed);
        train.xRot=.045F+stride*(.14F+.055F*Mth.cos(state.walkAnimationPos*.64F));
        train.zRot=stride*.025F*Mth.sin(state.walkAnimationPos*.64F);
    }
}
