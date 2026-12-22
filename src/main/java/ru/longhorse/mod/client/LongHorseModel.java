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
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import ru.longhorse.mod.LongHorseEntity;

/**
 * Long Horse: detailed equine skull, bone-coloured articulated neck and
 * sculpted jawless equine skull and a dense, continuous mane along the neck.
 */
public class LongHorseModel extends HierarchicalModel<LongHorseEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath("longhorse", "long_horse"), "main");

    private static final int SEGMENTS = 840;
    private static final float SEGMENT_SPACING = 12.5F;
    private static final int CAPTURE_WRAP_LINKS = 36;
    private static final int CAPTURE_LEAD_LINKS = 128;
    private static final int MANE_SPACING = 5;
    private static final int SKULL_MANE_LOCKS = 6;
    private static final int MANE_STATIONS = (SEGMENTS + MANE_SPACING - 2) / MANE_SPACING + 1;
    private static final int MANE_SIDES = 1;
    private static final int MANE_PRIMARY_LOCKS = 5;
    private static final int MANE_SECONDARY_LOCKS = 3;
    private static final int MANE_LOCKS = MANE_PRIMARY_LOCKS + MANE_SECONDARY_LOCKS;
    private final ModelPart[] maneRoots = new ModelPart[MANE_STATIONS * MANE_SIDES];
    private final ModelPart[][] maneLocks = new ModelPart[MANE_STATIONS * MANE_SIDES][MANE_LOCKS];
    private final ModelPart[][] maneTips = new ModelPart[MANE_STATIONS * MANE_SIDES][MANE_LOCKS];
    private final float[][] maneTipSwing = new float[MANE_STATIONS * MANE_SIDES][MANE_LOCKS];
    private final float[][] maneTipVelocity = new float[MANE_STATIONS * MANE_SIDES][MANE_LOCKS];
    private final float[][] maneTipSideSwing = new float[MANE_STATIONS * MANE_SIDES][MANE_LOCKS];
    private final float[][] maneTipSideVelocity = new float[MANE_STATIONS * MANE_SIDES][MANE_LOCKS];
    // The full 840-joint chain follows a long climbing path with rounded right-angle turns.
    private static final float[] TAPER = {
            1.00F, 0.96F, 0.89F, 0.80F, 0.69F, 0.57F,
            0.44F, 0.32F, 0.21F, 0.12F, 0.05F, 0.0F
    };

    private final ModelPart rootPart;
    private final ModelPart headAxis;
    private final ModelPart head;
    private final ModelPart rageGlow;
    private final ModelPart socketGlow;
    private final ModelPart nasalTip;
    private final ModelPart leftNostril;
    private final ModelPart rightNostril;
    private final ModelPart neckRoot;
    private final ModelPart captureWrapRoot;
    private final ModelPart[] captureWrapLinks = new ModelPart[CAPTURE_WRAP_LINKS];
    private final ModelPart captureLeadRoot;
    private final ModelPart[] captureLeadLinks = new ModelPart[CAPTURE_LEAD_LINKS];
    private final ModelPart skullManeRoot;
    private final ModelPart[] skullManeLocks = new ModelPart[SKULL_MANE_LOCKS];
    private final ModelPart[] neck = new ModelPart[SEGMENTS];
    private final float[][] maneSwing = new float[MANE_STATIONS * MANE_SIDES][MANE_LOCKS];
    private final float[][] maneVelocity = new float[MANE_STATIONS * MANE_SIDES][MANE_LOCKS];
    private final float[][] maneSideSwing = new float[MANE_STATIONS * MANE_SIDES][MANE_LOCKS];
    private final float[][] maneSideVelocity = new float[MANE_STATIONS * MANE_SIDES][MANE_LOCKS];
    private float previousManeYaw;
    private float previousManePitch;
    private float previousManeTime = Float.NaN;

    // Per-entity spring state: the renderer reuses one model instance for many
    // Long Horses, so the inertia must not leak from one creature to another.
    private static final Map<LongHorseEntity, NeckInertiaState> NECK_INERTIA =
            Collections.synchronizedMap(new WeakHashMap<>());

    private static final class NeckInertiaState {
        final float[] x = new float[SEGMENTS];
        final float[] y = new float[SEGMENTS];
        final float[] z = new float[SEGMENTS];
        final float[] velocityX = new float[SEGMENTS];
        final float[] velocityY = new float[SEGMENTS];
        final float[] velocityZ = new float[SEGMENTS];
        final float[] collisionX = new float[SEGMENTS];
        final float[] collisionY = new float[SEGMENTS];
        final float[] collisionZ = new float[SEGMENTS];
        final float[] collisionTargetX = new float[SEGMENTS];
        final float[] collisionTargetY = new float[SEGMENTS];
        final float[] collisionTargetZ = new float[SEGMENTS];
        float headX, headY, headZ;
        float headVelocityX, headVelocityY, headVelocityZ;
        float previousAge = Float.NaN;
        boolean headInitialized;
        boolean initialized;
    }

    public LongHorseModel(ModelPart root) {
        rootPart = root;
        headAxis = root.getChild("head_axis");
        head = headAxis.getChild("head");
        rageGlow = head.getChild("rage_glow");
        socketGlow = head.getChild("socket_glow");
        nasalTip = head.getChild("nasal_tip");
        leftNostril = head.getChild("left_nostril");
        rightNostril = head.getChild("right_nostril");
        skullManeRoot = head.getChild("skull_mane");
        for (int i = 0; i < SKULL_MANE_LOCKS; i++) {
            skullManeLocks[i] = skullManeRoot.getChild("skull_lock_" + i);
        }
        neckRoot = root.getChild("neck_root");
        captureWrapRoot = root.getChild("capture_wrap");
        captureWrapRoot.visible = false;
        for (int i = 0; i < CAPTURE_WRAP_LINKS; i++) {
            captureWrapLinks[i] = captureWrapRoot.getChild(String.format("wrap_%02d", i));
        }
        captureLeadRoot = root.getChild("capture_lead");
        captureLeadRoot.visible = false;
        for (int i = 0; i < CAPTURE_LEAD_LINKS; i++) {
            captureLeadLinks[i] = captureLeadRoot.getChild(String.format("lead_%03d", i));
        }
        neck[0] = neckRoot.getChild("neck_000");
        for (int i = 1; i < neck.length; i++) {
            neck[i] = neck[i - 1].getChild(String.format("neck_%03d", i));
        }
        for (int station = 0; station < MANE_STATIONS; station++) {
            ModelPart anchor = neck[Math.min(station * MANE_SPACING, SEGMENTS - 1)];
            for (int side = 0; side < MANE_SIDES; side++) {
                ModelPart maneRootPart = anchor.getChild(String.format("mane_root_%02d_%d", station, side));
                int group = station * MANE_SIDES + side;
                maneRoots[group] = maneRootPart;
                for (int lock = 0; lock < MANE_LOCKS; lock++) {
                    maneLocks[group][lock] = maneRootPart.getChild("lock_" + lock);
                    maneTips[group][lock] = maneLocks[group][lock].getChild("tip");
                }
            }
        }

    }

    @Override
    public ModelPart root() {
        return rootPart;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float smoothstep(float value) {
        float x = Math.max(0.0F, Math.min(1.0F, value));
        return x * x * (3.0F - 2.0F * x);
    }

    private static float angleDifference(float target, float current) {
        float difference = target - current;
        return (float)Math.atan2(Math.sin(difference), Math.cos(difference));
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
     * Per-summon, irregular target angle along the neck for one axis.
     * Each turn is eased smoothly and has a unique width, direction and magnitude.
     * X/Z move the neck in 3D space; Y twists it around its long axis.
     */
    /**
     * A fixed, low-amplitude S-curve baseline. Individual creatures no longer
     * choose random bend locations or directions along the neck.
     */
    private static float randomNeckAngle(float progress, int seed, int axis) {
        // Distinct, UUID-seeded broad bends return along the entire neck.
        // Value noise is spatially coherent, so the silhouette is irregular
        // without producing frame-to-frame jitter or sharp vertebra kinks.
        float envelope = smoothstep(progress / 0.035F)
                * (1.0F - smoothstep((progress - 0.955F) / 0.045F));
        float offset = axis * 7.31F;
        float broad = smoothNoise(progress * 4.2F + offset, 3.7F + axis * 5.1F,
                seed ^ (0x4F1BBCDC + axis * 0x13579B));
        float medium = smoothNoise(progress * 10.8F + offset * 0.63F,
                12.9F + axis * 3.3F, seed ^ (0x6A09E667 + axis * 0x2468AD));
        float wavePhase = random01(seed ^ 0x51A7D39B, axis, 17) * (float)(Math.PI * 2.0D);
        float waveFrequency = 1.35F + random01(seed ^ 0x2F6E2B1D, axis, 29) * 2.10F;
        float wave = (float)Math.sin(progress * (float)Math.PI * waveFrequency + wavePhase);
        float amplitude = switch (axis) {
            case 0 -> 0.205F;
            case 1 -> 0.145F;
            default -> 0.245F;
        };
        return envelope * (broad * amplitude + medium * amplitude * 0.34F
                + wave * amplitude * 0.20F);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // The alignment pivot turns the whole skull 90 degrees so its muzzle
        // continues upward along the neck's vertical tangent. The child skull
        // keeps its own local look and attack rotations.
        PartDefinition headAxis = root.addOrReplaceChild("head_axis",
                CubeListBuilder.create(), PartPose.offset(0.0F, 10.0F, 0.0F));

        // Rebuilt equine skull: broad cranial vault, separated cheek plates,
        // and a shorter, broad, blunt muzzle.
        PartDefinition head = headAxis.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 18)
                .addBox(-4.25F, -4.10F, -5.65F, 8.5F, 8.1F, 10.4F,
                        new CubeDeformation(0.34F))
                .texOffs(20, 48)
                .addBox(-3.75F, -4.62F, -4.75F, 7.5F, 1.15F, 8.1F,
                        new CubeDeformation(0.22F))
                .texOffs(20, 48)
                .addBox(-3.55F, 3.20F, -4.55F, 7.1F, 1.20F, 7.7F,
                        new CubeDeformation(0.18F))
                .texOffs(34, 18)
                .addBox(-3.95F, -3.15F, -12.8F, 7.9F, 6.3F, 9.2F,
                        new CubeDeformation(0.20F))
                .texOffs(68, 18)
                .addBox(-3.72F, -2.92F, -20.8F, 7.44F, 5.84F, 8.4F,
                        new CubeDeformation(0.16F))
                .texOffs(0, 60)
                .addBox(-3.38F, -2.58F, -26.6F, 6.76F, 5.16F, 6.4F,
                        new CubeDeformation(0.12F))
                .texOffs(36, 60)
                .addBox(-3.12F, -2.36F, -30.4F, 6.24F, 4.72F, 4.2F,
                        new CubeDeformation(0.10F))
                .texOffs(20, 36)
                .addBox(-2.75F, -2.05F, -29.8F, 5.5F, 4.1F, 3.8F,
                        new CubeDeformation(0.08F))
                .texOffs(40, 36)
                .addBox(-5.05F, -0.30F, -5.2F, 2.0F, 3.45F, 7.7F,
                        new CubeDeformation(0.22F))
                .texOffs(40, 36)
                .addBox(3.05F, -0.30F, -5.2F, 2.0F, 3.45F, 7.7F,
                        new CubeDeformation(0.22F))
                .texOffs(20, 48)
                .addBox(-4.72F, -4.68F, -5.0F, 2.35F, 1.72F, 7.8F,
                        new CubeDeformation(0.16F))
                .texOffs(20, 48)
                .addBox(2.37F, -4.68F, -5.0F, 2.35F, 1.72F, 7.8F,
                        new CubeDeformation(0.16F)),
                PartPose.ZERO);

        // Empty orbital cavities: dark inset surfaces, no eyeballs or corneas.
        head.addOrReplaceChild("left_socket", CubeListBuilder.create().texOffs(0, 100)
                .addBox(-0.10F, -1.45F, -1.75F, 0.18F, 2.9F, 3.5F),
                PartPose.offset(-4.82F, -1.0F, -2.55F));
        head.addOrReplaceChild("right_socket", CubeListBuilder.create().texOffs(0, 100)
                .addBox(-0.08F, -1.45F, -1.75F, 0.18F, 2.9F, 3.5F),
                PartPose.offset(4.82F, -1.0F, -2.55F));

        // Pronounced supraorbital bone crests; these are solid bone arches,
        // not eyelids. The cavities below remain completely hollow.
        head.addOrReplaceChild("left_brow_ridge", CubeListBuilder.create()
                .texOffs(72, 72)
                .addBox(-0.48F, -0.62F, -2.85F, 0.96F, 1.25F, 5.7F,
                        new CubeDeformation(0.20F))
                .texOffs(72, 82)
                .addBox(-0.62F, -0.34F, -2.25F, 1.24F, 0.72F, 4.5F,
                        new CubeDeformation(0.16F)),
                PartPose.offset(-4.88F, -2.42F, -2.55F));
        head.addOrReplaceChild("right_brow_ridge", CubeListBuilder.create()
                .texOffs(72, 72)
                .addBox(-0.48F, -0.62F, -2.85F, 0.96F, 1.25F, 5.7F,
                        new CubeDeformation(0.20F))
                .texOffs(72, 82)
                .addBox(-0.62F, -0.34F, -2.25F, 1.24F, 0.72F, 4.5F,
                        new CubeDeformation(0.16F)),
                PartPose.offset(4.88F, -2.42F, -2.55F));

        // Four loose forelock strands sit above the brow. During rare strong
        // gusts they sweep diagonally across the upper skull and briefly veil
        // part of the empty sockets, then swing back with spring-like inertia.
        PartDefinition skullMane = head.addOrReplaceChild("skull_mane",
                CubeListBuilder.create(), PartPose.ZERO);
        float[] forelockOffsets = {-2.02F, -1.28F, -0.48F, 0.34F, 1.18F, 1.92F};
        for (int i = 0; i < skullManeLocks.length; i++) {
            float x = forelockOffsets[i];
            float length = 7.4F + (i % 3) * 1.35F + ((i == 0 || i == 5) ? 1.1F : 0.0F);
            float sweep = (i - 2.5F) * 0.055F;
            skullMane.addOrReplaceChild("skull_lock_" + i,
                    CubeListBuilder.create().texOffs(84, 36)
                            .addBox(-0.36F, 0.0F, -0.24F, 0.72F, length, 0.48F,
                                    new CubeDeformation(0.10F)),
                    PartPose.offsetAndRotation(x, -4.18F + (i % 2) * 0.22F,
                            -5.3F, 0.0F, 0.0F, sweep));
        }

        // Broad nasal bridge is now almost as wide and tall as the cranial vault,
        // tapering only near the blunt nose instead of becoming a thin tube.
        head.addOrReplaceChild("nasal_crest", CubeListBuilder.create()
                .texOffs(68, 52)
                .addBox(-3.05F, -0.82F, -21.0F, 6.10F, 1.64F, 17.0F,
                        new CubeDeformation(0.14F)),
                PartPose.offset(0.0F, -1.12F, 0.0F));

        head.addOrReplaceChild("left_maxilla", CubeListBuilder.create()
                .texOffs(0, 60)
                .addBox(-0.82F, -0.92F, -5.8F, 1.64F, 1.84F, 16.0F,
                        new CubeDeformation(0.12F)),
                PartPose.offset(-2.05F, 0.0F, -17.2F));
        head.addOrReplaceChild("right_maxilla", CubeListBuilder.create()
                .texOffs(0, 60)
                .addBox(-0.82F, -0.92F, -5.8F, 1.64F, 1.84F, 16.0F,
                        new CubeDeformation(0.12F)),
                PartPose.offset(2.05F, 0.0F, -17.2F));

        // The nose keeps the full bridge width before a modest blunt taper.
        head.addOrReplaceChild("nasal_tip", CubeListBuilder.create()
                .texOffs(96, 100)
                .addBox(-3.05F, -2.10F, -31.0F, 6.10F, 4.20F, 5.6F,
                        new CubeDeformation(0.14F)),
                PartPose.ZERO);

        // Distinct cheek arches frame the hollow sockets without filling them.
        head.addOrReplaceChild("left_zygomatic_arch", CubeListBuilder.create()
                .texOffs(96, 72)
                .addBox(-0.12F, -0.18F, -3.65F, 0.48F, 0.76F, 6.8F,
                        new CubeDeformation(0.12F)),
                PartPose.offset(-4.48F, 1.15F, -2.5F));
        head.addOrReplaceChild("right_zygomatic_arch", CubeListBuilder.create()
                .texOffs(96, 72)
                .addBox(-0.36F, -0.18F, -3.65F, 0.48F, 0.76F, 6.8F,
                        new CubeDeformation(0.12F)),
                PartPose.offset(4.48F, 1.15F, -2.5F));
        head.addOrReplaceChild("broken_occipital_spur", CubeListBuilder.create()
                .texOffs(100, 36)
                .addBox(-0.36F, -0.62F, -0.20F, 0.72F, 1.24F, 2.35F,
                        new CubeDeformation(0.12F)),
                PartPose.offsetAndRotation(-2.62F, -1.42F, 4.35F, -0.30F, 0.18F, -0.62F));
        head.addOrReplaceChild("temple_bone_chip", CubeListBuilder.create()
                .texOffs(100, 36)
                .addBox(-0.18F, -0.42F, -0.18F, 0.36F, 0.84F, 1.25F,
                        new CubeDeformation(0.08F)),
                PartPose.offsetAndRotation(-5.03F, -0.58F, -0.85F, 0.48F, 0.0F, -0.34F));

        // New cranial anatomy: raised sagittal crest, occipital plate,
        // split nasal rails and angular premaxillae. Eye sockets stay hollow.
        head.addOrReplaceChild("sagittal_crest", CubeListBuilder.create()
                .texOffs(72, 72)
                .addBox(-0.72F, -0.48F, -5.4F, 1.44F, 0.92F, 8.6F,
                        new CubeDeformation(0.16F)),
                PartPose.offset(0.0F, -4.05F, -0.10F));
        head.addOrReplaceChild("occipital_plate", CubeListBuilder.create()
                .texOffs(72, 82)
                .addBox(-3.0F, -0.42F, -0.40F, 6.0F, 0.84F, 3.1F,
                        new CubeDeformation(0.18F)),
                PartPose.offset(0.0F, 0.10F, 4.20F));
        head.addOrReplaceChild("left_nasal_rail", CubeListBuilder.create()
                .texOffs(36, 60)
                .addBox(-0.50F, -0.66F, -0.35F, 1.00F, 1.32F, 15.0F,
                        new CubeDeformation(0.10F)),
                PartPose.offset(-2.05F, -1.10F, -16.8F));
        head.addOrReplaceChild("right_nasal_rail", CubeListBuilder.create()
                .texOffs(36, 60)
                .addBox(-0.50F, -0.66F, -0.35F, 1.00F, 1.32F, 15.0F,
                        new CubeDeformation(0.10F)),
                PartPose.offset(2.05F, -1.10F, -16.8F));
        head.addOrReplaceChild("left_premaxilla", CubeListBuilder.create()
                .texOffs(88, 88)
                .addBox(-0.66F, -0.60F, -0.4F, 1.32F, 1.20F, 7.5F,
                        new CubeDeformation(0.10F)),
                PartPose.offset(-1.72F, 0.45F, -24.2F));
        head.addOrReplaceChild("right_premaxilla", CubeListBuilder.create()
                .texOffs(88, 88)
                .addBox(-0.66F, -0.60F, -0.4F, 1.32F, 1.20F, 7.5F,
                        new CubeDeformation(0.10F)),
                PartPose.offset(1.72F, 0.45F, -24.2F));

        // Two separate nasal openings.
        head.addOrReplaceChild("left_nostril", CubeListBuilder.create().texOffs(0, 48)
                .addBox(-0.44F, -0.34F, -0.12F, 0.88F, 0.68F, 0.34F),
                PartPose.offset(-2.10F, 0.02F, -30.4F));
        head.addOrReplaceChild("right_nostril", CubeListBuilder.create().texOffs(0, 48)
                .addBox(-0.44F, -0.34F, -0.12F, 0.88F, 0.68F, 0.34F),
                PartPose.offset(2.10F, 0.02F, -30.4F));

        // Two uneven rows of worn ivory teeth. Individual proportions and angles
        // vary so the arcade looks organic rather than mechanically repeated.
        PartDefinition upperTeeth = head.addOrReplaceChild("upper_teeth",
                CubeListBuilder.create(), PartPose.offset(0.0F, 0.88F, -8.5F));
        for (int row = 0; row < 2; row++) {
            for (int tooth = 0; tooth < 18; tooth++) {
                // Leave the first four positions near the skull root open;
                // the arcade starts farther forward instead of crowding the joint.
                if (tooth < 4) continue;
                float sideOffset = row == 0 ? -1.02F : 0.38F;
                float irregular = (float)Math.sin(tooth * 2.17F + row * 1.4F);
                float x = sideOffset + irregular * 0.14F;
                float z = -5.0F - tooth * 0.70F
                        + (float)Math.sin(tooth * 1.73F + row) * 0.20F;
                boolean fang = tooth == 5 || tooth == 15 || (row == 0 && tooth == 10);
                boolean broken = tooth == 8 || tooth == 13 || (row == 1 && tooth == 14);
                float height = fang ? 3.05F + Math.abs(irregular) * 0.55F
                        : broken ? 0.72F + Math.abs(irregular) * 0.24F
                        : 1.15F + (irregular + 1.0F) * 0.38F;
                float width = fang ? 0.72F : 0.46F + (1.0F - Math.abs(irregular)) * 0.19F;
                float depth = 0.54F + (float)Math.sin(tooth * 1.31F) * 0.10F;
                float tilt = irregular * 0.13F + (broken ? 0.09F : 0.0F);
                upperTeeth.addOrReplaceChild("tooth_" + row + "_" + tooth,
                        CubeListBuilder.create().texOffs(32, 100)
                                .addBox(-width * 0.5F, 0.0F, z, width, height, depth,
                                        new CubeDeformation(0.025F)),
                        PartPose.offsetAndRotation(x + width * 0.5F, 0.0F, 0.0F,
                                0.0F, 0.0F, tilt));
            }
        }

        // Fine dark fracture grooves and chipped edges. They sit flush against
        // the bone silhouette and use the dark socket region of the atlas as
        // a restrained shadow tone, keeping the damage readable at a distance.
        PartDefinition skullDamage = head.addOrReplaceChild("skull_damage",
                CubeListBuilder.create(), PartPose.ZERO);
        skullDamage.addOrReplaceChild("brow_fracture_left", CubeListBuilder.create()
                        .texOffs(0, 100).addBox(-0.035F, -0.035F, -0.02F,
                                0.07F, 0.07F, 2.35F),
                PartPose.offsetAndRotation(-3.82F, -3.25F, -4.25F, 0.0F, 0.0F, -0.42F));
        skullDamage.addOrReplaceChild("brow_fracture_right", CubeListBuilder.create()
                        .texOffs(0, 100).addBox(-0.035F, -0.035F, -0.02F,
                                0.07F, 0.07F, 1.85F),
                PartPose.offsetAndRotation(3.76F, -3.18F, -3.55F, 0.0F, 0.0F, 0.48F));
        skullDamage.addOrReplaceChild("cheek_crack_left", CubeListBuilder.create()
                        .texOffs(0, 100).addBox(-0.035F, -0.035F, -0.02F,
                                0.07F, 0.07F, 2.65F),
                PartPose.offsetAndRotation(-4.52F, 0.55F, -4.75F, 0.18F, 0.0F, 0.32F));
        skullDamage.addOrReplaceChild("cheek_crack_right", CubeListBuilder.create()
                        .texOffs(0, 100).addBox(-0.035F, -0.035F, -0.02F,
                                0.07F, 0.07F, 2.10F),
                PartPose.offsetAndRotation(4.40F, 0.72F, -4.10F, -0.14F, 0.0F, -0.38F));
        // A branching fissure runs from the crown toward the left empty socket.
        skullDamage.addOrReplaceChild("crown_fissure", CubeListBuilder.create()
                        .texOffs(0, 100).addBox(-0.045F, -0.045F, -0.02F,
                                0.09F, 0.09F, 7.4F),
                PartPose.offsetAndRotation(-1.72F, -4.08F, -4.8F, 0.08F, 0.10F, -0.34F));
        skullDamage.addOrReplaceChild("crown_fissure_branch_a", CubeListBuilder.create()
                        .texOffs(0, 100).addBox(-0.04F, -0.04F, -0.02F,
                                0.08F, 0.08F, 3.1F),
                PartPose.offsetAndRotation(-1.74F, -4.02F, -1.2F, 0.0F, 0.0F, 0.78F));
        skullDamage.addOrReplaceChild("crown_fissure_branch_b", CubeListBuilder.create()
                        .texOffs(0, 100).addBox(-0.04F, -0.04F, -0.02F,
                                0.08F, 0.08F, 2.6F),
                PartPose.offsetAndRotation(-1.8F, -4.0F, -3.7F, 0.0F, 0.0F, -0.92F));
        skullDamage.addOrReplaceChild("temple_fissure", CubeListBuilder.create()
                        .texOffs(0, 100).addBox(-0.04F, -0.04F, -0.02F,
                                0.08F, 0.08F, 4.2F),
                PartPose.offsetAndRotation(-4.42F, -1.45F, -3.65F, 0.20F, 0.0F, 0.48F));

        PartDefinition muzzleDamage = head.addOrReplaceChild("muzzle_damage",
                CubeListBuilder.create(), PartPose.ZERO);
        muzzleDamage.addOrReplaceChild("muzzle_split_left", CubeListBuilder.create()
                        .texOffs(0, 100).addBox(-0.035F, -0.035F, -0.02F,
                                0.07F, 0.07F, 2.15F),
                PartPose.offsetAndRotation(-1.42F, -0.48F, -22.5F, 0.08F, 0.0F, -0.24F));
        muzzleDamage.addOrReplaceChild("muzzle_split_right", CubeListBuilder.create()
                        .texOffs(0, 100).addBox(-0.035F, -0.035F, -0.02F,
                                0.07F, 0.07F, 2.85F),
                PartPose.offsetAndRotation(1.40F, -0.42F, -39.5F, -0.10F, 0.0F, 0.30F));
        muzzleDamage.addOrReplaceChild("muzzle_chip_left", CubeListBuilder.create()
                        .texOffs(0, 100).addBox(-0.14F, -0.045F, -0.02F,
                                0.28F, 0.09F, 0.48F),
                PartPose.offsetAndRotation(-1.52F, -0.16F, -51.0F, 0.0F, 0.0F, 0.18F));
        muzzleDamage.addOrReplaceChild("muzzle_chip_right", CubeListBuilder.create()
                        .texOffs(0, 100).addBox(-0.12F, -0.045F, -0.02F,
                                0.24F, 0.09F, 0.36F),
                PartPose.offsetAndRotation(1.50F, -0.12F, -57.0F, 0.0F, 0.0F, -0.22F));

        // Separate emissive geometry follows the actual fracture paths. It is
        // rendered only during rage in a full-bright eyes pass, so the bone
        // texture remains unchanged while cracks and empty sockets glow.
        PartDefinition rageGlow = head.addOrReplaceChild("rage_glow",
                CubeListBuilder.create(), PartPose.ZERO);
        rageGlow.addOrReplaceChild("glow_brow_left", CubeListBuilder.create()
                        .texOffs(20, 48).addBox(-0.045F, -0.045F, -0.02F,
                                0.09F, 0.09F, 2.45F),
                PartPose.offsetAndRotation(-3.82F, -3.25F, -4.25F, 0.0F, 0.0F, -0.42F));
        rageGlow.addOrReplaceChild("glow_brow_right", CubeListBuilder.create()
                        .texOffs(20, 48).addBox(-0.045F, -0.045F, -0.02F,
                                0.09F, 0.09F, 1.95F),
                PartPose.offsetAndRotation(3.76F, -3.18F, -3.55F, 0.0F, 0.0F, 0.48F));
        rageGlow.addOrReplaceChild("glow_cheek_left", CubeListBuilder.create()
                        .texOffs(20, 48).addBox(-0.045F, -0.045F, -0.02F,
                                0.09F, 0.09F, 2.75F),
                PartPose.offsetAndRotation(-4.52F, 0.55F, -4.75F, 0.18F, 0.0F, 0.32F));
        rageGlow.addOrReplaceChild("glow_cheek_right", CubeListBuilder.create()
                        .texOffs(20, 48).addBox(-0.045F, -0.045F, -0.02F,
                                0.09F, 0.09F, 2.20F),
                PartPose.offsetAndRotation(4.40F, 0.72F, -4.10F, -0.14F, 0.0F, -0.38F));
        rageGlow.addOrReplaceChild("glow_muzzle_left", CubeListBuilder.create()
                        .texOffs(20, 48).addBox(-0.045F, -0.045F, -0.02F,
                                0.09F, 0.09F, 2.30F),
                PartPose.offsetAndRotation(-1.04F, -0.48F, -22.5F, 0.08F, 0.0F, -0.24F));
        rageGlow.addOrReplaceChild("glow_muzzle_right", CubeListBuilder.create()
                        .texOffs(20, 48).addBox(-0.045F, -0.045F, -0.02F,
                                0.09F, 0.09F, 3.00F),
                PartPose.offsetAndRotation(1.02F, -0.42F, -39.5F, -0.10F, 0.0F, 0.30F));
        // The socket light is a separate, always-available emissive layer:
        // a faint cold glow at rest, intensifying sharply during rage.
        PartDefinition socketGlow = head.addOrReplaceChild("socket_glow",
                CubeListBuilder.create(), PartPose.ZERO);
        socketGlow.addOrReplaceChild("socket_glow_left", CubeListBuilder.create()
                        .texOffs(20, 48).addBox(-0.035F, -1.05F, -1.10F,
                                0.07F, 2.10F, 2.20F),
                PartPose.offset(-4.76F, -1.0F, -2.55F));
        socketGlow.addOrReplaceChild("socket_glow_right", CubeListBuilder.create()
                        .texOffs(20, 48).addBox(-0.035F, -1.05F, -1.10F,
                                0.07F, 2.10F, 2.20F),
                PartPose.offset(4.76F, -1.0F, -2.55F));

        // Independent neck pivot: positioned behind the skull but parented to
        // the body root, so head rotation never carries the long neck with it.
        PartDefinition neckRoot = root.addOrReplaceChild(
                "neck_root", CubeListBuilder.create(), PartPose.offset(0.0F, -3.0F, 0.0F));
        PartDefinition parent = neckRoot;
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
                    : PartPose.offset(0.0F, -SEGMENT_SPACING, 0.0F);
            PartDefinition segment = parent.addOrReplaceChild(
                    String.format("neck_%03d", i), section, pivot);

            // Raised ivory vertebral collars sit where neighbouring neck
            // segments overlap. Four plates wrap the section like a real
            // bony articulation; a dorsal spine ridge gives each joint depth.
            if (i > 0 && i % 20 == 0) {
                float collarWidth = width + 0.48F;
                float collarDepth = depth + 0.48F;
                PartDefinition joint = segment.addOrReplaceChild("vertebra_joint",
                        CubeListBuilder.create(), PartPose.offset(0.0F, -6.25F, 0.0F));
                joint.addOrReplaceChild("dorsal_ring", CubeListBuilder.create().texOffs(100, 36)
                                .addBox(-collarWidth / 2.0F, -0.72F, -depth / 2.0F - 0.34F,
                                        collarWidth, 1.44F, 0.58F, new CubeDeformation(0.10F)),
                        PartPose.ZERO);
                joint.addOrReplaceChild("ventral_ring", CubeListBuilder.create().texOffs(100, 36)
                                .addBox(-collarWidth / 2.0F, -0.72F, depth / 2.0F - 0.22F,
                                        collarWidth, 1.44F, 0.58F, new CubeDeformation(0.10F)),
                        PartPose.ZERO);
                joint.addOrReplaceChild("left_ring", CubeListBuilder.create().texOffs(100, 36)
                                .addBox(-width / 2.0F - 0.30F, -0.72F, -collarDepth / 2.0F,
                                        0.58F, 1.44F, collarDepth, new CubeDeformation(0.10F)),
                        PartPose.ZERO);
                joint.addOrReplaceChild("right_ring", CubeListBuilder.create().texOffs(100, 36)
                                .addBox(width / 2.0F - 0.28F, -0.72F, -collarDepth / 2.0F,
                                        0.58F, 1.44F, collarDepth, new CubeDeformation(0.10F)),
                        PartPose.ZERO);
                joint.addOrReplaceChild("spinous_process", CubeListBuilder.create().texOffs(100, 36)
                                .addBox(-0.62F, -1.05F, -depth / 2.0F - 0.82F,
                                        1.24F, 2.10F, 0.78F, new CubeDeformation(0.08F)),
                        PartPose.ZERO);
            }

            // Five dense rows of black locks cover the broad outer face of the neck.
            // Add a final station explicitly so the mane reaches the last segment.
            if (i % MANE_SPACING == 0 || i == SEGMENTS - 1) {
                int station = i == SEGMENTS - 1 ? MANE_STATIONS - 1 : i / MANE_SPACING;
                for (int side = 0; side < MANE_SIDES; side++) {
                    float sideSign = side == 0 ? -1.0F : 1.0F;
                    PartDefinition maneRoot = segment.addOrReplaceChild(
                            String.format("mane_root_%02d_%d", station, side),
                            CubeListBuilder.create(),
                            PartPose.offset(0.0F, 0.0F, -depth / 2.0F - 0.28F));
                    for (int lock = 0; lock < MANE_LOCKS; lock++) {
                        boolean undercoat = lock >= MANE_PRIMARY_LOCKS;
                        int row = undercoat ? lock - MANE_PRIMARY_LOCKS : lock;
                        int rowCount = undercoat ? MANE_SECONDARY_LOCKS : MANE_PRIMARY_LOCKS;
                        float centerDistance = Math.abs(row - (rowCount - 1) * 0.5F);
                        // The top coat spans the broad face; a shorter, offset
                        // undercoat fills the gaps and gives the mane real depth.
                        float strandNoise = random01(0x3D91A7C5, station, lock);
                        float spacingNoise = random01(0x6E624EB7, station, lock + 31);
                        float spread = undercoat
                                ? (row - (rowCount - 1) * 0.5F) * 1.62F
                                : (row - (rowCount - 1) * 0.5F) * 1.08F;
                        // Every lock receives its own stable offset. The gaps
                        // vary from strand to strand instead of forming rigid rows.
                        spread += (strandNoise - 0.5F) * (undercoat ? 1.05F : 0.82F);
                        float length = undercoat
                                ? 36.0F + row * 1.8F + ((station + row) % 3) * 1.2F
                                    + (spacingNoise - 0.5F) * 8.0F
                                : 58.0F + centerDistance * 1.6F
                                    + ((station + row) % 3) * 1.5F
                                    + (strandNoise - 0.5F) * 9.0F;
                        float thickness = (undercoat
                                ? 0.72F - centerDistance * 0.10F
                                : 1.08F - centerDistance * 0.09F)
                                * (0.86F + spacingNoise * 0.28F);
                        float split = undercoat ? 20.0F : 31.0F;
                        float baseLength = split + 3.0F;

                        // Uneven side barbs and staggered lengths create a
                        // naturally torn silhouette rather than a straight edge.
                        float fringeY1 = 4.0F + ((station + row * 2) % 4) * 2.0F;
                        float fringeY2 = 14.0F + ((station * 3 + row) % 5) * 1.8F;
                        float fringeLength1 = 4.0F + ((station + lock) % 4) * 1.45F;
                        float fringeLength2 = 4.5F + ((station * 2 + lock) % 5) * 1.25F;
                        CubeListBuilder strandShape = CubeListBuilder.create()
                                .texOffs(108, 54)
                                .addBox(-thickness / 2.0F, 0.0F, -0.22F,
                                        thickness, baseLength, 0.44F,
                                        new CubeDeformation(0.06F))
                                .texOffs(108, 54)
                                .addBox(-thickness / 2.0F - 0.20F, fringeY1, -0.17F,
                                        0.38F, fringeLength1, 0.34F,
                                        new CubeDeformation(0.025F))
                                .texOffs(108, 54)
                                .addBox(thickness / 2.0F - 0.16F, fringeY2, -0.17F,
                                        0.38F, fringeLength2, 0.34F,
                                        new CubeDeformation(0.025F));

                        float verticalJitter = (random01(0x1A2B3C4D, station, lock) - 0.5F)
                                * (undercoat ? 2.8F : 2.1F);
                        float depthJitter = (random01(0x7F4A7C15, station, lock + 73) - 0.5F) * 0.72F;
                        PartDefinition lockRoot = maneRoot.addOrReplaceChild("lock_" + lock,
                                strandShape,
                                PartPose.offset(spread, verticalJitter,
                                        sideSign * (row * 0.12F) - (undercoat ? 0.48F : 0.0F)
                                                + depthJitter));
                        lockRoot.addOrReplaceChild("tip",
                                CubeListBuilder.create().texOffs(108, 54)
                                        .addBox(-thickness * 0.40F, 0.0F, -0.18F,
                                                thickness * 0.80F, length - split, 0.36F,
                                                new CubeDeformation(0.035F))
                                        .texOffs(108, 54)
                                        .addBox(-thickness * 0.60F, (length - split) * 0.48F,
                                                -0.13F, thickness * 0.22F,
                                                (length - split) * 0.30F, 0.26F,
                                                new CubeDeformation(0.02F)),
                                PartPose.offset(0.0F, split, 0.0F));
                    }
                }
            }

            parent = segment;
        }

        // A separate, client-side vertebral coil follows the captured entity.
        // It makes the wrap readable even when the distant end of the enormous
        // neck is outside the camera view or hidden behind terrain.
        PartDefinition captureWrap = root.addOrReplaceChild("capture_wrap",
                CubeListBuilder.create(), PartPose.ZERO);
        for (int i = 0; i < CAPTURE_WRAP_LINKS; i++) {
            captureWrap.addOrReplaceChild(String.format("wrap_%02d", i),
                    CubeListBuilder.create()
                            .texOffs(32, 0)
                            .addBox(-4.15F, -1.85F, -2.55F, 8.30F, 3.70F, 5.10F,
                                    new CubeDeformation(0.14F))
                            .texOffs(100, 36)
                            .addBox(-2.75F, -2.15F, -2.82F, 5.50F, 0.42F, 5.64F,
                                    new CubeDeformation(0.08F)),
                    PartPose.ZERO);
        }

        // A temporary articulated extension bridges the skull-side neck anchor
        // to the victim while a capture is active. Each link follows a smooth
        // curved path, so the coil visibly belongs to Long Horse's neck.
        PartDefinition captureLead = root.addOrReplaceChild("capture_lead",
                CubeListBuilder.create(), PartPose.ZERO);
        for (int i = 0; i < CAPTURE_LEAD_LINKS; i++) {
            captureLead.addOrReplaceChild(String.format("lead_%03d", i),
                    CubeListBuilder.create().texOffs(32, 0)
                            .addBox(-4.40F, -1.75F, -2.15F, 8.80F, 3.50F, 4.30F,
                                    new CubeDeformation(0.10F)),
                    PartPose.ZERO);
        }

        return LayerDefinition.create(mesh, 128, 128);
    }


    private static float attackHeadOffset(int type, float prep, float hit, float recover) {
        return switch (type) {
            case 1 -> prep * 1.8F - hit * 3.2F + recover * 0.7F;
            case 2 -> prep * 0.8F + hit * 2.6F - recover * 0.4F;
            case 3 -> prep * 1.2F - hit * 1.7F;
            case 4 -> prep * 1.0F - hit * 2.2F + recover * 0.5F;
            case 5 -> prep * 0.5F + hit * 1.6F;
            case 6 -> prep * 1.5F - hit * 2.8F;
            case 7 -> prep * 1.0F - hit * 1.2F + recover * 0.8F;
            case 8 -> prep * 1.7F - hit * 3.5F + recover * 0.3F;
            case 9 -> prep * 1.2F - hit * 2.4F + (float)Math.sin(hit * 9.0F) * 0.8F;
            case 10 -> -prep * 1.8F + hit * 1.4F - recover * 0.7F;
            case 11 -> prep * 2.2F - hit * 4.2F + recover * 1.0F;
            case 12 -> prep * 2.8F - hit * 5.2F + recover * 1.4F;
            case 13 -> prep * 1.6F - hit * 2.2F + recover * 0.5F;
            case 14 -> -prep * 0.55F + hit * 0.25F - recover * 0.10F;
            case 18 -> prep * 1.25F - hit * 3.10F + recover * 1.45F;
            default -> 0.0F;
        };
    }

    private static float attackPitch(int type, float prep, float hit, float recover) {
        return switch (type) {
            case 1 -> -prep * 0.48F + hit * 0.92F - recover * 0.16F;
            case 2 -> prep * 0.38F - hit * 0.72F;
            case 3 -> -prep * 0.30F + hit * 0.55F;
            case 4 -> -prep * 0.22F + hit * 0.86F;
            case 5 -> prep * 0.45F - hit * 0.66F;
            case 6 -> -prep * 0.58F + hit * 1.05F;
            case 7 -> prep * 0.35F - hit * 0.42F + recover * 0.18F;
            case 8 -> -prep * 0.62F + hit * 1.18F;
            case 9 -> -prep * 0.48F + hit * 0.86F - recover * 0.28F;
            case 10 -> prep * 0.72F - hit * 0.42F + recover * 0.20F;
            case 11 -> -prep * 0.82F + hit * 1.42F - recover * 0.30F;
            case 12 -> prep * 0.92F - hit * 1.72F + recover * 0.24F;
            case 13 -> -prep * 0.42F + hit * 0.58F - recover * 0.12F;
            case 14 -> -prep * 0.18F + hit * 0.10F;
            case 18 -> -prep * 0.52F + hit * 1.38F - recover * 0.24F;
            default -> 0.0F;
        };
    }

    private static float attackYaw(int type, float prep, float hit, float recover) {
        float side = (type % 2 == 0) ? 1.0F : -1.0F;
        return switch (type) {
            case 1, 4 -> side * (prep * 0.16F - hit * 0.92F + recover * 0.12F);
            case 2, 5 -> side * (prep * 0.52F + hit * 0.24F);
            case 3, 6 -> side * (prep * 0.28F - hit * 0.72F);
            case 7 -> side * (prep * 0.78F - hit * 0.35F);
            case 8 -> side * (prep * 0.20F + hit * 0.95F);
            case 9 -> side * (prep * 0.52F - hit * 0.72F + recover * 0.24F);
            case 10 -> side * (prep * 0.16F + hit * 0.30F);
            case 11 -> side * (prep * 0.32F - hit * 0.48F);
            case 12 -> side * (prep * 0.62F - hit * 0.98F + recover * 0.26F);
            case 13 -> side * (prep * 0.28F + hit * 0.48F - recover * 0.10F);
            case 14 -> side * (prep * 0.08F - hit * 0.06F);
            case 18 -> side * (prep * 0.28F - hit * 0.72F + recover * 0.18F);
            default -> 0.0F;
        };
    }

    private static float attackRoll(int type, float prep, float hit, float recover) {
        float side = (type % 2 == 0) ? 1.0F : -1.0F;
        return switch (type) {
            case 1, 8 -> side * (prep * 0.10F - hit * 0.52F);
            case 2, 6 -> side * (prep * 0.22F + hit * 0.35F);
            case 3, 5 -> side * (prep * 0.32F - hit * 0.24F);
            case 4, 7 -> side * (prep * 0.18F + hit * 0.48F - recover * 0.12F);
            case 9 -> side * (prep * 0.30F + hit * 0.58F);
            case 10 -> side * (prep * 0.18F - hit * 0.34F);
            case 11 -> side * (prep * 0.12F + hit * 0.62F);
            case 12 -> side * (prep * 0.28F + hit * 0.92F - recover * 0.18F);
            case 13 -> side * (prep * 0.16F + hit * 0.38F - recover * 0.08F);
            case 14 -> side * (prep * 0.04F - hit * 0.03F);
            case 18 -> side * (prep * 0.22F + hit * 0.82F - recover * 0.16F);
            default -> 0.0F;
        };
    }

    private static float attackNeckWave(int type, float progress,
                                        float prep, float hit, float recover) {
        float front = smoothstep((progress - 0.02F) / 0.22F);
        float middle = (float)Math.sin(progress * Math.PI);
        float traveling = (float)Math.sin(progress * 13.0F - hit * 5.0F);
        float side = (type % 2 == 0) ? 1.0F : -1.0F;
        return switch (type) {
            case 1 -> front * (-prep * 0.22F + hit * 0.78F) * (1.0F - progress * 0.65F);
            case 2 -> middle * (prep * 0.30F - hit * 0.72F) * side;
            case 3 -> traveling * hit * 0.34F;
            case 4 -> front * (prep * 0.18F - hit * 0.92F);
            case 5 -> (float)Math.sin(progress * Math.PI * 2.0F) * (prep * 0.22F + hit * 0.44F);
            case 6 -> middle * (prep * 0.48F - hit * 0.66F);
            case 7 -> traveling * (prep * 0.25F + hit * 0.30F) * side;
            case 8 -> front * (-prep * 0.36F + hit * 1.05F) + middle * hit * 0.24F;
            case 9 -> (float)Math.sin(progress * Math.PI * 3.0F) * (prep * 0.30F + hit * 0.72F);
            case 10 -> front * (prep * 0.54F - hit * 0.88F) * (1.0F - progress * 0.45F);
            case 11 -> front * (-prep * 0.42F + hit * 1.22F) + middle * hit * 0.38F;
            case 12 -> front * (-prep * 0.72F + hit * 1.30F)
                    + traveling * (prep * 0.46F + hit * 0.62F) * (1.0F - progress * 0.55F);
            case 14 -> {
                // A violent extension straightens every joint into one long thrust.
                float extension = smoothstep((hit - 0.02F) / 0.22F)
                        * (1.0F - smoothstep((hit - 0.72F) / 0.22F));
                yield -extension * 1.28F * (1.0F - progress * 0.04F);
            }
            case 18 -> {
                // Several stacked coils travel along the distal neck. The tip
                // recoils first, lashes forward, then cinches tightly around the victim.
                float distal = smoothstep((progress - 0.54F) / 0.12F)
                        * (1.0F - smoothstep((progress - 0.997F) / 0.010F));
                float coilPhase = progress * 58.0F - hit * 11.5F;
                float stackedCoils = (float)Math.sin(coilPhase) * 0.78F
                        + (float)Math.sin(coilPhase * 0.5F + 0.8F) * 0.34F;
                float recoil = (1.0F - smoothstep((hit - 0.10F) / 0.16F))
                        * (float)Math.sin(progress * 9.0F) * prep * 0.38F;
                float cinch = smoothstep((hit - 0.16F) / 0.24F);
                yield distal * (recoil + cinch * (stackedCoils
                        + prep * 0.22F - recover * 0.92F));
            }
            case 15 -> {
                float lift = smoothstep((hit - 0.04F) / 0.55F);
                float spiral = (float)Math.sin(progress * 34.0F - hit * 10.0F);
                yield lift * spiral * (0.72F + progress * 0.46F)
                        + prep * (float)Math.sin(progress * 18.0F) * 0.20F;
            }
            case 16 -> {
                float rise = smoothstep((hit - 0.02F) / 0.20F)
                        * (1.0F - smoothstep((hit - 0.32F) / 0.18F));
                float dive = smoothstep((hit - 0.30F) / 0.16F)
                        * (1.0F - smoothstep((hit - 0.78F) / 0.16F));
                yield -rise * 0.42F + dive * (1.15F + progress * 0.18F);
            }
            case 17 -> {
                float orbit = smoothstep((hit - 0.03F) / 0.18F)
                        * (1.0F - smoothstep((hit - 0.82F) / 0.12F));
                float phase = progress * 48.0F - hit * 12.0F;
                yield orbit * ((float)Math.sin(phase) * 0.92F
                        + (float)Math.cos(phase * 0.5F) * 0.34F);
            }
            case 13 -> {
                // Keep the first 18% of the chain low and almost still.
                // The remaining segments form successive tightening loops
                // that travel upward around the captured player.
                float anchored = 1.0F - smoothstep((progress - 0.13F) / 0.09F);
                float upper = smoothstep((progress - 0.16F) / 0.12F);
                float coilPhase = progress * 38.0F - hit * 8.5F;
                float risingWave = (float)Math.sin(coilPhase);
                float winding = (float)Math.cos(coilPhase);
                float liftWave = smoothstep((hit - 0.04F) / 0.72F);
                yield anchored * (float)Math.sin(progress * 10.0F) * 0.035F
                        + upper * liftWave * (winding * 1.05F + risingWave * 0.62F)
                        + upper * prep * 0.18F;
            }
            default -> 0.0F;
        };
    }

    public void renderRageGlow(com.mojang.blaze3d.vertex.PoseStack poseStack,
                               com.mojang.blaze3d.vertex.VertexConsumer consumer,
                               int packedOverlay, float intensity, boolean secondPhase) {
        // A cold ivory-blue light remains deep inside the hollow sockets even
        // when calm; rage drives it toward an intense, almost white flare.
        float socketIntensity = 0.055F + Math.min(1.0F, intensity) * 0.90F;
        int socketAlpha = (int)(Math.min(1.0F, socketIntensity) * 255.0F);
        int socketColor = (socketAlpha << 24) | (205 << 16) | (235 << 8) | 255;
        socketGlow.render(poseStack, consumer, 15728880, packedOverlay, socketColor);
        if (intensity <= 0.025F) return;
        int alpha = (int)(Math.min(1.0F, intensity) * 255.0F);
        int glowColor = secondPhase
                ? (alpha << 24) | (255 << 16) | (2 << 8) | 24
                : (alpha << 24) | (255 << 16) | (9 << 8) | 2;
        rageGlow.render(poseStack, consumer, 15728880, packedOverlay, glowColor);
    }

    @Override
    public void setupAnim(LongHorseEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        float time = ageInTicks * 0.018F;
        float pet = entity.getPetTicks() > 0
                ? (float)Math.sin((32 - entity.getPetTicks()) / 32.0F * Math.PI) : 0.0F;
        float movement = entity.isFlying() ? 0.85F : (float)Math.min(1.0D,
                entity.getDeltaMovement().horizontalDistance() * 2.0D);
        float chase = entity.getRageBlend();
        float phaseBlend = entity.isSecondPhase() ? 1.0F : 0.0F;
        rageGlow.visible = chase > 0.025F || phaseBlend > 0.0F;
        socketGlow.visible = true;
        float repairBlend = entity.isBoneRepairing() ? 1.0F : 0.0F;
        float flight = entity.getFlightBlend();
        float rush = entity.getFlightRush();
        float attack = entity.getAttackProgress();
        int attackType = entity.getAttackType();
        float flightTransition = (float)Math.sin(flight * Math.PI);
        NeckInertiaState neckInertia;
        synchronized (NECK_INERTIA) {
            neckInertia = NECK_INERTIA.computeIfAbsent(entity, ignored -> new NeckInertiaState());
        }
        float neckDeltaTime = Float.isNaN(neckInertia.previousAge) ? 1.0F
                : clamp(ageInTicks - neckInertia.previousAge, 0.0F, 1.5F);
        neckInertia.previousAge = ageInTicks;

        // Each attack has a distinct anticipation, strike and recovery curve.
        float anticipation = smoothstep(attack / 0.34F);
        float impact = smoothstep((attack - 0.25F) / 0.18F)
                * (1.0F - smoothstep((attack - 0.57F) / 0.18F));
        float recovery = smoothstep((attack - 0.55F) / 0.45F);
        if (attackType == 18) {
            // Dedicated long-form timing: reach, coil, lift, release and recovery.
            anticipation = smoothstep(attack / 0.22F);
            impact = smoothstep((attack - 0.735F) / 0.115F)
                    * (1.0F - smoothstep((attack - 0.91F) / 0.055F));
            recovery = smoothstep((attack - 0.885F) / 0.105F);
        }
        float attackPulse = (float)Math.sin(attack * Math.PI);
        // Slow, weighty breathing; walking slightly raises the breathing rate.
        float breathRate = 0.075F + movement * 0.035F;
        float breathPhase = ageInTicks * breathRate;
        float breath = (float)Math.sin(breathPhase);
        float breathPulse = (float)Math.pow(Math.max(0.0F, breath), 2.0F);

        int seed = entity.getAnimationSeed();
        // An occasional long, deliberate exhale gives the creature a distinct
        // personality beat. The per-entity seed offsets the cycle so groups do
        // not all perform the gesture in unison.
        float exhaleCycle = 620.0F + random01(seed, 81, 19) * 280.0F;
        float exhaleOffset = random01(seed, 82, 23) * exhaleCycle;
        float exhaleTime = (ageInTicks + exhaleOffset) % exhaleCycle;
        float deepExhale = exhaleTime < 76.0F
                ? (float)Math.sin(Math.PI * exhaleTime / 76.0F) : 0.0F;
        float personality = random01(seed, 7, 17);
        net.minecraft.world.entity.LivingEntity watchedTarget = entity.getTarget();
        float stalking = watchedTarget != null && watchedTarget.isAlive() ? 1.0F : 0.0F;
        float closeStare = watchedTarget == null ? 0.0F
                : 1.0F - smoothstep((entity.distanceTo(watchedTarget) - 3.0F) / 22.0F);
        float stareCycleLength = 205.0F + random01(seed, 91, 13) * 115.0F;
        float stareCycleOffset = random01(seed, 92, 17) * stareCycleLength;
        float stareCycle = (ageInTicks + stareCycleOffset) % stareCycleLength;
        float stareSnap = smoothstep((stareCycle - 92.0F) / 3.0F)
                * (1.0F - smoothstep((stareCycle - 103.0F) / 7.0F));
        float predatoryTilt = stalking * (0.15F + closeStare * 0.095F);
        float spatialScale = 4.0F + random01(seed, 3, 5) * 6.0F;
        float timeScale = 55.0F + random01(seed, 5, 9) * 95.0F;
        float motionSpeed = 0.70F + personality * 0.60F + chase * 1.65F
                + phaseBlend * 1.15F;

        // Enlarge the skull uniformly while preserving its existing UV layout.
        // Its pivot remains independent, so the neck will not inherit this scale.
        float phaseSkullScale = 1.32F + phaseBlend * 0.08F;
        // Narrow the whole skull silhouette while keeping the muzzle integrated.
        head.xScale = phaseSkullScale * 0.82F;
        head.yScale = phaseSkullScale;
        head.zScale = phaseSkullScale;

        // The skull freely looks around on its own pivot.
        headAxis.y = 10.0F + (float)Math.sin(time * 0.72F + personality) * 0.65F
                + breathPulse * 0.20F - deepExhale * 0.42F
                - flightTransition * 0.75F - rush * 0.30F
                - stalking * (0.22F + closeStare * 0.28F)
                + attack * attackHeadOffset(attackType, anticipation, impact, recovery);
        headAxis.x = (float)Math.sin(time * 0.17F + personality * 2.0F) * 0.30F
                + chase * (float)Math.sin(time * 1.35F + personality) * 0.34F
                + stalking * (float)Math.sin(time * 0.10F + personality * 5.0F) * 0.16F;
        headAxis.z = (float)Math.cos(time * 0.14F + personality * 3.0F) * 0.28F
                - chase * (1.35F + (float)Math.sin(time * 1.75F + personality) * 0.48F)
                - stalking * (0.32F + closeStare * 0.52F);
        // Keep the skull's long muzzle aligned horizontally with the flight direction.
        // The previous quarter-turn pointed the muzzle upward and hid most of its face.
        headAxis.xRot = 0.0F;
        head.x = 0.0F;
        head.y = 0.0F;
        head.z = 0.0F;
        head.yRot = netHeadYaw * ((float)Math.PI / 180.0F) * 0.82F
                + (float)Math.sin(time * 0.37F + personality * 5.0F) * 0.11F
                + smoothNoise(time * 0.10F, 2.0F, seed) * 0.08F
                + chase * (float)Math.sin(time * 1.85F + personality * 2.0F) * 0.17F
                // Slow, searching sweeps are interrupted by quick predatory
                // snaps; the skull turns independently from the neck chain.
                + (float)Math.sin(time * 0.62F + personality * 8.0F) * (0.13F + chase * 0.16F)
                + smoothNoise(time * (0.22F + chase * 0.18F), 7.0F, seed + 41)
                        * (0.045F + chase * 0.13F);
        // The parent pivot already aligns the skull with the neck. These
        // child rotations remain local, so the skull can still turn freely.
        float naturalHeadPitch = headPitch * ((float)Math.PI / 180.0F) * 0.62F
                + (float)Math.sin(time * 0.29F + personality * 8.0F) * 0.07F
                - pet * 0.12F + deepExhale * 0.16F
                + chase * (float)Math.sin(time * 2.15F) * 0.035F;
        // During flight, do not inherit the entity's upward climb pitch: keep
        // the muzzle almost level, allowing only a tiny downward correction.
        float flightHeadPitch = clamp(headPitch * ((float)Math.PI / 180.0F) * 0.10F,
                0.0F, 0.035F);
        head.xRot = lerp(naturalHeadPitch, flightHeadPitch, smoothstep(flight));
        head.yRot += deepExhale * 0.075F
                + stalking * (0.055F + closeStare * 0.075F + stareSnap * 0.30F)
                + attack * attackYaw(attackType, anticipation, impact, recovery);
        float preSlamRoar = attackType == 18
                ? smoothstep((attack - 0.015F) / 0.08F)
                    * (1.0F - smoothstep((attack - 0.22F) / 0.12F)) : 0.0F;
        head.zRot = (float)Math.sin(time * 0.23F + personality * 3.0F) * 0.045F
                + predatoryTilt + stareSnap * 0.12F
                + attack * attackRoll(attackType, anticipation, impact, recovery)
                + preSlamRoar * (float)Math.sin(ageInTicks * 0.9F) * 0.10F;
        head.xRot += stalking * (0.045F + closeStare * 0.075F + stareSnap * 0.10F)
                + attack * attackPitch(attackType, anticipation, impact, recovery)
                - preSlamRoar * 0.24F;
        head.yRot += preSlamRoar * (float)Math.sin(ageInTicks * 0.62F) * 0.12F
                + phaseBlend * (float)Math.sin(ageInTicks * 0.31F) * 0.055F;
        // A damped head spring removes snapping when the skull changes aim or
        // reverses direction during a grab. Each axis has its own restrained inertia.
        if (!neckInertia.headInitialized) {
            neckInertia.headX = head.xRot;
            neckInertia.headY = head.yRot;
            neckInertia.headZ = head.zRot;
            neckInertia.headInitialized = true;
        } else if (neckDeltaTime > 0.0F) {
            float headDamping = (float)Math.pow(0.74F, neckDeltaTime);
            neckInertia.headVelocityX = clamp((neckInertia.headVelocityX
                    + angleDifference(head.xRot, neckInertia.headX) * 0.22F * neckDeltaTime)
                    * headDamping, -0.14F, 0.14F);
            neckInertia.headVelocityY = clamp((neckInertia.headVelocityY
                    + angleDifference(head.yRot, neckInertia.headY) * 0.20F * neckDeltaTime)
                    * headDamping, -0.16F, 0.16F);
            neckInertia.headVelocityZ = clamp((neckInertia.headVelocityZ
                    + angleDifference(head.zRot, neckInertia.headZ) * 0.22F * neckDeltaTime)
                    * headDamping, -0.12F, 0.12F);
            neckInertia.headX += neckInertia.headVelocityX * neckDeltaTime;
            neckInertia.headY += neckInertia.headVelocityY * neckDeltaTime;
            neckInertia.headZ += neckInertia.headVelocityZ * neckDeltaTime;
        }
        head.xRot = neckInertia.headX;
        head.yRot = neckInertia.headY;
        head.zRot = neckInertia.headZ;
        // The long nasal tip and nostrils have their own tiny bone-joint motion:
        // a breathing flex while calm, stronger tremor and recoil while enraged.
        float muzzleBreath = (float)Math.sin(time * 0.78F + personality * 11.0F);
        float muzzleTwitch = smoothNoise(time * (0.48F + chase * 0.42F), 3.0F, seed + 73);
        nasalTip.xRot = muzzleBreath * (0.012F + chase * 0.018F)
                + muzzleTwitch * chase * 0.025F
                + attack * attackPitch(attackType, anticipation, impact, recovery) * 0.12F;
        nasalTip.yRot = muzzleTwitch * (0.012F + chase * 0.022F);
        leftNostril.xRot = muzzleBreath * 0.035F + chase * muzzleTwitch * 0.045F;
        rightNostril.xRot = -muzzleBreath * 0.031F - chase * muzzleTwitch * 0.041F;
        leftNostril.yRot = muzzleTwitch * 0.025F;
        rightNostril.yRot = -muzzleTwitch * 0.025F;
        // The jaw and muzzle subtly open on each forceful exhale.

        // Anchor the neck directly behind the skull. The first joints are shaped
        // to leave the occipital plate horizontally, then ease into the long curve.
        neckRoot.setPos(headAxis.x, headAxis.y, headAxis.z + 7.0F);
        neckRoot.xRot = (float)Math.sin(time * 0.26F + personality * 4.0F) * 0.035F
                + deepExhale * 0.055F - smoothstep(flight) * 1.42F
                - flightTransition * 0.045F - rush * 0.025F;
        neckRoot.yRot = (float)Math.sin(time * 0.21F + personality * 2.0F) * 0.028F
                + attack * attackYaw(attackType, anticipation, impact, recovery) * 0.42F;
        neckRoot.zRot = (float)Math.sin(time * 0.19F + personality * 3.0F) * 0.025F
                + breath * 0.008F + rush * 0.055F
                + attack * attackRoll(attackType, anticipation, impact, recovery) * 0.35F;

        // Spring-damper state gives each lock weight and inertia. A quick skull
        // turn injects momentum; the locks overshoot and gradually settle again.
        float maneDt = Float.isNaN(previousManeTime) ? 1.0F
                : Math.max(0.0F, Math.min(1.5F, ageInTicks - previousManeTime));
        float yawDelta = Float.isNaN(previousManeTime) ? 0.0F
                : netHeadYaw - previousManeYaw;
        while (yawDelta > 180.0F) yawDelta -= 360.0F;
        while (yawDelta < -180.0F) yawDelta += 360.0F;
        float pitchDelta = Float.isNaN(previousManeTime) ? 0.0F
                : headPitch - previousManePitch;
        previousManeYaw = netHeadYaw;
        previousManePitch = headPitch;
        previousManeTime = ageInTicks;

        // A slow, coherent ambient breeze moves the mane even while the creature
        // stands still. Gusts travel along the neck; rain slightly amplifies them.
        float windField = smoothNoise(ageInTicks * 0.0065F, 1.7F, seed ^ 0x4F1BBCDC);
        float gustField = smoothNoise(ageInTicks * 0.017F, 4.3F, seed ^ 0x2D5A71E3);
        float windDirection = (float)Math.sin(ageInTicks * 0.0045F + windField * 1.8F);
        float gustStrength = 0.45F + (gustField + 1.0F) * 0.275F;
        float weatherWind = entity.level().isRaining() ? 1.35F : 1.0F;
        float ambientWind = (0.035F + Math.abs(windField) * 0.035F)
                * gustStrength * weatherWind;
        // Rare storm-like gusts: a slow noise front crosses the mane from
        // the upper neck to the tips. The high threshold keeps these events
        // occasional; spring damping makes each lock lean, overshoot and recover.
        float strongGustDirection = smoothNoise(ageInTicks * 0.00115F, 13.7F,
                seed ^ 0x6A09E667);
        float strongGustRainBoost = entity.level().isRaining() ? 1.18F : 1.0F;
        float skullGustNoise = smoothNoise(ageInTicks * 0.0017F, 21.3F,
                seed ^ 0x510E527F);
        float skullGust = (float)Math.pow(Math.max(0.0F, skullGustNoise - 0.24F), 3.0D)
                * 3.8F * (1.0F + chase * 0.45F);
        float skullGustDirection = smoothNoise(ageInTicks * 0.0011F, 29.1F,
                seed ^ 0x1F83D9AB);

        // The forelock uses the same weighted spring response as the neck mane.
        // Alternating strands cross in front of the brow instead of moving as a sheet.
        for (int i = 0; i < skullManeLocks.length; i++) {
            float strandSign = (i % 2 == 0) ? -1.0F : 1.0F;
            float lengthFactor = 1.0F + (i % 2) * 0.22F;
            ModelPart strand = skullManeLocks[i];
            strand.zRot = strandSign * skullGust * (0.38F + i * 0.055F)
                    + (float)Math.sin(ageInTicks * 0.075F + i * 1.4F) * 0.025F;
            strand.xRot = -0.08F + skullGust * (0.42F + lengthFactor * 0.16F);
            strand.yRot = skullGustDirection * skullGust * (0.30F + i * 0.08F);
        }

        for (int station = 0; station < MANE_STATIONS; station++) {
            float wave = (float)Math.sin(ageInTicks * (0.105F + movement * 0.055F + chase * 0.19F)
                    - station * 0.31F + personality * 5.0F);
            float secondary = (float)Math.sin(ageInTicks * (0.17F + chase * 0.24F) - station * 0.19F);
            float stationWeight = 0.72F + station / (float)(MANE_STATIONS - 1) * 0.55F;
            float windWave = (float)Math.sin(ageInTicks * 0.012F - station * 0.24F
                    + windField * 2.0F);
            float stationWind = ambientWind * (0.55F + station / (float)(MANE_STATIONS - 1) * 0.8F);
            float gustFront = smoothNoise(ageInTicks * 0.0042F
                    - station * 0.105F, 8.1F, seed ^ 0x3C6EF372);
            float strongGust = 0.0F;
            for (int side = 0; side < MANE_SIDES; side++) {
                int group = station * MANE_SIDES + side;
                float sideSign = side == 0 ? -1.0F : 1.0F;
                for (int lock = 0; lock < MANE_LOCKS; lock++) {
                    boolean undercoat = lock >= MANE_PRIMARY_LOCKS;
                    int row = undercoat ? lock - MANE_PRIMARY_LOCKS : lock;
                    float layerMotion = undercoat ? 1.18F : 1.0F;
                    float phase = row * 0.72F + side * 0.45F + (undercoat ? 0.38F : 0.0F);
                    float tipLag = 1.0F + row * 0.34F + (undercoat ? 0.16F : 0.0F);
                    // Each strand has its own response profile. This makes a
                    // head snap ripple through the coat instead of moving it as
                    // one sheet, and gives every gust a varied, uneven result.
                    float turnSensitivity = 0.72F + random01(seed ^ 0x2F6E2B1D,
                            station, lock) * 0.88F;
                    float gustSensitivity = 0.68F + random01(seed ^ 0x6C8E9CF5,
                            station, lock) * 1.12F;
                    float strandDelay = 0.78F + random01(seed ^ 0x51A7D39B,
                            station, lock) * 0.44F;

                    float rageWhip = chase * (float)Math.sin(ageInTicks * 0.42F
                            - station * 0.29F + row * 0.9F + phase) * (0.20F + row * 0.045F);
                    float targetSwing = 0.035F + wave * 0.028F * tipLag
                            + flight * (0.08F + row * 0.035F) * layerMotion
                            + rush * (0.10F + row * 0.04F) * layerMotion
                            + movement * (float)Math.sin(limbSwing * 0.55F
                            - station * 0.18F + phase) * 0.025F
                            + stationWind * windWave * tipLag * 0.24F * gustSensitivity
                            + rageWhip * 0.18F;
                    // Gravity keeps every neck lock hanging down. Wind and motion may
                    // sway the strands, but can never flip them upward or sideways.
                    targetSwing = clamp(targetSwing, -0.10F, 0.10F);
                    float targetSide = sideSign * 0.025F + secondary * 0.012F
                            + windDirection * stationWind * 0.12F * gustSensitivity
                            + chase * (float)Math.cos(ageInTicks * 0.24F
                            - station * 0.18F + row * 0.5F) * 0.025F;

                    targetSide = clamp(targetSide, -0.055F, 0.055F);

                    // Individual spring impulses from skull yaw and pitch,
                    // with per-strand sensitivity and delayed follow-through.
                    if (maneDt > 0.0F) {
                        maneVelocity[group][lock] += pitchDelta * 0.0018F
                                * stationWeight * tipLag * turnSensitivity;
                        maneSideVelocity[group][lock] -= yawDelta * 0.0028F
                                * stationWeight * tipLag * turnSensitivity * sideSign;
                        float spring = (0.16F / tipLag) * strandDelay;
                        maneVelocity[group][lock] += (targetSwing - maneSwing[group][lock])
                                * spring * maneDt;
                        maneSideVelocity[group][lock] += (targetSide - maneSideSwing[group][lock])
                                * spring * maneDt;
                        float damping = (0.30F + row * 0.035F + (undercoat ? 0.015F : 0.0F))
                                * maneDt;
                        maneVelocity[group][lock] *= Math.max(0.0F, 1.0F - damping);
                        maneSideVelocity[group][lock] *= Math.max(0.0F, 1.0F - damping);
                        maneSwing[group][lock] += maneVelocity[group][lock] * maneDt;
                        maneSideSwing[group][lock] += maneSideVelocity[group][lock] * maneDt;
                    }

                    ModelPart strand = maneLocks[group][lock];
                    maneSwing[group][lock] = clamp(maneSwing[group][lock], -0.10F, 0.10F);
                    maneSideSwing[group][lock] = clamp(maneSideSwing[group][lock], -0.055F, 0.055F);
                    strand.xRot = maneSwing[group][lock];
                    strand.zRot = maneSideSwing[group][lock];
                    strand.yRot = (float)Math.sin(ageInTicks * 0.09F * strandDelay
                            - station * 0.16F + phase) * 0.035F;

                    // The tip has its own spring and also receives a smaller
                    // rotational impulse, so long ends whip after the roots.
                    float tipTarget = 0.02F + wave * 0.035F * tipLag
                            + flight * (0.07F + row * 0.025F) * layerMotion
                            + rush * (0.08F + row * 0.03F) * layerMotion
                            + stationWind * windWave * tipLag * 0.32F * gustSensitivity;
                    float tipSideTarget = targetSide * (0.72F + row * 0.10F)
                            + strongGustDirection * strongGust * 0.30F * gustSensitivity;
                    tipTarget = clamp(tipTarget, -0.18F, 0.18F);
                    tipSideTarget = clamp(tipSideTarget, -0.16F, 0.16F);
                    if (maneDt > 0.0F) {
                        float tipSpring = 0.27F / (tipLag * 0.82F);
                        maneTipVelocity[group][lock] +=
                                pitchDelta * 0.0011F * stationWeight * turnSensitivity
                                + (tipTarget - maneTipSwing[group][lock]) * tipSpring * maneDt;
                        maneTipSideVelocity[group][lock] -=
                                yawDelta * 0.0015F * stationWeight * turnSensitivity * sideSign;
                        maneTipSideVelocity[group][lock] +=
                                (tipSideTarget - maneTipSideSwing[group][lock])
                                        * tipSpring * 0.78F * maneDt;
                        float tipDamping = (0.22F + row * 0.025F
                                + (undercoat ? 0.015F : 0.0F)) * maneDt;
                        maneTipVelocity[group][lock] *= Math.max(0.0F, 1.0F - tipDamping);
                        maneTipSideVelocity[group][lock] *= Math.max(0.0F, 1.0F - tipDamping);
                        maneTipSwing[group][lock] += maneTipVelocity[group][lock] * maneDt;
                        maneTipSideSwing[group][lock] += maneTipSideVelocity[group][lock] * maneDt;
                    }
                    ModelPart tip = maneTips[group][lock];
                    maneTipSwing[group][lock] = clamp(maneTipSwing[group][lock], -0.075F, 0.075F);
                    maneTipSideSwing[group][lock] = clamp(maneTipSideSwing[group][lock], -0.045F, 0.045F);
                    tip.xRot = maneTipSwing[group][lock];
                    tip.zRot = maneTipSideSwing[group][lock];
                    tip.yRot = (float)Math.sin(ageInTicks * 0.12F * strandDelay
                            - station * 0.23F + phase * 1.4F) * 0.055F;
                }
            }
        }

        float previousX = 0.0F;
        float previousY = 0.0F;
        float previousZ = 0.0F;
        // Match the visible coil radius to the captive's actual dimensions.
        // This reduces the impression that vertebrae clip through larger mobs.
        net.minecraft.world.entity.Entity captive = entity.getGrabbedTargetId() >= 0
                ? entity.level().getEntity(entity.getGrabbedTargetId()) : null;
        float captiveWidth = captive == null ? 0.6F : captive.getBbWidth();
        float captiveHeight = captive == null ? 1.8F : captive.getBbHeight();
        float captiveCoilScale = clamp((captiveWidth + 0.55F) / 1.15F, 0.82F, 1.75F);
        float captiveVerticalScale = clamp(captiveHeight / 1.8F, 0.75F, 1.65F);
        float captiveSizeClass = captiveHeight > 2.8F || captiveWidth > 1.45F ? 1.28F
                : captiveHeight < 1.0F && captiveWidth < 0.72F ? 0.78F : 1.0F;

        for (int i = 0; i < neck.length; i++) {
            float progress = i / (float)(SEGMENTS - 1);
            float waveMask = smoothstep(progress / 0.035F);

            // Smooth value-noise layers at different scales create slow,
            // medium and fine undulation. The movement term responds to walking.
            float controlledWave = (float)Math.sin(time * 0.30F - progress * 3.0F);
            float secondaryWave = (float)Math.sin(time * 0.17F - progress * 5.1F);
            float walkWave = movement
                    * (float)Math.sin(limbSwing * 0.50F - progress * 7.6F) * 0.060F;
            float flightWave = flight * (0.055F + 0.035F
                    * (float)Math.sin(time * 1.2F - progress * 3.8F))
                    + flightTransition * (float)Math.sin(time * 1.4F - progress * 5.0F) * 0.045F
                    + rush * 0.055F;
            float attackWave = attack * attackNeckWave(attackType, progress,
                    anticipation, impact, recovery);
            float chaseWave = chase * (float)Math.sin(time * 1.4F - progress * 6.0F)
                    * (1.0F - progress * 0.72F) * 0.028F;
            float breathingMask = (1.0F - smoothstep((progress - 0.02F) / 0.42F));
            float breathing = breath * breathingMask * 0.025F
                    + breathPulse * breathingMask * 0.010F
                    + deepExhale * breathingMask * 0.020F;
            float targetZ = randomNeckAngle(progress, seed, 2)
                    + waveMask * (controlledWave * 0.032F + secondaryWave * 0.016F
                    + breathing + walkWave * 0.34F + flightWave * 0.28F
                    + attackWave + chaseWave);
            float targetX = randomNeckAngle(progress, seed, 0)
                    + waveMask * (secondaryWave * 0.018F + walkWave * 0.22F
                    - flight * 0.040F - rush * 0.045F
                    + flightTransition * controlledWave * 0.024F);
            float targetY = randomNeckAngle(progress, seed, 1)
                    + waveMask * (controlledWave * 0.016F
                    + chase * secondaryWave * 0.014F);


            // In flight the chain streamlines into a long, mostly extended arc.
            // Keep 38% of its natural bends, rather than locking every joint
            // into a perfectly straight line. The eased flight blend makes
            // take-off and landing transitions gradual.
            float flightPose = smoothstep(flight);
            float firstBendMask = 1.0F - smoothstep(progress / 0.12F);
            // The first bend beside the skull stays almost level with the ground.
            // Alignment then fades over the first 12% of the neck, so the curve
            // merges into the rear of the skull without a visible kink.
            float flightStraighten = flightPose * (0.80F + 0.18F * firstBendMask);
            targetX = lerp(targetX, 0.0F, flightStraighten);
            targetY = lerp(targetY, 0.0F, flightStraighten);
            targetZ = lerp(targetZ, 0.0F, flightStraighten);
            // Keep the first vertebrae parallel to the ground in both movement modes.
            // On the ground the joints supply the horizontal pitch themselves;
            // in flight the root supplies it. The counter-adjustment fades over
            // the first 12% of the chain, producing a soft transition into the skull.
            targetX -= (1.0F - flightPose) * 1.42F * firstBendMask;

            // A restrained aerodynamic S-curve remains visible during flight.
            // The curve grows slightly during a fast pursuit without restoring
            // the exaggerated idle bends.
            float flightArc = flight * (0.022F + rush * 0.018F) * waveMask;
            targetY += (float)Math.sin(time * 1.15F - progress * 4.2F) * flightArc;
            targetZ += (float)Math.cos(time * 1.35F - progress * 5.0F)
                    * flightArc * 1.25F;

            // The vertebrae inherit a restrained portion of the skull's pose.
            // The spring system below makes this influence travel down the chain
            // with increasing delay instead of rotating the whole neck at once.
            float skullFollow = 1.0F - smoothstep(progress / 0.62F);
            targetX += head.xRot * 0.20F * skullFollow;
            targetY += head.yRot * 0.18F * skullFollow;
            targetZ += head.zRot * 0.20F * skullFollow;

            // Rage can intensify the neck's controlled curve, but it no longer
            // introduces random impulses, erratic spirals or sudden angular snaps.
            float rageTime = ageInTicks * (0.12F + movement * 0.025F);
            float upperAim = smoothstep((progress - 0.30F) / 0.48F) * chase;
            float lowerFreedom = chase * (1.0F - smoothstep((progress - 0.12F) / 0.42F));
            float aimYaw = netHeadYaw * ((float)Math.PI / 180.0F) * 0.42F;
            float aimPitch = headPitch * ((float)Math.PI / 180.0F) * 0.24F;
            float whipPhase = ageInTicks * 0.24F - progress * 18.0F;
            float whipSnap = chase * (float)Math.sin(whipPhase)
                    * (0.025F + progress * 0.035F);
            float spiralPhase = progress * 14.0F - rageTime * 0.75F;
            float spiralRadius = chase * (0.018F + 0.038F * smoothstep(progress / 0.18F));
            float spiralX = (float)Math.cos(spiralPhase) * spiralRadius;
            float spiralZ = (float)Math.sin(spiralPhase) * spiralRadius;
            targetX += upperAim * aimPitch + lowerFreedom
                    * (float)Math.sin(rageTime - progress * 5.0F) * 0.035F + whipSnap;
            targetY += upperAim * aimYaw * 0.42F
                    + lowerFreedom * (float)Math.sin(rageTime * 0.82F + progress * 5.0F) * 0.035F
                    + spiralRadius * (float)Math.sin(spiralPhase + 0.8F);
            targetZ += spiralX + spiralZ * 0.45F + whipSnap * 0.35F
                    + lowerFreedom * (float)Math.cos(rageTime - progress * 5.5F) * 0.028F;

            // Attack 12 coils the first length of the neck around the victim.
            // Three traveling loops tighten during the lift and release after impact.
            if (attackType == 10 || attackType == 11) {
                float active = smoothstep((attack - 0.035F) / 0.14F)
                        * (1.0F - smoothstep((attack - 0.82F) / 0.12F));
                float region = smoothstep((progress - 0.79F) / 0.07F)
                        * (1.0F - smoothstep((progress - 0.997F) / 0.003F));
                float phase = ((progress - 0.79F) / 0.21F) * (float)Math.PI
                        * (10.0F / captiveSizeClass) - attack * 12.0F;
                float coil = active * region * (0.78F + 0.18F * captiveCoilScale);
                targetX += (float)Math.cos(phase) * coil;
                targetZ += (float)Math.sin(phase) * coil;
                targetY += active * region * (float)Math.sin(phase * 0.5F)
                        * (0.24F + captiveVerticalScale * 0.10F);
            }
            if (attackType == 12) {
                float wrapActive = smoothstep((attack - 0.03F) / 0.16F)
                        * (1.0F - smoothstep((attack - 0.86F) / 0.10F));
                float wrapRegion = smoothstep((progress - 0.78F) / 0.07F)
                        * (1.0F - smoothstep((progress - 0.998F) / 0.002F));
                float wrapPhase = ((progress - 0.78F) / 0.22F) * (float)Math.PI * 10.0F
                        - attack * (float)Math.PI * 7.0F;
                float wrapAmount = wrapActive * wrapRegion * 0.82F;
                targetX += (float)Math.cos(wrapPhase) * wrapAmount;
                targetZ += (float)Math.sin(wrapPhase) * wrapAmount;
            }
            if (attackType == 14 || attackType == 16) {
                float extension = attackType == 16
                        ? smoothstep((attack - 0.28F) / 0.18F)
                            * (1.0F - smoothstep((attack - 0.78F) / 0.16F))
                        : smoothstep((attack - 0.03F) / 0.20F)
                            * (1.0F - smoothstep((attack - 0.70F) / 0.22F));
                // Lunge and dive attacks align the vertebrae into a spear-like thrust.
                targetX = lerp(targetX, -(float)Math.PI * 0.5F, extension);
                targetY = lerp(targetY, 0.0F, extension);
                targetZ = lerp(targetZ, 0.0F, extension);
            }
            if (attackType == 15 || attackType == 17) {
                float active = smoothstep((attack - 0.04F) / 0.16F)
                        * (1.0F - smoothstep((attack - 0.88F) / 0.10F));
                float region = smoothstep((progress - 0.76F) / 0.07F)
                        * (1.0F - smoothstep((progress - 0.997F) / 0.003F));
                float turns = (attackType == 15 ? 5.0F : 7.0F) / captiveSizeClass;
                float phase = progress * turns * (float)Math.PI * 2.0F
                        - attack * (attackType == 15 ? 9.0F : 13.0F);
                float radius = (attackType == 15 ? 0.92F : 1.12F)
                        * captiveCoilScale;
                float tightening = 0.72F + smoothstep((attack - 0.22F) / 0.56F) * 0.48F;
                float coil = active * region * radius * tightening;
                targetX += (float)Math.cos(phase) * coil;
                targetZ += (float)Math.sin(phase) * coil;
                targetY += active * region * (float)Math.sin(phase * 0.5F) * 0.42F;
            }
            if (attackType == 13) {
                float coilActive = smoothstep((attack - 0.05F) / 0.14F)
                        * (1.0F - smoothstep((attack - 0.84F) / 0.08F));
                // The chain closes around the captive from the lower bends upward.
                // A distinct constriction pulse precedes the lift, matching the
                // server-side squeeze and making the capture readable at a distance.
                float coilRegion = smoothstep((progress - 0.73F) / 0.07F)
                        * (1.0F - smoothstep((progress - 0.997F) / 0.003F));
                float constrict = smoothstep((attack - 0.18F) / 0.12F)
                        * (1.0F - smoothstep((attack - 0.40F) / 0.12F));
                float rising = smoothstep((attack - 0.38F) / 0.44F);
                float coilPhase = progress * 54.0F - constrict * 3.2F - rising * 8.5F;
                float coilAmount = coilActive * coilRegion
                        * (1.30F + constrict * 0.62F + rising * 0.38F);
                targetX += (float)Math.cos(coilPhase) * coilAmount;
                targetZ += (float)Math.sin(coilPhase) * coilAmount;
                targetY += coilActive * coilRegion
                        * (float)Math.sin(coilPhase * 0.5F + constrict * 0.7F)
                        * (0.42F + constrict * 0.30F);
                // The tightening pulse pulls the upper vertebrae inward in a
                // traveling wave, like several loops cinching around a torso.
                float cinchWave = (float)Math.sin(progress * 34.0F - attack * 18.0F);
                targetY += constrict * coilRegion * cinchWave * 0.22F;
            }

            if (attackType == 19) {
                // Tail-end whip: the rear quarter compresses, snaps sideways, then
                // carries a delayed ripple back toward the middle of the neck.
                float windup = smoothstep((attack - 0.04F) / 0.22F)
                        * (1.0F - smoothstep((attack - 0.37F) / 0.12F));
                float strike = smoothstep((attack - 0.31F) / 0.10F)
                        * (1.0F - smoothstep((attack - 0.68F) / 0.14F));
                float whipRecovery = smoothstep((attack - 0.64F) / 0.20F);
                float tailRegion = smoothstep((progress - 0.64F) / 0.10F)
                        * (1.0F - smoothstep((progress - 0.998F) / 0.002F));
                float phase = (progress - 0.64F) * 21.0F - attack * 18.0F;
                float travelling = (float)Math.sin(phase);
                float lateralSnap = (float)Math.cos(phase * 0.82F);
                float whipPower = strike * (1.0F + phaseBlend * 0.55F);
                targetX += tailRegion * (windup * 0.44F - whipPower * 0.92F
                        + whipRecovery * 0.12F) + tailRegion * travelling * whipPower * 0.22F;
                targetY += tailRegion * (windup * 0.38F + whipPower * lateralSnap * 0.72F);
                targetZ += tailRegion * (windup * 0.52F
                        + whipPower * (float)Math.sin(attack * Math.PI * 2.0F) * 1.15F
                        + whipRecovery * travelling * 0.16F);
            }

            if (attackType == 18) {
                // The lunge travels from the skull toward the far end of the chain.
                // Each successive section straightens a moment after the previous one.
                float reach = smoothstep((attack - 0.055F) / 0.10F)
                        * (1.0F - smoothstep((attack - 0.17F) / 0.06F));
                float reachFront = smoothstep((attack * 4.10F - progress + 0.23F) / 0.28F);
                float distal = smoothstep((progress - 0.80F) / 0.07F)
                        * (1.0F - smoothstep((progress - 0.998F) / 0.002F));
                float wrap = smoothstep((attack - 0.15F) / 0.07F)
                        * (1.0F - smoothstep((attack - 0.34F) / 0.07F));
                float lift = smoothstep((attack - 0.31F) / 0.09F)
                        * (1.0F - smoothstep((attack - 0.74F) / 0.07F));
                float tighten = smoothstep((attack - 0.71F) / 0.04F)
                        * (1.0F - smoothstep((attack - 0.82F) / 0.035F));
                float dive = smoothstep((attack - 0.80F) / 0.045F)
                        * (1.0F - smoothstep((attack - 0.91F) / 0.04F));
                float recoveryWave = smoothstep((attack - 0.90F) / 0.08F);
                float coilPhase = ((progress - 0.80F) / 0.20F)
                        * (float)Math.PI * (12.0F / captiveSizeClass) - attack * 34.0F;
                float coilWave = (float)Math.sin(coilPhase);
                float spiralWave = (float)Math.cos(coilPhase * 0.82F);
                float captiveFit = lerp(1.0F, captiveCoilScale, distal);
                float captiveLiftFit = lerp(1.0F, captiveVerticalScale, distal);

                // A moving extension wave pushes the tip outward, then the end
                // coils around the captive while the proximal neck follows through.
                targetX = lerp(targetX, -0.92F, reach * reachFront * 0.92F);
                targetY = lerp(targetY, 0.0F, reach * reachFront * 0.78F);
                targetZ += reach * reachFront * coilWave * 0.12F;
                targetX += distal * (wrap * (0.72F + coilWave * 0.24F)
                        * captiveFit + lift * 0.34F + tighten * 0.54F - dive * 1.62F
                        + recoveryWave * 0.18F);
                targetY += distal * (wrap * coilWave * 0.54F * captiveLiftFit
                        + lift * spiralWave * 0.28F * captiveLiftFit
                        + tighten * coilWave * 0.22F);
                targetZ += distal * (wrap * spiralWave * 0.78F * captiveFit
                        + lift * coilWave * 0.34F * captiveFit
                        + tighten * spiralWave * 0.32F * captiveFit
                        - dive * coilWave * 0.42F);
                // The descending snap travels backward along the neck like a whip.
                float slamFront = smoothstep((progress - (1.0F - dive * 1.12F)) / 0.18F);
                targetX -= slamFront * dive * 0.82F;
                targetZ += slamFront * dive * (float)Math.sin(progress * 28.0F - attack * 46.0F) * 0.24F;
            }

            // A damped spring lets the skull lead while the vertebrae follow
            // progressively later down the chain. Angular speed is capped to
            // prevent sharp snaps when the head or an attack changes direction.
            float distanceFromSkull = smoothstep(progress / 0.78F);
            float stiffness = lerp(0.16F, 0.065F, distanceFromSkull);
            float velocityRetention = lerp(0.78F, 0.91F, distanceFromSkull);
            float maxAngularSpeed = lerp(0.105F, 0.038F, distanceFromSkull)
                    + phaseBlend * lerp(0.025F, 0.014F, distanceFromSkull);
            float attackDrive = smoothstep((attack - 0.08F) / 0.28F);
            stiffness = lerp(stiffness, 0.21F, attackDrive * 0.42F);
            maxAngularSpeed = lerp(maxAngularSpeed, 0.17F, attackDrive * 0.42F);

            if (!neckInertia.initialized) {
                neckInertia.x[i] = targetX;
                neckInertia.y[i] = targetY;
                neckInertia.z[i] = targetZ;
                neckInertia.velocityX[i] = 0.0F;
                neckInertia.velocityY[i] = 0.0F;
                neckInertia.velocityZ[i] = 0.0F;
            } else if (neckDeltaTime > 0.0F) {
                float damping = (float)Math.pow(velocityRetention, neckDeltaTime);
                neckInertia.velocityX[i] = (neckInertia.velocityX[i]
                        + angleDifference(targetX, neckInertia.x[i]) * stiffness * neckDeltaTime) * damping;
                neckInertia.velocityY[i] = (neckInertia.velocityY[i]
                        + angleDifference(targetY, neckInertia.y[i]) * stiffness * neckDeltaTime) * damping;
                neckInertia.velocityZ[i] = (neckInertia.velocityZ[i]
                        + angleDifference(targetZ, neckInertia.z[i]) * stiffness * neckDeltaTime) * damping;
                neckInertia.velocityX[i] = clamp(neckInertia.velocityX[i],
                        -maxAngularSpeed, maxAngularSpeed);
                neckInertia.velocityY[i] = clamp(neckInertia.velocityY[i],
                        -maxAngularSpeed, maxAngularSpeed);
                neckInertia.velocityZ[i] = clamp(neckInertia.velocityZ[i],
                        -maxAngularSpeed, maxAngularSpeed);
                neckInertia.x[i] += neckInertia.velocityX[i] * neckDeltaTime;
                neckInertia.y[i] += neckInertia.velocityY[i] * neckDeltaTime;
                neckInertia.z[i] += neckInertia.velocityZ[i] * neckDeltaTime;
            }

            float smoothTargetX = neckInertia.x[i];
            float smoothTargetY = neckInertia.y[i];
            float smoothTargetZ = neckInertia.z[i];
            // Convert the filtered absolute angles into local joint deltas.
            neck[i].xRot = smoothTargetX - previousX;
            neck[i].yRot = smoothTargetY - previousY;
            neck[i].zRot = smoothTargetZ - previousZ;
            // A travelling, damped alignment ripple makes the vertebrae appear
            // to settle back into their sockets during gradual bone repair.
            if (repairBlend > 0.0F) {
                float repairWave = (float)Math.sin(ageInTicks * 0.20F - progress * 22.0F);
                float repairEnvelope = 0.35F + 0.65F * (float)Math.sin(
                        Math.min(1.0F, (ageInTicks % 80.0F) / 80.0F) * Math.PI);
                neck[i].xRot += repairBlend * repairWave * repairEnvelope * 0.018F;
                neck[i].zRot += repairBlend * repairWave * 0.012F;
                neck[i].y += repairBlend * Math.abs(repairWave) * 0.045F;
            }
            previousX = smoothTargetX;
            previousY = smoothTargetY;
            previousZ = smoothTargetZ;

            // A slight travelling flex makes walking visible in the long neck.
            neck[i].y = (i == 0 ? 0.0F : -SEGMENT_SPACING)
                    + (float)Math.sin(time * 0.48F - progress * 6.0F) * 0.12F * waveMask;

            if (i >= SEGMENTS - TAPER.length) {
                float scale = TAPER[i - (SEGMENTS - TAPER.length)];
                neck[i].xScale = scale;
                neck[i].zScale = scale;
            } else {
                neck[i].xScale = 1.0F;
                neck[i].zScale = 1.0F;
            }
        }
        applyNeckObstacleAvoidance(entity, neckInertia);
        updateCaptureWrap(entity, ageInTicks, attack, attackType);
        alignManeWithGravity();
        alignSkullForelockWithGravity();
        neckInertia.initialized = true;
    }

    /**
     * Renders a visible vertebral helix directly around the synchronized victim.
     * The distant procedural neck may extend hundreds of blocks; this local coil
     * guarantees that the grab itself is visible from the attacker's vicinity.
     */
    private void updateCaptureWrap(LongHorseEntity entity, float ageInTicks,
                                   float attack, int attackType) {
        int targetId = entity.getGrabbedTargetId();
        if (targetId < 0 || !((entity.level().getEntity(targetId))
                instanceof net.minecraft.world.entity.LivingEntity victim)
                || !victim.isAlive()
                || !((attackType >= 10 && attackType <= 13) || attackType == 18)) {
            captureWrapRoot.visible = false;
            captureLeadRoot.visible = false;
            return;
        }

        captureWrapRoot.visible = true;
        captureLeadRoot.visible = true;
        double dx = victim.getX() - entity.getX();
        double dz = victim.getZ() - entity.getZ();
        double dy = victim.getY() + victim.getBbHeight() * 0.5D - entity.getY();

        // MobRenderer rotates the model by 180 degrees minus the body yaw.
        // Convert the target's world position back into that model-local frame.
        double renderYaw = Math.toRadians(180.0D - entity.getYRot());
        double cos = Math.cos(renderYaw);
        double sin = Math.sin(renderYaw);
        float targetLocalX = (float)((cos * dx - sin * dz) * 16.0D);
        float targetLocalY = (float)(-dy * 16.0D);
        float targetLocalZ = (float)((sin * dx + cos * dz) * 16.0D);
        captureWrapRoot.setPos(targetLocalX, targetLocalY, targetLocalZ);

        // Shape a gently bowed vertebral bridge from the skull-side anchor to
        // the moving victim. The links stretch just enough to stay continuous
        // during the 100-block lift of the long-range finisher.
        final float startX = 0.0F;
        final float startY = -3.0F;
        final float startZ = 7.0F;
        float leadDx = targetLocalX - startX;
        float leadDy = targetLocalY - startY;
        float leadDz = targetLocalZ - startZ;
        float leadLength = (float)Math.sqrt(leadDx * leadDx + leadDy * leadDy + leadDz * leadDz);
        float horizontalLength = (float)Math.sqrt(leadDx * leadDx + leadDz * leadDz);
        float sideX = horizontalLength > 0.001F ? -leadDz / horizontalLength : 1.0F;
        float sideZ = horizontalLength > 0.001F ? leadDx / horizontalLength : 0.0F;
        float bend = Math.min(7.0F, leadLength * 0.035F);
        float leadSpacing = leadLength / CAPTURE_LEAD_LINKS;
        for (int i = 0; i < CAPTURE_LEAD_LINKS; i++) {
            float t = (i + 0.5F) / CAPTURE_LEAD_LINKS;
            float curve = (float)Math.sin(t * Math.PI);
            float curveSlope = (float)Math.cos(t * Math.PI) * (float)Math.PI;
            ModelPart link = captureLeadLinks[i];
            link.setPos(startX + leadDx * t + sideX * curve * bend,
                    startY + leadDy * t - curve * bend * 0.45F,
                    startZ + leadDz * t + sideZ * curve * bend);
            float tangentX = leadDx + sideX * curveSlope * bend;
            float tangentY = leadDy - curveSlope * bend * 0.45F;
            float tangentZ = leadDz + sideZ * curveSlope * bend;
            float tangentHorizontal = (float)Math.sqrt(tangentX * tangentX + tangentZ * tangentZ);
            link.yRot = (float)Math.atan2(-tangentZ, tangentX);
            link.zRot = (float)Math.atan2(tangentY, tangentHorizontal);
            link.xRot = 0.0F;
            link.xScale = clamp(leadSpacing / 8.8F, 0.22F, 2.15F);
            link.yScale = 0.90F + buildForLead(attackType, attack) * 0.10F;
            link.zScale = 0.90F + buildForLead(attackType, attack) * 0.10F;
        }

        float cinchStart = attackType == 18 ? 0.22F : 0.20F;
        float cinch = smoothstep((attack - cinchStart) / 0.46F);
        float build = smoothstep(attack / (attackType == 18 ? 0.20F : 0.18F));
        float width = clamp(victim.getBbWidth(), 0.35F, 2.8F);
        float height = clamp(victim.getBbHeight(), 0.65F, 4.5F);
        float radius = (width * 0.5F + 0.42F) * 16.0F
                * (1.12F - cinch * 0.16F);
        float verticalSpan = height * 16.0F * 0.84F;
        float phase = ageInTicks * 0.065F + attack * 1.8F;

        for (int i = 0; i < CAPTURE_WRAP_LINKS; i++) {
            float along = i / (float)(CAPTURE_WRAP_LINKS - 1);
            float angle = phase + along * (float)(Math.PI * 2.0D * 2.35D);
            float localRadius = radius * (0.94F + 0.06F
                    * (float)Math.sin(angle * 2.0F + ageInTicks * 0.025F));
            ModelPart link = captureWrapLinks[i];
            link.x = (float)Math.cos(angle) * localRadius;
            link.y = (0.5F - along) * verticalSpan
                    + (float)Math.sin(angle * 0.5F + phase) * 0.75F;
            link.z = (float)Math.sin(angle) * localRadius;
            link.xRot = (float)Math.sin(angle * 0.5F + phase) * 0.06F;
            link.yRot = angle + (float)Math.PI * 0.5F;
            link.zRot = (float)Math.cos(angle * 0.5F + phase) * 0.045F;
            float reveal = 0.72F + build * 0.28F;
            link.xScale = reveal;
            link.yScale = reveal;
            link.zScale = reveal;
        }
    }

    private static float buildForLead(int attackType, float attack) {
        return smoothstep(attack / (attackType == 18 ? 0.20F : 0.18F));
    }

    /**
     * Counter-rotates every mane root against its complete parent neck chain,
     * so its local down-axis stays aligned with world gravity as the neck bends.
     */
    private void alignManeWithGravity() {
        Quaternionf chain = new Quaternionf()
                .rotateZ(neckRoot.zRot).rotateY(neckRoot.yRot).rotateX(neckRoot.xRot);
        int group = 0;
        for (int i = 0; i < SEGMENTS; i++) {
            chain.rotateZ(neck[i].zRot).rotateY(neck[i].yRot).rotateX(neck[i].xRot);
            if (i % MANE_SPACING == 0 || i == SEGMENTS - 1) {
                Vector3f localDown = new Vector3f(0.0F, 1.0F, 0.0F);
                new Quaternionf(chain).invert().transform(localDown);
                localDown.normalize();
                ModelPart root = maneRoots[group++];
                root.xRot = (float)Math.asin(clamp(localDown.z, -1.0F, 1.0F));
                root.yRot = 0.0F;
                root.zRot = (float)Math.atan2(-localDown.x, localDown.y);
            }
        }
    }

    /** The four skull forelocks also hang down instead of following head pitch. */
    private void alignSkullForelockWithGravity() {
        Quaternionf parent = new Quaternionf()
                .rotateZ(head.zRot).rotateY(head.yRot).rotateX(head.xRot);
        Vector3f localDown = new Vector3f(0.0F, 1.0F, 0.0F);
        parent.invert().transform(localDown);
        localDown.normalize();
        skullManeRoot.xRot = (float)Math.asin(clamp(localDown.z, -1.0F, 1.0F));
        skullManeRoot.yRot = 0.0F;
        skullManeRoot.zRot = (float)Math.atan2(-localDown.x, localDown.y);
    }

    /**
     * Samples the articulated spine against block collision shapes. When a
     * segment's path would cross a solid block, a small local offset is eased
     * into the next joints, making the neck bend around walls instead of
     * visibly passing through them. Ray checks are throttled to every fourth
     * game tick; the offsets themselves are damped every rendered frame.
     */
    private void applyNeckObstacleAvoidance(LongHorseEntity entity, NeckInertiaState state) {
        boolean scanBlocks = entity.tickCount % 4 == 0;
        float bodyYaw = -entity.getYRot() * ((float)Math.PI / 180.0F);
        Vec3 rootOffset = new Vec3(neckRoot.x / 16.0D, neckRoot.y / 16.0D,
                neckRoot.z / 16.0D).yRot(bodyYaw);
        Vec3 current = entity.position().add(0.0D, 1.5D, 0.0D).add(rootOffset);
        Quaternionf orientation = new Quaternionf().rotateY(bodyYaw)
                .rotateZ(neckRoot.zRot).rotateY(neckRoot.yRot).rotateX(neckRoot.xRot);

        for (int i = 0; i < SEGMENTS - 1; i++) {
            ModelPart part = neck[i];
            orientation.rotateZ(part.zRot).rotateY(part.yRot).rotateX(part.xRot);
            int child = i + 1;
            if (scanBlocks && i % 4 == 0) {
                Vector3f probe = new Vector3f(neck[child].x / 16.0F,
                        neck[child].y / 16.0F, neck[child].z / 16.0F);
                orientation.transform(probe);
                Vec3 probeEnd = current.add(probe.x, probe.y, probe.z);
                boolean canCheck = entity.level().hasChunkAt(BlockPos.containing(current.x, current.y, current.z))
                        && entity.level().hasChunkAt(BlockPos.containing(probeEnd.x, probeEnd.y, probeEnd.z));
                if (canCheck) {
                    HitResult hit = entity.level().clip(new ClipContext(current, probeEnd,
                            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
                    if (hit.getType() == HitResult.Type.BLOCK && hit instanceof BlockHitResult blockHit) {
                        var normal = blockHit.getDirection();
                        Vector3f localNormal = new Vector3f(normal.getStepX(),
                                normal.getStepY(), normal.getStepZ());
                        new Quaternionf(orientation).invert().transform(localNormal);
                        float pushX = clamp(localNormal.x * 7.5F, -7.5F, 7.5F);
                        float pushY = clamp(localNormal.y * 7.5F, -7.5F, 7.5F);
                        float pushZ = clamp(localNormal.z * 7.5F, -7.5F, 7.5F);
                        for (int spread = 0; spread < 4 && child + spread < SEGMENTS; spread++) {
                            float falloff = 1.0F - spread * 0.24F;
                            state.collisionTargetX[child + spread] = pushX * falloff;
                            state.collisionTargetY[child + spread] = pushY * falloff;
                            state.collisionTargetZ[child + spread] = pushZ * falloff;
                        }
                    } else {
                        for (int spread = 0; spread < 4 && child + spread < SEGMENTS; spread++) {
                            state.collisionTargetX[child + spread] = 0.0F;
                            state.collisionTargetY[child + spread] = 0.0F;
                            state.collisionTargetZ[child + spread] = 0.0F;
                        }
                    }
                }
            }

            state.collisionX[child] = lerp(state.collisionX[child],
                    state.collisionTargetX[child], 0.24F);
            state.collisionY[child] = lerp(state.collisionY[child],
                    state.collisionTargetY[child], 0.24F);
            state.collisionZ[child] = lerp(state.collisionZ[child],
                    state.collisionTargetZ[child], 0.24F);
            neck[child].x = state.collisionX[child];
            neck[child].y += state.collisionY[child];
            neck[child].z = state.collisionZ[child];

            Vector3f step = new Vector3f(neck[child].x / 16.0F,
                    neck[child].y / 16.0F, neck[child].z / 16.0F);
            orientation.transform(step);
            current = current.add(step.x, step.y, step.z);
        }
    }

}