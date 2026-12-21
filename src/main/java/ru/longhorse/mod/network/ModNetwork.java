package ru.longhorse.mod.network;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Monster;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import ru.longhorse.mod.LongHorseEntity;

public final class ModNetwork {
    private ModNetwork() {}
    public static void register(IEventBus bus) { bus.addListener(ModNetwork::registerPayloads); }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(HorseActionPayload.TYPE, HorseActionPayload.STREAM_CODEC, ModNetwork::handle);
    }

    private static void handle(HorseActionPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        if (payload.action() < 0 || payload.action() > 6) return;
        var entity = player.serverLevel().getEntity(payload.entityId());
        if (!(entity instanceof LongHorseEntity horse) || !horse.isAlive() || player.distanceToSqr(horse) > 100.0D) return;
        switch (payload.action()) {
            case 0 -> horse.pet(player);
            case 1 -> {
                boolean follow = !horse.isFollowing();
                horse.setFollowing(follow);
                player.displayClientMessage(net.minecraft.network.chat.Component.literal(follow
                        ? "Длинная лошадь теперь следует за тобой."
                        : "Длинная лошадь остановилась."), true);
            }
            case 2 -> { horse.setStaying(true); player.displayClientMessage(net.minecraft.network.chat.Component.literal("Длинная лошадь будет ждать здесь."), true); }
            case 3 -> { horse.teleportTo(player.getX() + 1.0D, player.getY(), player.getZ() + 1.0D); player.displayClientMessage(net.minecraft.network.chat.Component.literal("Длинная лошадь телепортировалась к тебе."), true); }
            case 4 -> player.displayClientMessage(net.minecraft.network.chat.Component.literal("Длинная лошадь — мирный странник. Здоровье: " + Math.round(horse.getHealth()) + "/" + Math.round(horse.getMaxHealth())), true);
            case 5 -> {
                boolean enabled = !horse.isGuarding();
                horse.setGuarding(enabled);
                player.displayClientMessage(net.minecraft.network.chat.Component.literal(enabled
                        ? "Длинная лошадь будет защищать тебя от враждебных мобов."
                        : "Режим защиты выключен."), true);
            }
            case 6 -> {
                boolean enabled = !horse.isFlying();
                horse.setFlying(enabled);
                player.displayClientMessage(net.minecraft.network.chat.Component.literal(enabled
                        ? "Длинная лошадь взлетела и будет держаться рядом с тобой."
                        : "Длинная лошадь приземлилась и продолжит обычное следование."), true);
            }
        }
    }

    public static void send(int entityId, int action) { PacketDistributor.sendToServer(new HorseActionPayload(entityId, action)); }
}
