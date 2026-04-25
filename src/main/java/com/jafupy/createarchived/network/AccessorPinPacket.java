package com.jafupy.createarchived.network;

import com.jafupy.createarchived.CreateArchived;
import com.jafupy.createarchived.content.accessor.AccessorMenu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record AccessorPinPacket(int containerId, int slotId) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AccessorPinPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(CreateArchived.MODID, "accessor_pin"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AccessorPinPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AccessorPinPacket::containerId,
            ByteBufCodecs.VAR_INT, AccessorPinPacket::slotId,
            AccessorPinPacket::new);

    public static void handle(AccessorPinPacket packet, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (player.containerMenu.containerId != packet.containerId()
                || !(player.containerMenu instanceof AccessorMenu menu)) {
            return;
        }
        menu.togglePin(packet.slotId(), player);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
