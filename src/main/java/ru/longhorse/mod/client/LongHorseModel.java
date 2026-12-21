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

/**
 * Long Horse: a fossil-like equine skull carried by a huge, suspended,
 * serpentine neck. The chain is deliberately overlapped so its joints read
 * as a continuous muscular shadow instead of a stack of cubes.
 */
public class LongHorseModel extends HierarchicalModel<LongHorseEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath("longhorse", "long_horse"), "main");
    private static final int NECK_SEGMENTS = 24;
    private static final float INITIAL_CURVE = 1.48F;
    private static final float CURVE_STEP = 0.1745F;
    private static final float[] TAPER = {
            1.0F, 0.93F, 0.84F, 0.72F, 0.58F, 0.43F, 0.28F, 0.13F, 0.0F
    };

    private final ModelPart rootPart;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart leftSocket;
    private final ModelPart rightSocket;
    private final ModelPart[] neck = new ModelPart[NECK_SEGMENTS];

    public LongHorseModel(ModelPart root) {
        rootPart = root;
        head = root.getChild("head");
        jaw = head.getChild("lower_jaw");
        leftSocket = head.getChild("left_socket");
        rightSocket = head.getChild("right_socket");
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

        // Main cranial case, long nasal bridge and broad cheek bones.
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 18).addBox(-4.0F, -3.5F, -4.0F, 8.0F, 7.0F, 8.0F)
                        .texOffs(34, 18).addBox(-2.5F, -1.0F, -14.0F, 5.0F, 4.0F, 11.0F)
                        .texOffs(20, 36).addBox(-5.0F, -1.0F, -4.0F, 2.0F, 3.0F, 7.0F)
                        .texOffs(20, 36).addBox(3.0F, -1.0F, -4.0F, 2.0F, 3.0F, 7.0F)
                        .texOffs(40, 36).addBox(-4.5F, -4.2F, -4.0F, 2.0F, 2.0F, 8.0F)
                        .texOffs(40, 36).addBox(2.5F, -4.2F, -4.0F, 2.0F, 2.0F, 8.0F)
                        .texOffs(0, 48).addBox(-1.1F, -0.2F, -14.6F, 2.2F, 1.5F, 0.8F),
                PartPose.ZERO);

        // Deep black eye cavities sit on the sides of the skull.
        PartDefinition leftSocket = head.addOrReplaceChild("left_socket",
                CubeListBuilder.create().texOffs(0, 36)
                        .addBox(-1.0F, -1.5F, -2.0F, 2.0F, 3.0F, 4.0F),
                PartPose.offset(-4.2F, -1.0F, -2.1F));
        PartDefinition rightSocket = head.addOrReplaceChild("right_socket",
                CubeListBuilder.create().texOffs(0, 36)
                        .addBox(-1.0F, -1.5F, -2.0F, 2.0F, 3.0F, 4.0F),
                PartPose.offset(4.2F, -1.0F, -2.1F));

        // A separate jaw and teeth give the head a little life while hovering.
        PartDefinition jaw = head.addOrReplaceChild("lower_jaw",
                CubeListBuilder.create().texOffs(68, 18)
                        .addBox(-2.5F, 0.0F, -5.0F, 5.0F, 2.0F, 9.0F),
                PartPose.offset(0.0F, 1.4F, -8.0F));
        CubeListBuilder teeth = CubeListBuilder.create();
        float[] toothX = {-1.9F, -0.65F, 0.65F, 1.9F};
        float[] toothZ = {-4.0F, -2.0F, 0.0F, -4.0F};
        for (int i = 0; i < toothX.length; i++) {
            teeth.texOffs(14, 36).addBox(toothX[i] - 0.45F, 1.2F, toothZ[i],
                    0.9F, 1.5F, 1.0F);
        }
        jaw.addOrReplaceChild("teeth", teeth, PartPose.ZERO);

        // Each section overlaps its neighbour by about two pixels. This hides
        // the square seams while preserving enough joints for a flowing wave.
        PartDefinition parent = head;
        for (int i = 0; i < NECK_SEGMENTS; i++) {
            int textureU = i < 3 ? 32 : 0;
            CubeListBuilder segment = CubeListBuilder.create().texOffs(textureU, 0)
                    .addBox(-2.9F, -8.8F, -2.9F, 5.8F, 10.2F, 5.8F);
            PartPose pivot = i == 0
                    ? PartPose.offset(0.0F, 0.0F, 3.4F)
                    : PartPose.offset(0.0F, -7.2F, 0.0F);
            parent = parent.addOrReplaceChild(String.format("neck_%02d", i), segment, pivot);
        }

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(LongHorseEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        float t = ageInTicks * 0.028F;
        float pet = entity.getPetTicks() > 0
                ? (float) Math.sin((32 - entity.getPetTicks()) / 32.0F * Math.PI) : 0.0F;
        float movement = (float) Math.min(1.0D,
                entity.getDeltaMovement().horizontalDistance() * 2.0D);

        // The entire silhouette hangs in the air: its lowest part remains
        // roughly two blocks above the entity's ground-level navigation point.
        rootPart.y = -116.0F + (float) Math.sin(t * 0.82F) * 1.6F;
        rootPart.x = (float) Math.sin(t * 0.24F) * 0.45F;
        rootPart.z = (float) Math.cos(t * 0.20F) * 0.45F;
        rootPart.zRot = (float) Math.sin(t * 0.31F) * 0.018F;

        head.yRot = netHeadYaw * ((float) Math.PI / 180.0F) * 0.42F
                + (float) Math.sin(t * 0.41F) * 0.075F;
        head.xRot = headPitch * ((float) Math.PI / 180.0F) * 0.25F
                + (float) Math.sin(t * 0.57F + 0.4F) * 0.035F - pet * 0.14F;
        head.zRot = (float) Math.sin(t * 0.33F) * 0.035F;
        jaw.xRot = 0.018F + (float) Math.sin(t * 0.92F) * 0.018F + pet * 0.06F;

        leftSocket.zRot = (float) Math.sin(t * 0.5F) * 0.012F;
        rightSocket.zRot = -(float) Math.sin(t * 0.5F) * 0.012F;

        for (int i = 0; i < neck.length; i++) {
            float wave = (float) Math.sin(t * 0.72F - i * 0.24F);
            float twist = (float) Math.sin(t * 0.49F - i * 0.19F + 0.9F);
            float baseCurve = i == 0 ? INITIAL_CURVE : CURVE_STEP;

            neck[i].zRot = baseCurve + wave * (0.025F + movement * 0.018F);
            neck[i].xRot = twist * 0.035F + (float) Math.sin(t * 0.28F + i * 0.17F) * 0.012F;

            // Its last nine joints narrow smoothly into an invisible taper.
            float scale = i >= NECK_SEGMENTS - TAPER.length
                    ? TAPER[i - (NECK_SEGMENTS - TAPER.length)] : 1.0F;
            neck[i].xScale = scale;
            neck[i].zScale = scale;
        }
    }
}
