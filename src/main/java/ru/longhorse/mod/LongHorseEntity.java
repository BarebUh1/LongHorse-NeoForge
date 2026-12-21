package ru.longhorse.mod;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class LongHorseEntity extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> FOLLOWING = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> STAYING = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> GUARDING = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> PET_TICKS = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> TAIL_ANCHOR_X = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TAIL_ANCHOR_Y = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TAIL_ANCHOR_Z = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> TAIL_ANCHOR_SET = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.BOOLEAN);

    public LongHorseEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 70.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.32D).add(Attributes.FOLLOW_RANGE, 40.0D)
                .add(Attributes.ATTACK_DAMAGE, 8.0D).add(Attributes.ATTACK_KNOCKBACK, 1.5D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FOLLOWING, false);
        builder.define(STAYING, false);
        builder.define(GUARDING, false);
        builder.define(PET_TICKS, 0);
        builder.define(TAIL_ANCHOR_X, 0.0F);
        builder.define(TAIL_ANCHOR_Y, 0.0F);
        builder.define(TAIL_ANCHOR_Z, 0.0F);
        builder.define(TAIL_ANCHOR_SET, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.25D, true));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.75D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        // Capture the anchor before navigation/physics can move the mob.
        // This is a one-time world-space point, never derived from player position.
        if (!level().isClientSide && !entityData.get(TAIL_ANCHOR_SET)) {
            entityData.set(TAIL_ANCHOR_X, (float)getX());
            entityData.set(TAIL_ANCHOR_Y, (float)getY() + 620.0F);
            entityData.set(TAIL_ANCHOR_Z, (float)getZ());
            entityData.set(TAIL_ANCHOR_SET, true);
        }

        super.tick();
        setNoGravity(true);
        if (level().isClientSide) return;

        if (getPetTicks() > 0) entityData.set(PET_TICKS, getPetTicks() - 1);
        // Keep the ground-level navigation anchor stable. The visible skull
        // and 10x tail float independently in the renderer's model pose.
        if (getDeltaMovement().y != 0.0D) {
            setDeltaMovement(getDeltaMovement().x, 0.0D, getDeltaMovement().z);
        }

        Player owner = level().getNearestPlayer(this, 32.0D);
        if (isGuarding() && owner != null) {
            Monster threat = level().getEntitiesOfClass(Monster.class, getBoundingBox().inflate(20.0D),
                    mob -> mob.isAlive() && mob.distanceToSqr(owner) <= 196.0D)
                    .stream().min((a, b) -> Double.compare(a.distanceToSqr(owner), b.distanceToSqr(owner)))
                    .orElse(null);
            if (threat != null) {
                setTarget(threat);
                if (distanceToSqr(threat) > 3.0D) getNavigation().moveTo(threat, 1.35D);
            } else if (getTarget() instanceof Monster) {
                setTarget(null);
            }
        }

        if (isFollowing() && !isStaying() && owner != null && (!isGuarding() || getTarget() == null)) {
            if (distanceToSqr(owner) > 4.0D) getNavigation().moveTo(owner, 1.15D);
            else getNavigation().stop();
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        // The 840-piece skyward tail is longer than typical player render distance.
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

    public void setFollowing(boolean value) {
        entityData.set(FOLLOWING, value);
        if (value) entityData.set(STAYING, false);
    }

    public void setStaying(boolean value) {
        entityData.set(STAYING, value);
        if (value) {
            entityData.set(FOLLOWING, false);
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

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (entityData.get(TAIL_ANCHOR_SET)) {
            tag.putDouble("LongHorseTailAnchorX", entityData.get(TAIL_ANCHOR_X));
            tag.putDouble("LongHorseTailAnchorY", entityData.get(TAIL_ANCHOR_Y));
            tag.putDouble("LongHorseTailAnchorZ", entityData.get(TAIL_ANCHOR_Z));
            tag.putBoolean("LongHorseTailAnchorSet", true);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.getBoolean("LongHorseTailAnchorSet")) {
            entityData.set(TAIL_ANCHOR_X, (float)tag.getDouble("LongHorseTailAnchorX"));
            entityData.set(TAIL_ANCHOR_Y, (float)tag.getDouble("LongHorseTailAnchorY"));
            entityData.set(TAIL_ANCHOR_Z, (float)tag.getDouble("LongHorseTailAnchorZ"));
            entityData.set(TAIL_ANCHOR_SET, true);
        }
    }

    public boolean hasTailAnchor() {
        return entityData.get(TAIL_ANCHOR_SET);
    }

    public Vec3 getTailAnchorPosition() {
        // Do not synthesize a moving fallback from the current entity/player position.
        if (!hasTailAnchor()) return Vec3.ZERO;
        return new Vec3(entityData.get(TAIL_ANCHOR_X),
                entityData.get(TAIL_ANCHOR_Y), entityData.get(TAIL_ANCHOR_Z));
    }

    /**
     * Stable per-entity seed. The UUID is unique for each summon and synchronized
     * to the client, so the same randomized animation is computed on both sides.
     */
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
