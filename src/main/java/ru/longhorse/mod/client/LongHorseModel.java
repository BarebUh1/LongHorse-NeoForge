package ru.longhorse.mod.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import ru.longhorse.mod.LongHorseEntity;

/** A bodyless Long Horse: only a segmented, animated neck and horse skull. */
public class LongHorseModel extends EntityModel<LongHorseEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath("longhorse", "long_horse"), "main");

    private final ModelPart neckBase, neckMiddle, neckTop, head, muzzle, leftEar, rightEar;

    public LongHorseModel(ModelPart root) {
        super(root);
        neckBase = root.getChild("neck_base");
        neckMiddle = neckBase.getChild("neck_middle");
        neckTop = neckMiddle.getChild("neck_top");
        head = neckTop.getChild("head");
        muzzle = head.getChild("muzzle");
        leftEar = head.getChild("left_ear");
        rightEar = head.getChild("right_ear");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition base = root.addOrReplaceChild("neck_base",
                CubeListBuilder.create().texOffs(0, 0).addBox(-3, -24, -3, 6, 25, 6),
                PartPose.offset(0, 24, 0));
        PartDefinition middle = base.addOrReplaceChild("neck_middle",
                CubeListBuilder.create().texOffs(28, 0).addBox(-2.5F, -22, -2.5F, 5, 23, 5),
                PartPose.offset(0, -22, 0));
        PartDefinition top = middle.addOrReplaceChild("neck_top",
                CubeListBuilder.create().texOffs(50, 0).addBox(-2.5F, -19, -2.5F, 5, 20, 5),
                PartPose.offset(0, -20, 0));
        PartDefinition head = top.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 40).addBox(-4, -5, -4, 8, 9, 8),
                PartPose.offset(0, -18, -0.5F));
        head.addOrReplaceChild("muzzle",
                CubeListBuilder.create().texOffs(32, 40).addBox(-2.5F, -1, -8, 5, 5, 6),
                PartPose.ZERO);
        head.addOrReplaceChild("left_ear",
                CubeListBuilder.create().texOffs(56, 40).addBox(-3, -10, -1, 2, 6, 3),
                PartPose.ZERO);
        head.addOrReplaceChild("right_ear",
                CubeListBuilder.create().texOffs(56, 40).addBox(1, -10, -1, 2, 6, 3),
                PartPose.ZERO);
        head.addOrReplaceChild("left_eye",
                CubeListBuilder.create().texOffs(96, 96).addBox(-4.05F, -2, -2, 1, 2, 2), PartPose.ZERO);
        head.addOrReplaceChild("right_eye",
                CubeListBuilder.create().texOffs(96, 96).addBox(3.05F, -2, -2, 1, 2, 2), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(LongHorseEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        float idle = ageInTicks * 0.045F;
        float movement = Math.min(1.0F, limbSwingAmount);
        float pet = entity.getPetTicks() > 0
                ? (float)Math.sin((32 - entity.getPetTicks()) / 32.0F * Math.PI) : 0.0F;
        neckBase.xRot = 0.08F + pet * 0.18F + (float)Math.sin(idle) * 0.035F
                + (float)Math.sin(limbSwing * 0.45F) * 0.10F * movement;
        neckBase.zRot = (float)Math.sin(idle * 0.7F) * 0.045F;
        neckMiddle.xRot = -0.10F + (float)Math.sin(idle + 0.8F) * 0.055F
                + (float)Math.sin(limbSwing * 0.45F - 0.5F) * 0.14F * movement;
        neckMiddle.zRot = (float)Math.sin(idle * 0.7F + 0.7F) * 0.07F;
        neckTop.xRot = -0.08F + (float)Math.sin(idle + 1.5F) * 0.045F;
        neckTop.zRot = (float)Math.sin(idle + 1.0F) * 0.035F;
        head.yRot = netHeadYaw * ((float)Math.PI / 180F) * 0.65F + (float)Math.sin(idle * 0.55F) * 0.08F;
        head.xRot = headPitch * ((float)Math.PI / 180F) * 0.45F - pet * 0.28F
                + (float)Math.sin(idle * 0.8F) * 0.035F;
        muzzle.xRot = (float)Math.sin(idle + 1.0F) * 0.025F;
        leftEar.zRot = -0.06F + (float)Math.sin(idle * 1.7F) * 0.035F;
        rightEar.zRot = 0.06F - (float)Math.sin(idle * 1.7F) * 0.035F;
    }
}
