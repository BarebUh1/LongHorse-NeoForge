package ru.longhorse.mod;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, LongHorseMod.MOD_ID);

    // Keep a compact ground-level navigation anchor. The model itself is
    // rendered several blocks above it and supplies an expanded pick radius.
    public static final DeferredHolder<EntityType<?>, EntityType<LongHorseEntity>> LONG_HORSE =
            ENTITY_TYPES.register("long_horse", () -> EntityType.Builder
                    .of(LongHorseEntity::new, MobCategory.CREATURE)
                    .sized(1.0F, 2.0F)
                    .clientTrackingRange(12)
                    .build("longhorse:long_horse"));

    private ModEntities() {}
}
