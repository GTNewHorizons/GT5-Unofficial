package gregtech.common.gui.modularui.item;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.factory.GuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.InteractionSyncHandler;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.TextWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import com.gtnewhorizon.gtnhlib.item.ItemStackNBT;

import gregtech.api.enums.ItemList;
import gregtech.api.modularui2.GTWidgetThemes;
import gregtech.api.util.GTUtility;

public class ChaosLocatorGui {

    public static ModularPanel build(GuiData guiData, PanelSyncManager guiSyncManager) {
        ModularPanel panel = ModularPanel.defaultPanel("chaos_locator");
        IntSyncValue xSyncer = new IntSyncValue(
            () -> Math.clamp(ItemStackNBT.getInteger(guiData.getMainHandItem(), "xCoordinate"), -1000, 1000),
            x -> ItemStackNBT.setInteger(guiData.getMainHandItem(), "xCoordinate", Math.clamp(x, -1000, 1000)))
                .allowC2S();

        IntSyncValue zSyncer = new IntSyncValue(
            () -> Math.clamp(ItemStackNBT.getInteger(guiData.getMainHandItem(), "zCoordinate"), -1000, 1000),
            z -> ItemStackNBT.setInteger(guiData.getMainHandItem(), "zCoordinate", Math.clamp(z, -1000, 1000)))
                .allowC2S();

        InteractionSyncHandler teleportButtonAction = new InteractionSyncHandler().setOnMousePressed(_ -> {
            panel.closeIfOpen();

            if (guiData.getMainHandItem() == null || guiData.getMainHandItem()
                .getItem() != ItemList.ChaosLocator.getItem()) return;

            double x = xSyncer.getIntValue() * 10_000 + 0.5;
            double z = zSyncer.getIntValue() * 10_000 + 0.5;

            final var player = guiData.getPlayer();
            player.mountEntity(null);
            if (player.dimension != 1) {
                GTUtility.moveEntityToDimensionAtCoords(player, 1, x, 201, z);
            } else {
                player.setPositionAndUpdate(x, 201, z);
            }
        });

        panel.resizer()
            .size(100, 100);

        panel.child(
            new TextWidget<>(IKey.lang("gt.item.chaos_locator.coords")).sizeRel(1f, 0.2f)
                .posRel(0f, 0.1f)
                .textAlign(Alignment.Center)
                .color(0x9c1017));

        panel.child(
            Flow.row()
                .child(
                    Flow.column()
                        .widthRel(0.4f)
                        .coverChildrenHeight()
                        .posRel(0.05f, 0.45f)
                        .child(
                            new TextFieldWidget().widthRel(1f)
                                .height(18)
                                .setTextAlignment(Alignment.Center)
                                .setTextColor(0x9c1017)
                                .formatAsInteger(true)
                                .numbersInt(-1000, 1000)
                                .value(xSyncer)
                                .defaultNumber(0))
                        .child(
                            new TextWidget<>(IKey.lang("gt.item.chaos_locator.x")).widthRel(1f)
                                .height(9)
                                .textAlign(Alignment.Center)
                                .color(0x9c1017))
                        .childPadding(2))
                .child(
                    Flow.column()
                        .widthRel(0.4f)
                        .coverChildrenHeight()
                        .posRel(0.95f, 0.45f)
                        .child(
                            new TextFieldWidget().widthRel(1f)
                                .height(18)
                                .setTextAlignment(Alignment.Center)
                                .setTextColor(0x9c1017)
                                .formatAsInteger(true)
                                .numbersInt(-1000, 1000)
                                .value(zSyncer)
                                .defaultNumber(0))
                        .child(
                            new TextWidget<>(IKey.lang("gt.item.chaos_locator.z")).widthRel(1f)
                                .height(9)
                                .textAlign(Alignment.Center)
                                .color(0x9c1017))
                        .childPadding(2)));

        panel.child(
            new ButtonWidget<>().sizeRel(0.4f, 0.2f)
                .posRel(0.5f, 0.85f)
                .overlay(
                    IKey.lang("gt.item.chaos_locator.warp")
                        .color(0x9c1017))
                .syncHandler(teleportButtonAction)
                .widgetTheme(GTWidgetThemes.BUTTON_BLACK));

        return panel.widgetTheme(GTWidgetThemes.BACKGROUND_CHAOS_LOCATOR);
    }
}
