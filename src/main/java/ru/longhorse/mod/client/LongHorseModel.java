package ru.longhorse.mod.client;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import ru.longhorse.mod.LongHorseEntity;

/**
 * Anatomical Long Horse redesign.
 * The skull has layered cheek, brow and nasal bones; the long neck is a
 * chain of overlapping, subtly tapered vertebral/muscle sections.
 */
public class LongHorseModel extends HierarchicalModel<LongHorseEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath("longhorse", "long_horse"), "main");

    private static final int NECK_SEGMENTS = 28;
    private static final float INITIAL_CURVE = 1.40F;
    private static final float CURVE_STEP = 0.151F;
    private static final float[] TAPER = {
            1.00F, 0.97F, 0.92F, 0.86F, 0.78F,
            0.68F, 0.57F, 0.45F, 0.32F, 0.19F
    };

    private final ModelPart rootPart;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart leftSocket;
    private final ModelPart rightSocket;
    private final ModelPart leftNostril;
    private final ModelPart rightNostril;
    private final ModelPart[] neck = new ModelPart[NECK_SEGMENTS];

    public LongHorseModel(ModelPart root) {
        rootPart = root;
        head = root.getChild("head");
        jaw = head.getChild("lower_jaw");
        leftSocket = head.getChild("left_socket");
        rightSocket = head.getChild("right_socket");
        leftNostril = head.getChild("left_nostril");
        rightNostril = head.getChild("right_nostril");
        neck[0] = head.getChild("neck_00");
        for (int i = 1; i < neck.length; i++) {
            neck[i] = neck[i - 1].getChild(String.format("neck_%02d", i));
        }
    }

    @Override
    public ModelPart root() {
        return rootPart;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Cranium: rounded braincase, long nasal bridge and visible cheek arches.
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 18)
                        .addBox(-3.9F, -3.7F, -4.4F, 7.8F, 7.4F, 8.2F,
                                new CubeDeformation(0.25F))
                        .texOffs(34, 18)
                        .addBox(-2.2F, -1.35F, -13.8F, 4.4F, 3.5F, 10.5F,
                                new CubeDeformation(0.10F))
                        // Upper nasal ridge and paired cheek bones.
                        .texOffs(0, 48)
                        .addBox(-1.45F, -2.0F, -13.0F, 2.9F, 1.0F, 8.2F)
                        .texOffs(20, 36)
                        .addBox(-4.8F, -0.2F, -5.2F, 1.8F, 2.8F, 7.1F,
                                new CubeDeformation(0.18F))
                        .texOffs(20, 36)
                        .addBox(3.0F, -0.2F, -5.2F, 1.8F, 2.8F, 7.1F,
                                new CubeDeformation(0.18F))
                        // Brow ridges make the eye sockets read as deep cavities.
                        .texOffs(40, 36)
                        .addBox(-4.5F, -4.4F, -4.5F, 2.0F, 1.8F, 7.8F)
                        .texOffs(40, 36)
                        .addBox(2.5F, -4.4F, -4.5F, 2.0F, 1.8F, 7.8F),
                PartPose.ZERO);

        head.addOrReplaceChild("left_socket",
                CubeListBuilder.create().texOffs(0, 36)
                        .addBox(-1.1F, -1.6F, -2.0F, 2.2F, 3.2F, 4.0F),
                PartPose.offset(-4.0F, -1.0F, -2.4F));
        head.addOrReplaceChild("right_socket",
                CubeListBuilder.create().texOffs(0, 36)
                        .addBox(-1.1F, -1.6F, -2.0F, 2.2F, 3.2F, 4.0F),
                PartPose.offset(4.0F, -1.0F, -2.4F));

        // Nostrils sit at the muzzle tip; their dark inset makes the snout legible.
        head.addOrReplaceChild("left_nostril",
                CubeListBuilder.create().texOffs(0, 48)
                        .addBox(-0.42F, -0.30F, -0.18F, 0.84F, 0.62F, 0.42F),
                PartPose.offset(-1.22F, 0.35F, -13.55F));
        head.addOrReplaceChild("right_nostril",
                CubeListBuilder.create().texOffs(0, 48)
                        .addBox(-0.42F, -0.30F, -0.18F, 0.84F, 0.62F, 0.42F),
                PartPose.offset(1.22F, 0.35F, -13.55F));

        // Detached lower jaw with small, uneven teeth.
        PartDefinition jaw = head.addOrReplaceChild("lower_jaw",
                CubeListBuilder.create().texOffs(68, 18)
                        .addBox(-2.45F, 0.0F, -5.3F, 4.9F, 1.8F, 9.5F,
                                new CubeDeformation(0.08F)),
                PartPose.offset(0.0F, 1.65F, -7.8F));
        CubeListBuilder teeth = CubeListBuilder.create();
        float[] toothX = {-1.85F, -0.62F, 0.62F, 1.85F};
        float[] toothZ = {-4.1F, -2.1F, -0.1F, -4.1F};
        for (int i = 0; i < toothX.length; i++) {
            teeth.texOffs(14, 36).addBox(toothX[i] - 0.38F, 1.12F, toothZ[i],
                    0.76F, 1.35F, 0.95F);
        }
        jaw.addOrReplaceChild("teeth", teeth, PartPose.ZERO);

        // A continuous-looking neck: each section overlaps its neighbour,
        // with a dorsal ridge and a gently varying cross-section.
        PartDefinition parent = head;
        for (int i = 0; i < NECK_SEGMENTS; i++) {
            float progress = i / (float)(NECK_SEGMENTS - 1);
            float width = 5.95F - progress * 0.75F + (float)Math.sin(i * 0.31F) * 0.12F;
            float depth = 5.70F - progress * 0.62F + (float)Math.sin(i * 0.27F + 0.5F) * 0.10F;
            CubeListBuilder section = CubeListBuilder.create()
                    .texOffs(i < 2 ? 32 : 0, 0)
                    .addBox(-width / 2.0F, -8.75F, -depth / 2.0F,
                            width, 10.35F, depth, new CubeDeformation(0.22F));

            // Subtle raised ridge follows the back of the neck.
            section.texOffs(84, 36)
                    .addBox(-1.10F, -8.2F, -depth / 2.0F - 0.20F,
                            2.20F, 9.3F, 0.48F, new CubeDeformation(0.08F));

            PartPose pivot = i == 0
                    ? PartPose.offset(0.0F, 0.0F, 3.2F)
                    : PartPose.offset(0.0F, -7.10F, 0.0F);
            parent = parent.addOrReplaceChild(String.format("neck_%02d", i), section, pivot);
        }

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(LongHorseEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        float t = ageInTicks * 0.024F;
        float pet = entity.getPetTicks() > 0
                ? (float)Math.sin((32 - entity.getPetTicks()) / 32.0F * Math.PI) : 0.0F;
        float movement = (float)Math.min(1.0D,
                entity.getDeltaMovement().horizontalDistance() * 2.2D);

        // Floating head is held high; the idle motion is slow and heavy.
        rootPart.y = -148.0F + (float)Math.sin(t * 0.78F) * 2.2F
                + (float)Math.sin(t * 0.23F) * 0.7F;
        rootPart.x = (float)Math.sin(t * 0.20F) * 0.70F;
        rootPart.z = (float)Math.cos(t * 0.17F) * 0.62F;
        rootPart.zRot = (float)Math.sin(t * 0.29F) * 0.025F;

        head.yRot = netHeadYaw * ((float)Math.PI / 180.0F) * 0.38F
                + (float)Math.sin(t * 0.36F) * 0.105F;
        head.xRot = headPitch * ((float)Math.PI / 180.0F) * 0.22F
                + (float)Math.sin(t * 0.48F + 0.55F) * 0.052F - pet * 0.17F;
        head.zRot = (float)Math.sin(t * 0.31F) * 0.043F;
        jaw.xRot = 0.015F + (float)Math.sin(t * 0.88F) * 0.020F + pet * 0.075F;

        leftSocket.zRot = (float)Math.sin(t * 0.43F) * 0.012F;
        rightSocket.zRot = -(float)Math.sin(t * 0.43F) * 0.012F;
        leftNostril.xRot = (float)Math.sin(t * 0.8F) * 0.025F;
        rightNostril.xRot = -(float)Math.sin(t * 0.8F) * 0.025F;

        // A travelling, three-axis wave moves from the skull toward the
        // unseen tail. Each joint follows its predecessor with a slight delay.
        for (int i = 0; i < neck.length; i++) {
            float phase = t * 0.63F - i * 0.225F;
            float secondary = t * 0.39F - i * 0.155F + 0.9F;
            float baseCurve = i == 0 ? INITIAL_CURVE : CURVE_STEP;
            float amplitude = 0.040F + movement * 0.026F;

            neck[i].zRot = baseCurve
                    + (float)Math.sin(phase) * amplitude
                    + (float)Math.sin(secondary) * 0.020F;
            neck[i].xRot = (float)Math.sin(secondary + 0.6F) * 0.052F
                    + (float)Math.sin(t * 0.25F + i * 0.12F) * 0.018F;
            neck[i].yRot = (float)Math.sin(phase * 0.75F + 1.1F) * 0.050F;

            float taper = i >= NECK_SEGMENTS - TAPER.length
                    ? TAPER[i - (NECK_SEGMENTS - TAPER.length)] : 1.0F;
            neck[i].xScale = taper;
            neck[i].zScale = taper;
        }
    }
}
