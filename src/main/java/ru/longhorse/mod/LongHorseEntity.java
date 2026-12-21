package ru.longhorse.mod;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class LongHorseEntity extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> FOLLOWING = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> STAYING = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> PET_TICKS = SynchedEntityData.defineId(LongHorseEntity.class, EntityDataSerializers.INT);

    public LongHorseEntity(EntityType<? extends PathfinderMob> type, Level level) { super(type, level); }
    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 50.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D).add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8D);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FOLLOWING, false);
        builder.define(STAYING, false);
        builder.define(PET_TICKS, 0);
    }
    @Override protected void registerGoals() {
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.75D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }
    @Override public void tick() {
        super.tick();
        if (!level().isClientSide && getPetTicks() > 0) entityData.set(PET_TICKS, getPetTicks() - 1);
        if (!level().isClientSide && isFollowing() && !isStaying()) {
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
    public boolean isFollowing() { return entityData.get(FOLLOWING); }
    public boolean isStaying() { return entityData.get(STAYING); }
    public void setFollowing(boolean value) { entityData.set(FOLLOWING, value); if (value) entityData.set(STAYING, false); }
    public void setStaying(boolean value) { entityData.set(STAYING, value); if (value) { entityData.set(FOLLOWING, false); getNavigation().stop(); } }
    public int getPetTicks() { return entityData.get(PET_TICKS); }
    public void pet(Player player) {
        entityData.set(PET_TICKS, 32);
        playSound(SoundEvents.HORSE_AMBIENT, 1.0F, 1.2F);
        player.displayClientMessage(net.minecraft.network.chat.Component.literal("Длинная лошадь довольно наклоняет голову."), true);
    }
}
