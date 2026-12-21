package ru.longhorse.mod;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

public class LongHorseEntity extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> FOLLOWING = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> STAYING = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DEFENDING = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> PET_TICKS = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.INT);

    public LongHorseEntity(EntityType<? extends PathfinderMob> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 70.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.31D).add(Attributes.FOLLOW_RANGE, 40.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9D).add(Attributes.ATTACK_DAMAGE, 9.0D)
                .add(Attributes.ATTACK_SPEED, 1.2D);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FOLLOWING, false);
        builder.define(STAYING, false);
        builder.define(DEFENDING, false);
        builder.define(OWNER, Optional.empty());
        builder.define(PET_TICKS, 0);
    }

    @Override protected void registerGoals() {
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.25D, true));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.75D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override public void tick() {
        super.tick();
        if (!level().isClientSide && getPetTicks() > 0) entityData.set(PET_TICKS, getPetTicks() - 1);

        if (!level().isClientSide && isDefending() && level() instanceof ServerLevel serverLevel) {
            Player owner = getOwnerId().map(serverLevel::getPlayerByUUID).orElse(null);
            if (owner != null && owner.isAlive()) {
                if (distanceToSqr(owner) > 16.0D && !isStaying()) getNavigation().moveTo(owner, 1.12D);
                for (Mob hostile : serverLevel.getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(24.0D),
                        mob -> mob.isAlive() && mob.isAggressive() &&
                                (mob.getTarget() == owner || owner.getLastHurtByMob() == mob))) {
                    setTarget(hostile);
                    break;
                }
            }
        } else if (!level().isClientSide && isFollowing() && !isStaying()) {
            Player nearest = level().getNearestPlayer(this, 32.0D);
            if (nearest != null) {
                if (distanceToSqr(nearest) > 4.0D) getNavigation().moveTo(nearest, 1.15D);
                else getNavigation().stop();
            }
        }
    }

    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND) {
            if (level().isClientSide) net.minecraft.client.Minecraft.getInstance().setScreen(new ru.longhorse.mod.client.LongHorseScreen(getId()));
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override public boolean hurtServer(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && isDefending() && source.getEntity() instanceof Mob mob && mob.isAggressive()) setTarget(mob);
        return hurt;
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Defending", isDefending());
        getOwnerId().ifPresent(uuid -> tag.putUUID("Owner", uuid));
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DEFENDING, tag.getBoolean("Defending"));
        entityData.set(OWNER, tag.hasUUID("Owner") ? Optional.of(tag.getUUID("Owner")) : Optional.empty());
    }

    public boolean isFollowing() { return entityData.get(FOLLOWING); }
    public boolean isStaying() { return entityData.get(STAYING); }
    public boolean isDefending() { return entityData.get(DEFENDING); }
    public Optional<UUID> getOwnerId() { return entityData.get(OWNER); }

    public void setFollowing(boolean value) {
        entityData.set(FOLLOWING, value);
        if (value) { entityData.set(STAYING, false); entityData.set(DEFENDING, false); }
    }
    public void setStaying(boolean value) {
        entityData.set(STAYING, value);
        if (value) { entityData.set(FOLLOWING, false); entityData.set(DEFENDING, false); getNavigation().stop(); }
    }
    public void setDefending(boolean value, Player owner) {
        entityData.set(DEFENDING, value);
        if (value) {
            entityData.set(OWNER, Optional.of(owner.getUUID()));
            entityData.set(FOLLOWING, false);
            entityData.set(STAYING, false);
            setTarget(null);
            owner.displayClientMessage(net.minecraft.network.chat.Component.literal("Длинная лошадь будет защищать тебя от враждебных мобов!"), true);
        } else {
            entityData.set(OWNER, Optional.empty());
            setTarget(null);
            owner.displayClientMessage(net.minecraft.network.chat.Component.literal("Режим защиты выключен."), true);
        }
    }

    public int getPetTicks() { return entityData.get(PET_TICKS); }
    public void pet(Player player) {
        entityData.set(PET_TICKS, 32);
        playSound(SoundEvents.HORSE_AMBIENT, 1.0F, 1.2F);
        player.displayClientMessage(net.minecraft.network.chat.Component.literal("Длинная лошадь довольно наклоняет голову."), true);
    }
}
