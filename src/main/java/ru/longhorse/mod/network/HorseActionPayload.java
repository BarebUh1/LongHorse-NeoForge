package ru.longhorse.mod.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

public record HorseActionPayload(int entityId, int action) implements CustomPacketPayload {
    public static final Type<HorseActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("longhorse", "horse_action"));
    public static final StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, HorseActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HorseActionPayload::entityId,
            ByteBufCodecs.VAR_INT, HorseActionPayload::action,
            HorseActionPayload::new);
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
