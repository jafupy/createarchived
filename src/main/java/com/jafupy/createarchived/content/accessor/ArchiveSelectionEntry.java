package com.jafupy.createarchived.content.accessor;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

public record ArchiveSelectionEntry(ItemStack stack, long count, long lastAccess) {
    public static final StreamCodec<RegistryFriendlyByteBuf, ArchiveSelectionEntry> STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_STREAM_CODEC, ArchiveSelectionEntry::stack,
            ByteBufCodecs.VAR_LONG, ArchiveSelectionEntry::count,
            ByteBufCodecs.VAR_LONG, ArchiveSelectionEntry::lastAccess,
            ArchiveSelectionEntry::new);

    public ArchiveSelectionEntry {
        stack = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        count = Math.max(0, count);
        lastAccess = Math.max(0, lastAccess);
    }
}
