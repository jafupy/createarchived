package com.jafupy.createarchived.client;

import com.jafupy.createarchived.CreateArchived;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.resources.ResourceLocation;

public class ModPartialModels {
    public static final PartialModel ARCHIVE_CONTROLLER_SHAFT_STUB = block("archive_controller_shaft_stub");

    public static void init() {
        // Loads static partials before NeoForge's additional model registration.
    }

    private static PartialModel block(String path) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreateArchived.MODID, "block/" + path));
    }
}
