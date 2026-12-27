package gregtech.common.gui.modularui.multiblock;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatFluid;
import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static goodgenerator.main.GGConfigLoader.LiquidAirConsumptionPerSecond;

import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.LongSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.TextWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;

import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.modularui2.GTWidgetThemes;
import gregtech.common.gui.modularui.multiblock.base.TTMultiblockBaseGui;
import gregtech.common.tileentities.machines.multi.MTELargeNaquadahReactor;

public class MTELargeNaquadahReactorGui extends TTMultiblockBaseGui<MTELargeNaquadahReactor> {

    public MTELargeNaquadahReactorGui(MTELargeNaquadahReactor multiblock) {
        super(multiblock);
    }

    @Override
    protected Flow createRightPanelGapRow(ModularPanel parent, PanelSyncManager syncManager) {
        return Flow.row()
            .coverChildrenWidth()
            .fullHeight()
            .child(
                new ButtonWidget<>().widgetTheme(GTWidgetThemes.BUTTON_DISABLED)
                    .overlay(
                        GTGuiTextures.TT_OVERLAY_BUTTON_POWER_PANEL.asIcon()
                            .size(16))
                    .tooltipDynamic(
                        t -> t.addLine(IKey.lang("GT5U.gui.text.power_panel"))
                            .addLine(IKey.lang("gg.gui.naquadah.no_power_settings"))));
    }

    @Override
    protected Flow createButtonColumn(ModularPanel panel, PanelSyncManager syncManager) {
        return Flow.column()
            .width(18)
            .leftRel(1, -2, 1)
            .mainAxisAlignment(Alignment.MainAxis.END)
            .child(createPowerPassButton())
            .child(createStructureUpdateButton(syncManager))
            .child(createPowerSwitchButton())
            .childIf(multiblock.doesBindPlayerInventory(), this::createControllerSlot);
    }

    @Override
    protected ListWidget<IWidget, ?> createTerminalTextWidget(PanelSyncManager syncManager, ModularPanel parent) {
        LongSyncValue output = new LongSyncValue(multiblock::getCurrentOutput);
        IntSyncValue fuel = new IntSyncValue(() -> fluidId(multiblock.getActiveFuel()));
        IntSyncValue airRate = new IntSyncValue(
            () -> multiblock.getCurrentOutput() == 0 ? 0 : LiquidAirConsumptionPerSecond);
        IntSyncValue coolantRate = new IntSyncValue(() -> amount(multiblock.getActiveCoolant()));
        IntSyncValue exciterRate = new IntSyncValue(() -> amount(multiblock.getActiveExciter()));
        IntSyncValue coolant = new IntSyncValue(() -> fluidId(multiblock.getActiveCoolant()));
        IntSyncValue exciter = new IntSyncValue(() -> fluidId(multiblock.getActiveExciter()));
        IntSyncValue efficiency = new IntSyncValue(multiblock::getCoolantEfficiency);
        IntSyncValue multiplier = new IntSyncValue(multiblock::getActiveMultiplier);
        syncManager.syncValue("reactorOutput", output);
        syncManager.syncValue("reactorFuel", fuel);
        syncManager.syncValue("airRate", airRate);
        syncManager.syncValue("coolantRate", coolantRate);
        syncManager.syncValue("exciterRate", exciterRate);
        syncManager.syncValue("activeCoolant", coolant);
        syncManager.syncValue("activeExciter", exciter);
        syncManager.syncValue("coolantEfficiency", efficiency);
        syncManager.syncValue("activeMultiplier", multiplier);

        return super.createTerminalTextWidget(syncManager, parent)
            .child(
                line(
                    IKey.dynamic(
                        () -> StatCollector
                            .translateToLocalFormatted("gg.gui.naquadah.output", formatNumber(output.getLongValue())))))
            .child(line(IKey.dynamic(() -> {
                Fluid fluid = FluidRegistry.getFluid(fuel.getIntValue());
                String name = fluid == null
                    ? StatCollector.translateToLocal(
                        baseMetaTileEntity.isActive() ? "gg.gui.naquadah.unknown" : "gg.gui.naquadah.none")
                    : new FluidStack(fluid, 1).getLocalizedName();
                return StatCollector.translateToLocalFormatted("gg.gui.naquadah.fuel", name);
            })).tooltipDynamic(
                t -> t.addLine(
                    StatCollector.translateToLocalFormatted("gg.gui.naquadah.air", formatFluid(airRate.getIntValue()))))
                .tooltipAutoUpdate(true))
            .child(bonusLine("gg.gui.naquadah.coolant", output, coolant, efficiency, 100, coolantRate))
            .child(bonusLine("gg.gui.naquadah.exciter", output, exciter, multiplier, 1, exciterRate));
    }

    private static TextWidget<?> line(IKey text) {
        return text.asWidget()
            .widgetTheme(GTWidgetThemes.DISPLAY_TEXT_WHITE)
            .textAlign(Alignment.CenterLeft)
            .marginBottom(2)
            .fullWidth();
    }

    private static int amount(FluidStack fluid) {
        return fluid == null ? 0 : fluid.amount;
    }

    private static int fluidId(FluidStack fluid) {
        return fluid == null ? -1 : fluid.getFluidID();
    }

    private static IWidget bonusLine(String key, LongSyncValue output, IntSyncValue id, IntSyncValue effect,
        int baseEffect, IntSyncValue rate) {
        return line(IKey.dynamic(() -> formatBonus(key, output, id, effect, baseEffect)))
            .tooltipDynamic(
                t -> t.addLine(
                    StatCollector.translateToLocalFormatted(
                        "gg.gui.naquadah.rate",
                        formatFluid(output.getLongValue() == 0 ? 0 : rate.getIntValue()))))
            .tooltipAutoUpdate(true);
    }

    private static String formatBonus(String key, LongSyncValue output, IntSyncValue id, IntSyncValue effect,
        int baseEffect) {
        Fluid fluid = output.getLongValue() == 0 ? null : FluidRegistry.getFluid(id.getIntValue());
        return StatCollector.translateToLocalFormatted(
            key,
            fluid == null ? StatCollector.translateToLocal("gg.gui.naquadah.none")
                : new FluidStack(fluid, 1).getLocalizedName(),
            fluid == null ? baseEffect : effect.getIntValue());
    }
}
