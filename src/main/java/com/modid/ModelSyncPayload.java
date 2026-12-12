package com.modid;

import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Servidor -> clientes: "este jugador tiene este modelo". */
public record ModelSyncPayload(UUID player, String model) implements CustomPacketPayload {
    public static final Type<ModelSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("player-render", "model_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ModelSyncPayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, ModelSyncPayload::player,
            ByteBufCodecs.STRING_UTF8, ModelSyncPayload::model,
            ModelSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}