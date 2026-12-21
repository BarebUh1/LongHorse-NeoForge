package ru.longhorse.mod;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, LongHorseMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<LongHorseEntity>> LONG_HORSE =
            ENTITY_TYPES.register("long_horse", () -> EntityType.Builder
                    .of(LongHorseEntity::new, MobCategory.CREATURE)
                    .sized(1.2F, 2.4F)
                    .clientTrackingRange(12)
                    .build("longhorse:long_horse"));

    private ModEntities() {}
}
