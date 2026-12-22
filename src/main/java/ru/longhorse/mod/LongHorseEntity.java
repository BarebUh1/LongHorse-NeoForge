package ru.longhorse.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.entity.PartEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.DustParticleOptions;
import org.joml.Vector3f;
import net.minecraft.util.Mth;
import java.util.HashSet;
import java.util.Set;

public class LongHorseEntity extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> FOLLOWING = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> STAYING = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> GUARDING = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> PET_TICKS = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> FLIGHT_BLEND = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> FLIGHT_RUSH = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> ATTACK_TYPE = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ATTACK_TICKS = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> GRABBED_TARGET_ID = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> THREAT_TARGET_ID = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RAGE_BLEND = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> BONE_REPAIRING = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SECOND_PHASE = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int ATTACK_ANIMATION_LENGTH = 60;
    private static final int FAR_END_SLAM_DURATION = 300;
    private int threatMessageCooldown = 0;
    private int rageTicks = 0;
    private int lungeCooldown = 0;
    private int airAttackCooldown = 60;
    private int farEndSlamCooldown = 0;
    private int airborneTargetTicks = 0;
    private int groundedTargetTicks = 0;
    private boolean automaticFlight = false;
    private boolean flightManuallyDisabled = false;
    private int ticksSinceDamage = 1000;
    private boolean grabbedTargetHadNoGravity;
    private float grabbedTargetOriginalYaw;
    private float grabbedTargetOriginalPitch;
    private double aerialOrbitCenterX;
    private double aerialOrbitCenterY;
    private double aerialOrbitCenterZ;
    private double grabbedTargetCenterX;
    private double grabbedTargetCenterZ;
    private double grabbedTargetGroundY;
    private double grabbedTargetLiftBaseY;
    private double grabbedTargetSlamHeight;
    private boolean farEndSlamImpacted;
    private double tailWhipCenterX;
    private double tailWhipCenterY;
    private double tailWhipCenterZ;
    private final Set<Integer> tailWhipHitIds = new HashSet<>();
    private static final int NECK_MODEL_SEGMENTS = 840;
    private static final int NECK_SEGMENTS_PER_HITBOX = 10;
    private static final int NECK_HITBOX_COUNT = NECK_MODEL_SEGMENTS / NECK_SEGMENTS_PER_HITBOX;
    private final LongHorseNeckPart[] neckHitboxParts = new LongHorseNeckPart[NECK_HITBOX_COUNT];
    private int stalkingVanishTicks = 0;
    private int stalkingVanishCooldown = 0;

    public LongHorseEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setNoGravity(false);
        stalkingVanishCooldown = 20 * 18 + random.nextInt(20 * 14);
        for (int i = 0; i < neckHitboxParts.length; i++) {
            neckHitboxParts[i] = new LongHorseNeckPart(this, 2.0F, 2.0F);
        }
    }

    public float getRageBlend() {
        return entityData.get(RAGE_BLEND);
    }

    public boolean isBoneRepairing() {
        return entityData.get(BONE_REPAIRING);
    }

    public boolean isSecondPhase() {
        return entityData.get(SECOND_PHASE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 640.0D)
                .add(Attributes.MOVEMENT_SPEED, 2.08D)
                .add(Attributes.FOLLOW_RANGE, 256.0D)
                .add(Attributes.ATTACK_DAMAGE, 64.0D)
                .add(Attributes.ATTACK_KNOCKBACK, 12.0D)
                // Vanilla knockback resistance is capped at 1.0 (100%).
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.ARMOR, 48.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 24.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FOLLOWING, false);
        builder.define(STAYING, false);
        builder.define(GUARDING, false);
        builder.define(PET_TICKS, 0);
        builder.define(FLYING, false);
        builder.define(FLIGHT_BLEND, 0.0F);
        builder.define(FLIGHT_RUSH, 0.0F);
        builder.define(ATTACK_TYPE, 0);
        builder.define(ATTACK_TICKS, 0);
        builder.define(GRABBED_TARGET_ID, -1);
        builder.define(THREAT_TARGET_ID, -1);
        builder.define(RAGE_BLEND, 0.0F);
        builder.define(BONE_REPAIRING, false);
        builder.define(SECOND_PHASE, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new LongHorseMeleeGoal(this, 0.24D, true));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.22D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    /**
     * Detects true flight (elytra/creative flight, vanilla flying mobs, or
     * no-gravity hovering entities) without mistaking an ordinary jump for flight.
     */
    private boolean isOpponentFlying(LivingEntity opponent) {
        if (opponent instanceof Player player
                && (player.getAbilities().flying || player.isFallFlying())) {
            return true;
        }
        if (opponent instanceof FlyingMob || opponent.isNoGravity()) {
            return true;
        }
        // Some modded flyers hover with gravity enabled but almost no vertical
        // speed. Require them to be clearly airborne before treating this as flight.
        return !opponent.onGround()
                && Math.abs(opponent.getDeltaMovement().y) < 0.035D;
    }

    /**
     * Automatically lifts the horse when its current enemy takes to the air.
     * A short grace period avoids reacting to a single jump; landing also uses
     * a delay so brief altitude changes do not repeatedly toggle flight.
     */
    private void updateAutomaticFlightForTarget() {
        LivingEntity opponent = getTarget();
        boolean opponentFlying = opponent != null && opponent.isAlive()
                && isOpponentFlying(opponent);

        if (opponentFlying) {
            groundedTargetTicks = 0;
            if (isStaying() || flightManuallyDisabled) {
                airborneTargetTicks = 0;
                return;
            }
            airborneTargetTicks = Math.min(airborneTargetTicks + 1, 8);
            if (!isFlying() && airborneTargetTicks >= 4) {
                entityData.set(FLYING, true);
                entityData.set(FOLLOWING, true);
                entityData.set(STAYING, false);
                getNavigation().stop();
                automaticFlight = true;
            }
            return;
        }

        airborneTargetTicks = 0;
        groundedTargetTicks = Math.min(groundedTargetTicks + 1, 24);
        if (automaticFlight && groundedTargetTicks >= 20) {
            entityData.set(FLYING, false);
            automaticFlight = false;
            groundedTargetTicks = 0;
        }
        // A manual flight-off choice is respected while the same target stays
        // airborne, but expires once the target has remained grounded or gone.
        if (groundedTargetTicks >= 20) {
            flightManuallyDisabled = false;
        }
    }


    /**
     * Rare stalking trick: the creature vanishes for a moment, then reappears
     * behind the player it is hunting. The existing entity remains server-side,
     * so its target and combat state are preserved through the disappearance.
     */
    private void updateStalkingVanish() {
        if (level().isClientSide) return;
        if (stalkingVanishCooldown > 0) stalkingVanishCooldown--;

        if (stalkingVanishTicks > 0) {
            Player prey = getTarget() instanceof Player player ? player : null;
            if (prey == null || !prey.isAlive() || isRemoved()) {
                stalkingVanishTicks = 0;
                setInvisible(false);
                setNoGravity(isFlying());
                stalkingVanishCooldown = Math.max(stalkingVanishCooldown, 20 * 12);
                return;
            }

            getNavigation().stop();
            setDeltaMovement(Vec3.ZERO);
            setNoGravity(true);
            stalkingVanishTicks--;
            if (stalkingVanishTicks > 0) return;

            Vec3 forward = prey.getLookAngle();
            Vec3 horizontalForward = new Vec3(forward.x, 0.0D, forward.z);
            if (horizontalForward.lengthSqr() < 0.0001D) {
                horizontalForward = new Vec3(0.0D, 0.0D, 1.0D);
            } else {
                horizontalForward = horizontalForward.normalize();
            }
            Vec3 right = new Vec3(-horizontalForward.z, 0.0D, horizontalForward.x);
            double chosenX = getX();
            double chosenY = getY();
            double chosenZ = getZ();
            boolean foundPosition = false;

            // Prefer a point directly behind the player; nearby side offsets
            // are fallbacks for walls, cliffs and cramped interiors.
            for (int attempt = 0; attempt < 8 && !foundPosition; attempt++) {
                double radius = 5.0D + (attempt / 4) * 1.4D;
                double sideOffset = switch (attempt % 4) {
                    case 0 -> 0.0D;
                    case 1 -> 1.8D;
                    case 2 -> -1.8D;
                    default -> 3.2D;
                };
                double candidateX = prey.getX() - horizontalForward.x * radius
                        + right.x * sideOffset;
                double candidateZ = prey.getZ() - horizontalForward.z * radius
                        + right.z * sideOffset;
                double candidateY = isFlying() ? prey.getY() + 2.2D
                        : findGroundY(candidateX, prey.getY() + 3.0D, candidateZ);

                BlockPos feet = BlockPos.containing(candidateX, candidateY, candidateZ);
                if (!level().hasChunkAt(feet)) continue;
                if (!isFlying()) {
                    BlockPos support = feet.below();
                    if (level().getBlockState(support)
                            .getCollisionShape(level(), support).isEmpty()) continue;
                }
                AABB candidateBox = getBoundingBox().move(
                        candidateX - getX(), candidateY - getY(), candidateZ - getZ());
                if (level().noCollision(this, candidateBox)) {
                    chosenX = candidateX;
                    chosenY = candidateY;
                    chosenZ = candidateZ;
                    foundPosition = true;
                }
            }

            if (foundPosition) {
                teleportTo(chosenX, chosenY, chosenZ);
                float facePlayerYaw = (float)(Mth.atan2(
                        -(prey.getX() - chosenX), prey.getZ() - chosenZ)
                        * (180.0D / Math.PI));
                setYRot(facePlayerYaw);
                setYBodyRot(facePlayerYaw);
                setYHeadRot(facePlayerYaw);
                yRotO = facePlayerYaw;
            }

            setInvisible(false);
            setNoGravity(isFlying());
            setDeltaMovement(Vec3.ZERO);
            getNavigation().stop();
            stalkingVanishCooldown = 20 * 34 + random.nextInt(20 * 26);
            playSound(ModSounds.HORROR_REAPPEAR.get(), 1.15F, 0.62F);
            if (level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE,
                        getX(), getY() + 1.0D, getZ(), 18, 0.7D, 0.9D, 0.7D, 0.035D);
                serverLevel.sendParticles(ParticleTypes.POOF,
                        getX(), getY() + 0.8D, getZ(), 9, 0.45D, 0.55D, 0.45D, 0.025D);
            }
            return;
        }

        if (stalkingVanishCooldown > 0 || !isAggressive() || isFlying()
                || isStaying() || getAttackTicks() > 0
                || !(getTarget() instanceof Player prey) || !prey.isAlive()) {
            return;
        }

        double distanceSqr = distanceToSqr(prey);
        if (distanceSqr < 100.0D || distanceSqr > 576.0D
                || !getSensing().hasLineOfSight(prey)) {
            return;
        }

        if (random.nextInt(28) == 0) {
            stalkingVanishTicks = 30;
            setInvisible(true);
            setNoGravity(true);
            setDeltaMovement(Vec3.ZERO);
            getNavigation().stop();
        }
    }

    public boolean isStalkingVanishActive() {
        return stalkingVanishTicks > 0;
    }

    @Override
    public void tick() {
        // Use normal Minecraft gravity while walking; disable it only for
        // the explicitly controlled 3D flight mode.
        setNoGravity(isFlying() || isInvisible());
        if (!level().isClientSide && stalkingVanishTicks > 0) {
            getNavigation().stop();
            setDeltaMovement(Vec3.ZERO);
        }
        super.tick();
        updateNeckHitboxParts();
        if (level().isClientSide) {
            // Rage makes the fracture lines appear to glow from within. Red-hot
            // sparks rise around the skull and upper neck while the rage blend fades.
            if (getRageBlend() > 0.08F && tickCount % 2 == 0) {
                DustParticleOptions crackGlow = new DustParticleOptions(
                        new Vector3f(1.0F, 0.075F, 0.018F), 0.78F + getRageBlend() * 0.55F);
                for (int i = 0; i < 4; i++) {
                    double y = getY() + 1.35D + random.nextDouble() * 2.0D;
                    double x = getX() + (random.nextDouble() - 0.5D) * 1.15D;
                    double z = getZ() + (random.nextDouble() - 0.5D) * 1.15D;
                    level().addParticle(crackGlow, x, y, z,
                            (random.nextDouble() - 0.5D) * 0.012D,
                            0.012D + random.nextDouble() * 0.018D,
                            (random.nextDouble() - 0.5D) * 0.012D);
                }
                // Thick smoke leaks from the skull sockets during the rage state.
                if (random.nextFloat() < 0.42F) {
                    double smokeX = getX() + (random.nextDouble() - 0.5D) * 0.55D;
                    double smokeY = getY() + 2.35D + random.nextDouble() * 0.35D;
                    double smokeZ = getZ() + (random.nextDouble() - 0.5D) * 0.55D;
                    level().addParticle(ParticleTypes.LARGE_SMOKE, smokeX, smokeY, smokeZ,
                            (random.nextDouble() - 0.5D) * 0.018D,
                            0.025D + random.nextDouble() * 0.025D,
                            (random.nextDouble() - 0.5D) * 0.018D);
                }
                if (random.nextFloat() < 0.32F) {
                    level().addParticle(ParticleTypes.FLAME,
                            getX() + (random.nextDouble() - 0.5D) * 0.8D,
                            getY() + 2.0D + random.nextDouble() * 1.1D,
                            getZ() + (random.nextDouble() - 0.5D) * 0.8D,
                            0.0D, 0.012D, 0.0D);
                }
            }
            // Small pale-gold particles trace the bone edges as the creature
            // slowly knits damaged sections back together.
            if (entityData.get(BONE_REPAIRING) && tickCount % 3 == 0) {
                for (int i = 0; i < 3; i++) {
                    level().addParticle(ParticleTypes.END_ROD,
                            getX() + (random.nextDouble() - 0.5D) * 1.2D,
                            getY() + 1.0D + random.nextDouble() * 2.8D,
                            getZ() + (random.nextDouble() - 0.5D) * 1.2D,
                            (random.nextDouble() - 0.5D) * 0.008D,
                            0.012D + random.nextDouble() * 0.018D,
                            (random.nextDouble() - 0.5D) * 0.008D);
                }
            }
            if (getThreatTargetId() >= 0 && tickCount % 2 == 0) {
                DustParticleOptions rageDust = new DustParticleOptions(new Vector3f(0.78F, 0.015F, 0.025F), 1.15F);
                for (int i = 0; i < 5; i++) {
                    double angle = random.nextDouble() * Math.PI * 2.0D;
                    double radius = 0.55D + random.nextDouble() * 0.8D;
                    level().addParticle(rageDust,
                            getX() + Math.cos(angle) * radius,
                            getY() + 1.0D + random.nextDouble() * 2.4D,
                            getZ() + Math.sin(angle) * radius,
                            Math.cos(angle) * 0.012D, 0.025D,
                            Math.sin(angle) * 0.012D);
                }
            }
            if (isFlying() && tickCount % 2 == 0) {
                double speed = Math.sqrt((getX() - xo) * (getX() - xo)
                        + (getZ() - zo) * (getZ() - zo));
                if (speed > 0.10D) {
                    for (int i = 0; i < 3; i++) {
                        double side = (random.nextDouble() - 0.5D) * 1.8D;
                        double height = (random.nextDouble() - 0.5D) * 2.4D;
                        double back = (random.nextDouble() - 0.5D) * 1.8D;
                        level().addParticle(ParticleTypes.CLOUD,
                                getX() + side, getY() + height, getZ() + back,
                                -(getX() - xo) * 0.18D, 0.015D,
                                -(getZ() - zo) * 0.18D);
                    }
                    if (random.nextFloat() < 0.45F) {
                        level().addParticle(ParticleTypes.END_ROD,
                                getX() + (random.nextDouble() - 0.5D) * 1.3D,
                                getY() + (random.nextDouble() - 0.5D) * 1.3D,
                                getZ() + (random.nextDouble() - 0.5D) * 1.3D,
                                -(getX() - xo) * 0.12D, 0.01D,
                                -(getZ() - zo) * 0.12D);
                    }
                }
            }
            return;
        }
        updateAutomaticFlightForTarget();
        updateStalkingVanish();
        float blend = getFlightBlend();
        float nextBlend = isFlying() ? Math.min(1.0F, blend + 0.045F)
                : Math.max(0.0F, blend - 0.035F);
        entityData.set(FLIGHT_BLEND, nextBlend);

        // Bone restoration begins after a short quiet period. Health returns
        // in small increments, with a synchronized visual repair state.
        ticksSinceDamage++;
        if (!isSecondPhase() && getHealth() <= getMaxHealth() * 0.25F) {
            enterSecondPhase();
        }
        boolean repairing = ticksSinceDamage >= 100 && getHealth() < getMaxHealth();
        entityData.set(BONE_REPAIRING, repairing);
        if (repairing && tickCount % 20 == 0) {
            heal(Math.min(0.5F, getMaxHealth() - getHealth()));
        }
        if (getHealth() >= getMaxHealth()) {
            entityData.set(BONE_REPAIRING, false);
        }

        if (threatMessageCooldown > 0) threatMessageCooldown--;
        float rageBlend = getRageBlend();
        if (isAggressive()) {
            entityData.set(RAGE_BLEND, Math.min(1.0F, rageBlend + 0.12F));
        } else if (rageBlend > 0.0F) {
            entityData.set(RAGE_BLEND, Math.max(0.0F, rageBlend - (1.0F / 60.0F)));
        }
        if (rageTicks > 0) {
            rageTicks--;
            if (rageTicks == 0 && isAggressive()) {
                setAggressive(false);
                setTarget(null);
                entityData.set(THREAT_TARGET_ID, -1);
                playSound(SoundEvents.WARDEN_ROAR, 2.8F, 0.62F);
                getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(isSecondPhase() ? 4.16D : 2.08D);
                getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(isSecondPhase() ? 96.0D : 64.0D);
                net.minecraft.network.chat.Component ended =
                        net.minecraft.network.chat.Component.literal(
                                "§7[Long Horse] Ярость окончена. Существо успокоилось.");
                for (Player nearby : level().getEntitiesOfClass(Player.class,
                        getBoundingBox().inflate(48.0D))) {
                    nearby.displayClientMessage(ended, false);
                }
            }
        }
        if (lungeCooldown > 0) lungeCooldown--;
        if (airAttackCooldown > 0) airAttackCooldown--;
        if (farEndSlamCooldown > 0) farEndSlamCooldown--;

        // Guard mode keeps scanning for threats while airborne too; the ground
        // guard branch below is skipped by the early return in the flight handler.
        if (isFlying() && isGuarding()) {
            Player protectedPlayer = level().getNearestPlayer(this, 64.0D);
            if (protectedPlayer != null) {
                Monster threat = level().getEntitiesOfClass(Monster.class,
                        getBoundingBox().inflate(32.0D, 24.0D, 32.0D),
                        mob -> mob.isAlive() && mob.distanceToSqr(protectedPlayer) <= 196.0D)
                        .stream().min((a, b) -> Double.compare(
                                a.distanceToSqr(protectedPlayer), b.distanceToSqr(protectedPlayer)))
                        .orElse(null);
                if (threat != null) setTarget(threat);
                else if (getTarget() instanceof Monster) setTarget(null);
            }
        }

        // Flying Long Horse uses the dedicated aerial attacks whenever it has
        // a valid combat target, not only while the rage flag is active.
        if (isFlying() && getTarget() instanceof LivingEntity airTarget
                && airTarget.isAlive() && getAttackTicks() == 0 && airAttackCooldown <= 0
                && distanceToSqr(airTarget) <= 256.0D) {
            int aerialRoll = random.nextInt(100);
            int aerialType = isSecondPhase() && aerialRoll < 24 ? 19
                    : aerialRoll < (isSecondPhase() ? 64 : 22) ? 18 : 15 + random.nextInt(3);
            entityData.set(ATTACK_TYPE, aerialType);
            entityData.set(ATTACK_TICKS, attackDuration(aerialType));
            boolean aerialGrab = aerialType == 15 || aerialType == 17 || aerialType == 18;
            entityData.set(GRABBED_TARGET_ID, aerialGrab ? airTarget.getId() : -1);
            if (aerialGrab) {
                rememberGrabbedTarget(airTarget);
            }
            if (aerialType == 17) {
                aerialOrbitCenterX = airTarget.getX();
                aerialOrbitCenterY = airTarget.getY();
                aerialOrbitCenterZ = airTarget.getZ();
            }
            if (aerialType == 19) {
                tailWhipCenterX = airTarget.getX();
                tailWhipCenterY = airTarget.getY() + airTarget.getBbHeight() * 0.5D;
                tailWhipCenterZ = airTarget.getZ();
                tailWhipHitIds.clear();
                tailWhipHitIds.add(airTarget.getId());
            }
            airAttackCooldown = isSecondPhase() ? 72 : 150;
            playSound(aerialType == 18 ? SoundEvents.WARDEN_ROAR
                    : aerialType == 16 ? SoundEvents.WARDEN_SONIC_BOOM : SoundEvents.PHANTOM_BITE,
                    aerialType == 16 ? 1.8F : 1.35F,
                    aerialType == 18 ? 0.55F : aerialType == 16 ? 0.72F : 0.82F);
        }
        // The distal end of the neck can initiate its own ranged capture instead
        // of waiting for a normal melee hit. Require line of sight and a brief cooldown.
        LivingEntity distantTarget = getTarget();
        if (!isFlying() && !isStaying() && stalkingVanishTicks <= 0
                && distantTarget != null && distantTarget.isAlive()
                && (isAggressive() || isGuarding()) && getAttackTicks() == 0
                && farEndSlamCooldown <= 0) {
            double targetDistance = distanceToSqr(distantTarget);
            if (targetDistance >= 36.0D && targetDistance <= 576.0D
                    && getSensing().hasLineOfSight(distantTarget)) {
                beginFarEndNeckSlam(distantTarget);
            }
        }

        if (getTarget() == null && getThreatTargetId() >= 0) {
            entityData.set(THREAT_TARGET_ID, -1);
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(isSecondPhase() ? 4.16D : 2.08D);
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(isSecondPhase() ? 96.0D : 64.0D);
        }
        if (getPetTicks() > 0) entityData.set(PET_TICKS, getPetTicks() - 1);
        if (getAttackTicks() > 0) {
            applySpecialAttackMotion();
            entityData.set(ATTACK_TICKS, getAttackTicks() - 1);
            if (getAttackTicks() == 0) entityData.set(GRABBED_TARGET_ID, -1);
        }

        // When the player being hunted opens a gap of 20 blocks, Long Horse
        // launches a straight-line neck lunge to close the distance.
        if (getTarget() instanceof Player hunted && isAggressive()
                && !isFlying() && getAttackTicks() == 0 && lungeCooldown <= 0
                && distanceToSqr(hunted) >= 400.0D) {
            Vec3 direction = hunted.position().subtract(position()).normalize();
            float yaw = (float)(Mth.atan2(-direction.x, direction.z) * (180.0D / Math.PI));
            setYRot(yaw);
            yRotO = yaw;
            entityData.set(ATTACK_TYPE, 14);
            entityData.set(ATTACK_TICKS, ATTACK_ANIMATION_LENGTH);
            lungeCooldown = isSecondPhase() ? 52 : 100;
            playSound(SoundEvents.WARDEN_SONIC_BOOM, 1.8F, 0.72F);
        }
        Player owner = level().getNearestPlayer(this, 64.0D);
        float rush = entityData.get(FLIGHT_RUSH);
        float targetRush = 0.0F;
        if (isFlying() && isFollowing() && !isStaying() && owner != null) {
            double playerSpeed = owner.getDeltaMovement().horizontalDistance();
            double separation = Math.sqrt(distanceToSqr(owner));
            float speedRush = Mth.clamp((float)((playerSpeed - 0.10D) / 0.34D), 0.0F, 1.0F);
            float catchupRush = Mth.clamp((float)((separation - 9.0D) / 22.0D), 0.0F, 0.72F);
            targetRush = Math.max(speedRush, catchupRush);
        }
        entityData.set(FLIGHT_RUSH, Mth.lerp(targetRush > rush ? 0.075F : 0.045F,
                rush, targetRush));

        // Flight remains active during combat. While an attack is running,
        // steer toward the actual combat target instead of the owner's follow point.
        if (isFlying()) {
            getNavigation().stop();
            LivingEntity combatTarget = getTarget();
            boolean hasCombatTarget = combatTarget != null && combatTarget.isAlive();
            boolean attackingInFlight = getAttackTicks() > 0 && hasCombatTarget;
            LivingEntity flightTarget = hasCombatTarget ? combatTarget : owner;
            if ((getAttackType() == 16 || getAttackType() == 17 || getAttackType() == 18)
                    && getAttackTicks() > 0) {
                // Dive and spiral attacks have their own 3D steering in
                // applySpecialAttackMotion; do not overwrite that trajectory.
                setDeltaMovement(Vec3.ZERO);
                return;
            }
            if (((isFollowing() && !isStaying()) || hasCombatTarget) && flightTarget != null) {
                Vec3 look = flightTarget.getLookAngle();
                boolean hovering = flightTarget.getDeltaMovement().horizontalDistanceSqr() < 0.0025D;
                double hoverBob = hovering ? Math.sin(tickCount * 0.075D) * 0.28D : 0.0D;
                double followDistance = hasCombatTarget ? 1.65D : 3.0D - rush * 0.65D;
                double heightOffset = hasCombatTarget ? 1.35D : 2.4D;
                Vec3 destination = new Vec3(
                        flightTarget.getX() - look.x * followDistance,
                        flightTarget.getY() + heightOffset + hoverBob,
                        flightTarget.getZ() - look.z * followDistance);
                Vec3 offset = destination.subtract(position());
                double steering = attackingInFlight ? 0.095D
                        : hasCombatTarget ? 0.085D : 0.075D + rush * 0.055D;
                Vec3 velocity = offset.scale(steering)
                        .subtract(getDeltaMovement().scale(0.18D));
                double speed = velocity.length();
                double maxSpeed = attackingInFlight
                        ? 0.92D + rush * 0.48D
                        : hasCombatTarget ? 0.78D + rush * 0.35D
                        : (hovering ? 0.30D + rush * 0.35D : 0.48D + rush * 0.82D);
                if (speed > maxSpeed) velocity = velocity.scale(maxSpeed / speed);
                move(MoverType.SELF, velocity);
                setDeltaMovement(Vec3.ZERO);
                if (velocity.horizontalDistanceSqr() > 0.0004D) {
                    float targetYaw = (float)(Mth.atan2(-velocity.x, velocity.z) * (180.0D / Math.PI));
                    setYRot(Mth.rotLerp(attackingInFlight ? 0.28F
                            : hasCombatTarget ? 0.22F : 0.18F,
                            getYRot(), targetYaw));
                    yRotO = getYRot();
                }
                float targetPitch = (float)(-Mth.atan2(velocity.y,
                        Math.max(0.001D, velocity.horizontalDistance())) * (180.0D / Math.PI));
                setXRot(Mth.rotLerp(attackingInFlight ? 0.20F
                        : hasCombatTarget ? 0.16F : 0.12F,
                        getXRot(), targetPitch));
                xRotO = getXRot();
            } else {
                setDeltaMovement(Vec3.ZERO);
            }
            return;
        }

        if (isGuarding() && owner != null) {
            Monster threat = level().getEntitiesOfClass(Monster.class, getBoundingBox().inflate(20.0D),
                    mob -> mob.isAlive() && mob.distanceToSqr(owner) <= 196.0D)
                    .stream().min((a, b) -> Double.compare(a.distanceToSqr(owner), b.distanceToSqr(owner)))
                    .orElse(null);
            if (threat != null) {
                setTarget(threat);
                if (distanceToSqr(threat) > 3.0D) getNavigation().moveTo(threat, 0.24D);
            } else if (getTarget() instanceof Monster) {
                setTarget(null);
            }
        }

        if (isFollowing() && !isStaying() && owner != null && getTarget() == null) {
            if (distanceToSqr(owner) > 9.0D) {
                if (getNavigation().isDone() || tickCount % 10 == 0) {
                    getNavigation().moveTo(owner, 0.22D);
                }
            } else {
                getNavigation().stop();
            }
        }

        // The large articulated neck is visual only; keep the compact ground
        // navigation anchor following its real combat target with a stable path.
        LivingEntity pursuitTarget = getTarget();
        if (!isFlying() && !isStaying() && stalkingVanishTicks <= 0
                && pursuitTarget != null && pursuitTarget.isAlive()
                && getAttackTicks() == 0) {
            if (distanceToSqr(pursuitTarget) > 8.0D) {
                if (getNavigation().isDone() || tickCount % 20 == 0) {
                    getNavigation().moveTo(pursuitTarget, isSecondPhase() ? 0.30D : 0.24D);
                }
            } else if (getNavigation().isInProgress()) {
                getNavigation().stop();
            }
        }
    }

    /**
     * Long Horse's visible skull can strike farther than its compact navigation
     * anchor. Keep vanilla pathfinding and cooldowns, but use an extended reach.
     */
    private static final class LongHorseMeleeGoal extends MeleeAttackGoal {
        private final LongHorseEntity horse;

        private LongHorseMeleeGoal(LongHorseEntity horse, double speed, boolean followingTargetEvenIfNotSeen) {
            super(horse, speed, followingTargetEvenIfNotSeen);
            this.horse = horse;
        }

        @Override
        public boolean canUse() {
            LivingEntity target = horse.getTarget();
            return !horse.isFlying() && !horse.isStaying() && !horse.isStalkingVanishActive()
                    && target != null && target.isAlive() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity target = horse.getTarget();
            return !horse.isFlying() && !horse.isStaying() && !horse.isStalkingVanishActive()
                    && target != null && target.isAlive() && super.canContinueToUse();
        }

        @Override
        protected boolean canPerformAttack(LivingEntity target) {
            // Preserve the vanilla cooldown and line-of-sight requirements,
            // but account for the distance between the ground anchor and skull.
            return isTimeToAttack()
                    && horse.distanceToSqr(target) <= 25.0D
                    && horse.getSensing().hasLineOfSight(target);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean damaged = super.hurt(source, amount);
        if (!damaged) return false;
        if (!level().isClientSide) {
            ticksSinceDamage = 0;
            entityData.set(BONE_REPAIRING, false);
        }
        if (level().isClientSide || !(source.getEntity() instanceof Player attacker)) {
            return true;
        }

        // A player who harms Long Horse becomes its hostile target.
        // Preserve flight: an airborne creature must be able to retaliate
        // without dropping to the ground before its aerial attack can start.
        setFollowing(false);
        setStaying(false);
        setGuarding(false);
        setTarget(attacker);
        setAggressive(true);
        rageTicks = 20 * 30;
        entityData.set(RAGE_BLEND, 1.0F);
        entityData.set(THREAT_TARGET_ID, attacker.getId());
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(isSecondPhase() ? 4.16D : 3.28D);
        if (isSecondPhase()) getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(96.0D);
        getNavigation().moveTo(attacker, isSecondPhase() ? 0.30D : 0.24D);

        // Avoid flooding chat and replaying the roar on every damage tick.
        if (threatMessageCooldown <= 0) {
            threatMessageCooldown = 80;
            net.minecraft.network.chat.Component warning =
                    net.minecraft.network.chat.Component.literal(
                            "§4[УГРОЗА] Long Horse запомнил того, кто причинил ему боль. БЕГИ!");
            for (Player nearby : level().getEntitiesOfClass(Player.class,
                    getBoundingBox().inflate(48.0D))) {
                nearby.displayClientMessage(warning, false);
            }
            playSound(SoundEvents.WARDEN_ROAR, 6.0F, 0.48F);
        }
        return damaged;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!(target instanceof LivingEntity livingTarget) || !livingTarget.isAlive()) {
            return false;
        }
        boolean hit = super.doHurtTarget(livingTarget);
        if (hit && !level().isClientSide) {
            int roll = random.nextInt(100);
            boolean huntingPlayer = getTarget() instanceof Player && isAggressive();
            int next = isSecondPhase()
                    ? (roll < 24 ? 19 : roll < 46 ? 18 : roll < 61 ? 13
                        : roll < 73 ? 9 : roll < 82 ? 10 : roll < 92 ? 11 : 12)
                    : huntingPlayer
                        ? (roll < 12 ? 19 : roll < 28 ? 18 : roll < 43 ? 13 : roll < 54 ? 9
                            : roll < 68 ? 10 : roll < 84 ? 11 : 12)
                        : (roll < 10 ? 19 : roll < 24 ? 18 : roll < 39 ? 13
                            : roll < 57 ? 1 + random.nextInt(8) : roll < 71 ? 9
                            : roll < 82 ? 10 : roll < 92 ? 11 : 12);
            if (next == getAttackType()) {
                next = next == 19 ? 18 : next == 18 ? 13 : next >= 11 ? 1 : next + 1;
            }
            entityData.set(ATTACK_TYPE, next);
            entityData.set(ATTACK_TICKS, attackDuration(next));
            boolean grabsTarget = (next >= 10 && next <= 13) || next == 18;
            entityData.set(GRABBED_TARGET_ID, grabsTarget ? target.getId() : -1);
            if (grabsTarget) {
                rememberGrabbedTarget(livingTarget);
                // Hold the anchor still while the last neck segments complete the coil.
                getNavigation().stop();
                setDeltaMovement(Vec3.ZERO);
                if (next == 18) farEndSlamCooldown = isSecondPhase() ? 180 : 360;
            }
            if (next == 19) {
                tailWhipCenterX = livingTarget.getX();
                tailWhipCenterY = livingTarget.getY() + livingTarget.getBbHeight() * 0.5D;
                tailWhipCenterZ = livingTarget.getZ();
                tailWhipHitIds.clear();
                tailWhipHitIds.add(livingTarget.getId());
            }
        }
        return hit;
    }

    private static int attackDuration(int type) {
        return type == 18 ? FAR_END_SLAM_DURATION
                : type == 19 ? ATTACK_ANIMATION_LENGTH + 8 : ATTACK_ANIMATION_LENGTH;
    }

    private void rememberGrabbedTarget(LivingEntity victim) {
        grabbedTargetHadNoGravity = victim.isNoGravity();
        grabbedTargetOriginalYaw = victim.getYRot();
        grabbedTargetOriginalPitch = victim.getXRot();
        grabbedTargetCenterX = victim.getX();
        grabbedTargetCenterZ = victim.getZ();
        grabbedTargetGroundY = findGroundY(victim.getX(), victim.getY(), victim.getZ());
        grabbedTargetLiftBaseY = Math.max(grabbedTargetGroundY + 1.0D, victim.getY());
        grabbedTargetSlamHeight = grabbedTargetGroundY + 100.0D;
        farEndSlamImpacted = false;
    }

    private void beginFarEndNeckSlam(LivingEntity victim) {
        entityData.set(ATTACK_TYPE, 18);
        entityData.set(ATTACK_TICKS, FAR_END_SLAM_DURATION);
        entityData.set(GRABBED_TARGET_ID, victim.getId());
        rememberGrabbedTarget(victim);
        farEndSlamCooldown = isSecondPhase() ? 180 : 360;
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        playSound(SoundEvents.WARDEN_ROAR, 1.65F, 0.62F);
    }

    private void enterSecondPhase() {
        entityData.set(SECOND_PHASE, true);
        entityData.set(RAGE_BLEND, 1.0F);
        setAggressive(true);
        rageTicks = Math.max(rageTicks, 20 * 45);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(4.16D);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(96.0D);
        farEndSlamCooldown = Math.min(farEndSlamCooldown, 90);
        airAttackCooldown = Math.min(airAttackCooldown, 35);
        playSound(SoundEvents.WARDEN_ROAR, 5.0F, 0.36F);
        if (level() instanceof ServerLevel serverLevel) {
            DustParticleOptions phaseCracks = new DustParticleOptions(
                    new Vector3f(1.0F, 0.015F, 0.025F), 2.0F);
            serverLevel.sendParticles(phaseCracks, getX(), getY() + 2.0D, getZ(),
                    90, 1.0D, 1.6D, 1.0D, 0.10D);
            serverLevel.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1.5D, getZ(),
                    34, 0.8D, 1.2D, 0.8D, 0.075D);
            serverLevel.sendParticles(ParticleTypes.SONIC_BOOM, getX(), getY() + 1.2D, getZ(),
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        net.minecraft.network.chat.Component message =
                net.minecraft.network.chat.Component.literal(
                        "§4[LONG HORSE] Вторая фаза пробуждена. Существо стало быстрее и опаснее!");
        for (Player nearby : level().getEntitiesOfClass(Player.class,
                getBoundingBox().inflate(64.0D))) {
            nearby.displayClientMessage(message, false);
        }
    }

    private void triggerBloodRageAfterSlam(LivingEntity victim) {
        setAggressive(true);
        rageTicks = Math.max(rageTicks, 20 * 30);
        setTarget(victim.isAlive() ? victim : null);
        entityData.set(THREAT_TARGET_ID, victim.isAlive() ? victim.getId() : -1);
        entityData.set(RAGE_BLEND, 1.0F);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(isSecondPhase() ? 4.16D : 3.28D);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(isSecondPhase() ? 96.0D : 64.0D);
        playSound(SoundEvents.WARDEN_ROAR, 2.8F, 0.44F);
        if (level() instanceof ServerLevel serverLevel) {
            DustParticleOptions bloodMist = new DustParticleOptions(
                    new Vector3f(0.82F, 0.015F, 0.025F), 1.75F);
            serverLevel.sendParticles(bloodMist, victim.getX(), victim.getY() + victim.getBbHeight() * 0.55D,
                    victim.getZ(), 38, 0.75D, 0.85D, 0.75D, 0.12D);
            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE,
                    getX(), getY() + 1.7D, getZ(), 16, 0.7D, 0.65D, 0.7D, 0.035D);
        }
    }

    private double findGroundY(double x, double y, double z) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos(
                Mth.floor(x), Mth.floor(y), Mth.floor(z));
        for (int i = 0; i < 384 && cursor.getY() > level().getMinBuildHeight(); i++) {
            BlockPos below = cursor.below();
            if (!level().getBlockState(below).isAir()) return cursor.getY();
            cursor.move(0, -1, 0);
        }
        return Mth.floor(y);
    }

    /**
     * A long-range finisher driven by the far end of the neck. The victim is
     * enclosed, raised to 100 blocks above the local ground, held briefly,
     * then accelerated down into a single 20-damage impact.
     */
    private void applyFarEndNeckSlam(LivingEntity victim, int elapsed) {
        // A longer anticipation and a measured coil make the sequence legible
        // from the ground instead of snapping straight into the lift.
        if (elapsed < 18) {
            double windup = elapsed / 17.0D;
            double eased = windup * windup * (3.0D - 2.0D * windup);
            victim.setNoGravity(true);
            victim.setDeltaMovement(Vec3.ZERO);
            victim.fallDistance = 0.0F;
            victim.setPos(grabbedTargetCenterX,
                    grabbedTargetGroundY + 0.08D + Math.sin(windup * Math.PI) * 0.18D,
                    grabbedTargetCenterZ);
            victim.setYRot(grabbedTargetOriginalYaw + (float)Math.sin(windup * Math.PI) * 7.0F);
            victim.setXRot(grabbedTargetOriginalPitch - (float)(eased * 10.0D));
            victim.hurtMarked = true;
            if (elapsed == 0) {
                playSound(SoundEvents.WARDEN_ROAR, 1.8F, 0.48F);
                if (level() instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.SONIC_BOOM,
                            getX(), getY() + 1.6D, getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
            }
            return;
        }

        elapsed -= 18;
        double centerX = grabbedTargetCenterX;
        double centerZ = grabbedTargetCenterZ;
        double groundY = grabbedTargetGroundY;
        double baseY = grabbedTargetLiftBaseY;
        double topY = grabbedTargetSlamHeight;
        Vec3 forward = new Vec3(centerX - getX(), 0.0D, centerZ - getZ());
        if (forward.lengthSqr() < 1.0E-4D) {
            Vec3 look = getLookAngle();
            forward = new Vec3(look.x, 0.0D, look.z);
        }
        if (forward.lengthSqr() < 1.0E-4D) forward = new Vec3(0.0D, 0.0D, 1.0D);
        forward = forward.normalize();
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);

        victim.setNoGravity(true);
        victim.setDeltaMovement(Vec3.ZERO);
        victim.fallDistance = 0.0F;
        victim.setOnGround(false);

        // Smaller targets are enclosed with a tighter, faster loop; large
        // targets get a broad coil and a more deliberate turn rate.
        double victimScale = Mth.clamp(Math.max(victim.getBbWidth() / 0.6D,
                victim.getBbHeight() / 1.8D), 0.60D, 2.40D);
        boolean smallVictim = victimScale < 0.82D;
        boolean largeVictim = victimScale > 1.48D;
        double sizeRadius = largeVictim ? 1.16D : smallVictim ? 0.88D : 1.0D;
        double coilRadius = Math.max(0.78D, victim.getBbWidth() * 0.5D + 0.48D) * sizeRadius;
        double angleSpeed = (largeVictim ? 0.43D : smallVictim ? 0.78D : 0.58D) * 0.88D;
        double coilWaveHeight = largeVictim ? 0.26D : smallVictim ? 0.09D : 0.16D;
        double angle = elapsed * angleSpeed;
        double radius;
        double y;
        double offsetX = 0.0D;
        double offsetZ = 0.0D;

        if (elapsed < 30) {
            double reach = elapsed / 29.0D;
            radius = coilRadius + 0.34D - reach * 0.14D;
            offsetX = Math.cos(angle) * radius;
            offsetZ = Math.sin(angle) * radius;
            y = baseY + 0.12D + Math.sin(reach * Math.PI) * 0.28D;
        } else if (elapsed < 80) {
            double wrap = Mth.clamp((elapsed - 30) / 49.0D, 0.0D, 1.0D);
            double eased = wrap * wrap * (3.0D - 2.0D * wrap);
            radius = coilRadius + 0.20D - eased * 0.30D;
            offsetX = Math.cos(angle) * radius;
            offsetZ = Math.sin(angle) * radius;
            y = baseY + 0.18D + Math.sin(angle * 1.10D) * 0.18D;
        } else if (elapsed < 200) {
            double lift = Mth.clamp((elapsed - 80) / 119.0D, 0.0D, 1.0D);
            double liftCurve = smallVictim ? Math.pow(lift, 0.82D)
                    : largeVictim ? Math.pow(lift, 1.18D) : lift;
            double eased = liftCurve * liftCurve * (3.0D - 2.0D * liftCurve);
            radius = coilRadius * 0.86D - eased * 0.10D;
            offsetX = Math.cos(angle * 0.72D) * radius;
            offsetZ = Math.sin(angle * 0.72D) * radius;
            y = baseY + (topY - baseY) * eased
                    + Math.sin(angle * 0.72D) * coilWaveHeight;
        } else if (elapsed < 224) {
            double tighten = Mth.clamp((elapsed - 200) / 23.0D, 0.0D, 1.0D);
            double eased = tighten * tighten * (3.0D - 2.0D * tighten);
            radius = coilRadius * 0.76D - eased * 0.10D;
            offsetX = Math.cos(angle * 0.55D) * radius;
            offsetZ = Math.sin(angle * 0.55D) * radius;
            y = topY + Math.sin(elapsed * 0.22D) * 0.10D
                    + Math.sin(tighten * Math.PI) * 0.28D;
        } else if (elapsed < 254) {
            double fall = Mth.clamp((elapsed - 224) / 29.0D, 0.0D, 1.0D);
            double acceleratedFall = fall * fall;
            radius = coilRadius * 0.62D * (1.0D - fall);
            offsetX = Math.cos(angle) * radius;
            offsetZ = Math.sin(angle) * radius;
            y = groundY + (topY - groundY) * (1.0D - acceleratedFall);
            victim.setXRot(grabbedTargetOriginalPitch + (float)(fall * 72.0D));
        } else if (elapsed < 278) {
            double shake = (1.0D - (elapsed - 254) / 24.0D) * 0.045D;
            offsetX = Math.sin(elapsed * 1.25D) * shake;
            offsetZ = Math.cos(elapsed * 1.10D) * shake;
            y = groundY;
            victim.setOnGround(true);
        } else {
            victim.setNoGravity(grabbedTargetHadNoGravity);
            victim.setPos(centerX, groundY, centerZ);
            victim.setYRot(grabbedTargetOriginalYaw);
            victim.setYBodyRot(grabbedTargetOriginalYaw);
            victim.setYHeadRot(grabbedTargetOriginalYaw);
            victim.setXRot(grabbedTargetOriginalPitch);
            victim.setDeltaMovement(forward.scale(0.16D).add(0.0D, 0.10D, 0.0D));
            victim.setOnGround(false);
            victim.hurtMarked = true;
            entityData.set(GRABBED_TARGET_ID, -1);
            return;
        }

        victim.setPos(centerX + right.x * offsetX + forward.x * offsetZ, y,
                centerZ + right.z * offsetX + forward.z * offsetZ);
        float turn = (float)(Math.sin(angle) * 20.0D);
        victim.setYRot(grabbedTargetOriginalYaw + turn);
        victim.setYBodyRot(grabbedTargetOriginalYaw + turn);
        victim.setYHeadRot(grabbedTargetOriginalYaw + turn);
        if (elapsed < 224) {
            victim.setXRot(grabbedTargetOriginalPitch
                    + (float)Math.sin(angle * 0.58D) * 7.0F);
        }
        victim.hurtMarked = true;

        if (elapsed == 0) {
            playSound(SoundEvents.PHANTOM_BITE, 1.8F, 0.52F);
        } else if (elapsed == 80) {
            playSound(SoundEvents.WARDEN_SONIC_BOOM, 1.8F, 0.58F);
        }

        // A spiral of sparks and pale pressure dust follows the last vertebrae
        // while it closes around the captive and carries them upward.
        if (elapsed < 224 && elapsed % 6 == 0 && level() instanceof ServerLevel serverLevel) {
            double particleAngle = elapsed * 0.47D;
            double particleRadius = coilRadius * (elapsed < 80 ? 1.0D : 0.82D);
            double px = centerX + Math.cos(particleAngle) * particleRadius;
            double pz = centerZ + Math.sin(particleAngle) * particleRadius;
            DustParticleOptions coilDust = new DustParticleOptions(
                    new Vector3f(0.54F, 0.045F, 0.055F), 1.15F);
            serverLevel.sendParticles(coilDust, px, y + 0.35D, pz,
                    5, 0.13D, 0.20D, 0.13D, 0.018D);
            serverLevel.sendParticles(ParticleTypes.CRIT,
                    px, y + 0.25D, pz, 3, 0.10D, 0.18D, 0.10D, 0.02D);
            if (elapsed % 18 == 0) {
                serverLevel.sendParticles(ParticleTypes.POOF,
                        centerX, y + 0.25D, centerZ, 5,
                        0.35D, 0.22D, 0.35D, 0.02D);
            }
        }

        if (elapsed >= 254 && !farEndSlamImpacted) {
            farEndSlamImpacted = true;
            victim.setPos(centerX, groundY, centerZ);
            victim.setOnGround(true);
            victim.setXRot(grabbedTargetOriginalPitch);
            victim.hurtMarked = true;
            if (victim.hurt(damageSources().mobAttack(this), 80.0F)) {
                triggerBloodRageAfterSlam(victim);
            }
            spawnNeckSlamEffects(centerX, groundY, centerZ);
            playSound(SoundEvents.WARDEN_ROAR, 2.2F, 0.52F);
        }
    }

    /**
     * Lifts a victim inside a tightening neck coil, then drives it into the
     * ground. The impact is purely visual: terrain blocks are not modified.
     */
    private void applyNeckWrapSlam(LivingEntity victim, int elapsed) {
        Vec3 facing = getLookAngle();
        Vec3 forward = new Vec3(facing.x, 0.0D, facing.z);
        if (forward.lengthSqr() < 1.0E-4D) forward = new Vec3(0.0D, 0.0D, 1.0D);
        forward = forward.normalize();
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);
        double centerX = grabbedTargetCenterX;
        double centerZ = grabbedTargetCenterZ;
        double groundY = grabbedTargetGroundY;

        victim.setNoGravity(true);
        victim.setDeltaMovement(Vec3.ZERO);
        victim.fallDistance = 0.0F;

        if (elapsed < 24) {
            double progress = Mth.clamp(elapsed / 23.0D, 0.0D, 1.0D);
            double eased = progress * progress * (3.0D - 2.0D * progress);
            double angle = elapsed * 0.31D;
            double radius = 0.92D - eased * 0.28D;
            double lift = 0.55D + eased * 1.15D;
            double orbit = Math.sin(angle) * radius;
            double forwardOffset = Math.cos(angle) * radius * 0.20D;
            victim.setPos(centerX + right.x * orbit + forward.x * forwardOffset,
                    groundY + lift, centerZ + right.z * orbit + forward.z * forwardOffset);
        } else if (elapsed < 36) {
            double tighten = Mth.clamp((elapsed - 24) / 11.0D, 0.0D, 1.0D);
            double eased = tighten * tighten * (3.0D - 2.0D * tighten);
            double angle = 7.2D + (elapsed - 24) * 0.18D;
            double radius = 0.38D - eased * 0.10D;
            victim.setPos(centerX + right.x * Math.sin(angle) * radius,
                    groundY + 1.70D + Math.sin(angle * 0.5D) * 0.08D,
                    centerZ + right.z * Math.sin(angle) * radius);
        } else if (elapsed < 44) {
            double slamProgress = Mth.clamp((elapsed - 36) / 7.0D, 0.0D, 1.0D);
            double ease = slamProgress * slamProgress * (3.0D - 2.0D * slamProgress);
            victim.setPos(centerX, groundY + 1.70D * (1.0D - ease), centerZ);
        } else if (elapsed < 54) {
            victim.setPos(centerX, groundY, centerZ);
            victim.setOnGround(true);
            victim.hurtMarked = true;
        } else {
            victim.setNoGravity(grabbedTargetHadNoGravity);
            victim.setOnGround(false);
            victim.setDeltaMovement(forward.scale(0.18D).add(0.0D, 0.06D, 0.0D));
            victim.hurtMarked = true;
            entityData.set(GRABBED_TARGET_ID, -1);
            return;
        }

        victim.hurtMarked = true;
        if (elapsed == 0) {
            playSound(SoundEvents.PHANTOM_BITE, 1.55F, 0.56F);
        }
        if (elapsed == 23 || elapsed == 35) {
            playSound(SoundEvents.WARDEN_SONIC_BOOM, 1.3F, elapsed == 23 ? 0.72F : 0.58F);
        }
        if (elapsed < 44 && elapsed % 6 == 0 && level() instanceof ServerLevel serverLevel) {
            double swirl = elapsed * 0.42D;
            DustParticleOptions coilDust = new DustParticleOptions(
                    new Vector3f(0.58F, 0.035F, 0.045F), 1.1F);
            serverLevel.sendParticles(coilDust,
                    centerX + Math.cos(swirl) * 0.65D, victim.getY() + 0.45D,
                    centerZ + Math.sin(swirl) * 0.65D,
                    5, 0.14D, 0.22D, 0.14D, 0.015D);
            serverLevel.sendParticles(ParticleTypes.CRIT,
                    centerX, victim.getY() + 0.55D, centerZ,
                    3, 0.28D, 0.25D, 0.28D, 0.015D);
        }
        if (elapsed == 44) {
            victim.setPos(centerX, groundY, centerZ);
            victim.setOnGround(true);
            victim.setXRot(grabbedTargetOriginalPitch);
            victim.hurtMarked = true;
            if (victim.hurt(damageSources().mobAttack(this), 48.0F)) {
                triggerBloodRageAfterSlam(victim);
            }
            spawnNeckSlamEffects(centerX, groundY, centerZ);
        }
    }

        private void spawnNeckSlamEffects(double x, double y, double z) {
        if (!(level() instanceof ServerLevel serverLevel)) return;

        BlockPos groundPos = BlockPos.containing(x, y - 0.10D, z);
        var groundState = level().getBlockState(groundPos);
        serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                x, y + 0.12D, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        serverLevel.sendParticles(ParticleTypes.CLOUD,
                x, y + 0.14D, z, 28, 0.72D, 0.10D, 0.72D, 0.12D);
        serverLevel.sendParticles(ParticleTypes.POOF,
                x, y + 0.18D, z, 18, 0.60D, 0.22D, 0.60D, 0.10D);
        // Expanding ground ring and branching fracture traces sell the impact
        // without changing or destroying the player's world blocks.
        DustParticleOptions fractureDust = new DustParticleOptions(
                new Vector3f(0.20F, 0.16F, 0.13F), 1.45F);
        for (int ray = 0; ray < 12; ray++) {
            double angle = ray * (Math.PI * 2.0D / 12.0D);
            double dx = Math.cos(angle);
            double dz = Math.sin(angle);
            for (int segment = 1; segment <= 5; segment++) {
                double distance = segment * 0.48D;
                double jitter = Math.sin(ray * 7.1D + segment * 2.3D) * 0.12D;
                serverLevel.sendParticles(fractureDust,
                        x + dx * distance + jitter,
                        y + 0.035D,
                        z + dz * distance - jitter,
                        2, 0.035D, 0.012D, 0.035D, 0.0D);
            }
        }
        serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK,
                x, y + 0.25D, z, 10, 1.1D, 0.02D, 1.1D, 0.0D);
        if (!groundState.isAir()) {
            BlockParticleOption debris = new BlockParticleOption(ParticleTypes.BLOCK, groundState);
            serverLevel.sendParticles(debris,
                    x, y + 0.18D, z, 42, 0.88D, 0.16D, 0.88D, 0.20D);
        }

        if (LongHorseConfig.DESTRUCTIVE_SLAM.get()
                && serverLevel.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            BlockPos impactBase = BlockPos.containing(x, y - 0.10D, z);
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx * dx + dz * dz > 5) continue;
                    BlockPos blockPos = impactBase.offset(dx, 0, dz);
                    var state = serverLevel.getBlockState(blockPos);
                    if (state.isAir() || state.hasBlockEntity()) continue;
                    float hardness = state.getDestroySpeed(serverLevel, blockPos);
                    if (hardness < 0.0F || hardness > 6.0F) continue;
                    serverLevel.destroyBlock(blockPos, true, this);
                }
            }
        }
        BlockPos soundPos = BlockPos.containing(x, y, z);
        level().playSound(null, soundPos, SoundEvents.GENERIC_EXPLODE.value(),
                SoundSource.HOSTILE, 1.65F, 0.58F);
        level().playSound(null, soundPos, SoundEvents.ANVIL_LAND,
                SoundSource.HOSTILE, 1.25F, 0.62F);
    }

    /**
     * The lower neck remains planted in broad ground-level bends while the
     * upper chain follows the skull, winds around the victim and raises them
     * gradually. The player is released gently after the coil reaches full height.
     */
    private void applySegmentedNeckCapture(LivingEntity victim, int elapsed) {
        Vec3 facing = getLookAngle();
        Vec3 forward = new Vec3(facing.x, 0.0D, facing.z);
        if (forward.lengthSqr() < 1.0E-4D) forward = new Vec3(0.0D, 0.0D, 1.0D);
        forward = forward.normalize();
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);
        double centerX = grabbedTargetCenterX;
        double centerZ = grabbedTargetCenterZ;
        double turns = elapsed * 0.17D;
        double lift;
        double radius;
        double orbit;

        if (elapsed < 12) {
            double catchProgress = Mth.clamp(elapsed / 11.0D, 0.0D, 1.0D);
            double eased = catchProgress * catchProgress * (3.0D - 2.0D * catchProgress);
            lift = 0.28D + eased * 0.24D;
            radius = 1.00D - eased * 0.20D;
            orbit = 1.0D;
        } else if (elapsed < 24) {
            double squeeze = Mth.clamp((elapsed - 12) / 11.0D, 0.0D, 1.0D);
            double eased = squeeze * squeeze * (3.0D - 2.0D * squeeze);
            lift = 0.52D + eased * 0.30D;
            radius = 0.80D - eased * 0.42D;
            orbit = 1.0D - eased * 0.42D;
        } else {
            double liftProgress = Mth.clamp((elapsed - 23) / 26.0D, 0.0D, 1.0D);
            double eased = liftProgress * liftProgress * (3.0D - 2.0D * liftProgress);
            lift = 0.82D + eased * 2.78D;
            radius = 0.38D;
            orbit = 0.58D;
        }

        victim.setNoGravity(true);
        victim.setDeltaMovement(Vec3.ZERO);
        victim.fallDistance = 0.0F;

        if (elapsed < 50) {
            double struggle = elapsed >= 12 && elapsed < 46
                    ? Math.sin(elapsed * 0.74D) : 0.0D;
            double sway = Math.sin(turns) * radius * orbit + struggle * 0.07D;
            double depth = Math.cos(turns) * 0.14D;
            victim.setPos(centerX + right.x * sway + forward.x * depth,
                    getY() + lift, centerZ + right.z * sway + forward.z * depth);
            float struggleYaw = elapsed >= 12 && elapsed < 46
                    ? (float)(struggle * 12.0D) : 0.0F;
            float strugglePitch = elapsed >= 12 && elapsed < 46
                    ? (float)(Math.cos(elapsed * 0.62D) * 5.0D) : 0.0F;
            victim.setYRot(grabbedTargetOriginalYaw + struggleYaw);
            victim.setYBodyRot(grabbedTargetOriginalYaw + struggleYaw);
            victim.setYHeadRot(grabbedTargetOriginalYaw + struggleYaw);
            victim.setXRot(grabbedTargetOriginalPitch + strugglePitch);
            victim.setOnGround(false);
            victim.hurtMarked = true;

            if ((elapsed == 11 || elapsed == 23 || elapsed % 8 == 0)
                    && level() instanceof ServerLevel serverLevel) {
                DustParticleOptions coilDust = new DustParticleOptions(
                        new Vector3f(0.60F, 0.035F, 0.055F), 1.0F);
                serverLevel.sendParticles(coilDust, centerX, getY() + lift, centerZ,
                        elapsed == 23 ? 12 : 5, 0.35D, 0.28D, 0.35D, 0.018D);
                serverLevel.sendParticles(ParticleTypes.POOF,
                        centerX, getY() + lift, centerZ, 4,
                        0.28D, 0.22D, 0.28D, 0.025D);
            }
        } else if (elapsed < ATTACK_ANIMATION_LENGTH - 1) {
            double release = Mth.clamp((elapsed - 49) / 10.0D, 0.0D, 1.0D);
            double easedRelease = release * release * (3.0D - 2.0D * release);
            double releaseHeight = 3.60D * (1.0D - easedRelease) + 0.12D;
            victim.setNoGravity(true);
            victim.setDeltaMovement(Vec3.ZERO);
            victim.fallDistance = 0.0F;
            victim.setPos(centerX, getY() + releaseHeight, centerZ);
            victim.setOnGround(false);
            victim.hurtMarked = true;
        } else {
            victim.setNoGravity(grabbedTargetHadNoGravity);
            victim.setDeltaMovement(Vec3.ZERO);
            victim.fallDistance = 0.0F;
            victim.setPos(centerX, getY() + 0.12D, centerZ);
            victim.setYRot(grabbedTargetOriginalYaw);
            victim.setYBodyRot(grabbedTargetOriginalYaw);
            victim.setYHeadRot(grabbedTargetOriginalYaw);
            victim.setXRot(grabbedTargetOriginalPitch);
            victim.setOnGround(true);
            victim.hurtMarked = true;
            entityData.set(GRABBED_TARGET_ID, -1);
        }
    }

    /**
     * A wide tail-end sweep    /**
     * A wide tail-end sweep that hits several nearby enemies in one arc.
     * The visual motion is carried by the distal neck joints in LongHorseModel.
     */
    private void applyTailWhip(int elapsed) {
        if (elapsed != 24 || level().isClientSide) return;
        double radius = isSecondPhase() ? 10.0D : 7.5D;
        AABB sweepArea = new AABB(tailWhipCenterX - radius, tailWhipCenterY - 4.5D,
                tailWhipCenterZ - radius, tailWhipCenterX + radius,
                tailWhipCenterY + 4.5D, tailWhipCenterZ + radius);
        float sweepDamage = (float)(getAttributeValue(Attributes.ATTACK_DAMAGE)
                * (isSecondPhase() ? 0.55D : 0.45D));
        int hitCount = 0;
        for (LivingEntity enemy : level().getEntitiesOfClass(LivingEntity.class, sweepArea,
                candidate -> candidate != this && candidate.isAlive()
                        && !isAlliedTo(candidate) && !tailWhipHitIds.contains(candidate.getId()))) {
            Vec3 away = new Vec3(enemy.getX() - tailWhipCenterX, 0.0D,
                    enemy.getZ() - tailWhipCenterZ);
            double distance = away.horizontalDistance();
            if (distance > radius || Math.abs(enemy.getY() - tailWhipCenterY) > 4.5D) continue;
            if (away.lengthSqr() < 1.0E-5D) {
                Vec3 look = getLookAngle();
                away = new Vec3(look.x, 0.0D, look.z);
            }
            away = away.normalize();
            tailWhipHitIds.add(enemy.getId());
            if (enemy.hurt(damageSources().mobAttack(this), sweepDamage)) {
                enemy.knockback(isSecondPhase() ? 2.8D : 2.0D, -away.x, -away.z);
                enemy.setDeltaMovement(enemy.getDeltaMovement().add(0.0D,
                        isSecondPhase() ? 0.72D : 0.48D, 0.0D));
                enemy.hurtMarked = true;
                hitCount++;
            }
        }
        playSound(SoundEvents.WARDEN_SONIC_BOOM, isSecondPhase() ? 3.0F : 2.2F,
                isSecondPhase() ? 0.38F : 0.54F);
        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK,
                    tailWhipCenterX, tailWhipCenterY, tailWhipCenterZ,
                    isSecondPhase() ? 24 : 16, radius * 0.42D, 0.9D, radius * 0.42D, 0.0D);
            DustParticleOptions wind = new DustParticleOptions(
                    new Vector3f(0.80F, 0.025F, 0.035F), 1.35F);
            serverLevel.sendParticles(wind, tailWhipCenterX, tailWhipCenterY,
                    tailWhipCenterZ, hitCount > 0 ? 30 : 18,
                    radius * 0.36D, 1.1D, radius * 0.36D, 0.08D);
        }
    }

    private void applySpecialAttackMotion() {
        int type = getAttackType();
        if (type == 19) {
            int elapsed = attackDuration(19) - getAttackTicks();
            applyTailWhip(elapsed);
            return;
        }
        if (type == 18) {
            Entity captured = level().getEntity(entityData.get(GRABBED_TARGET_ID));
            if (!(captured instanceof LivingEntity victim)) {
                entityData.set(GRABBED_TARGET_ID, -1);
                return;
            }
            if (!victim.isAlive()) {
                victim.setNoGravity(grabbedTargetHadNoGravity);
                entityData.set(GRABBED_TARGET_ID, -1);
                return;
            }
            int elapsed = FAR_END_SLAM_DURATION - getAttackTicks();
            applyFarEndNeckSlam(victim, elapsed);
            return;
        }
        if (type == 15 || type == 16 || type == 17) {
            int elapsed = ATTACK_ANIMATION_LENGTH - getAttackTicks();
            LivingEntity target = getTarget();
            if (type == 16) {
                if (target != null && target.isAlive()) {
                    Vec3 toward = target.position().subtract(position());
                    if (elapsed < 12) {
                        move(MoverType.SELF, new Vec3(0.0D, 0.34D, 0.0D));
                    } else if (elapsed < 29) {
                        Vec3 dive = toward.normalize().scale(0.95D + (elapsed - 12) * 0.055D);
                        move(MoverType.SELF, dive);
                        if (elapsed == 20) {
                            target.hurt(damageSources().mobAttack(this), isSecondPhase() ? 30.0F : 20.0F);
                            target.setDeltaMovement(toward.normalize().scale(0.55D)
                                    .add(0.0D, -0.75D, 0.0D));
                            target.hurtMarked = true;
                        }
                    } else if (elapsed < 36) {
                        move(MoverType.SELF, new Vec3(0.0D, 0.24D, 0.0D));
                    }
                }
                setDeltaMovement(Vec3.ZERO);
                return;
            }
            Entity captured = level().getEntity(entityData.get(GRABBED_TARGET_ID));
            if (!(captured instanceof LivingEntity victim) || !victim.isAlive()) {
                entityData.set(GRABBED_TARGET_ID, -1);
                return;
            }
            victim.setNoGravity(true);
            victim.setDeltaMovement(Vec3.ZERO);
            victim.fallDistance = 0.0F;
            Vec3 forward = getLookAngle();
            Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);
            if (type == 15) {
                // Lift the captive in a tightening corkscrew beside the skull.
                double progress = Mth.clamp(elapsed / 46.0D, 0.0D, 1.0D);
                double angle = elapsed * 0.44D;
                double radius = 0.95D - progress * 0.42D;
                victim.setPos(grabbedTargetCenterX + right.x * Math.cos(angle) * radius,
                        grabbedTargetGroundY + Math.max(0.65D, victim.getBbHeight() * 0.5D)
                                + progress * 3.8D,
                        grabbedTargetCenterZ + right.z * Math.cos(angle) * radius);
                victim.setYRot(grabbedTargetOriginalYaw + (float)Math.sin(angle) * 22.0F);
                victim.setXRot(grabbedTargetOriginalPitch + (float)Math.cos(angle * 0.7D) * 12.0F);
            } else {
                // Long Horse itself circles the captive in a descending spiral.
                double progress = Mth.clamp(elapsed / 46.0D, 0.0D, 1.0D);
                double angle = elapsed * 0.38D;
                double radius = 4.2D - progress * 2.1D;
                double orbitY = 1.8D + Math.sin(angle * 0.5D) * 0.55D;
                setPos(aerialOrbitCenterX + Math.cos(angle) * radius,
                        aerialOrbitCenterY + orbitY,
                        aerialOrbitCenterZ + Math.sin(angle) * radius);
                float orbitYaw = (float)(Mth.atan2(-Math.cos(angle), Math.sin(angle))
                        * (180.0D / Math.PI));
                setYRot(orbitYaw);
                yRotO = orbitYaw;
                forward = getLookAngle();
                right = new Vec3(-forward.z, 0.0D, forward.x);
                double victimHeight = 1.2D + Math.sin(angle * 0.5D) * 0.45D;
                victim.setPos(grabbedTargetCenterX + right.x * 0.55D,
                        grabbedTargetGroundY + Math.max(0.65D, victim.getBbHeight() * 0.5D)
                                + Math.sin(angle * 0.5D) * 0.35D,
                        grabbedTargetCenterZ + right.z * 0.55D);
                victim.setYRot(grabbedTargetOriginalYaw + (float)(angle * 24.0D));
                victim.setXRot(grabbedTargetOriginalPitch + (float)Math.sin(angle) * 18.0F);
            }
            victim.setOnGround(false);
            victim.hurtMarked = true;
            if (elapsed >= 52) {
                victim.setNoGravity(grabbedTargetHadNoGravity);
                victim.setDeltaMovement(Vec3.ZERO);
                victim.fallDistance = 0.0F;
                victim.setYRot(grabbedTargetOriginalYaw);
                victim.setYBodyRot(grabbedTargetOriginalYaw);
                victim.setYHeadRot(grabbedTargetOriginalYaw);
                victim.setXRot(grabbedTargetOriginalPitch);
                victim.setOnGround(false);
                entityData.set(GRABBED_TARGET_ID, -1);
            }
            return;
        }
        if (type == 14) {
            int elapsed = ATTACK_ANIMATION_LENGTH - getAttackTicks();
            LivingEntity target = getTarget();
            if (elapsed < 9 && target != null && target.isAlive()) {
                Vec3 direction = target.position().subtract(position()).normalize();
                double speed = 1.75D + elapsed * 0.10D;
                move(MoverType.SELF, direction.scale(speed));
                setDeltaMovement(Vec3.ZERO);
            }
            return;
        }
        if (type < 10 || type > 13) return;
        Entity target = level().getEntity(entityData.get(GRABBED_TARGET_ID));
        if (!(target instanceof LivingEntity living)) {
            entityData.set(GRABBED_TARGET_ID, -1);
            return;
        }
        if (!living.isAlive()) {
            if (type == 12) living.setNoGravity(grabbedTargetHadNoGravity);
            entityData.set(GRABBED_TARGET_ID, -1);
            return;
        }

        int elapsed = ATTACK_ANIMATION_LENGTH - getAttackTicks();
        if (type == 12) {
            applyNeckWrapSlam(living, elapsed);
            return;
        }
        if (type == 13) {
            applySegmentedNeckCapture(living, elapsed);
            return;
        }
        Vec3 facing = getLookAngle();
        Vec3 forward = new Vec3(facing.x, 0.0D, facing.z);
        if (forward.lengthSqr() < 1.0E-4D) forward = new Vec3(0.0D, 0.0D, 1.0D);
        forward = forward.normalize();
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);
        if (elapsed < 42) {
            double progress = Mth.clamp(elapsed / 41.0D, 0.0D, 1.0D);
            double eased = progress * progress * (3.0D - 2.0D * progress);
            double lift = (type == 11 ? 1.65D : 1.15D) + eased * 1.5D;
            double radius = (type == 11 ? 0.72D : 0.56D) * (1.0D - eased * 0.46D);
            double angle = elapsed * 0.20D;
            living.setNoGravity(true);
            living.setDeltaMovement(Vec3.ZERO);
            living.fallDistance = 0.0F;
            living.setPos(grabbedTargetCenterX + right.x * Math.sin(angle) * radius,
                    grabbedTargetGroundY + lift + Math.sin(angle * 0.5D) * 0.10D,
                    grabbedTargetCenterZ + right.z * Math.sin(angle) * radius);
            living.setYRot(grabbedTargetOriginalYaw + (float)Math.sin(angle) * 10.0F);
            living.setXRot(grabbedTargetOriginalPitch + (float)Math.cos(angle * 0.7D) * 5.0F);
            living.setOnGround(false);
            living.hurtMarked = true;
            if (elapsed % 8 == 0 && level() instanceof ServerLevel serverLevel) {
                DustParticleOptions captureDust = new DustParticleOptions(
                        new Vector3f(0.58F, 0.04F, 0.055F), 0.95F);
                serverLevel.sendParticles(captureDust, grabbedTargetCenterX,
                        grabbedTargetGroundY + lift, grabbedTargetCenterZ,
                        4, 0.28D, 0.22D, 0.28D, 0.015D);
            }
        } else if (elapsed == 42) {
            living.setNoGravity(grabbedTargetHadNoGravity);
            living.setDeltaMovement(forward.x * 0.95D, type == 11 ? -0.55D : 0.42D,
                    forward.z * 0.95D);
            living.fallDistance = 0.0F;
            living.hurtMarked = true;
            living.setOnGround(false);
        }
    }


    /**
     * Long Horse is a multipart entity: every invisible part represents a
     * short section of the articulated neck. The parts are cached and moved
     * on both logical sides so crosshair picking and server damage use the
     * same full-length collision path.
     */
    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return neckHitboxParts;
    }

    private void updateNeckHitboxParts() {
        if (isRemoved()) return;

        final int seed = getAnimationSeed();
        final float age = tickCount;
        final float time = age * 0.018F;
        final float movement = isFlying() ? 0.85F
                : (float)Math.min(1.0D, getDeltaMovement().horizontalDistance() * 2.0D);
        final float chase = getRageBlend();
        final float flight = getFlightBlend();
        final float rush = getFlightRush();
        final float flightTransition = (float)Math.sin(flight * Math.PI);
        final float personality = neckHitboxRandom01(seed, 7, 17);
        final float breathRate = 0.075F + movement * 0.035F;
        final float breath = (float)Math.sin(age * breathRate);
        final float breathPulse = (float)Math.pow(Math.max(0.0F, breath), 2.0F);
        final float exhaleCycle = 620.0F + neckHitboxRandom01(seed, 81, 19) * 280.0F;
        final float exhaleOffset = neckHitboxRandom01(seed, 82, 23) * exhaleCycle;
        final float exhaleTime = (age + exhaleOffset) % exhaleCycle;
        final float deepExhale = exhaleTime < 76.0F
                ? (float)Math.sin(Math.PI * exhaleTime / 76.0F) : 0.0F;

        final int attackType = getAttackType();
        final float attack = getAttackProgress();
        float anticipation = neckHitboxSmoothstep(attack / 0.34F);
        float impact = neckHitboxSmoothstep((attack - 0.25F) / 0.18F)
                * (1.0F - neckHitboxSmoothstep((attack - 0.57F) / 0.18F));
        float recovery = neckHitboxSmoothstep((attack - 0.55F) / 0.45F);
        if (attackType == 18) {
            anticipation = neckHitboxSmoothstep(attack / 0.22F);
            impact = neckHitboxSmoothstep((attack - 0.735F) / 0.115F)
                    * (1.0F - neckHitboxSmoothstep((attack - 0.91F) / 0.055F));
            recovery = neckHitboxSmoothstep((attack - 0.885F) / 0.105F);
        }

        final float rootX = (float)Math.sin(time * 0.26F + personality * 4.0F) * 0.035F
                + deepExhale * 0.055F - neckHitboxSmoothstep(flight) * 1.42F
                - flightTransition * 0.045F - rush * 0.025F;
        final float rootY = (float)Math.sin(time * 0.21F + personality * 2.0F) * 0.028F
                + attack * 0.018F;
        final float rootZ = (float)Math.sin(time * 0.19F + personality * 3.0F) * 0.025F
                + breath * 0.008F + rush * 0.055F;

        // Model coordinates are rotated by 180 degrees minus the body yaw.
        // The neck root is 7 model units behind the skull and 3 units above
        // the model origin; the first segment then advances upward.
        final double renderYaw = Math.toRadians(180.0D - getYRot());
        final double yawCos = Math.cos(renderYaw);
        final double yawSin = Math.sin(renderYaw);
        Vec3 cursor = new Vec3(
                getX() + yawSin * (7.0D / 16.0D),
                getY() + 1.6875D,
                getZ() + yawCos * (7.0D / 16.0D));
        Vec3 partStart = cursor;

        final double segmentLength = 12.5D / 16.0D;
        final double hitRadius = 0.92D;
        int partIndex = 0;

        for (int segment = 0; segment < NECK_MODEL_SEGMENTS; segment++) {
            float progress = segment / (float)(NECK_MODEL_SEGMENTS - 1);
            float waveMask = neckHitboxSmoothstep(progress / 0.035F);
            float controlledWave = (float)Math.sin(time * 0.30F - progress * 3.0F);
            float secondaryWave = (float)Math.sin(time * 0.17F - progress * 5.1F);
            float walkWave = movement
                    * (float)Math.sin(age * 0.50F - progress * 7.6F) * 0.060F;
            float flightWave = flight * (0.055F
                    + 0.035F * (float)Math.sin(time * 1.2F - progress * 3.8F))
                    + flightTransition * (float)Math.sin(time * 1.4F - progress * 5.0F) * 0.045F
                    + rush * 0.055F;
            float chaseWave = chase * (float)Math.sin(time * 1.4F - progress * 6.0F)
                    * (1.0F - progress * 0.72F) * 0.028F;
            float breathingMask = 1.0F
                    - neckHitboxSmoothstep((progress - 0.02F) / 0.42F);
            float breathing = breath * breathingMask * 0.025F
                    + breathPulse * breathingMask * 0.010F
                    + deepExhale * breathingMask * 0.020F;
            float attackWave = neckHitboxAttackWave(attackType, progress,
                    anticipation, impact, recovery);

            float targetZ = neckHitboxRandomAngle(progress, seed, 2)
                    + waveMask * (controlledWave * 0.032F + secondaryWave * 0.016F
                    + breathing + walkWave * 0.34F + flightWave * 0.28F
                    + attackWave + chaseWave);
            float targetX = neckHitboxRandomAngle(progress, seed, 0)
                    + waveMask * (secondaryWave * 0.018F + walkWave * 0.22F
                    - flight * 0.040F - rush * 0.045F
                    + flightTransition * controlledWave * 0.024F);
            float targetY = neckHitboxRandomAngle(progress, seed, 1)
                    + waveMask * (controlledWave * 0.016F + chase * secondaryWave * 0.014F);

            float flightPose = neckHitboxSmoothstep(flight);
            float firstBendMask = 1.0F
                    - neckHitboxSmoothstep(progress / 0.12F);
            float flightStraighten = flightPose * (0.80F + 0.18F * firstBendMask);
            targetX = neckHitboxLerp(targetX, 0.0F, flightStraighten);
            targetY = neckHitboxLerp(targetY, 0.0F, flightStraighten);
            targetZ = neckHitboxLerp(targetZ, 0.0F, flightStraighten);
            targetX -= (1.0F - flightPose) * 1.42F * firstBendMask;

            float flightArc = flight * (0.022F + rush * 0.018F) * waveMask;
            targetY += (float)Math.sin(time * 1.15F - progress * 4.2F) * flightArc;
            targetZ += (float)Math.cos(time * 1.35F - progress * 5.0F)
                    * flightArc * 1.25F;

            float rageTime = age * (0.12F + movement * 0.025F);
            float upperAim = neckHitboxSmoothstep((progress - 0.30F) / 0.48F) * chase;
            float lowerFreedom = chase
                    * (1.0F - neckHitboxSmoothstep((progress - 0.12F) / 0.42F));
            float aimYaw = Mth.wrapDegrees(getYHeadRot() - getYRot()) * Mth.DEG_TO_RAD * 0.42F;
            float aimPitch = getXRot() * Mth.DEG_TO_RAD * 0.24F;
            float whipPhase = age * 0.00432F - progress * 18.0F;
            float whipSnap = chase * (float)Math.sin(whipPhase)
                    * (0.025F + progress * 0.035F);
            float spiralPhase = progress * 14.0F - rageTime * 0.75F;
            float spiralRadius = chase
                    * (0.018F + 0.038F * neckHitboxSmoothstep(progress / 0.18F));
            targetX += upperAim * aimPitch
                    + lowerFreedom * (float)Math.sin(rageTime - progress * 5.0F) * 0.035F
                    + whipSnap;
            targetY += upperAim * aimYaw * 0.42F
                    + lowerFreedom * (float)Math.sin(rageTime * 0.82F + progress * 5.0F) * 0.035F
                    + spiralRadius * (float)Math.sin(spiralPhase + 0.8F);
            targetZ += (float)Math.cos(spiralPhase) * spiralRadius
                    + (float)Math.sin(spiralPhase) * spiralRadius * 0.45F
                    + whipSnap * 0.35F
                    + lowerFreedom * (float)Math.cos(rageTime - progress * 5.5F) * 0.028F;

            float totalX = targetX + rootX;
            float totalZ = targetZ + rootZ;
            double totalYaw = renderYaw + targetY + rootY;

            // Transform the model's upward local axis into world space.
            double localX = Math.sin(totalZ) * Math.cos(totalX);
            double localY = Math.cos(totalX) * Math.cos(totalZ);
            double localZ = -Math.sin(totalX);
            double directionX = Math.cos(totalYaw) * localX + Math.sin(totalYaw) * localZ;
            double directionZ = -Math.sin(totalYaw) * localX + Math.cos(totalYaw) * localZ;
            cursor = cursor.add(directionX * segmentLength,
                    localY * segmentLength, directionZ * segmentLength);

            if ((segment + 1) % NECK_SEGMENTS_PER_HITBOX == 0) {
                updateNeckHitboxPart(partIndex++, partStart, cursor, hitRadius);
                partStart = cursor;
            }
        }
    }

    private void updateNeckHitboxPart(int index, Vec3 start, Vec3 end, double radius) {
        if (index < 0 || index >= neckHitboxParts.length) return;
        LongHorseNeckPart part = neckHitboxParts[index];
        double centerX = (start.x + end.x) * 0.5D;
        double centerY = (start.y + end.y) * 0.5D;
        double centerZ = (start.z + end.z) * 0.5D;
        part.setPos(centerX, centerY - 1.0D, centerZ);
        part.setBoundingBox(new AABB(
                Math.min(start.x, end.x) - radius,
                Math.min(start.y, end.y) - radius,
                Math.min(start.z, end.z) - radius,
                Math.max(start.x, end.x) + radius,
                Math.max(start.y, end.y) + radius,
                Math.max(start.z, end.z) + radius));
    }

    private static float neckHitboxSmoothstep(float value) {
        float t = Mth.clamp(value, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private static float neckHitboxLerp(float start, float end, float amount) {
        return start + (end - start) * amount;
    }

    private static int neckHitboxHash(int seed, int x, int y) {
        int value = seed ^ (x * 0x9E3779B9) ^ (y * 0x85EBCA6B);
        value ^= value >>> 16;
        value *= 0x7FEB352D;
        value ^= value >>> 15;
        value *= 0x846CA68B;
        value ^= value >>> 16;
        return value;
    }

    private static float neckHitboxRandom01(int seed, int x, int y) {
        return (neckHitboxHash(seed, x, y) >>> 8) * (1.0F / 16777215.0F);
    }

    private static float neckHitboxLattice(int seed, int x, int y) {
        return neckHitboxRandom01(seed, x, y) * 2.0F - 1.0F;
    }

    private static float neckHitboxNoise(float x, float y, int seed) {
        int x0 = (int)Math.floor(x);
        int y0 = (int)Math.floor(y);
        float fx = neckHitboxSmoothstep(x - x0);
        float fy = neckHitboxSmoothstep(y - y0);
        float a = neckHitboxLerp(neckHitboxLattice(seed, x0, y0),
                neckHitboxLattice(seed, x0 + 1, y0), fx);
        float b = neckHitboxLerp(neckHitboxLattice(seed, x0, y0 + 1),
                neckHitboxLattice(seed, x0 + 1, y0 + 1), fx);
        return neckHitboxLerp(a, b, fy);
    }

    private static float neckHitboxRandomAngle(float progress, int seed, int axis) {
        float envelope = neckHitboxSmoothstep(progress / 0.035F)
                * (1.0F - neckHitboxSmoothstep((progress - 0.955F) / 0.045F));
        float offset = axis * 7.31F;
        float broad = neckHitboxNoise(progress * 4.2F + offset,
                3.7F + axis * 5.1F, seed ^ (0x4F1BBCDC + axis * 0x13579B));
        float medium = neckHitboxNoise(progress * 10.8F + offset * 0.63F,
                12.9F + axis * 3.3F, seed ^ (0x6A09E667 + axis * 0x2468AD));
        float wavePhase = neckHitboxRandom01(seed ^ 0x51A7D39B, axis, 17)
                * (float)(Math.PI * 2.0D);
        float waveFrequency = 1.35F
                + neckHitboxRandom01(seed ^ 0x2F6E2B1D, axis, 29) * 2.10F;
        float wave = (float)Math.sin(progress * (float)Math.PI * waveFrequency + wavePhase);
        float amplitude = switch (axis) {
            case 0 -> 0.205F;
            case 1 -> 0.145F;
            default -> 0.245F;
        };
        return envelope * (broad * amplitude + medium * amplitude * 0.34F
                + wave * amplitude * 0.20F);
    }

    private static float neckHitboxAttackWave(int type, float progress,
                                               float prep, float hit, float recover) {
        float front = neckHitboxSmoothstep((progress - 0.02F) / 0.22F);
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
            case 13 -> {
                float anchored = 1.0F - neckHitboxSmoothstep((progress - 0.13F) / 0.09F);
                float upper = neckHitboxSmoothstep((progress - 0.16F) / 0.12F);
                float coilPhase = progress * 38.0F - hit * 8.5F;
                float risingWave = (float)Math.sin(coilPhase);
                float winding = (float)Math.cos(coilPhase);
                float liftWave = neckHitboxSmoothstep((hit - 0.04F) / 0.72F);
                yield anchored * (float)Math.sin(progress * 10.0F) * 0.035F
                        + upper * liftWave * (winding * 1.05F + risingWave * 0.62F)
                        + upper * prep * 0.18F;
            }
            case 14 -> {
                float extension = neckHitboxSmoothstep((hit - 0.02F) / 0.22F)
                        * (1.0F - neckHitboxSmoothstep((hit - 0.72F) / 0.22F));
                yield -extension * 1.28F * (1.0F - progress * 0.04F);
            }
            case 15 -> {
                float lift = neckHitboxSmoothstep((hit - 0.04F) / 0.55F);
                float spiral = (float)Math.sin(progress * 34.0F - hit * 10.0F);
                yield lift * spiral * (0.72F + progress * 0.46F)
                        + prep * (float)Math.sin(progress * 18.0F) * 0.20F;
            }
            case 16 -> {
                float rise = neckHitboxSmoothstep((hit - 0.02F) / 0.20F)
                        * (1.0F - neckHitboxSmoothstep((hit - 0.32F) / 0.18F));
                float dive = neckHitboxSmoothstep((hit - 0.30F) / 0.16F)
                        * (1.0F - neckHitboxSmoothstep((hit - 0.78F) / 0.16F));
                yield -rise * 0.42F + dive * (1.15F + progress * 0.18F);
            }
            case 17 -> {
                float orbit = neckHitboxSmoothstep((hit - 0.03F) / 0.18F)
                        * (1.0F - neckHitboxSmoothstep((hit - 0.82F) / 0.12F));
                float phase = progress * 48.0F - hit * 12.0F;
                yield orbit * ((float)Math.sin(phase) * 0.92F
                        + (float)Math.cos(phase * 0.5F) * 0.34F);
            }
            case 18 -> {
                float distal = neckHitboxSmoothstep((progress - 0.54F) / 0.12F)
                        * (1.0F - neckHitboxSmoothstep((progress - 0.997F) / 0.010F));
                float coilPhase = progress * 58.0F - hit * 11.5F;
                float stackedCoils = (float)Math.sin(coilPhase) * 0.78F
                        + (float)Math.sin(coilPhase * 0.5F + 0.8F) * 0.34F;
                float recoil = (1.0F - neckHitboxSmoothstep((hit - 0.10F) / 0.16F))
                        * (float)Math.sin(progress * 9.0F) * prep * 0.38F;
                float cinch = neckHitboxSmoothstep((hit - 0.16F) / 0.24F);
                yield distal * (recoil + cinch * (stackedCoils
                        + prep * 0.22F - recover * 0.92F));
            }
            default -> 0.0F;
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.LONG_HORSE_BREATH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        // Heavy, slow breathing rather than a frequent creature idle noise.
        return 105 + random.nextInt(65);
    }

    @Override
    protected float getSoundVolume() {
        return 0.85F;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(800.0D, 800.0D, 800.0D);
    }

    @Override
    public float getPickRadius() {
        return 8.0F;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND) {
            if (level().isClientSide) {
                net.minecraft.client.Minecraft.getInstance().setScreen(
                        new ru.longhorse.mod.client.LongHorseScreen(getId()));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    public boolean isFollowing() { return entityData.get(FOLLOWING); }
    public boolean isStaying() { return entityData.get(STAYING); }
    public boolean isGuarding() { return entityData.get(GUARDING); }
    public boolean isFlying() { return entityData.get(FLYING); }
    public float getFlightBlend() { return entityData.get(FLIGHT_BLEND); }
    public float getFlightRush() { return entityData.get(FLIGHT_RUSH); }
    public int getAttackType() { return entityData.get(ATTACK_TYPE); }
    public int getThreatTargetId() { return entityData.get(THREAT_TARGET_ID); }
    public int getGrabbedTargetId() { return entityData.get(GRABBED_TARGET_ID); }
    public boolean isThreateningPlayer(Player player) {
        return getThreatTargetId() == player.getId();
    }
    public int getAttackTicks() { return entityData.get(ATTACK_TICKS); }
    public float getAttackProgress() {
        return getAttackTicks() > 0
                ? 1.0F - getAttackTicks() / (float)attackDuration(getAttackType()) : 0.0F;
    }

    public void setFlying(boolean value) {
        automaticFlight = false;
        flightManuallyDisabled = !value;
        airborneTargetTicks = 0;
        if (!value) groundedTargetTicks = 0;
        entityData.set(FLYING, value);
        if (value) {
            setFollowing(true);
            entityData.set(STAYING, false);
            getNavigation().stop();
        }
    }

    public void setFollowing(boolean value) {
        if (value) flightManuallyDisabled = false;
        automaticFlight = false;
        entityData.set(FOLLOWING, value);
        if (!value) entityData.set(FLYING, false);
        if (value) {
            entityData.set(STAYING, false);
        } else {
            getNavigation().stop();
        }
    }

    public void setStaying(boolean value) {
        automaticFlight = false;
        airborneTargetTicks = 0;
        entityData.set(STAYING, value);
        if (value) {
            entityData.set(FOLLOWING, false);
            entityData.set(FLYING, false);
            getNavigation().stop();
        }
    }

    public void setGuarding(boolean value) {
        entityData.set(GUARDING, value);
        if (value) {
            setFollowing(true);
            setStaying(false);
        } else if (getTarget() instanceof Monster) {
            setTarget(null);
        }
    }

    public int getAnimationSeed() {
        java.util.UUID uuid = getUUID();
        long mixed = uuid.getMostSignificantBits() ^ (uuid.getLeastSignificantBits() >>> 32);
        return (int)(mixed ^ (mixed >>> 32));
    }

    public int getPetTicks() { return entityData.get(PET_TICKS); }

    public void pet(Player player) {
        entityData.set(PET_TICKS, 32);
        playSound(SoundEvents.HORSE_AMBIENT, 1.0F, 1.2F);
        player.displayClientMessage(
                net.minecraft.network.chat.Component.literal("Длинная лошадь слегка наклоняет череп."), true);
    }
}
