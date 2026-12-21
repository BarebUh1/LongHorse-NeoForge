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
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import ru.longhorse.mod.LongHorseEntity;

/**
 * Long Horse: detailed equine skull, bone-coloured articulated neck and
 * bare bone surface with no mane. The final neck run rises above the lowered skull.
 */
public class LongHorseModel extends HierarchicalModel<LongHorseEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath("longhorse", "long_horse"), "main");

    private static final int SEGMENTS = 840;
    private static final float SEGMENT_SPACING = 12.5F;
    // The full 840-joint chain follows a long climbing path with rounded right-angle turns.
    private static final float[] TAPER = {
            1.00F, 0.96F, 0.89F, 0.80F, 0.69F, 0.57F,
            0.44F, 0.32F, 0.21F, 0.12F, 0.05F, 0.0F
    };

    private final ModelPart rootPart;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart neckAnchor;
    private final ModelPart[] neck = new ModelPart[SEGMENTS];

    public LongHorseModel(ModelPart root) {
        rootPart = root;
        head = root.getChild("head");
        jaw = head.getChild("lower_jaw");
        neckAnchor = root.getChild("neck_anchor");
        neck[0] = neckAnchor.getChild("neck_000");
        for (int i = 1; i < neck.length; i++) {
            neck[i] = neck[i - 1].getChild(String.format("neck_%03d", i));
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

    private static int hash(int seed, int x, int y) {
        int value = seed ^ (x * 0x9E3779B9) ^ (y * 0x85EBCA6B);
        value ^= value >>> 16;
        value *= 0x7FEB352D;
        value ^= value >>> 15;
        value *= 0x846CA68B;
        value ^= value >>> 16;
        return value;
    }

    private static float random01(int seed, int x, int y) {
        return (hash(seed, x, y) >>> 8) * (1.0F / 16777215.0F);
    }

    private static float lattice(int seed, int x, int y) {
        return random01(seed, x, y) * 2.0F - 1.0F;
    }

    private static float lerp(float a, float b, float amount) {
        return a + (b - a) * amount;
    }

    /**
     * Smooth, deterministic 2D value noise. UUID-derived seeds give every
     * summoned Long Horse a unique motion pattern without frame-to-frame jitter.
     */
    private static float smoothNoise(float x, float y, int seed) {
        int x0 = (int)Math.floor(x);
        int y0 = (int)Math.floor(y);
        float fx = smoothstep(x - x0);
        float fy = smoothstep(y - y0);
        float a = lerp(lattice(seed, x0, y0), lattice(seed, x0 + 1, y0), fx);
        float b = lerp(lattice(seed, x0, y0 + 1), lattice(seed, x0 + 1, y0 + 1), fx);
        return lerp(a, b, fy);
    }

    /**
     * A spatial offset in blocks, generated from irregular UUID-seeded bend
     * intervals. Each axis receives independent amplitude and direction.
     * The offset is zero at both endpoints, which keeps the neck attached at
     * the mob's skull and at its fixed sky anchor.
     */
    private static float randomBendOffset(float progress, int seed, int axis) {
        int count = 4 + Math.floorMod(hash(seed, 91, 37), 7);
        float totalWeight = 0.0F;
        for (int bend = 0; bend < count; bend++) {
            totalWeight += 0.34F + random01(seed, bend, 20) * 1.82F;
        }

        float cumulative = 0.0F;
        float offset = 0.0F;
        for (int bend = 0; bend < count; bend++) {
            float weight = 0.34F + random01(seed, bend, 20) * 1.82F;
            float interval = 0.70F * weight / totalWeight;
            float start = 0.045F + 0.70F * cumulative / totalWeight;
            float span = interval * (0.50F + random01(seed, bend, 21) * 0.34F);
            float rampIn = interval * (0.16F + random01(seed, bend, 22) * 0.11F);
            float rampOut = interval * (0.16F + random01(seed, bend, 23) * 0.11F);
            float hold = Math.max(0.0F, span - rampIn - rampOut);

            float entering = smoothstep((progress - start) / rampIn);
            float leaving = smoothstep((progress - (start + rampIn + hold)) / rampOut);
            float pulse = entering - leaving;

            float minBlocks = axis == 1 ? 12.0F : 22.0F;
            float rangeBlocks = axis == 1 ? 34.0F : 52.0F;
            float amplitude = minBlocks + random01(seed, bend, 30 + axis) * rangeBlocks;
            float direction = random01(seed, bend, 40 + axis) < 0.5F ? -1.0F : 1.0F;
            offset += direction * amplitude * pulse;
            cumulative += weight;
        }
        return offset;
    }

    /**
     * Centreline measured from the mob's position (progress 0) to the fixed
     * sky anchor (progress 1). Random bends and animated noise are enveloped
     * so they cannot move either endpoint.
     */
    private static org.joml.Vector3f tailPathPoint(float progress,
                                                    float endX, float endY, float endZ,
                                                    int seed, float ageInTicks,
                                                    float spatialScale, float timeScale,
                                                    float motionSpeed) {
        float envelope = smoothstep(progress / 0.035F)
                * (1.0F - smoothstep((progress - 0.84F) / 0.16F));
        float t = progress;

        float bendX = randomBendOffset(t, seed, 0);
        float bendY = randomBendOffset(t, seed, 1);
        float bendZ = randomBendOffset(t, seed, 2);

        float noiseX = smoothNoise(t * spatialScale,
                ageInTicks / timeScale * motionSpeed, seed ^ 0x13579BDF) * 2.4F;
        float noiseY = smoothNoise(t * spatialScale * 1.15F,
                ageInTicks / (timeScale * 0.83F), seed ^ 0x2468ACE0) * 1.6F;
        float noiseZ = smoothNoise(t * spatialScale * 1.35F,
                ageInTicks / (timeScale * 0.71F), seed ^ 0x2C1B3C6D) * 2.4F;

        return new org.joml.Vector3f(
                endX * (1.0F - t) + (bendX + noiseX) * 16.0F * envelope,
                endY * (1.0F - t) + (bendY + noiseY) * 16.0F * envelope,
                endZ * (1.0F - t) + (bendZ + noiseZ) * 16.0F * envelope
        );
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

        // The neck has its own root. Its origin is placed at a persistent
        // world-space sky anchor, independent of the skull and entity yaw.
        PartDefinition neckAnchor = root.addOrReplaceChild(
                "neck_anchor", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition parent = neckAnchor;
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

            PartPose pivot = i == 0 ? PartPose.ZERO
                    : PartPose.offset(0.0F, SEGMENT_SPACING, 0.0F);
            PartDefinition segment = parent.addOrReplaceChild(
                    String.format("neck_%03d", i), section, pivot);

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

        // Leave the model root stationary. The skull can move independently,
        // while the neck's top joint is positioned from its saved world anchor.
        rootPart.setPos(0.0F, 0.0F, 0.0F);
        rootPart.xRot = 0.0F;
        rootPart.yRot = 0.0F;
        rootPart.zRot = 0.0F;

        int seed = entity.getAnimationSeed();
        float personality = random01(seed, 7, 17);
        float spatialScale = 4.0F + random01(seed, 3, 5) * 6.0F;
        float timeScale = 55.0F + random01(seed, 5, 9) * 95.0F;
        float motionSpeed = 0.70F + personality * 0.60F;

        // The head is a sibling of the neck. It follows player look independently.
        head.y = 10.0F + (float)Math.sin(time * 0.72F + personality) * 0.65F;
        head.x = (float)Math.sin(time * 0.17F + personality * 2.0F) * 0.30F;
        head.z = (float)Math.cos(time * 0.14F + personality * 3.0F) * 0.28F;
        head.yRot = netHeadYaw * ((float)Math.PI / 180.0F) * 0.72F
                + (float)Math.sin(time * 0.37F + personality * 5.0F) * 0.11F
                + smoothNoise(time * 0.10F, 2.0F, seed) * 0.08F;
        head.xRot = headPitch * ((float)Math.PI / 180.0F) * 0.58F
                + (float)Math.sin(time * 0.29F + personality * 8.0F) * 0.07F - pet * 0.12F;
        head.zRot = (float)Math.sin(time * 0.23F + personality * 3.0F) * 0.045F;
        jaw.xRot = 0.012F + (float)Math.sin(time * 0.78F) * 0.016F + pet * 0.065F;

        // Do not display a client-side fallback anchor recomputed from the
        // moving entity. Wait until the server's one-time world position arrives.
        if (!entity.hasTailAnchor()) {
            neckAnchor.setPos(0.0F, 0.0F, 0.0F);
            neckAnchor.xScale = 0.0F;
            neckAnchor.yScale = 0.0F;
            neckAnchor.zScale = 0.0F;
            return;
        }

        // Use the interpolated render position and body yaw. Tick positions
        // create visible drift while an entity or the camera moves between ticks.
        float partialTick = Mth.clamp(ageInTicks - entity.tickCount, 0.0F, 1.0F);
        Vec3 renderPosition = entity.getPosition(partialTick);
        Vec3 anchor = entity.getTailAnchorPosition();
        float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        float modelYaw = (180.0F - bodyYaw) * ((float)Math.PI / 180.0F);

        double dx = anchor.x - renderPosition.x;
        double dz = anchor.z - renderPosition.z;
        double cos = Math.cos(modelYaw);
        double sin = Math.sin(modelYaw);
        float anchorLocalX = (float)(dx * cos - dz * sin) * 16.0F;
        float anchorLocalZ = (float)(dx * sin + dz * cos) * 16.0F;
        float anchorLocalY = (float)(-(anchor.y - renderPosition.y) * 16.0D);

        neckAnchor.setPos(anchorLocalX, anchorLocalY, anchorLocalZ);
        neckAnchor.xScale = 1.0F;
        neckAnchor.yScale = 1.0F;
        neckAnchor.zScale = 1.0F;
        neckAnchor.xRot = 0.0F;
        neckAnchor.yRot = -modelYaw;
        neckAnchor.zRot = 0.0F;

        // In the anchor's world-aligned frame, the mob is the other endpoint.
        float endX = -anchorLocalX;
        float endY = -anchorLocalY + 10.0F;
        float endZ = -anchorLocalZ + 3.25F;

        float previousX = 0.0F;
        float previousY = 0.0F;
        float previousZ = 0.0F;

        // The chain is built from the fixed sky point downward towards the mob.
        // Each segment aims along the next sampled point on the endpoint-constrained
        // 3D curve. Its Y scale compensates for small changes in local curve length.
        for (int i = 0; i < neck.length; i++) {
            float fromAnchor = 1.0F - i / (float)SEGMENTS;
            float nextFromAnchor = 1.0F - (i + 1.0F) / SEGMENTS;

            org.joml.Vector3f p0 = tailPathPoint(fromAnchor, endX, endY, endZ,
                    seed, ageInTicks, spatialScale, timeScale, motionSpeed);
            org.joml.Vector3f p1 = tailPathPoint(nextFromAnchor, endX, endY, endZ,
                    seed, ageInTicks, spatialScale, timeScale, motionSpeed);

            float vx = p1.x - p0.x;
            float vy = p1.y - p0.y;
            float vz = p1.z - p0.z;
            float length = (float)Math.sqrt(vx * vx + vy * vy + vz * vz);
            if (length < 0.0001F) length = SEGMENT_SPACING;

            float invLength = 1.0F / length;
            vx *= invLength;
            vy *= invLength;
            vz *= invLength;

            // Local +Y is the chain direction. X/Z angles orient it in 3D;
            // a small independently animated Y twist adds a subtle living roll.
            float targetX = (float)Math.asin(Math.max(-1.0F, Math.min(1.0F, vz)));
            float targetZ = (float)Math.atan2(-vx, vy);
            float targetY = smoothNoise(i * 0.026F,
                    ageInTicks / (timeScale * 0.72F), seed ^ 0x51ED270B) * 0.10F;

            neck[i].xRot = targetX - previousX;
            neck[i].yRot = targetY - previousY;
            neck[i].zRot = targetZ - previousZ;
            previousX = targetX;
            previousY = targetY;
            previousZ = targetZ;

            neck[i].yScale = Math.max(0.55F, Math.min(1.85F, length / SEGMENT_SPACING));

            // Fade only at the remote sky endpoint, never at the head connection.
            float fade = smoothstep((fromAnchor - 0.78F) / 0.22F);
            float taper = 1.0F - fade;
            neck[i].xScale = taper;
            neck[i].zScale = taper;
        }
    }
}