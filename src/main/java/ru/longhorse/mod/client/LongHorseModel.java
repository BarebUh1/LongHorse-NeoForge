package ru.longhorse.mod.client;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import ru.longhorse.mod.LongHorseEntity;

public class LongHorseModel extends HierarchicalModel<LongHorseEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("longhorse", "long_horse"), "main");
    private final ModelPart rootPart, neckBase, neckMiddle, neckTop, head, muzzle, leftEar, rightEar, leftEye, rightEye;

    public LongHorseModel(ModelPart root) {
        super();
        rootPart = root;
        neckBase = root.getChild("neck_base");
        neckMiddle = neckBase.getChild("neck_middle");
        neckTop = neckMiddle.getChild("neck_top");
        head = neckTop.getChild("head");
        muzzle = head.getChild("muzzle");
        leftEar = head.getChild("left_ear");
        rightEar = head.getChild("right_ear");
        leftEye = head.getChild("left_eye");
        rightEye = head.getChild("right_eye");
    }

    @Override public ModelPart root() { return rootPart; }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Texture coordinates stay on the original 128x128 UV canvas.
        // The 1024x1024 atlas is an 8x high-resolution version of that same layout.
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
        head.addOrReplaceChild("muzzle", CubeListBuilder.create().texOffs(32, 40).addBox(-2.5F, -1, -8, 5, 5, 6), PartPose.ZERO);
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(56, 40).addBox(-3, -10, -1, 2, 6, 3), PartPose.ZERO);
        head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(56, 40).addBox(1, -10, -1, 2, 6, 3), PartPose.ZERO);
        head.addOrReplaceChild("left_eye", CubeListBuilder.create().texOffs(96, 96).addBox(-4.05F, -2, -2, 1, 2, 2), PartPose.ZERO);
        head.addOrReplaceChild("right_eye", CubeListBuilder.create().texOffs(96, 96).addBox(3.05F, -2, -2, 1, 2, 2), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override public void setupAnim(LongHorseEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        float t = ageInTicks * 0.055F;
        float movement = Math.min(1.0F, limbSwingAmount);
        float pet = entity.getPetTicks() > 0 ? (float)Math.sin((32 - entity.getPetTicks()) / 32.0F * Math.PI) : 0.0F;
        float guard = entity.isGuarding() ? 1.0F : 0.0F;

        // Lift the entire neck clear of the ground and give it a slow floating bob.
        rootPart.y = -18.0F + (float)Math.sin(t * 0.72F) * 2.0F;
        rootPart.x = (float)Math.sin(t * 0.38F) * 1.15F;
        rootPart.z = (float)Math.cos(t * 0.31F) * 0.85F;
        rootPart.xRot = (float)Math.sin(t * 0.46F) * 0.035F;
        rootPart.zRot = (float)Math.sin(t * 0.29F) * 0.045F;

        // Three articulated neck sections move out of phase to form a visible S-shaped wave.
        neckBase.xRot = 0.10F + (float)Math.sin(t * 0.82F) * 0.13F
                + (float)Math.sin(limbSwing * 0.45F) * 0.10F * movement - guard * 0.08F + pet * 0.16F;
        neckBase.zRot = (float)Math.sin(t * 0.58F) * 0.20F;
        neckMiddle.xRot = -0.12F + (float)Math.sin(t * 0.82F + 1.35F) * 0.17F
                + (float)Math.sin(limbSwing * 0.45F - 0.5F) * 0.12F * movement;
        neckMiddle.zRot = (float)Math.sin(t * 0.58F + 1.65F) * 0.27F + guard * 0.06F;
        neckTop.xRot = -0.08F + (float)Math.sin(t * 0.82F + 2.7F) * 0.14F - pet * 0.20F;
        neckTop.zRot = (float)Math.sin(t * 0.58F + 3.0F) * 0.18F;

        head.yRot = netHeadYaw * ((float)Math.PI / 180F) * 0.72F + (float)Math.sin(t * 0.42F) * 0.13F;
        head.xRot = headPitch * ((float)Math.PI / 180F) * 0.48F - pet * 0.32F
                + (float)Math.sin(t * 0.66F + 0.8F) * 0.07F;
        muzzle.xRot = (float)Math.sin(t + 1.0F) * 0.045F;
        leftEar.zRot = -0.08F + (float)Math.sin(t * 1.7F) * 0.08F;
        rightEar.zRot = 0.08F - (float)Math.sin(t * 1.7F) * 0.08F;
        leftEar.xRot = (float)Math.sin(t * 1.2F) * 0.06F;
        rightEar.xRot = -(float)Math.sin(t * 1.2F) * 0.06F;

        int blinkPhase = Math.floorMod((int)ageInTicks + 37, 100);
        float blink = blinkPhase >= 92 ? 0.12F : 1.0F;
        leftEye.yScale = blink;
        rightEye.yScale = blink;
    }
}
