package ru.longhorse.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import ru.longhorse.mod.network.ModNetwork;

@Mod(LongHorseMod.MOD_ID)
public final class LongHorseMod {
    public static final String MOD_ID = "longhorse";
    public LongHorseMod(IEventBus modEventBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, LongHorseConfig.SPEC);
        ModEntities.ENTITY_TYPES.register(modEventBus);
        ModSounds.SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener(this::registerAttributes);
        NeoForge.EVENT_BUS.addListener(this::onPlayerLoggedIn);
        ModNetwork.register(modEventBus);
    }
    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.LONG_HORSE.get(), LongHorseEntity.createAttributes().build());
    }

    /** Spawn one persistent Long Horse companion on a player's first join. */
    private void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var playerData = player.getPersistentData();
        if (playerData.getBoolean("longhorse_companion_spawned")) return;

        ServerLevel level = player.serverLevel();
        BlockPos playerPos = player.blockPosition();
        BlockPos spawnPos = null;
        search:
        for (int radius = 2; radius <= 6; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    BlockPos candidate = playerPos.offset(dx, 0, dz);
                    BlockPos above = candidate.above();
                    BlockPos below = candidate.below();
                    if (!level.getBlockState(candidate).getCollisionShape(level, candidate).isEmpty()) continue;
                    if (!level.getBlockState(above).getCollisionShape(level, above).isEmpty()) continue;
                    if (level.getBlockState(candidate).getFluidState().isEmpty() == false) continue;
                    if (level.getBlockState(below).getFluidState().isEmpty() == false) continue;
                    if (level.getBlockState(below).getCollisionShape(level, below).isEmpty()) continue;
                    spawnPos = candidate;
                    break search;
                }
            }
        }
        if (spawnPos == null) return;

        LongHorseEntity companion = new LongHorseEntity(ModEntities.LONG_HORSE.get(), level);
        companion.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D,
                player.getYRot(), 0.0F);
        companion.setFollowing(true);
        companion.setPersistenceRequired();
        if (level.addFreshEntity(companion)) {
            playerData.putBoolean("longhorse_companion_spawned", true);
            player.displayClientMessage(Component.literal(
                    "§8[Long Horse] §7Длинная лошадь появилась рядом и теперь следует за вами."), true);
        }
    }
}
