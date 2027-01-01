package gregtech.common.gui.modularui.singleblock;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;

import net.minecraft.util.StatCollector;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.LongSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widgets.ToggleButton;
import com.cleanroommc.modularui.widgets.layout.Flow;

import gregtech.api.modularui2.GTGuiTextures;
import gregtech.common.gui.modularui.singleblock.base.MTETieredMachineBlockBaseGui;
import gregtech.common.tileentities.machines.basic.MTEWeatherShield;

public class MTEWeatherShieldGui extends MTETieredMachineBlockBaseGui<MTEWeatherShield> {

    public MTEWeatherShieldGui(MTEWeatherShield machine) {
        super(machine);
    }

    @Override
    protected boolean supportsMuffler() {
        return false;
    }

    @Override
    protected ParentWidget<?> createContentSection(ModularPanel panel, PanelSyncManager sync) {
        var energy = new LongSyncValue(baseMetaTileEntity::getStoredEU);
        var radius = new IntSyncValue(machine::getRadius);
        var usage = new LongSyncValue(machine::getUsage);
        sync.syncValue("energy", energy);
        sync.syncValue("radius", radius);
        sync.syncValue("usage", usage);
        return super.createContentSection(panel, sync).child(
            Flow.column()
                .coverChildren()
                .childPadding(4)
                .crossAxisAlignment(Alignment.CrossAxis.START)
                .child(
                    IKey.dynamic(() -> machine.status(radius.getIntValue()))
                        .asWidget())
                .child(
                    IKey.dynamic(
                        () -> StatCollector.translateToLocalFormatted(
                            "GT5U.weather_shield.energy",
                            formatNumber(energy.getLongValue()),
                            formatNumber(machine.maxEUStore())))
                        .asWidget())
                .child(
                    IKey.dynamic(
                        () -> StatCollector
                            .translateToLocalFormatted("GT5U.weather_shield.radius", radius.getIntValue()))
                        .asWidget())
                .child(
                    IKey.dynamic(
                        () -> StatCollector
                            .translateToLocalFormatted("GT5U.weather_shield.usage", usage.getLongValue()))
                        .asWidget()));
    }

    @Override
    protected Flow createBottomLeftCornerFlow(ModularPanel panel, PanelSyncManager sync) {
        var preview = new BooleanSyncValue(machine::isShowWorkArea, machine::setShowWorkArea).allowC2S();
        sync.syncValue("preview", preview);
        return super.createBottomLeftCornerFlow(panel, sync).child(
            new ToggleButton().value(preview)
                .size(18)
                .overlay(true, GTGuiTextures.OVERLAY_BUTTON_SHOW_WORK_AREA)
                .overlay(false, GTGuiTextures.OVERLAY_BUTTON_SHOW_WORK_AREA)
                .background(true, GTGuiTextures.BUTTON_STANDARD_PRESSED)
                .background(false, GTGuiTextures.BUTTON_STANDARD)
                .tooltip(true, t -> t.addLine(StatCollector.translateToLocal("GT5U.gui.button.work_area_preview_on")))
                .tooltip(
                    false,
                    t -> t.addLine(StatCollector.translateToLocal("GT5U.gui.button.work_area_preview_off"))));
    }
}
