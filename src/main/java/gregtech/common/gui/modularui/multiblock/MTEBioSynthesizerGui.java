package gregtech.common.gui.modularui.multiblock;

import static gregtech.api.metatileentity.BaseTileEntity.TOOLTIP_DELAY;
import static gregtech.api.modularui2.GTGuiTextures.AO_PROGRESS_COUNT;
import static gregtech.api.modularui2.GTGuiTextures.AO_PROGRESS_NUTRIENTS;

import java.util.Collections;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;

import net.minecraft.util.StatCollector;

import com.cleanroommc.modularui.api.IPanelHandler;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.drawable.DynamicDrawable;
import com.cleanroommc.modularui.drawable.ItemDrawable;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.IntValue;
import com.cleanroommc.modularui.value.sync.DoubleSyncValue;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.CycleButtonWidget;
import com.cleanroommc.modularui.widgets.ProgressWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.modularui2.GTGuis;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.gui.modularui.widget.MultiLineChartWidget;
import gregtech.common.tileentities.machines.multi.artificialorganisms.MTEBioSynthesizer;

public class MTEBioSynthesizerGui extends MTEMultiBlockBaseGui<MTEBioSynthesizer> {

    private static final int STEM_CELL_COLOR = 0xFF55FF55;
    private static final int DIFFERENTIATED_CELL_COLOR = 0xFF55FFFF;
    private static final int CHART_BACKGROUND_COLOR = 0xFF12171C;

    private int calcStemCells;
    private int calcNutrientAmount;
    private int calcAgents;
    private int calcNutrientType;
    private boolean calcInitialized;
    private int calcLastStem = -1;
    private int calcLastNutrient = -1;
    private int calcLastAgents = -1;
    private int calcLastType = -1;
    private List<Double> calcStemSeries = Collections.emptyList();
    private List<Double> calcDiffSeries = Collections.emptyList();
    private int calcCapacity;
    private int calcSeconds;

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
        syncManager.syncValue("bioDifferentiatedCells", new IntSyncValue(multiblock::getStoredDifferentiatedCells));
        syncManager.syncValue("bioCellCapacity", new IntSyncValue(multiblock::getTotalCellCapacity));
        syncManager.syncValue("bioDifferentiatedCellType", new IntSyncValue(multiblock::getDifferentiatedCellTypeId));
    }

    @Override
    public ModularPanel build(PosGuiData guiData, PanelSyncManager syncManager, UISettings uiSettings) {
        registerSyncValues(syncManager);
        ModularPanel panel = GTGuis.mteTemplatePanelBuilder(multiblock, guiData, syncManager, uiSettings)
            .setWidth(198)
            .doesAddGregTechLogo(false)
            .doesBindPlayerInventory(false)
            .build();

        IntSyncValue nutrientAmount = syncManager.findSyncHandler("bioNutrientAmount", IntSyncValue.class);
        IntSyncValue nutrientCapacity = syncManager.findSyncHandler("bioNutrientCapacity", IntSyncValue.class);
        IntSyncValue nutrientType = syncManager.findSyncHandler("bioNutrientType", IntSyncValue.class);
        IntSyncValue stemCells = syncManager.findSyncHandler("bioStemCells", IntSyncValue.class);
        IntSyncValue differentiatedCells = syncManager.findSyncHandler("bioDifferentiatedCells", IntSyncValue.class);
        IntSyncValue cellCapacity = syncManager.findSyncHandler("bioCellCapacity", IntSyncValue.class);
        IntSyncValue differentiatedCellType = syncManager
            .findSyncHandler("bioDifferentiatedCellType", IntSyncValue.class);

        panel.child(
            createTerminalTextWidget(syncManager, panel).size(130, 56)
                .pos(5, 14))
            .child(
                new ProgressWidget()
                    .value(
                        new DoubleSyncValue(
                            () -> (double) nutrientAmount.getIntValue() / Math.max(1, nutrientCapacity.getIntValue())))
                    .texture(AO_PROGRESS_NUTRIENTS, 16)
                    .direction(ProgressWidget.Direction.UP)
                    .size(16, 64)
                    .pos(144, 14)
                    .tooltipDynamic(
                        tt -> tt.addLine(
                            StatCollector.translateToLocalFormatted(
                                "GT5U.artificialorganisms.progress.bio_nutrient",
                                getNutrientName(nutrientType.getIntValue()),
                                nutrientAmount.getIntValue(),
                                nutrientCapacity.getIntValue()))))
            .child(
                new DynamicDrawable(
                    () -> new ItemDrawable(
                        nutrientType.getIntValue() == 3 ? ItemList.Xenoxene_Stemcell.get(1)
                            : ItemList.Circuit_Chip_Stemcell.get(1))).asWidget()
                                .size(16, 16)
                                .pos(161, 14))
            .child(
                new ProgressWidget()
                    .value(
                        new DoubleSyncValue(
                            () -> (double) stemCells.getIntValue() / Math.max(1, cellCapacity.getIntValue())))
                    .texture(AO_PROGRESS_COUNT, 16)
                    .direction(ProgressWidget.Direction.UP)
                    .size(16, 48)
                    .pos(161, 30)
                    .tooltipDynamic(
                        tt -> tt.addLine(
                            StatCollector.translateToLocalFormatted(
                                "GT5U.artificialorganisms.progress.bio_stemcells",
                                stemCells.getIntValue(),
                                cellCapacity.getIntValue()))))
            .child(
                new DynamicDrawable(
                    () -> new ItemDrawable(MTEBioSynthesizer.getCellIcon(differentiatedCellType.getIntValue())))
                        .asWidget()
                        .size(16, 16)
                        .pos(178, 14))
            .child(
                new ProgressWidget()
                    .value(
                        new DoubleSyncValue(
                            () -> (double) differentiatedCells.getIntValue() / Math.max(1, cellCapacity.getIntValue())))
                    .texture(AO_PROGRESS_COUNT, 16)
                    .direction(ProgressWidget.Direction.UP)
                    .size(16, 48)
                    .pos(178, 30)
                    .tooltipDynamic(
                        tt -> tt.addLine(
                            StatCollector.translateToLocalFormatted(
                                "GT5U.artificialorganisms.progress.bio_differentiated_cells",
                                differentiatedCells.getIntValue(),
                                cellCapacity.getIntValue()))));

        IWidget inventoryRow = createInventoryRow(panel, syncManager);
        ((Widget) inventoryRow).bottom(0);
        panel.child(inventoryRow);
        return panel;
    }

    @Override
    protected Flow createButtonColumn(ModularPanel panel, PanelSyncManager syncManager) {
        return super.createButtonColumn(panel, syncManager).child(createCalculatorButton(syncManager, panel));
    }

    private IWidget createCalculatorButton(PanelSyncManager syncManager, ModularPanel parent) {
        IPanelHandler calculatorPanel = syncManager.syncedPanel(
            "bioCalculator",
            true,
            (panelSyncManager, syncHandler) -> openCalculatorPanel(syncManager, parent));
        return new ButtonWidget<>().size(18, 18)
            .overlay(GTGuiTextures.FOUNDRY_CALCULATOR)
            .onMousePressed(d -> {
                if (!calculatorPanel.isPanelOpen()) {
                    calculatorPanel.openPanel();
                } else {
                    calculatorPanel.closePanel();
                }
                return true;
            })
            .tooltip(t -> t.addLine(IKey.lang("GT5U.gui.button.calculator")))
            .tooltipShowUpTimer(TOOLTIP_DELAY);
    }

    private ModularPanel openCalculatorPanel(PanelSyncManager syncManager, ModularPanel parent) {
        IntSyncValue nutrientCapacity = syncManager.findSyncHandler("bioNutrientCapacity", IntSyncValue.class);
        initCalculatorValues(nutrientCapacity);

        TextFieldWidget stemField = createCalculatorField(
            () -> calcStemCells,
            value -> calcStemCells = value,
            () -> (long) Integer.MAX_VALUE);
        TextFieldWidget nutrientField = createCalculatorField(
            () -> calcNutrientAmount,
            value -> calcNutrientAmount = value,
            () -> Math.max(1, nutrientCapacity.getIntValue()));
        TextFieldWidget agentsField = createCalculatorField(
            () -> calcAgents,
            value -> calcAgents = value,
            () -> (long) Integer.MAX_VALUE);

        MultiLineChartWidget chart = new MultiLineChartWidget(() -> {
            ensureCalcSeries();
            return calcStemSeries;
        }, STEM_CELL_COLOR, () -> {
            ensureCalcSeries();
            return calcDiffSeries;
        }, DIFFERENTIATED_CELL_COLOR, () -> {
            ensureCalcSeries();
            return calcCapacity;
        }, () -> {
            ensureCalcSeries();
            return calcSeconds;
        });
        chart.tooltipDynamic(t -> {
            if (!chart.isHoveringPoint()) return;
            t.addLine(IKey.lang("GT5U.artificialorganisms.bio_calculator.hover.time", chart.getHoverTime()));
            t.addLine(IKey.lang("GT5U.artificialorganisms.bio_calculator.hover.stem", chart.getHoverFirst()));
            t.addLine(
                IKey.lang("GT5U.artificialorganisms.bio_calculator.hover.differentiated", chart.getHoverSecond()));
        })
            .tooltipAutoUpdate(true)
            .background(new Rectangle().color(CHART_BACKGROUND_COLOR))
            .fullWidth()
            .expanded();

        return GTGuis.createPopUpPanel("bioCalculator", false, true)
            .size(getBasePanelWidth(), getBasePanelHeight())
            .relative(parent)
            .topRel(0)
            .leftRel(1, 0, 0)
            .padding(4)
            .child(
                Flow.column()
                    .full()
                    .childPadding(2)
                    .child(
                        IKey.lang("GT5U.artificialorganisms.bio_calculator.title")
                            .asWidget())
                    .child(createCalculatorInputRow("GT5U.artificialorganisms.bio_calculator.stem_cells", stemField))
                    .child(createCalculatorInputRow("GT5U.artificialorganisms.bio_calculator.nutrient", nutrientField))
                    .child(createCalculatorInputRow("GT5U.artificialorganisms.bio_calculator.agents", agentsField))
                    .child(createCalculatorNutrientTypeRow())
                    .child(createCalculatorLegendRow())
                    .child(chart));
    }

    private TextFieldWidget createCalculatorField(IntSupplier getter, IntConsumer setter, LongSupplier max) {
        return new TextFieldWidget().formatAsInteger(true)
            .numbersInt(() -> 0L, max)
            .value(new IntValue.Dynamic(getter, setter))
            .size(60, 14);
    }

    private IWidget createCalculatorInputRow(String labelKey, IWidget field) {
        return Flow.row()
            .fullWidth()
            .coverChildrenHeight()
            .child(
                IKey.lang(labelKey)
                    .asWidget()
                    .width(110))
            .child(field);
    }

    private IWidget createCalculatorNutrientTypeRow() {
        return Flow.column()
            .fullWidth()
            .coverChildrenHeight()
            .child(
                Flow.row()
                    .fullWidth()
                    .coverChildrenHeight()
                    .child(
                        IKey.lang("GT5U.artificialorganisms.bio_calculator.nutrient_type")
                            .asWidget()
                            .width(110))
                    .child(
                        new CycleButtonWidget().size(18, 14)
                            .length(3)
                            .value(new IntValue.Dynamic(() -> calcNutrientType, value -> calcNutrientType = value))
                            .overlay(GTGuiTextures.OVERLAY_BUTTON_CYCLIC)))
            .child(
                IKey.dynamic(() -> getNutrientName(calcNutrientType + 1))
                    .asWidget()
                    .scale(0.8f));
    }

    private IWidget createCalculatorLegendRow() {
        return Flow.row()
            .fullWidth()
            .coverChildrenHeight()
            .child(
                new Rectangle().color(STEM_CELL_COLOR)
                    .asWidget()
                    .size(8))
            .child(
                IKey.lang("GT5U.artificialorganisms.bio_calculator.legend.stem_cells")
                    .asWidget()
                    .marginLeft(2)
                    .marginRight(10))
            .child(
                new Rectangle().color(DIFFERENTIATED_CELL_COLOR)
                    .asWidget()
                    .size(8))
            .child(
                IKey.lang("GT5U.artificialorganisms.bio_calculator.legend.differentiated")
                    .asWidget()
                    .marginLeft(2));
    }

    private void initCalculatorValues(IntSyncValue nutrientCapacity) {
        if (calcInitialized) return;
        calcInitialized = true;
        calcStemCells = 1;
        calcNutrientAmount = Math.max(1, nutrientCapacity.getIntValue());
        calcAgents = 0;
        calcNutrientType = 0;
    }

    private void ensureCalcSeries() {
        if (calcStemCells == calcLastStem && calcNutrientAmount == calcLastNutrient
            && calcAgents == calcLastAgents
            && calcNutrientType == calcLastType) return;
        calcLastStem = calcStemCells;
        calcLastNutrient = calcNutrientAmount;
        calcLastAgents = calcAgents;
        calcLastType = calcNutrientType;
        MTEBioSynthesizer.GrowthSimulation simulation = MTEBioSynthesizer
            .simulateCellGrowth(calcStemCells, calcNutrientAmount, calcAgents, calcNutrientType);
        calcStemSeries = simulation.stemCells();
        calcDiffSeries = simulation.differentiatedCells();
        calcCapacity = simulation.capacity();
        calcSeconds = simulation.seconds();
    }

    private static String getNutrientName(int type) {
        if (type == 1) return Materials.GrowthMediumSterilized.getFluid(1)
            .getLocalizedName();
        if (type == 2) return Materials.PsycofluxSubstrate.getFluid(1)
            .getLocalizedName();
        if (type == 3) return Materials.XenoxeneMedium.getFluid(1)
            .getLocalizedName();
        return StatCollector.translateToLocal("GT5U.artificialorganisms.progress.bio_nutrient_none");
    }
}
