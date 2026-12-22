package ru.longhorse.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.network.syncher.SynchedEntityData;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * Invisible multipart collision section for Long Horse's articulated neck.
 * It is never added to the world as an independent entity; the owning
 * LongHorseEntity positions it and routes damage to itself.
 */
public final class LongHorseNeckPart extends PartEntity<LongHorseEntity> {
    private final EntityDimensions dimensions;

    public LongHorseNeckPart(LongHorseEntity parent, float width, float height) {
        super(parent);
        this.dimensions = EntityDimensions.scalable(width, height);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return dimensions;
    }

    @Override
    public boolean isPickable() {
        return getParent().isAlive() && !getParent().isInvisible();
    }

    @Override
    public boolean canBeCollidedWith() {
        return getParent().isAlive();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return getParent().isAlive() && !getParent().isInvisible()
                && getParent().hurt(source, amount);
    }

    @Override
    public boolean is(Entity entity) {
        return this == entity || getParent() == entity;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
