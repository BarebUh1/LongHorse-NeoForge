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

    private static final int SEGMENTS = 840;
    private static final float SEGMENT_SPACING = 12.5F;
    // The full 840-joint chain follows a long climbing path with rounded right-angle turns.
    private static final int MANE_START = 8;
    private static final int MANE_STEP = 8;
    private static final int MANE_COUNT = 103;
    private static final int STRANDS_PER_TUFT = 40;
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

    private static float smoothstep(float value) {
        float x = Math.max(0.0F, Math.min(1.0F, value));
        return x * x * (3.0F - 2.0F * x);
    }

    /**
     * A rising rectangular path with rounded quarter-turns:
     * vertical -> right -> vertical -> left -> vertical into the sky.
     * The smoothstep windows make each direction change a softened 90-degree bend.
     */
    private static float rightAnglePath(float progress) {
        float turnRight = smoothstep((progress - 0.11F) / 0.035F);
        float turnBackUp = smoothstep((progress - 0.20F) / 0.035F);
        float turnLeft = smoothstep((progress - 0.43F) / 0.035F);
        float turnBackUpAgain = smoothstep((progress - 0.52F) / 0.035F);

        return (float)(Math.PI / 2.0D)
                * (turnRight - turnBackUp - turnLeft + turnBackUpAgain);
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

            // Dense black mane clumps are anchored closely along the dorsal surface of the neck.
            if (i >= MANE_START && i < SEGMENTS - 10
                    && (i - MANE_START) % MANE_STEP == 0) {
                int strand = (i - MANE_START) / MANE_STEP;
                float zOffset = ((strand % 4) - 1.5F) * 0.28F;

                PartDefinition tuft = segment.addOrReplaceChild(
                        String.format("mane_tuft_%03d", i),
                        CubeListBuilder.create(),
                        PartPose.offset(0.0F, -8.45F, zOffset));

                for (int k = 0; k < STRANDS_PER_TUFT; k++) {
                    // Eight columns by five staggered rows make each clump
                    // overlap into a thick, continuous mane instead of thin spikes.
                    int column = k % 8;
                    int row = k / 8;
                    float strandX = -2.48F + column * 0.70F + (row % 2) * 0.10F;
                    float strandZ = -1.46F + row * 0.72F
                            + (float)Math.sin((strand + k) * 1.7F) * 0.10F;

                    // Dense fine locks overlap along both axes. The varied widths
                    // give the roots volume while tips remain individually visible.
                    float widthHair = 0.42F + ((strand * 3 + k * 5) % 5) * 0.085F;
                    float depthHair = 0.30F + ((strand + k * 3) % 4) * 0.055F;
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

        // Keep the skull close to the ground-level entity anchor.
        rootPart.y = 10.0F + (float)Math.sin(time * 0.72F) * 0.85F;
        rootPart.x = (float)Math.sin(time * 0.17F) * 0.34F;
        rootPart.z = (float)Math.cos(time * 0.14F) * 0.30F;
        rootPart.zRot = (float)Math.sin(time * 0.24F) * 0.012F;

        head.yRot = netHeadYaw * ((float)Math.PI / 180.0F) * 0.34F
                + (float)Math.sin(time * 0.31F) * 0.065F;
        head.xRot = headPitch * ((float)Math.PI / 180.0F) * 0.18F
                + (float)Math.sin(time * 0.42F + 0.5F) * 0.035F - pet * 0.12F;
        head.zRot = (float)Math.sin(time * 0.25F) * 0.025F;
        jaw.xRot = 0.012F + (float)Math.sin(time * 0.78F) * 0.016F + pet * 0.065F;

        // Compute cumulative target angles for a tall zig-zag into the sky.
        // Changes are quarter-turns, but spread over several joints so the
        // corners are rounded and the neck remains one continuous structure.
        float previousZ = rootPart.zRot + head.zRot;
        float previousX = head.xRot;
        float previousY = head.yRot;
        float accumulatedZ = previousZ;
        int maneIndex = 0;

        for (int i = 0; i < neck.length; i++) {
            float progress = i / (float)(SEGMENTS - 1);

            // A small starting offset blends the dorsal neck into the occiput.
            // It fades out over the first 4.5% of the chain.
            float headBlend = 0.20F * (1.0F - smoothstep(progress / 0.045F));
            float waveMask = smoothstep(progress / 0.055F);

            float travellingWave = waveMask * (
                    (float)Math.sin(time * 0.42F - progress * 6.2F) * 0.020F
                    + (float)Math.sin(time * 0.23F + progress * 9.0F) * 0.009F);
            float movementWave = waveMask * movement
                    * (float)Math.sin(time * 0.76F - progress * 10.0F) * 0.012F;

            float targetZ = rightAnglePath(progress) + headBlend
                    + travellingWave + movementWave;
            float targetX = waveMask * (float)Math.sin(time * 0.25F - progress * 5.2F) * 0.038F;
            float targetY = waveMask * (float)Math.sin(time * 0.20F + progress * 4.3F) * 0.030F;

            // Store local joint deltas, not absolute angles: this prevents
            // each segment from stacking a full 90 degrees on top of its parent.
            neck[i].zRot = targetZ - previousZ;
            neck[i].xRot = targetX - previousX;
            neck[i].yRot = targetY - previousY;

            previousZ = targetZ;
            previousX = targetX;
            previousY = targetY;
            accumulatedZ = targetZ;

            // Fade the last 22% (over 140 blocks) into the sky, so no blunt
            // endpoint is visible even at unusually high player render distances.
            float fade = smoothstep((progress - 0.78F) / 0.22F);
            float taper = 1.0F - fade;
            neck[i].xScale = taper;
            neck[i].zScale = taper;

            if (maneIndex < maneTufts.length && maneOwners[maneIndex] == i) {
                // Keep the mane attached to the top of the moving neck while
                // counter-rotating it so the hair hangs towards the ground.
                maneTufts[maneIndex].zRot = -accumulatedZ
                        + (float)Math.sin(time * 0.58F - maneIndex * 0.20F) * 0.040F;
                maneTufts[maneIndex].xRot = (float)Math.sin(time * 0.43F - maneIndex * 0.18F) * 0.032F;
                maneTufts[maneIndex].yRot = (float)Math.sin(time * 0.36F + maneIndex * 0.39F) * 0.028F;

                for (int k = 0; k < STRANDS_PER_TUFT; k++) {
                    float strandPhase = time * 0.55F - maneIndex * 0.18F + k * 0.23F;
                    maneStrands[maneIndex][k].zRot = (float)Math.sin(strandPhase) * 0.055F;
                    maneStrands[maneIndex][k].xRot =
                            (float)Math.sin(strandPhase * 0.72F + 0.5F) * 0.045F;
                    maneStrands[maneIndex][k].yRot =
                            (float)Math.cos(strandPhase * 0.57F) * 0.035F;
                }
                maneIndex++;
            }
        }
    }
}
