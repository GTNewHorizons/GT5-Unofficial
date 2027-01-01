package gregtech.client;

import java.util.ArrayList;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.gtnewhorizon.structurelib.alignment.constructable.IConstructable;
import com.gtnewhorizon.structurelib.preview.IStructurePreviewSource;

import gregtech.api.GregTechAPI;
import gregtech.api.interfaces.INEIPreviewModifier;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.threads.RunnableMachineUpdate;

/// The structure preview source of GregTech machines.
///
/// Around the build it runs the machine's [INEIPreviewModifier] and re-detects the hatches after each survival round,
/// since hatch elements place a hatch only where the counted hatches allow one. Machine-update flood fills are off on
/// the client thread while building.
public final class MTEPreviewSource implements IStructurePreviewSource {

    public static final MTEPreviewSource INSTANCE = new MTEPreviewSource();

    private boolean machineUpdatesWereEnabled;

    private MTEPreviewSource() {}

    @Override
    public boolean isController(World world, ItemStack controller) {
        int id = controller.getItemDamage();
        return id >= 0 && id < GregTechAPI.METATILEENTITIES.length
            && GregTechAPI.METATILEENTITIES[id] instanceof IConstructable;
    }

    @Override
    public void beforeBuild(TileEntity controller, ItemStack trigger) {
        machineUpdatesWereEnabled = RunnableMachineUpdate.isCurrentThreadEnabled();
        RunnableMachineUpdate.setCurrentThreadEnabled(false);
        if (metaTileEntity(controller) instanceof INEIPreviewModifier modifier) modifier.onPreviewConstruct(trigger);
    }

    @Override
    public void afterRound(TileEntity controller, ItemStack trigger) {
        detectHatches(controller, trigger);
    }

    @Override
    public void afterBuild(TileEntity controller, ItemStack trigger) {
        try {
            detectHatches(controller, trigger);
            if (metaTileEntity(controller) instanceof INEIPreviewModifier modifier) {
                modifier.onPreviewStructureComplete(trigger);
            }
        } finally {
            RunnableMachineUpdate.setCurrentThreadEnabled(machineUpdatesWereEnabled);
        }
    }

    @Override
    public boolean tickAfterBuild() {
        return false;
    }

    private static IMetaTileEntity metaTileEntity(TileEntity controller) {
        return controller instanceof IGregTechTileEntity gtTile ? gtTile.getMetaTileEntity() : null;
    }

    private static void detectHatches(TileEntity controller, ItemStack trigger) {
        if (metaTileEntity(controller) instanceof MTEMultiBlockBase multi) {
            multi.clearHatches();
            multi.checkMachine((IGregTechTileEntity) controller, trigger, new ArrayList<>());
        }
    }
}
