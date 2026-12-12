package com.yashjit.scarlet.client.costume;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.client.platform.ClientPlatform;
import com.yashjit.scarlet.magic.RoadWitch;
import com.yashjit.scarlet.player.RioForm;
import com.yashjit.scarlet.player.RoadAppearance.Outfit;
import java.util.EnumMap;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Accessories fit both player widths and the slim coven NPC. UV bands are cloth, lining, metal and glass. */
public final class RoadAttire extends HumanoidModel<HumanoidRenderState> {
    public final Identifier texture;
    private final ModelPart drape;
    private final ModelPart hair;
    private final ModelPart leftFold;
    private final ModelPart rightFold;

    private RoadAttire(ModelPart root, String name) {
        super(root);
        drape = body.getChild("drape");
        hair = head.hasChild("hair") ? head.getChild("hair") : null;
        leftFold = drape.hasChild("veil_fold-1") ? drape.getChild("veil_fold-1") : null;
        rightFold = drape.hasChild("veil_fold1") ? drape.getChild("veil_fold1") : null;
        texture = Scarlet.id("textures/entity/costume/road/" + name + "_details.png");
    }

    private static ModelLayerLocation location(RoadWitch witch) {
        return new ModelLayerLocation(Scarlet.id("attire/" + witch.id), "main");
    }

    static void register(ClientPlatform platform) {
        for (var witch : RoadWitch.values()) platform.registerLayerDefinition(location(witch), () -> layer(witch));
        for (var outfit : NEW_LOOKS) platform.registerLayerDefinition(outfitLayer(outfit), () -> tailored(outfit));
        for (var form : new RioForm[]{RioForm.CROWNED,RioForm.VEILED})
            platform.registerLayerDefinition(deathLayer(form), () -> finale(form));
    }

    private static ModelLayerLocation deathLayer(RioForm form) {
        return new ModelLayerLocation(Scarlet.id("attire/rio_" + form.id),"main");
    }

    private static final java.util.List<Outfit> NEW_LOOKS = java.util.List.of(Outfit.APRON, Outfit.MOONWATER,
            Outfit.TOUR, Outfit.FIREWATCH, Outfit.SALON, Outfit.STARGAZER, Outfit.TAILCOAT);

    private static ModelLayerLocation outfitLayer(Outfit outfit) {
        return new ModelLayerLocation(Scarlet.id("attire/" + outfit.getSerializedName()), "main");
    }

    public record Wardrobe(EnumMap<RoadWitch,RoadAttire> models, RoadAttire crowned, RoadAttire veiled, EnumMap<Outfit,RoadAttire> tailored) {
        public RoadAttire get(Outfit outfit) {
            return switch (outfit) {
                case CROWNED -> crowned;
                case VEILED -> veiled;
                default -> tailored.getOrDefault(outfit, models.get(outfit.witch));
            };
        }
        public RoadAttire get(RoadWitch witch, RioForm form) {
            if (witch == RoadWitch.RIO && form != RioForm.GREEN) return form == RioForm.VEILED ? veiled : crowned;
            return models.get(witch);
        }
    }

    public static Wardrobe bake(EntityModelSet set) {
        var models = new EnumMap<RoadWitch,RoadAttire>(RoadWitch.class);
        for (var witch : RoadWitch.values()) models.put(witch,new RoadAttire(set.bakeLayer(location(witch)),witch.id));
        var tailored = new EnumMap<Outfit,RoadAttire>(Outfit.class);
        for (var outfit : NEW_LOOKS)
            tailored.put(outfit, new RoadAttire(set.bakeLayer(outfitLayer(outfit)), outfit.getSerializedName()));
        return new Wardrobe(models,new RoadAttire(set.bakeLayer(deathLayer(RioForm.CROWNED)),"rio_final"),
                new RoadAttire(set.bakeLayer(deathLayer(RioForm.VEILED)),"rio_final"), tailored);
    }

    private static CubeListBuilder box(int v, float x, float y, float z, float w, float h, float depth) {
        return CubeListBuilder.create().texOffs(0,v).addBox(x,y,z,w,h,depth);
    }

    private static LayerDefinition tailored(Outfit outfit) {
        var mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        var root = mesh.getRoot().clearRecursively();
        var body = root.getChild("body");
        var head = root.getChild("head");
        var drape = body.addOrReplaceChild("drape", CubeListBuilder.create(), PartPose.offset(0, 0, 2.75F));
        switch (outfit) {
            case APRON -> {
                body.addOrReplaceChild("bib", box(0,-2.65F,0,-0.4F,5.3F,7,0.6F), PartPose.offset(0,1.1F,-2.65F));
                body.addOrReplaceChild("pocket", box(16,-2.7F,0,-0.6F,4.4F,2.8F,0.9F)
                        .texOffs(0,32).addBox(-1.7F,-1.7F,-0.2F,0.65F,2,0.4F), PartPose.offset(0,6.2F,-2.95F));
                body.addOrReplaceChild("tincture", box(48,-0.85F,0,-0.8F,1.7F,2.3F,1.6F)
                        .texOffs(0,32).addBox(-0.48F,-0.85F,-0.45F,0.96F,1,0.9F), PartPose.offset(3.45F,9,-2.92F));
                drape.addOrReplaceChild("bow",box(16,-2.3F,0,0,4.6F,1.2F,1)
                        .texOffs(0,16).addBox(-1.2F,1,0.2F,1.3F,5.6F,0.7F), PartPose.offsetAndRotation(0,8,0,0,0,0.12F));
            }
            case MOONWATER -> {
                for (int side : new int[]{-1,1}) {
                    var arm = root.getChild(side < 0 ? "right_arm" : "left_arm");
                    arm.addOrReplaceChild("silk_cuff",box(16,-2.15F,0,-2.3F,4.3F,2.2F,4.6F),
                            PartPose.offset(side,7.4F,0));
                    drape.addOrReplaceChild("stole"+side,box(0,-1.65F,0,0,3.3F,11,0.8F)
                            .texOffs(0,16).addBox(-1.1F,11,0,2.2F,3.8F,0.7F), PartPose.offsetAndRotation(side*2.5F,0,0,0.08F,0,-side*0.07F));
                }
                body.addOrReplaceChild("pearl",box(48,-0.65F,0,-0.5F,1.3F,1.6F,0.8F),PartPose.offset(0,3.4F,-2.95F));
            }
            case TOUR -> {
                for (int side : new int[]{-1,1}) {
                    var arm = root.getChild(side < 0 ? "right_arm" : "left_arm");
                    var fringe = box(16,-2,-0.3F,-2.35F,4,1.35F,4.7F);
                    for (int i=0;i<3;i++) fringe.texOffs(0,32).addBox(side*1.85F-0.3F,0.9F,-2+i*1.55F,0.6F,2+i%2,0.65F);
                    arm.addOrReplaceChild("fringed_epaulet",fringe,PartPose.offset(side,-1.8F,0));
                }
                body.addOrReplaceChild("strap",box(0,-0.65F,0,-0.45F,1.3F,11,0.9F),
                        PartPose.offsetAndRotation(-3.2F,0,-2.85F,0,0,-0.60F));
            }
            case FIREWATCH -> {
                body.addOrReplaceChild("storm_collar",box(0,-4.2F,-0.8F,1,8.4F,2,1.8F)
                        .texOffs(0,16).addBox(-4.2F,-0.8F,-1.8F,1.1F,1.9F,3)
                        .texOffs(0,16).addBox(3.1F,-0.8F,-1.8F,1.1F,1.9F,3),PartPose.ZERO);
                for (int side : new int[]{-1,1})
                    body.addOrReplaceChild("utility_pocket"+side,box(0,-1.5F,0,-0.65F,3,2.6F,1.3F)
                            .texOffs(0,32).addBox(-1.5F,0,-0.8F,3,0.6F,0.45F),PartPose.offset(side*2.5F,8,-2.7F));
            }
            case SALON -> {
                body.addOrReplaceChild("fur",box(16,-4.65F,-0.55F,-2.75F,9.3F,1.4F,5.5F),PartPose.ZERO);
                for (int side : new int[]{-1,1}) {
                    body.addOrReplaceChild("lapel"+side,box(16,-0.9F,0,-0.5F,1.8F,4.4F,1),
                            PartPose.offsetAndRotation(side*2.5F,0.4F,-2.75F,0,0,side*0.44F));
                    drape.addOrReplaceChild("stole"+side,box(16,-1.15F,0,0,2.3F,8,0.8F)
                            .texOffs(0,32).addBox(-0.85F,8,0,1.7F,1,0.6F),PartPose.offset(side*2.9F,0.3F,0));
                }
                head.addOrReplaceChild("comb",box(32,-1.2F,0,0,2.4F,1.1F,0.7F)
                        .texOffs(0,48).addBox(-0.6F,-1,0.1F,1.2F,1.3F,0.55F),PartPose.offsetAndRotation(3.3F,-7.5F,-3.4F,0,0,0.55F));
            }
            case STARGAZER -> {
                head.addOrReplaceChild("folded_cap",box(0,-4.4F,-8.6F,-4.4F,8.8F,1.2F,8.8F)
                        .texOffs(0,16).addBox(-3.2F,-10.3F,-2.95F,6.4F,2.1F,6)
                        .texOffs(0,0).addBox(-2,-11.65F,-1.7F,4.4F,1.6F,3.8F)
                        .texOffs(0,32).addBox(1.2F,-11.9F,-0.8F,2.3F,1,1.6F),PartPose.ZERO);
                drape.addOrReplaceChild("star_chart",box(0,-4.45F,0,0,8.9F,8.5F,0.8F)
                        .texOffs(0,16).addBox(-3.5F,8.5F,0,7,3,0.7F)
                        .texOffs(0,32).addBox(-1.7F,11.5F,0,3.4F,1,0.7F),PartPose.ZERO);
            }
            case TAILCOAT -> {
                for (int side : new int[]{-1,1}) {
                    body.addOrReplaceChild("velvet_lapel"+side,box(16,-0.85F,0,-0.45F,1.7F,5.4F,0.8F),
                            PartPose.offsetAndRotation(side*2.65F,0,-2.6F,0,0,side*0.44F));
                    drape.addOrReplaceChild("coat_tail"+side,box(0,-1.9F,0,0,3.8F,7,0.8F)
                            .texOffs(0,16).addBox(-1.36F,7,0,2.72F,3.7F,0.7F)
                            .texOffs(0,0).addBox(-0.68F,10.7F,0,1.36F,1.6F,0.65F),
                            PartPose.offsetAndRotation(side*2,9,0,0.08F,0,-side*0.065F));
                }
                body.addOrReplaceChild("mourning_rose",box(48,-0.85F,0,-0.55F,1.7F,1.4F,1)
                        .texOffs(0,32).addBox(-0.2F,1.35F,0,0.45F,1.3F,0.4F),PartPose.offsetAndRotation(-2.65F,1.45F,-3.15F,0,0,-0.3F));
            }
            default -> throw new IllegalArgumentException(outfit.toString());
        }
        return LayerDefinition.create(mesh,64,64);
    }

    private static LayerDefinition finale(RioForm form) {
        var mesh = HumanoidModel.createMesh(CubeDeformation.NONE,0);
        var root = mesh.getRoot().clearRecursively();
        var head = root.getChild("head");
        var body = root.getChild("body");
        var drape = body.addOrReplaceChild("drape",CubeListBuilder.create(),PartPose.offset(0,0,2.85F));
        boolean veil = form == RioForm.VEILED;
        float brim = veil ? 4.85F : 4.38F;
        head.addOrReplaceChild("diadem",box(32,-brim,-8.52F,-brim,2*brim,0.68F,0.68F)
                .texOffs(0,32).addBox(-0.8F,-7.90F,-brim+0.06F,1.6F,0.44F,0.53F)
                .texOffs(4,32).addBox(-brim,-8.5F,brim-0.6F,2*brim,0.54F,0.62F),PartPose.ZERO);
        var breastplate = CubeListBuilder.create().texOffs(28,0).addBox(-8,0,0,16,15,1);
        body.addOrReplaceChild("breastplate",breastplate,PartPose.offset(0,0.38F,-3.03F).scaled(0.5F));
        body.addOrReplaceChild("backplate",breastplate,
                PartPose.offsetAndRotation(0,0.38F,2.94F,0,Mth.PI,0).scaled(0.5F));
        body.addOrReplaceChild("girdle",box(32,-4.11F,8.92F,-2.56F,8.22F,1.19F,5.12F)
                .texOffs(6,32).addBox(-0.67F,7.68F,-2.71F,1.34F,1.32F,0.63F),PartPose.ZERO);
        for (int side : new int[]{-1,1}) {
            head.addOrReplaceChild("circlet"+side,box(32,-0.31F,-8.50F,-brim+0.58F,0.62F,0.61F,2*brim-1.08F),
                    PartPose.offset(side*(brim-0.32F),0,0));
            var briar = head.addOrReplaceChild("briar"+side,box(32,-0.72F,-1.55F,-0.47F,1.44F,1.8F,0.94F)
                            .texOffs(3,32).addBox(-0.58F,-2.19F,-0.40F,1.16F,0.7F,0.80F),
                    PartPose.offsetAndRotation(side*1.45F,-8.32F,-brim+0.35F,0.24F,-side*0.16F,side*0.64F));
            briar.addOrReplaceChild("hook",box(32,-0.41F,-0.88F,-0.33F,0.82F,1.04F,0.66F)
                            .texOffs(2,32).addBox(-0.21F,-1.33F,-0.24F,0.42F,0.49F,0.48F),
                    PartPose.offsetAndRotation(0,-2.04F,0,0.19F,0,-side*1.08F));
            body.addOrReplaceChild("shoulder_leaf"+side,box(32,-2.3F,-0.55F,-1,4.6F,1.1F,2.8F),
                    PartPose.offsetAndRotation(side*3,-0.32F,-1,0,-side*0.3F,-side*0.24F));
            body.addOrReplaceChild("side_seam"+side,box(32,-0.28F,1,-2.64F,0.56F,3.8F,5.28F),
                    PartPose.offset(side*3.84F,0,0));
            drape.addOrReplaceChild("skirt"+side,box(0,-1.9F,0,0,3.8F,11,0.8F)
                    .texOffs(0,16).addBox(-1.3F,11,0,2.6F,2.5F,0.7F),
                    PartPose.offsetAndRotation(side*2.25F,9,0,0.12F,side*0.23F,-side*0.08F));
            if (veil) {
                body.addOrReplaceChild("mantle_shoulder"+side,box(0,-2.65F,-0.55F,-2.7F,5.3F,1.25F,5.9F)
                        .texOffs(0,16).addBox(-2.4F,0.67F,1.65F,4.8F,1.3F,1.3F),
                        PartPose.offsetAndRotation(side*3.45F,-0.35F,0,0,0,side*0.20F));
                head.addOrReplaceChild("temple"+side,box(0,-0.55F,-8.25F,-4.7F,1.1F,9.5F,9.3F),
                        PartPose.offsetAndRotation(side*4.55F,0,0,0,0,-side*0.06F));
                head.addOrReplaceChild("hood_rim"+side,box(16,-0.4F,-6.5F,-0.5F,0.8F,7.8F,1),
                        PartPose.offsetAndRotation(side*4.1F,-0.55F,-4.65F,0.05F,0,-side*0.10F));
                drape.addOrReplaceChild("veil_fold"+side,box(0,-2.15F,0,0,4.3F,12.2F,0.9F)
                        .texOffs(0,16).addBox(-1.75F,12.2F,0,3.5F,6,0.85F)
                        .texOffs(0,0).addBox(-1,18.2F,0,2,2.5F,0.7F),
                        PartPose.offsetAndRotation(side*2.15F,-0.4F,1.35F,0.13F,-side*0.21F,-side*0.065F));
                body.addOrReplaceChild("front_veil"+side,box(0,-1.15F,0,-0.5F,2.3F,8.5F,0.95F)
                        .texOffs(0,16).addBox(-0.65F,8.4F,-0.3F,1.3F,2.8F,0.6F),
                        PartPose.offsetAndRotation(side*3.8F,0,-2.3F,0.04F,-side*0.23F,-side*0.09F));
            }
        }
        if (veil) {
            drape.addOrReplaceChild("mantle_spine",box(0,-3.98F,0.3F,0.5F,7.96F,13.2F,1)
                    .texOffs(0,16).addBox(-3.56F,13.4F,0.52F,7.12F,6.1F,0.85F)
                    .texOffs(0,0).addBox(-2.68F,19.4F,0.55F,5.36F,2.6F,0.65F),
                    PartPose.offsetAndRotation(0,0,0,0.13F,0,0));
            head.addOrReplaceChild("hood",box(0,-4.85F,-8.85F,-4.55F,9.7F,1,9.8F)
                    .texOffs(0,16).addBox(-4.8F,-7.85F,4.45F,9.6F,9,1),PartPose.ZERO);
            for (int side : new int[]{-1,1}) {
                head.addOrReplaceChild("hood_brow"+side,box(16,-2.1F,-0.5F,-0.65F,4.2F,1,1.3F),
                        PartPose.offsetAndRotation(side*2.55F,-8.05F,-4.5F,0,0,side*0.21F));
            }
        } else {
            var hair = head.addOrReplaceChild("hair",CubeListBuilder.create(),PartPose.ZERO);
            for (int side : new int[]{-1,1}) {
                hair.addOrReplaceChild("lock"+side,CubeListBuilder.create()
                                .texOffs(32,48).addBox(-0.65F,0,-1.7F,1.3F,7.4F,3.4F)
                                .texOffs(34,48).addBox(-0.55F,7.35F,-0.8F,1.1F,3.4F,2.1F),
                        PartPose.offsetAndRotation(side*4,-6.5F,1.8F,0.12F,0,-side*0.055F));
            }
            hair.addOrReplaceChild("fall",CubeListBuilder.create()
                            .texOffs(32,48).addBox(-3.65F,0,-0.4F,7.3F,6.3F,1.2F)
                            .texOffs(36,48).addBox(-2.8F,6.25F,-0.3F,5.6F,3,1),
                    PartPose.offsetAndRotation(0,-4.4F,4.18F,0.12F,0,0));
        }
        return LayerDefinition.create(mesh,64,64);
    }

    private static LayerDefinition layer(RoadWitch witch) {
        var mesh = HumanoidModel.createMesh(CubeDeformation.NONE,0);
        var root = mesh.getRoot().clearRecursively();
        var body = root.getChild("body");
        var head = root.getChild("head");
        var drape = body.addOrReplaceChild("drape",CubeListBuilder.create(),PartPose.offset(0,0,2.7F));
        switch (witch) {
            case LILIA -> {
                body.addOrReplaceChild("shawl",box(0,-4.6F,-0.3F,-2.8F,9.2F,2.3F,5.6F),PartPose.ZERO);
                body.addOrReplaceChild("fold",box(0,-1,0,-0.5F,2,7,1),PartPose.offsetAndRotation(0,0,-2.9F,0,0,-0.62F));
                body.addOrReplaceChild("deck",box(16,-1.7F,0,-0.7F,3.4F,3.3F,1.5F)
                        .texOffs(0,32).addBox(-1.4F,-0.35F,-0.55F,2.8F,0.6F,1),PartPose.offsetAndRotation(3,9,-2.5F,0,0,-0.12F));
                for (int i=-2; i<=2; i++) {
                    int length = 10 - 2*Math.abs(i);
                    drape.addOrReplaceChild("fringe"+i,box(0,-0.84F,0,0,1.7F,length,0.8F)
                            .texOffs(0,32).addBox(-0.5F,length,0,1,1.3F,0.7F),PartPose.offset(i*1.7F,1,0));
                }
            }
            case ALICE -> {
                for (int side : new int[]{-1,1}) {
                    body.addOrReplaceChild("lapel"+side,box(16,-0.9F,-1.1F,-0.55F,1.8F,5.8F,1.1F),
                            PartPose.offsetAndRotation(side*2.3F,0.1F,-2.65F,-0.10F,0,side*0.38F));
                }
                body.addOrReplaceChild("amulet",box(32,-1,-1,-0.5F,2,2,1)
                        .texOffs(0,48).addBox(-0.53F,-0.53F,-0.72F,1.06F,1.06F,0.4F),PartPose.offsetAndRotation(0,4,-3,0,0,0.785F));
                drape.addOrReplaceChild("jacket_yoke",box(0,-4.25F,-0.4F,0,8.5F,3.4F,0.7F),PartPose.ZERO);
                body.addOrReplaceChild("belt",box(16,-4.3F,8.5F,-2.7F,8.6F,1.4F,5.4F)
                        .texOffs(0,32).addBox(-1.1F,8.45F,-3,2.2F,1.5F,0.5F),PartPose.ZERO);
            }
            case JEN -> {
                body.addOrReplaceChild("sash",box(16,-4.4F,8.6F,-2.7F,8.8F,1.5F,5.4F),PartPose.ZERO);
                for (int i=0; i<3; i++) {
                    float y = i==1 ? 0.65F : 0;
                    body.addOrReplaceChild("bottle"+i,box(48,-0.8F,0,0,1.6F,2.4F,1.4F)
                            .texOffs(6,48).addBox(-0.47F,-0.6F,0.25F,0.94F,0.8F,0.9F)
                            .texOffs(0,32).addBox(-0.5F,-1,0.2F,1,0.45F,1),PartPose.offsetAndRotation(-3.1F+i*2,9.2F+y,-3.9F,0,0,(i-1)*0.12F));
                }
                drape.addOrReplaceChild("wrap",box(0,-3.8F,0,0,7.6F,4,0.65F),PartPose.ZERO);
                drape.addOrReplaceChild("sash_end",box(16,-1,0,0,2,7.5F,0.8F),PartPose.offsetAndRotation(3.4F,9.2F,0,0,0,-0.08F));
            }
            case RIO -> {
                head.addOrReplaceChild("hood_crown",box(0,-4.85F,-9,-4.9F,9.7F,1.1F,9.8F),PartPose.ZERO);
                head.addOrReplaceChild("hood_back",box(0,-4.8F,-8,4.4F,9.6F,8.8F,1.1F),PartPose.ZERO);
                for (int side : new int[]{-1,1}) {
                    head.addOrReplaceChild("hood_fold"+side,box(0,-0.5F,-8,-4.7F,1,8.5F,9.3F),
                            PartPose.offset(side*4.55F,0,0));
                    drape.addOrReplaceChild("panel"+side,box(0,-1.8F,0,0,3.6F,13,0.9F)
                            .texOffs(0,16).addBox(-1.3F,13,0,2.6F,3,0.8F),
                            PartPose.offsetAndRotation(side*2,0.8F,0,0,0,-side*0.08F));
                }
                body.addOrReplaceChild("throat_clasp",box(32,-0.85F,-0.8F,-0.55F,1.7F,1.6F,1.1F),
                        PartPose.offsetAndRotation(0,1.25F,-2.8F,0,0,0.72F));
            }
        }
        return LayerDefinition.create(mesh,64,64);
    }

    @Override public void setupAnim(HumanoidRenderState state) {
        super.setupAnim(state);
        float stride = Math.min(1,state.walkAnimationSpeed);
        drape.xRot = 0.08F + stride*(0.23F+0.10F*Mth.cos(state.walkAnimationPos*0.65F))
                + 0.018F*Mth.sin(state.ageInTicks*0.09F);
        if (hair != null) hair.visible = !(state instanceof net.minecraft.client.renderer.entity.state.AvatarRenderState);
        if (leftFold != null && rightFold != null) {
            float ripple = stride * 0.09F * Mth.sin(state.walkAnimationPos * 0.58F)
                    + 0.023F * Mth.sin(state.ageInTicks * 0.085F);
            leftFold.xRot += ripple;
            rightFold.xRot -= ripple;
        }
    }
}
