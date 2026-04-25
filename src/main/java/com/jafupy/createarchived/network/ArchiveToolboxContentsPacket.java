package com.jafupy.createarchived.network;

import java.util.List;

import com.jafupy.createarchived.CreateArchived;
import com.jafupy.createarchived.client.ArchiveAccessorClientHandler;
import com.jafupy.createarchived.content.accessor.ArchiveSelectionEntry;

import net.createmod.catnip.codecs.stream.CatnipStreamCodecBuilders;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ArchiveToolboxContentsPacket(int accessorSlot, int hotbarSlot, boolean canUnlink,
        List<ArchiveSelectionEntry> entries) implements CustomPacketPayload {
    public static final Type<ArchiveToolboxContentsPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(CreateArchived.MODID, "archive_toolbox_contents"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ArchiveToolboxContentsPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ArchiveToolboxContentsPacket::accessorSlot,
            ByteBufCodecs.VAR_INT, ArchiveToolboxContentsPacket::hotbarSlot,
            ByteBufCodecs.BOOL, ArchiveToolboxContentsPacket::canUnlink,
            CatnipStreamCodecBuilders.list(ArchiveSelectionEntry.STREAM_CODEC), ArchiveToolboxContentsPacket::entries,
            ArchiveToolboxContentsPacket::new);

    public ArchiveToolboxContentsPacket {
        entries = List.copyOf(entries);
    }

    public static void handle(ArchiveToolboxContentsPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> ArchiveAccessorClientHandler.handleContents(packet));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
