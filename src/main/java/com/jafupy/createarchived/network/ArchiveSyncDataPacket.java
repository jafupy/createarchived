package com.jafupy.createarchived.network;

import com.jafupy.createarchived.CreateArchived;
import com.jafupy.createarchived.client.ArchiveAccessorClientHandler;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ArchiveSyncDataPacket(CompoundTag data) implements CustomPacketPayload {
    public static final Type<ArchiveSyncDataPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(CreateArchived.MODID, "archive_sync_data"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ArchiveSyncDataPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.COMPOUND_TAG, ArchiveSyncDataPacket::data,
            ArchiveSyncDataPacket::new);

    public static void handle(ArchiveSyncDataPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> ArchiveAccessorClientHandler.handleSyncData(packet.data()));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
