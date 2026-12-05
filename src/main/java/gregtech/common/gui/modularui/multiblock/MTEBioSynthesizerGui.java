package gregtech.common.gui.modularui.multiblock;

import static gregtech.api.modularui2.GTGuiTextures.AO_PROGRESS_COUNT;
import static gregtech.api.modularui2.GTGuiTextures.AO_PROGRESS_NUTRIENTS;

import net.minecraft.util.StatCollector;

import com.cleanroommc.modularui.drawable.DynamicDrawable;
import com.cleanroommc.modularui.drawable.ItemDrawable;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.DoubleSyncValue;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.ProgressWidget;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.modularui2.GTGuis;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.tileentities.machines.multi.artificialorganisms.MTEBioSynthesizer;

public class MTEBioSynthesizerGui extends MTEMultiBlockBaseGui<MTEBioSynthesizer> {

    public MTEBioSynthesizerGui(MTEBioSynthesizer base) {
        super(base);
    }

    @Override
    protected void registerSyncValues(PanelSyncManager syncManager) {
        super.registerSyncValues(syncManager);
        syncManager.syncValue("bioNutrientAmount", new IntSyncValue(multiblock::getStoredNutrientAmount));
        syncManager.syncValue("bioNutrientCapacity", new IntSyncValue(multiblock::getNutrientCapacity));
        syncManager.syncValue("bioNutrientType", new IntSyncValue(multiblock::getStoredNutrientType));
        syncManager.syncValue("bioStemCells", new IntSyncValue(multiblock::getStoredStemCells));
        syncManager.syncValue("bioStemCellCapacity", new IntSyncValue(multiblock::getStemCellCapacity));
        syncManager.syncValue("bioDifferentiatedCells", new IntSyncValue(multiblock::getStoredDifferentiatedCells));
        syncManager
            .syncValue("bioDifferentiatedCellCapacity", new IntSyncValue(multiblock::getDifferentiatedCellCapacity));
        syncManager.syncValue("bioDifferentiatedCellType", new IntSyncValue(multiblock::getDifferentiatedCellTypeId));
    }

    @Override
    public ModularPanel build(PosGuiData guiData, PanelSyncManager syncManager, UISettings uiSettings) {
        registerSyncValues(syncManager);
        ModularPanel panel = GTGuis.mteTemplatePanelBuilder(multiblock, guiData, syncManager, uiSettings)
            .build();

        IntSyncValue nutrientAmount = syncManager.findSyncHandler("bioNutrientAmount", IntSyncValue.class);
        IntSyncValue nutrientCapacity = syncManager.findSyncHandler("bioNutrientCapacity", IntSyncValue.class);
        IntSyncValue nutrientType = syncManager.findSyncHandler("bioNutrientType", IntSyncValue.class);
        IntSyncValue stemCells = syncManager.findSyncHandler("bioStemCells", IntSyncValue.class);
        IntSyncValue stemCellCapacity = syncManager.findSyncHandler("bioStemCellCapacity", IntSyncValue.class);
        IntSyncValue differentiatedCells = syncManager.findSyncHandler("bioDifferentiatedCells", IntSyncValue.class);
        IntSyncValue differentiatedCellCapacity = syncManager
            .findSyncHandler("bioDifferentiatedCellCapacity", IntSyncValue.class);
        IntSyncValue differentiatedCellType = syncManager
            .findSyncHandler("bioDifferentiatedCellType", IntSyncValue.class);

        panel.child(
            createTerminalTextWidget(syncManager, panel).size(90, 60)
                .pos(5, 14))
            .child(createPowerSwitchButton().pos(155, 14))
            .child(
                new ProgressWidget()
                    .value(
                        new DoubleSyncValue(
                            () -> (double) nutrientAmount.getIntValue() / Math.max(1, nutrientCapacity.getIntValue())))
                    .texture(AO_PROGRESS_NUTRIENTS, 16)
                    .direction(ProgressWidget.Direction.UP)
                    .size(16, 64)
                    .pos(100, 14)
                    .tooltipDynamic(
                        tt -> tt.addLine(
                            StatCollector.translateToLocalFormatted(
                                "GT5U.artificialorganisms.progress.bio_nutrient",
                                getNutrientName(nutrientType.getIntValue()),
                                nutrientAmount.getIntValue(),
                                nutrientCapacity.getIntValue()))))
            .child(
                new ItemDrawable(ItemList.Circuit_Chip_Stemcell.get(1)).asWidget()
                    .size(16, 16)
                    .pos(117, 14))
            .child(
                new ProgressWidget()
                    .value(
                        new DoubleSyncValue(
                            () -> (double) stemCells.getIntValue() / Math.max(1, stemCellCapacity.getIntValue())))
                    .texture(AO_PROGRESS_COUNT, 16)
                    .direction(ProgressWidget.Direction.UP)
                    .size(16, 48)
                    .pos(117, 30)
                    .tooltipDynamic(
                        tt -> tt.addLine(
                            StatCollector.translateToLocalFormatted(
                                "GT5U.artificialorganisms.progress.bio_stemcells",
                                stemCells.getIntValue(),
                                stemCellCapacity.getIntValue()))))
            .child(
                new DynamicDrawable(
                    () -> new ItemDrawable(MTEBioSynthesizer.getCellIcon(differentiatedCellType.getIntValue())))
                        .asWidget()
                        .size(16, 16)
                        .pos(134, 14))
            .child(
                new ProgressWidget()
                    .value(
                        new DoubleSyncValue(
                            () -> (double) differentiatedCells.getIntValue()
                                / Math.max(1, differentiatedCellCapacity.getIntValue())))
                    .texture(AO_PROGRESS_COUNT, 16)
                    .direction(ProgressWidget.Direction.UP)
                    .size(16, 48)
                    .pos(134, 30)
                    .tooltipDynamic(
                        tt -> tt.addLine(
                            StatCollector.translateToLocalFormatted(
                                "GT5U.artificialorganisms.progress.bio_differentiated_cells",
                                differentiatedCells.getIntValue(),
                                differentiatedCellCapacity.getIntValue()))));

        return panel;
    }

    private static String getNutrientName(int type) {
        if (type == 1) return Materials.GrowthMediumSterilized.getFluid(1)
            .getLocalizedName();
        if (type == 2) return Materials.NeuralFluid.getFluid(1)
            .getLocalizedName();
        return StatCollector.translateToLocal("GT5U.artificialorganisms.progress.bio_nutrient_none");
    }
}
