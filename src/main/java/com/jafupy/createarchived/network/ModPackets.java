package com.jafupy.createarchived.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class ModPackets {
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(AccessorViewPacket.TYPE, AccessorViewPacket.STREAM_CODEC, AccessorViewPacket::handle);
        registrar.playToServer(AccessorPinPacket.TYPE, AccessorPinPacket.STREAM_CODEC, AccessorPinPacket::handle);
        registrar.playToServer(ArchiveToolboxRequestPacket.TYPE, ArchiveToolboxRequestPacket.STREAM_CODEC, ArchiveToolboxRequestPacket::handle);
        registrar.playToServer(ArchiveToolboxSelectPacket.TYPE, ArchiveToolboxSelectPacket.STREAM_CODEC, ArchiveToolboxSelectPacket::handle);
        registrar.playToServer(ArchiveToolboxUnlinkPacket.TYPE, ArchiveToolboxUnlinkPacket.STREAM_CODEC, ArchiveToolboxUnlinkPacket::handle);
        registrar.playToClient(ArchiveToolboxContentsPacket.TYPE, ArchiveToolboxContentsPacket.STREAM_CODEC, ArchiveToolboxContentsPacket::handle);
        registrar.playToClient(ArchiveSyncDataPacket.TYPE, ArchiveSyncDataPacket.STREAM_CODEC, ArchiveSyncDataPacket::handle);
    }
}
