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
 * Long Horse: detailed equine skull, bone-coloured articulated neck and
 * sparse black mane. The final neck run rises above the lowered skull.
 */
public class LongHorseModel extends HierarchicalModel<LongHorseEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath("longhorse", "long_horse"), "main");

    private static final int SEGMENTS = 600;
    private static final float SEGMENT_SPACING = 12.5F;
    // Alternating right-angle runs form a tall, elongated rectangular path.
    // Four paired turns return the final segment to a vertical upward direction.
    private static final int[] RUN_STARTS = {0, 60, 120, 180, 240};
    private static final int MANE_START = 8;
    private static final int MANE_STEP = 10;
    private static final int MANE_COUNT = 59;
    private static final int STRANDS_PER_TUFT = 24;
    private static final float[] TAPER = {
            1.00F, 0.96F, 0.89F, 0.80F, 0.69F, 0.57F,
            0.44F, 0.32F, 0.21F, 0.12F, 0.05F, 0.0F
    };

    private final ModelPart rootPart;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart[] neck = new ModelPart[SEGMENTS];
    private final ModelPart[] maneTufts = new ModelPart[MANE_COUNT];
    private final ModelPart[][] maneStrands = new ModelPart[MANE_COUNT][STRANDS_PER_TUFT];
    private final int[] maneOwners = new int[MANE_COUNT];

    public LongHorseModel(ModelPart root) {
        rootPart = root;
        head = root.getChild("head");
        jaw = head.getChild("lower_jaw");
        neck[0] = head.getChild("neck_000");
        for (int i = 1; i < neck.length; i++) {
            neck[i] = neck[i - 1].getChild(String.format("neck_%03d", i));
        }

        for (int j = 0; j < MANE_COUNT; j++) {
            int owner = MANE_START + j * MANE_STEP;
            maneOwners[j] = owner;
            maneTufts[j] = neck[owner].getChild(String.format("mane_tuft_%03d", owner));
            for (int k = 0; k < STRANDS_PER_TUFT; k++) {
                maneStrands[j][k] = maneTufts[j].getChild(String.format("hair_%02d", k));
            }
        }
    }

    @Override
    public ModelPart root() {
        return rootPart;
    }

    private static float turnForRun(int run) {
        // +90°, -90°, +90°, -90°: final direction points upward.
        return (run % 2 == 1) ? (float)(Math.PI / 2.0D) : (float)(-Math.PI / 2.0D);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Rounded braincase built from overlapping beveled volumes for a softer silhouette.
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 18)
                .addBox(-3.85F, -3.85F, -4.7F, 7.7F, 7.5F, 8.5F,
                        new CubeDeformation(0.52F))
                .texOffs(0, 48)
                .addBox(-3.20F, -4.30F, -3.90F, 6.4F, 1.5F, 6.5F,
                        new CubeDeformation(0.35F))
                .texOffs(20, 48)
                .addBox(-3.35F, 2.35F, -3.65F, 6.7F, 1.35F, 6.0F,
                        new CubeDeformation(0.24F))
                // Forehead and nasal bridge, tapered in successive stages.
                .texOffs(34, 18)
                .addBox(-2.25F, -1.60F, -10.0F, 4.5F, 3.2F, 7.2F,
                        new CubeDeformation(0.25F))
                .texOffs(68, 18)
                .addBox(-1.95F, -1.35F, -15.0F, 3.9F, 2.7F, 6.0F,
                        new CubeDeformation(0.18F))
                .texOffs(0, 60)
                .addBox(-1.62F, -1.12F, -18.9F, 3.24F, 2.25F, 4.8F,
                        new CubeDeformation(0.14F))
                .texOffs(36, 60)
                .addBox(-1.30F, -0.92F, -22.0F, 2.6F, 1.85F, 3.8F,
                        new CubeDeformation(0.10F))
                .texOffs(20, 36)
                .addBox(-1.10F, -2.05F, -14.3F, 2.2F, 0.75F, 9.7F,
                        new CubeDeformation(0.06F))
                // Cheekbones and sculpted brow arches.
                .texOffs(40, 36)
                .addBox(-4.85F, -0.45F, -5.0F, 1.9F, 3.1F, 7.1F,
                        new CubeDeformation(0.34F))
                .texOffs(40, 36)
                .addBox(2.95F, -0.45F, -5.0F, 1.9F, 3.1F, 7.1F,
                        new CubeDeformation(0.34F))
                .texOffs(20, 48)
                .addBox(-4.55F, -4.55F, -4.6F, 2.15F, 1.65F, 7.3F,
                        new CubeDeformation(0.26F))
                .texOffs(20, 48)
                .addBox(2.40F, -4.55F, -4.6F, 2.15F, 1.65F, 7.3F,
                        new CubeDeformation(0.26F)),
                PartPose.ZERO);

        // Dark, recessed eye sockets with a raised orbital rim.
        head.addOrReplaceChild("left_socket", CubeListBuilder.create().texOffs(0, 36)
                .addBox(-1.05F, -1.55F, -2.0F, 2.1F, 3.1F, 4.0F),
                PartPose.offset(-4.00F, -1.0F, -2.55F));
        head.addOrReplaceChild("right_socket", CubeListBuilder.create().texOffs(0, 36)
                .addBox(-1.05F, -1.55F, -2.0F, 2.1F, 3.1F, 4.0F),
                PartPose.offset(4.00F, -1.0F, -2.55F));

        // Two separate nasal openings.
        head.addOrReplaceChild("left_nostril", CubeListBuilder.create().texOffs(0, 48)
                .addBox(-0.40F, -0.28F, -0.12F, 0.8F, 0.56F, 0.30F),
                PartPose.offset(-1.05F, 0.18F, -21.8F));
        head.addOrReplaceChild("right_nostril", CubeListBuilder.create().texOffs(0, 48)
                .addBox(-0.40F, -0.28F, -0.12F, 0.8F, 0.56F, 0.30F),
                PartPose.offset(1.05F, 0.18F, -21.8F));

        // Long, independently animated lower jaw with incisors and irregular teeth.
        PartDefinition jaw = head.addOrReplaceChild("lower_jaw", CubeListBuilder.create()
                .texOffs(68, 18)
                .addBox(-2.25F, 0.0F, -10.0F, 4.5F, 1.65F, 13.0F,
                        new CubeDeformation(0.22F))
                .texOffs(84, 36)
                .addBox(-1.50F, 0.62F, -10.25F, 3.0F, 0.85F, 2.2F),
                PartPose.offset(0.0F, 1.55F, -7.7F));
        CubeListBuilder teeth = CubeListBuilder.create();
        float[] toothX = {-1.72F, -0.58F, 0.58F, 1.72F};
        float[] toothZ = {-8.8F, -6.0F, -3.2F, -8.8F};
        for (int i = 0; i < toothX.length; i++) {
            float height = (i == 1 || i == 2) ? 1.55F : 1.15F;
            teeth.texOffs(14, 36).addBox(toothX[i] - 0.34F, 1.02F, toothZ[i],
                    0.68F, height, 0.85F);
        }
        jaw.addOrReplaceChild("teeth", teeth, PartPose.ZERO);

        PartDefinition parent = head;
        for (int i = 0; i < SEGMENTS; i++) {
            float progress = i / (float)(SEGMENTS - 1);
            float width = 5.85F - progress * 0.82F
                    + (float)Math.sin(i * 0.23F) * 0.10F;
            float depth = 5.65F - progress * 0.66F
                    + (float)Math.sin(i * 0.19F + 0.7F) * 0.09F;

            // Same aged-ivory surface as the skull, with a raised dorsal ridge.
            CubeListBuilder section = CubeListBuilder.create().texOffs(32, 0)
                    .addBox(-width / 2.0F, -8.78F, -depth / 2.0F,
                            width, 17.10F, depth, new CubeDeformation(0.38F))
                    .texOffs(100, 36)
                    .addBox(-0.92F, -8.30F, -depth / 2.0F - 0.18F,
                            1.84F, 16.0F, 0.42F, new CubeDeformation(0.16F));

            PartPose pivot = i == 0 ? PartPose.offset(0.0F, 0.0F, 3.25F)
                    : PartPose.offset(0.0F, -SEGMENT_SPACING, 0.0F);
            PartDefinition segment = parent.addOrReplaceChild(
                    String.format("neck_%03d", i), section, pivot);

            // Sparse tufts of four separately modelled black strands.
            if (i >= MANE_START && i < SEGMENTS - 10
                    && (i - MANE_START) % MANE_STEP == 0) {
                int strand = (i - MANE_START) / MANE_STEP;
                float zOffset = ((strand % 4) - 1.5F) * 0.28F;

                PartDefinition tuft = segment.addOrReplaceChild(
                        String.format("mane_tuft_%03d", i),
                        CubeListBuilder.create(),
                        PartPose.offset(0.0F, -8.82F, zOffset));

                for (int k = 0; k < STRANDS_PER_TUFT; k++) {
                    // Six locks across and four rows deep create a rounded, full clump.
                    int column = k % 6;
                    int row = k / 6;
                    float strandX = -2.18F + column * 0.87F + (row % 2) * 0.12F;
                    float strandZ = -1.55F + row * 0.98F
                            + (float)Math.sin((strand + k) * 1.7F) * 0.12F;

                    // Four times the former 15-26px length: now 60-104px,
                    // with a wider root and a narrower, softly tapered tip.
                    float widthHair = 0.34F + ((strand * 3 + k * 5) % 5) * 0.075F;
                    float depthHair = 0.26F + ((strand + k * 3) % 4) * 0.055F;
                    float lengthHair = 60.0F + ((strand * 7 + k * 3) % 6) * 8.0F;

                    CubeListBuilder hair = CubeListBuilder.create().texOffs(84, 36)
                            .addBox(-widthHair / 2.0F, 0.0F, -depthHair / 2.0F,
                                    widthHair, lengthHair * 0.72F, depthHair,
                                    new CubeDeformation(0.055F))
                            .addBox(-widthHair * 0.29F, lengthHair * 0.70F,
                                    -depthHair * 0.23F, widthHair * 0.58F,
                                    lengthHair * 0.30F, depthHair * 0.46F,
                                    new CubeDeformation(0.025F));
                    tuft.addOrReplaceChild(String.format("hair_%02d", k), hair,
                            PartPose.offset(strandX, 0.0F, strandZ));
                } {-1.50F, -1.05F, -0.62F, -0.20F, 0.22F, 0.66F, 1.10F, 1.52F};
                float[] strandZ = {-0.34F, 0.18F, -0.12F, 0.32F, -0.28F, 0.10F, -0.18F, 0.34F};
                for (int k = 0; k < STRANDS_PER_TUFT; k++) {
                    float widthHair = (k == 2 || k == 5) ? 0.34F : 0.48F + (k % 3) * 0.08F;
                    float lengthHair = 15.0F + ((strand * 3 + k * 2) % 6) * 2.2F;
                    CubeListBuilder hair = CubeListBuilder.create().texOffs(84, 36)
                            .addBox(-widthHair / 2.0F, 0.0F, -0.14F,
                                    widthHair, lengthHair - 2.5F, 0.28F,
                                    new CubeDeformation(0.04F))
                            .addBox(-widthHair * 0.28F, lengthHair - 2.6F, -0.10F,
                                    widthHair * 0.56F, 3.2F, 0.20F);
                    tuft.addOrReplaceChild(String.format("hair_%02d", k), hair,
                            PartPose.offset(strandX[k], 0.0F, strandZ[k]));
                }
            }

            parent = segment;
        }

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(LongHorseEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        float time = ageInTicks * 0.018F;
        float pet = entity.getPetTicks() > 0
                ? (float)Math.sin((32 - entity.getPetTicks()) / 32.0F * Math.PI) : 0.0F;
        float movement = (float)Math.min(1.0D,
                entity.getDeltaMovement().horizontalDistance() * 2.0D);

        // Lower the skull towards the entity hitbox; the final tail run rises high above it.
        rootPart.y = 10.0F + (float)Math.sin(time * 0.74F) * 1.2F
                + (float)Math.sin(time * 0.19F) * 0.35F;
        rootPart.x = (float)Math.sin(time * 0.18F) * 0.45F;
        rootPart.z = (float)Math.cos(time * 0.15F) * 0.40F;
        rootPart.zRot = (float)Math.sin(time * 0.27F) * 0.016F;

        head.yRot = netHeadYaw * ((float)Math.PI / 180.0F) * 0.40F
                + (float)Math.sin(time * 0.33F) * 0.075F;
        head.xRot = headPitch * ((float)Math.PI / 180.0F) * 0.24F
                + (float)Math.sin(time * 0.45F + 0.55F) * 0.040F - pet * 0.14F;
        head.zRot = (float)Math.sin(time * 0.28F) * 0.035F;
        jaw.xRot = 0.012F + (float)Math.sin(time * 0.82F) * 0.018F + pet * 0.070F;

        int run = 0;
        int maneIndex = 0;
        float accumulatedZ = rootPart.zRot + head.zRot;
        for (int i = 0; i < neck.length; i++) {
            while (run + 1 < RUN_STARTS.length && i >= RUN_STARTS[run + 1]) run++;

            float corner = 0.0F;
            if (i == RUN_STARTS[run] && run > 0) {
                corner = turnForRun(run);
            }

            float phase = time * 0.54F - i * 0.052F;
            float delayed = time * 0.35F - i * 0.034F + 0.65F;
            neck[i].zRot = corner + (float)Math.sin(phase) * (0.0045F + movement * 0.003F);
            // Blend the first 18 neck joints into the back of the skull instead
            // of letting the neck leave the cranium at a hard right angle.
            float jointBlend = Math.max(0.0F, 1.0F - i / 18.0F);
            float skullNeckAngle = 0.52F * jointBlend * jointBlend;
            neck[i].xRot = skullNeckAngle + (float)Math.sin(delayed) * 0.010F;
            neck[i].yRot = (float)Math.sin(phase * 0.72F + 0.8F) * 0.010F;
            accumulatedZ += neck[i].zRot;

            float scale = i >= SEGMENTS - TAPER.length
                    ? TAPER[i - (SEGMENTS - TAPER.length)] : 1.0F;
            neck[i].xScale = scale;
            neck[i].zScale = scale;

            if (maneIndex < maneTufts.length && maneOwners[maneIndex] == i) {
                // Counter-rotate the tuft so the strands hang down under gravity.
                maneTufts[maneIndex].zRot = -accumulatedZ
                        + (float)Math.sin(time * 0.70F - maneIndex * 0.41F) * 0.045F;
                maneTufts[maneIndex].xRot = (float)Math.sin(time * 0.52F - maneIndex * 0.30F) * 0.035F;
                maneTufts[maneIndex].yRot = (float)Math.sin(time * 0.44F + maneIndex * 0.58F) * 0.030F;

                for (int k = 0; k < STRANDS_PER_TUFT; k++) {
                    // Each long lock lags behind the base of its tuft, like loose hair.
                    float strandPhase = time * 0.66F - maneIndex * 0.25F + k * 0.31F;
                    maneStrands[maneIndex][k].zRot = (float)Math.sin(strandPhase) * 0.055F;
                    maneStrands[maneIndex][k].xRot =
                            (float)Math.sin(strandPhase * 0.78F + 0.6F) * 0.045F;
                    maneStrands[maneIndex][k].yRot =
                            (float)Math.cos(strandPhase * 0.62F) * 0.035F;
                }
                maneIndex++;
            }
        }
    }
}
