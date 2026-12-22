package ru.longhorse.mod;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import ru.longhorse.mod.network.ModNetwork;

@Mod(LongHorseMod.MOD_ID)
public final class LongHorseMod {
    public static final String MOD_ID = "longhorse";
    public LongHorseMod(IEventBus modEventBus) {
        ModLoadingContext.get().getActiveContainer().registerConfig(ModConfig.Type.COMMON, LongHorseConfig.SPEC);
        ModEntities.ENTITY_TYPES.register(modEventBus);
        ModSounds.SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener(this::registerAttributes);
        ModNetwork.register(modEventBus);
    }
    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.LONG_HORSE.get(), LongHorseEntity.createAttributes().build());
    }
}
