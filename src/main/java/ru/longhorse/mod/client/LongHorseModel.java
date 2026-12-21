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

/** A pale horse skull attached to a long, shadow-dark serpentine neck. */
public class LongHorseModel extends HierarchicalModel<LongHorseEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath("longhorse", "long_horse"), "main");
    private static final float[] PITCH = {
            -90, -90, -86, -78, -66, -50, -32, -12, 10,
            32, 52, 68, 80, 90, 100, 110, 118, 124
    };

    private final ModelPart rootPart;
    private final ModelPart head;
    private final ModelPart lowerJaw;
    private final ModelPart[] neck = new ModelPart[PITCH.length];

    public LongHorseModel(ModelPart root) {
        rootPart = root;
        head = root.getChild("head");
        lowerJaw = head.getChild("lower_jaw");
        neck[0] = head.getChild("neck_00");
        for (int i = 1; i < neck.length; i++) {
            neck[i] = neck[i - 1].getChild(String.format("neck_%02d", i));
        }
    }

    @Override public ModelPart root() { return rootPart; }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Long horse skull: rounded cranium, tapering muzzle and cheek bones.
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 18).addBox(-4.0F, -3.5F, -4.0F, 8.0F, 7.0F, 8.0F)
                        .texOffs(34, 18).addBox(-2.5F, -1.0F, -14.0F, 5.0F, 4.0F, 11.0F)
                        .texOffs(20, 36).addBox(-5.0F, -1.0F, -4.0F, 2.0F, 3.0F, 7.0F)
                        .texOffs(20, 36).addBox(3.0F, -1.0F, -4.0F, 2.0F, 3.0F, 7.0F)
                        .texOffs(40, 36).addBox(-4.5F, -4.2F, -4.0F, 2.0F, 2.0F, 8.0F)
                        .texOffs(40, 36).addBox(2.5F, -4.2F, -4.0F, 2.0F, 2.0F, 8.0F)
                        .texOffs(0, 48).addBox(-1.1F, -0.2F, -14.6F, 2.2F, 1.5F, 0.8F),
                PartPose.ZERO);

        // Deep, empty eye sockets.
        head.addOrReplaceChild("left_socket",
                CubeListBuilder.create().texOffs(0, 36).addBox(-1.0F, -1.5F, -2.0F, 2.0F, 3.0F, 4.0F),
                PartPose.offset(-4.2F, -1.0F, -2.1F));
        head.addOrReplaceChild("right_socket",
                CubeListBuilder.create().texOffs(0, 36).addBox(-1.0F, -1.5F, -2.0F, 2.0F, 3.0F, 4.0F),
                PartPose.offset(4.2F, -1.0F, -2.1F));

        // Independently moving jaw and small, uneven teeth.
        PartDefinition jaw = head.addOrReplaceChild("lower_jaw",
                CubeListBuilder.create().texOffs(68, 18).addBox(-2.5F, 0.0F, -5.0F, 5.0F, 2.0F, 9.0F),
                PartPose.offset(0.0F, 1.4F, -8.0F));
        CubeListBuilder teeth = CubeListBuilder.create();
        float[] toothX = {-1.9F, -0.65F, 0.65F, 1.9F};
        float[] toothZ = {-4.0F, -2.0F, 0.0F, -4.0F};
        for (int i = 0; i < toothX.length; i++) {
            teeth.texOffs(14, 36).addBox(toothX[i] - 0.45F, 1.2F, toothZ[i],
                    0.9F, 1.5F, 1.0F);
        }
        jaw.addOrReplaceChild("teeth", teeth, PartPose.ZERO);

        // The first few neck vertebrae are exposed ivory bone; the rest
        // becomes a dark, thick shadow-like coil.
        PartDefinition parent = head;
        for (int i = 0; i < PITCH.length; i++) {
            int textureU = i < 3 ? 32 : 0;
            CubeListBuilder section = CubeListBuilder.create().texOffs(textureU, 0)
                    .addBox(-3.5F, -8.7F, -3.5F, 7.0F, 9.0F, 7.0F);
            PartPose pose = i == 0 ? PartPose.offset(0.0F, 0.0F, 3.4F)
                    : PartPose.offset(0.0F, -8.0F, 0.0F);
            parent = parent.addOrReplaceChild(String.format("neck_%02d", i), section, pose);
        }

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(LongHorseEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        float t = ageInTicks * 0.035F;
        float pet = entity.getPetTicks() > 0
                ? (float) Math.sin((32 - entity.getPetTicks()) / 32.0F * Math.PI) : 0.0F;
        float moving = (float) Math.min(1.0D, entity.getDeltaMovement().horizontalDistance() * 2.5D);

        // Hover above the ground and drift slowly instead of growing out of it.
        rootPart.y = 24.0F + (float) Math.sin(t * 0.8F) * 1.45F;
        rootPart.x = (float) Math.sin(t * 0.27F) * 0.65F;
        rootPart.z = (float) Math.cos(t * 0.23F) * 0.55F;
        rootPart.zRot = (float) Math.sin(t * 0.31F) * 0.025F;

        head.yRot = netHeadYaw * ((float) Math.PI / 180.0F) * 0.45F
                + (float) Math.sin(t * 0.42F) * 0.085F;
        head.xRot = headPitch * ((float) Math.PI / 180.0F) * 0.30F
                + (float) Math.sin(t * 0.63F + 0.4F) * 0.045F - pet * 0.16F;
        head.zRot = (float) Math.sin(t * 0.34F) * 0.045F;
        lowerJaw.xRot = 0.025F + (float) Math.sin(t * 1.1F) * 0.025F + pet * 0.045F;

        for (int i = 0; i < neck.length; i++) {
            float basePitch = (float) Math.toRadians(i == 0 ? PITCH[0] : PITCH[i] - PITCH[i - 1]);
            float wave = (float) Math.sin(t * 0.62F - i * 0.43F);
            float wave2 = (float) Math.sin(t * 0.43F - i * 0.31F + 1.2F);
            neck[i].xRot = basePitch + wave * (0.014F + moving * 0.018F);
            neck[i].zRot = wave2 * 0.025F + (float) Math.sin(t * 0.26F + i * 0.36F) * 0.012F;

            // The final vertebrae taper to zero width; no cut-off end is visible.
            float taper = 1.0F;
            if (i >= 10) {
                float[] taperValues = {1.0F, 0.94F, 0.84F, 0.70F, 0.54F, 0.38F, 0.22F, 0.09F, 0.0F};
                taper = taperValues[i - 10];
            }
            neck[i].xScale = taper;
            neck[i].zScale = taper;
        }
    }
}
