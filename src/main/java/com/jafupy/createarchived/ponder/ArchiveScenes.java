package com.jafupy.createarchived.ponder;

import com.jafupy.createarchived.registry.ModBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ArchiveScenes {
    public static void controller(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("archive_controller", "Powering an Archive Controller");
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(0.8f);
        scene.showBasePlate();

        BlockPos controller = util.grid().at(2, 2, 2);
        BlockPos shaft = controller.below();
        BlockPos cog = shaft.east();

        scene.world().setBlock(controller, ModBlocks.NETWORK_CONTROLLER.get().defaultBlockState(), false);
        scene.world().setBlock(shaft, AllBlocks.SHAFT.getDefaultState()
                .setValue(com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock.AXIS, Direction.Axis.Y), false);
        scene.world().setBlock(cog, AllBlocks.COGWHEEL.getDefaultState()
                .setValue(com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock.AXIS, Direction.Axis.Y), false);

        Selection powerTrain = util.select().fromTo(2, 1, 2, 3, 1, 2);
        scene.world().showSection(powerTrain, Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(controller), Direction.DOWN);
        scene.idle(15);

        scene.overlay().showText(70)
                .text("The Archive Controller owns the archive network.")
                .colored(PonderPalette.BLUE)
                .pointAt(util.vector().centerOf(controller))
                .placeNearTarget();
        scene.idle(80);

        scene.overlay().showOutline(PonderPalette.GREEN, controller, util.select().position(shaft), 50);
        scene.overlay().showText(70)
                .text("Rotational force is accepted from the bottom shaft only.")
                .colored(PonderPalette.GREEN)
                .pointAt(util.vector().centerOf(shaft))
                .placeNearTarget();
        scene.idle(80);

        scene.overlay().showControls(util.vector().topOf(controller), Pointing.DOWN, 45)
                .rightClick()
                .withItem(new ItemStack(ModBlocks.NETWORK_UPLINK_ITEM.get()));
        scene.overlay().showText(70)
                .text("Tune archive parts from any bound archive block to join the same network.")
                .pointAt(util.vector().topOf(controller))
                .placeNearTarget();
        scene.idle(80);
    }

    public static void uplink(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("archive_uplink", "Inputting Items with Archive Uplinks");
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(0.8f);
        scene.showBasePlate();

        BlockPos controller = util.grid().at(1, 2, 2);
        BlockPos uplink = util.grid().at(3, 2, 2);
        BlockPos chute = uplink.above();
        BlockPos depot = chute.above();

        scene.world().setBlock(controller, ModBlocks.NETWORK_CONTROLLER.get().defaultBlockState(), false);
        scene.world().setBlock(uplink, ModBlocks.NETWORK_UPLINK.get().defaultBlockState(), false);
        scene.world().setBlock(chute, AllBlocks.CHUTE.getDefaultState(), false);
        scene.world().setBlock(depot, AllBlocks.DEPOT.getDefaultState(), false);

        scene.world().showSection(util.select().fromTo(1, 2, 2, 3, 2, 2), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showControls(util.vector().topOf(controller), Pointing.DOWN, 45)
                .rightClick()
                .withItem(new ItemStack(ModBlocks.NETWORK_UPLINK_ITEM.get()));
        scene.overlay().showText(70)
                .text("A tuned uplink accepts items for its archive network.")
                .colored(PonderPalette.BLUE)
                .pointAt(util.vector().centerOf(uplink))
                .placeNearTarget();
        scene.idle(80);

        scene.world().showSection(util.select().fromTo(3, 3, 2, 3, 4, 2), Direction.DOWN);
        scene.idle(10);
        scene.world().createItemEntity(util.vector().topOf(depot), util.vector().of(0, -0.05, 0),
                new ItemStack(Items.IRON_INGOT, 32));
        scene.overlay().showText(80)
                .text("Inventories can insert into the uplink, but they cannot pull items back out.")
                .colored(PonderPalette.GREEN)
                .pointAt(util.vector().centerOf(uplink))
                .placeNearTarget();
        scene.idle(90);

        scene.overlay().showControls(util.vector().topOf(uplink), Pointing.DOWN, 45)
                .rightClick()
                .withItem(new ItemStack(ModBlocks.ARCHIVE_READER_ITEM.get()));
        scene.overlay().showText(70)
                .text("Use accessors and readouts for visibility; extraction stays player-only.")
                .pointAt(util.vector().topOf(uplink))
                .placeNearTarget();
        scene.idle(80);
    }
}
