package ru.longhorse.mod;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, LongHorseMod.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> LONG_HORSE_BREATH =
            SOUND_EVENTS.register("long_horse_breath", () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(LongHorseMod.MOD_ID, "long_horse_breath")));

    private ModSounds() {}
}
