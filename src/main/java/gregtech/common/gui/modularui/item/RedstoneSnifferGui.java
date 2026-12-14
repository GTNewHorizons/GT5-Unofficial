package gregtech.common.gui.modularui.item;

import static gregtech.api.enums.Mods.GregTech;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.StatCollector;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.drawable.UITexture;
import com.cleanroommc.modularui.factory.GuiData;
import com.cleanroommc.modularui.network.NetworkUtils;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.utils.Color;
import com.cleanroommc.modularui.value.StringValue;
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.GenericListSyncHandler;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.CategoryList;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.PageButton;
import com.cleanroommc.modularui.widgets.PagedWidget;
import com.cleanroommc.modularui.widgets.TextWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import com.gtnewhorizon.gtnhlib.item.ItemStackNBT;

import appeng.api.util.DimensionalCoord;
import appeng.client.render.highlighter.BlockPosHighlighter;
import cpw.mods.fml.relauncher.Side;
import gregtech.api.GregTechAPI;
import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.modularui2.GTWidgetThemes;
import gregtech.api.util.GTUtility;
import gregtech.common.covers.CoverPosition;
import gregtech.common.gui.modularui.synchandler.SnifferEntryListSyncHandler;
import gregtech.common.items.ItemRedstoneSniffer;
import gregtech.common.misc.spaceprojects.SpaceProjectManager;
import io.netty.buffer.Unpooled;

public class RedstoneSnifferGui {

    private final GuiData guiData;
    private final PanelSyncManager guiSyncManager;
    private String freqFilter = "";
    private String ownerFilter = "";

    public RedstoneSnifferGui(GuiData guiData, PanelSyncManager guiSyncManager) {
        this.guiData = guiData;
        this.guiSyncManager = guiSyncManager;
    }

    public ModularPanel build() {
        int scale;
        if (NetworkUtils.isClient()) {
            GameSettings settings = Minecraft.getMinecraft().gameSettings;
            scale = settings.guiScale > 0 ? settings.guiScale : 4;
        } else {
            scale = 1;
        }
        int textColor = Color.rgb(255, 255, 255);

        AtomicInteger lastPage = new AtomicInteger(ItemStackNBT.getInteger(guiData.getMainHandItem(), "last_page"));
        IntSyncValue pageSyncer = new IntSyncValue(lastPage::get, (page) -> {
            lastPage.set(page);
            ItemStackNBT.setInteger(guiData.getMainHandItem(), "last_page", page);
        }).allowC2S();
        guiSyncManager.syncValue("last_page", pageSyncer);

        PagedWidget.Controller controller = new PagedWidget.Controller() {

            @Override
            public void setPage(int page) {
                super.setPage(page);
                pageSyncer.setValue(page);
            }
        };
        ListWidget<IWidget, CategoryList.Root> regularListWidget = new ListWidget<>();
        regularListWidget.full();
        ListWidget<IWidget, CategoryList.Root> advancedListWidget = new ListWidget<>();
        advancedListWidget.full();

        BooleanSyncValue playerIsOpSyncer = new BooleanSyncValue(() -> false, () -> {
            EntityPlayerMP player = (EntityPlayerMP) guiData.getPlayer();
            return player.mcServer.getConfigurationManager()
                .func_152596_g(player.getGameProfile());
        });
        guiSyncManager.syncValue("player_is_op", playerIsOpSyncer);
        ModularPanel panel = ModularPanel.defaultPanel("redstone_sniffer");
        panel.resizer()
            .sizeRel(0.5f, 0.75f)
            .center();

        @SuppressWarnings({ "rawtypes" })
        PagedWidget<?> data = new PagedWidget() {

            @Override
            public void afterInit() {
                setPage(lastPage.get());
            }
        };
        data.sizeRel(1, 0.7f);
        data.controller(controller);
        // Process regular wireless redstone frequencies
        GenericListSyncHandler<ItemRedstoneSniffer.SnifferEntry> regularMapSyncer = new SnifferEntryListSyncHandler(
            () -> {
                List<ItemRedstoneSniffer.SnifferEntry> result = new ArrayList<>();
                GregTechAPI.sWirelessRedstone.forEach((frequency, ignored) -> {
                    boolean isPrivate = frequency > 65535;
                    int displayFreq = isPrivate ? frequency - 65536 : frequency;
                    result.add(new ItemRedstoneSniffer.SnifferEntry(String.valueOf(displayFreq), isPrivate));
                });
                return result;
            });
        regularMapSyncer.setChangeListener(() -> {
            if (!regularListWidget.getChildren()
                .isEmpty()) return;
            int bgStripe = 0;
            int stripe1 = Color.rgb(79, 82, 119);
            int stripe2 = Color.rgb(67, 58, 96);
            List<ItemRedstoneSniffer.SnifferEntry> entries = new ArrayList<>(regularMapSyncer.getValue());
            entries.sort(Comparator.comparingInt(a -> (a.isPrivate ? 1 : 0)));
            List<IWidget> regularList = new ArrayList<>();
            for (ItemRedstoneSniffer.SnifferEntry entry : entries) {
                bgStripe++;
                regularList.add(
                    Flow.row()
                        .setEnabledIf(w -> (freqFilter.isEmpty() || entry.freq.equals(freqFilter)))
                        .sizeRel(1f, 0.1f * scale)
                        .expanded()
                        .background(bgStripe % 2 == 0 ? new Rectangle().color(stripe1) : new Rectangle().color(stripe2))
                        .child(
                            new TextWidget<>(entry.freq).widthRel(0.5f)
                                .color(textColor)
                                .textAlign(Alignment.Center))
                        .child(
                            new TextWidget<>(
                                entry.isPrivate ? StatCollector.translateToLocal("gui.yes")
                                    : StatCollector.translateToLocal("gui.no")).widthRel(0.5f)
                                        .color(textColor)
                                        .alignment(Alignment.Center)));
            }
            regularList.forEach(regularListWidget::child);
        });
        guiSyncManager.syncValue("regular_map", regularMapSyncer);

        data.addPage(
            Flow.column()
                .child(
                    Flow.row()
                        .heightRel(0.1f)
                        .child(
                            new TextWidget<>(IKey.lang("gt.item.redstone_sniffer.frequency")).widthRel(0.5f)
                                .color(textColor)
                                .textAlign(Alignment.Center))
                        .child(
                            new TextWidget<>(IKey.lang("gt.item.redstone_sniffer.private")).widthRel(0.5f)
                                .color(textColor)
                                .textAlign(Alignment.Center)))
                .child(regularListWidget.sizeRel(1, 0.9f)));

        // Process advanced wireless redstone frequencies
        GenericListSyncHandler<ItemRedstoneSniffer.SnifferEntry> advancedMapSyncer = new SnifferEntryListSyncHandler(
            () -> {
                List<ItemRedstoneSniffer.SnifferEntry> result = new ArrayList<>();
                if (NetworkUtils.isClient()) {
                    return result;
                }
                GregTechAPI.sAdvancedWirelessRedstone.forEach((uuid, coverMap) -> {
                    if (playerIsOpSyncer.getValue() || canSeeCovers(guiData, uuid)) {
                        String owner = uuid.equals("null") ? "Public"
                            : SpaceProjectManager.getPlayerNameFromUUID(UUID.fromString(uuid));
                        coverMap.forEach((frequency, covers) -> {
                            covers.forEach(
                                (coverPosition, ignored) -> {
                                    result.add(new ItemRedstoneSniffer.SnifferEntry(owner, frequency, coverPosition));
                                });
                        });
                    }
                });
                return result;
            });
        advancedMapSyncer.setChangeListener(() -> {
            if (!advancedListWidget.getChildren()
                .isEmpty()) return;
            List<ItemRedstoneSniffer.SnifferEntry> entries = new ArrayList<>(advancedMapSyncer.getValue());
            entries.sort((a, b) -> {
                if (a.owner.equals("Public")) return -1;
                if (b.owner.equals("Public")) return 1;
                return a.owner.compareTo(b.owner);
            });
            List<IWidget> advancedList = processAdvancedFrequencies(
                entries,
                advancedListWidget,
                guiSyncManager,
                scale,
                textColor);

            advancedList.forEach(advancedListWidget::child);
        });
        guiSyncManager.syncValue("adv_map", advancedMapSyncer);

        guiSyncManager.registerSyncedAction("teleport", Side.SERVER, buf -> {
            if (!playerIsOpSyncer.getBoolValue()) return;

            int index = buf.readInt();
            List<ItemRedstoneSniffer.SnifferEntry> covers = advancedMapSyncer.getValue();

            if (index > 0 && index < covers.size()) {
                CoverPosition cover = covers.get(index).coverPosition;
                teleportPlayerToCover(guiSyncManager.getPlayer(), cover);
            }
        });

        data.addPage(
            Flow.column()
                .child(
                    Flow.row()
                        .heightRel(0.1f)
                        .child(
                            new TextWidget<>(IKey.lang("gt.item.redstone_sniffer.owner")).widthRel(0.15f)
                                .color(textColor)
                                .textAlign(Alignment.Center))
                        .child(
                            new TextWidget<>(IKey.lang("gt.item.redstone_sniffer.frequency")).widthRel(0.35f)
                                .color(textColor)
                                .textAlign(Alignment.Center))
                        .child(
                            new TextWidget<>(IKey.lang("gt.item.redstone_sniffer.dimension")).widthRel(0.25f)
                                .color(textColor)
                                .textAlign(Alignment.Center))
                        .child(
                            new TextWidget<>(IKey.lang("gt.item.redstone_sniffer.action")).widthRel(0.25f)
                                .color(textColor)
                                .textAlign(Alignment.Center)))
                .child(advancedListWidget.sizeRel(1, 0.9f)));
        panel.child(
            Flow.column()
                .margin(10)
                .child(
                    Flow.row()
                        .heightRel(0.1f)
                        .marginBottom(10)
                        .child(
                            new PageButton(0, controller).widthRel(0.5f)
                                .overlay(IKey.lang("gt.item.redstone_sniffer.regular_wireless")))
                        .child(
                            new PageButton(1, controller).widthRel(0.5f)
                                .overlay(IKey.lang("gt.item.redstone_sniffer.advanced_wireless"))))
                .child(
                    Flow.row()
                        .heightRel(0.1f)
                        .marginBottom(10)
                        .child(
                            // labels are as wide as their text (a fixed share wrapped "Frequency:" at small sizes),
                            // the fields share the rest
                            new TextWidget<>(IKey.lang("gt.item.redstone_sniffer.frequency_filter")).color(textColor)
                                .marginLeft(4)
                                .marginRight(4))
                        .child(
                            new TextFieldWidget().expanded()
                                .heightRelOffset(0.5f, 4)
                                .setTextColor(textColor)
                                .value(new StringValue.Dynamic(() -> freqFilter, filter -> freqFilter = filter)))
                        .child(
                            new TextWidget<>(IKey.lang("gt.item.redstone_sniffer.owner_filter")).color(textColor)
                                .marginLeft(8)
                                .marginRight(4))
                        .child(
                            new TextFieldWidget().expanded()
                                .heightRelOffset(0.5f, 4)
                                .setTextColor(textColor)
                                .value(new StringValue.Dynamic(() -> ownerFilter, filter -> ownerFilter = filter))))
                .child(data));

        return panel.widgetTheme(GTWidgetThemes.BACKGROUND_REDSTONE_SNIFFER);
    }

    public boolean canSeeCovers(GuiData guiData, String uuid) {
        UUID leader = SpaceProjectManager.getLeader(
            guiData.getPlayer()
                .getUniqueID());
        return uuid.equals("null") || SpaceProjectManager.getLeader(UUID.fromString(uuid))
            .equals(leader);
    }

    public List<IWidget> processAdvancedFrequencies(List<ItemRedstoneSniffer.SnifferEntry> entryList,
        ListWidget<IWidget, CategoryList.Root> listWidget, PanelSyncManager guiSyncManager, int scale, int textColor) {
        List<IWidget> result = new ArrayList<>();
        BooleanSyncValue playerIsOpSyncer = (BooleanSyncValue) guiSyncManager
            .getSyncHandlerFromMapKey("player_is_op:0");
        int index = 0;
        int stripe1 = Color.rgb(79, 82, 119);
        int stripe2 = Color.rgb(67, 58, 96);
        for (ItemRedstoneSniffer.SnifferEntry entry : entryList) {
            index++;
            CoverPosition cover = entry.coverPosition;
            if (cover == null) continue;
            int finalIndex = index;
            result.add(
                Flow.row()
                    .setEnabledIf(
                        _ -> ((ownerFilter.isEmpty() || entry.owner.contains(ownerFilter))
                            && entry.freq.contains((freqFilter))))
                    .sizeRel(1f, 0.1f * scale)
                    .background((index % 2 == 0) ? new Rectangle().color(stripe1) : new Rectangle().color(stripe2))
                    .expanded()
                    .child(
                        new TextWidget<>(entry.owner).widthRel(0.15f)
                            .color(textColor)
                            .textAlign(Alignment.Center))
                    .child(
                        new TextWidget<>(entry.freq).widthRel(0.35f)
                            .color(textColor)
                            .textAlign(Alignment.Center))
                    .child(
                        new TextWidget<>(cover.getDimName()).widthRel(0.25f)
                            .color(textColor)
                            .textAlign(Alignment.Center))
                    .child(
                        Flow.row()
                            .widthRel(0.25f)
                            .childPadding(17)
                            .mainAxisAlignment(Alignment.MainAxis.CENTER)
                            .child(
                                new ButtonWidget<>().size(25)
                                    .overlay(
                                        GTGuiTextures.OVERLAY_BUTTON_REDSTONESNIFFERLOCATE.asIcon()
                                            .size(19))
                                    .tooltip(tooltip -> tooltip.addLine(IKey.lang("gt.item.redstone_sniffer.locate")))
                                    .onMousePressed(_ -> {
                                        if (cover.dim == guiSyncManager.getPlayer().dimension) {
                                            rotatePlayerToCover(guiSyncManager.getPlayer(), cover);
                                            String foundMsg = StatCollector.translateToLocalFormatted(
                                                "gt.item.redstone_sniffer.highlight_message",
                                                cover.x,
                                                cover.y,
                                                cover.z);
                                            BlockPosHighlighter.highlightBlocks(
                                                guiSyncManager.getPlayer(),
                                                List.of(new DimensionalCoord(cover.x, cover.y, cover.z, cover.dim)),
                                                foundMsg,
                                                null);
                                        } else {
                                            GTUtility.sendChatTrans(
                                                guiSyncManager.getPlayer(),
                                                "GT5U.chat.highlight.wrong_dimension");
                                        }
                                        listWidget.getPanel()
                                            .closeIfOpen();
                                        return true;
                                    }))
                            .child(
                                new ButtonWidget<>().size(25)
                                    .setEnabledIf(_ -> playerIsOpSyncer.getValue())
                                    .overlay(
                                        UITexture.fullImage(GregTech.ID, "gui/overlay_button/redstoneSnifferTeleport")
                                            .asIcon()
                                            .size(19))
                                    .tooltip(tooltip -> tooltip.addLine(IKey.lang("gt.item.redstone_sniffer.teleport")))
                                    .onMousePressed(_ -> {
                                        guiSyncManager.callSyncedAction(
                                            "teleport",
                                            new PacketBuffer(Unpooled.copyInt(finalIndex)));
                                        listWidget.getPanel()
                                            .closeIfOpen();
                                        return true;
                                    }))));
        }
        return result;
    }

    private static void teleportPlayerToCover(EntityPlayer player, CoverPosition cover) {
        player.mountEntity(null);
        if (player.dimension == cover.dim) {
            player.setPosition(cover.x + 0.5, cover.y + 1, cover.z + 0.5);
            rotatePlayerToCover(player, cover);
        } else {
            if (GTUtility.moveEntityToDimensionAtCoords(player, cover.dim, cover.x + 0.5, cover.y + 1, cover.z + 0.5)) {
                rotatePlayerToCover(player, cover);
            }
        }
    }

    private static void rotatePlayerToCover(EntityPlayer player, CoverPosition cover) {
        double deltaX = cover.x + 0.5 - player.posX;
        double deltaY = cover.y - player.posY - 1;
        double deltaZ = cover.z + 0.5 - player.posZ;

        double distanceXZ = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);

        float yaw = (float) Math.toDegrees(Math.atan2(-deltaX, deltaZ));
        float pitch = (float) Math.toDegrees(Math.atan2(-deltaY, distanceXZ));

        if (player instanceof EntityPlayerMP playerMP) {
            playerMP.playerNetServerHandler.setPlayerLocation(player.posX, player.posY, player.posZ, yaw, pitch);
        } else {
            player.setPositionAndRotation(player.posX, player.posY, player.posZ, yaw, pitch);
        }
    }
}
