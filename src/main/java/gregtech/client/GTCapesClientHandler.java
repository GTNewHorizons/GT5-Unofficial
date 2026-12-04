package gregtech.client;

import static gregtech.api.enums.Mods.Angelica;
import static gregtech.api.enums.Mods.GregTech;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiVideoSettings;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.event.ClickEvent;
import net.minecraft.event.HoverEvent;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

import com.gtnewhorizon.gtnhlib.config.ConfigurationManager;
import com.gtnewhorizon.gtnhlib.eventbus.EventBusSubscriber;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent.ClientDisconnectionFromServerEvent;
import cpw.mods.fml.relauncher.Side;
import gregtech.common.config.Client;
import gregtech.mixin.interfaces.accessors.AbstractClientPlayerAccessor;

@EventBusSubscriber(side = Side.CLIENT)
@ParametersAreNonnullByDefault
public class GTCapesClientHandler {

    private static boolean angelicaRegistered;

    private static final Map<UUID, ResourceLocation> CAPE_CACHE = new HashMap<>();

    // spotless:off
    // GT + addons
    private static final ResourceLocation CAPE_BRAINTECHCAPE = new ResourceLocation("gregtech:textures/BrainTechCape.png");
    private static final ResourceLocation CAPE_GREGTECHCAPE  = new ResourceLocation("gregtech:textures/GregTechCape.png");
    private static final ResourceLocation CAPE_MRBRAINCAPE   = new ResourceLocation("gregtech:textures/MrBrainCape.png");
    private static final ResourceLocation CAPE_GREGORIUSCAPE = new ResourceLocation("gregtech:textures/GregoriusCape.png");
    private static final ResourceLocation CAPE_DONORCAPE     = new ResourceLocation("gregtech:textures/DonorCape.png");
    private static final ResourceLocation CAPE_DEVCAPE       = new ResourceLocation("gregtech:textures/DevCape.png");
    private static final ResourceLocation CAPE_DEV_CODE      = new ResourceLocation("gregtech:textures/DevCodeCape.png");
    private static final ResourceLocation CAPE_STEAM         = new ResourceLocation("gregtech:textures/Steam.png");
    private static final ResourceLocation CAPE_TITANIUM      = new ResourceLocation("gregtech:textures/Titanium.png");
    private static final ResourceLocation CAPE_NEUTRONIUM    = new ResourceLocation("gregtech:textures/Neutronium.png");
    private static final ResourceLocation CAPE_STARGATE      = new ResourceLocation("gregtech:textures/Stargate.png");
    private static final ResourceLocation CAPE_SFX           = new ResourceLocation("gregtech:textures/SoundCape.png");
    private static final ResourceLocation CAPE_VFX           = new ResourceLocation("gregtech:textures/VfxCape.png");
    private static final ResourceLocation CAPE_DEV_WORLD     = new ResourceLocation("gregtech:textures/DevWorldCape.png");

    // Galacticraft
    private static final ResourceLocation CAPE_BLUE_GC       = new ResourceLocation("galacticraftcore:textures/capes/capeBlue.png");
    private static final ResourceLocation CAPE_BROWN_GC      = new ResourceLocation("galacticraftcore:textures/capes/capeBrown.png");
    private static final ResourceLocation CAPE_CYAN_GC       = new ResourceLocation("galacticraftcore:textures/capes/capeCyan.png");
    private static final ResourceLocation CAPE_DARK_GRAY_GC  = new ResourceLocation("galacticraftcore:textures/capes/capeDarkGray.png");
    private static final ResourceLocation CAPE_DARK_GREEN_GC = new ResourceLocation("galacticraftcore:textures/capes/capeDarkGreen.png");
    private static final ResourceLocation CAPE_LIGHT_BLUE_GC = new ResourceLocation("galacticraftcore:textures/capes/capeLightBlue.png");
    private static final ResourceLocation CAPE_LIGHT_GRAY_GC = new ResourceLocation("galacticraftcore:textures/capes/capeLightGray.png");
    private static final ResourceLocation CAPE_LIME_GC       = new ResourceLocation("galacticraftcore:textures/capes/capeLime.png");
    private static final ResourceLocation CAPE_MAGENTA_GC    = new ResourceLocation("galacticraftcore:textures/capes/capeMagenta.png");
    private static final ResourceLocation CAPE_ORANGE_GC     = new ResourceLocation("galacticraftcore:textures/capes/capeOrange.png");
    private static final ResourceLocation CAPE_PINK_GC       = new ResourceLocation("galacticraftcore:textures/capes/capePink.png");
    private static final ResourceLocation CAPE_PURPLE_GC     = new ResourceLocation("galacticraftcore:textures/capes/capePurple.png");
    private static final ResourceLocation CAPE_RAINBOW_GC    = new ResourceLocation("galacticraftcore:textures/capes/capeRainbow.png");
    private static final ResourceLocation CAPE_RED_GC        = new ResourceLocation("galacticraftcore:textures/capes/capeRed.png");
    private static final ResourceLocation CAPE_YELLOW_GC     = new ResourceLocation("galacticraftcore:textures/capes/capeYellow.png");

    // GalaxySpace
    private static final ResourceLocation CAPE_BLUE_GS       = new ResourceLocation("galaxyspace:textures/capes/capeBlue.png");
    private static final ResourceLocation CAPE_BROWN_GS      = new ResourceLocation("galaxyspace:textures/capes/capeBrown.png");
    private static final ResourceLocation CAPE_CYAN_GS       = new ResourceLocation("galaxyspace:textures/capes/capeCyan.png");
    private static final ResourceLocation CAPE_DARK_GRAY_GS  = new ResourceLocation("galaxyspace:textures/capes/capeDarkGray.png");
    private static final ResourceLocation CAPE_DARK_GREEN_GS = new ResourceLocation("galaxyspace:textures/capes/capeDarkGreen.png");
    private static final ResourceLocation CAPE_DEV_GS        = new ResourceLocation("galaxyspace:textures/capes/capeDev.png");
    private static final ResourceLocation CAPE_GRAYC_GS      = new ResourceLocation("galaxyspace:textures/capes/capeGrayC.png");
    private static final ResourceLocation CAPE_LIGHT_BLUE_GS = new ResourceLocation("galaxyspace:textures/capes/capeLightBlue.png");
    private static final ResourceLocation CAPE_LIGHT_GRAY_GS = new ResourceLocation("galaxyspace:textures/capes/capeLightGray.png");
    private static final ResourceLocation CAPE_LIME_GS       = new ResourceLocation("galaxyspace:textures/capes/capeLime.png");
    private static final ResourceLocation CAPE_MAGENTA_GS    = new ResourceLocation("galaxyspace:textures/capes/capeMagenta.png");
    private static final ResourceLocation CAPE_ORANGE_GS     = new ResourceLocation("galaxyspace:textures/capes/capeOrange.png");
    private static final ResourceLocation CAPE_PINK_GS       = new ResourceLocation("galaxyspace:textures/capes/capePink.png");
    private static final ResourceLocation CAPE_PURPLE_GS     = new ResourceLocation("galaxyspace:textures/capes/capePurple.png");
    private static final ResourceLocation CAPE_RED_GS        = new ResourceLocation("galaxyspace:textures/capes/capeRed.png");
    private static final ResourceLocation CAPE_YELLOW_GS     = new ResourceLocation("galaxyspace:textures/capes/capeYellow.png");
    // spotless:on

    private static final Set<ResourceLocation> ANIMATED_CAPES = new HashSet<>(
        Arrays.asList(CAPE_STARGATE, CAPE_DEV_CODE, CAPE_DEV_WORLD, CAPE_SFX, CAPE_VFX));
    private static final Map<ResourceLocation, AnimatedCapeTexture> ANIMATED_TEXTURES = new HashMap<>();
    private static boolean animatedCapesDirty;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        if (animatedCapesDirty) {
            animatedCapesDirty = false;
            refreshAnimatedCapes();
        }
        for (AnimatedCapeTexture texture : ANIMATED_TEXTURES.values()) {
            texture.tick();
        }
    }

    private static void refreshAnimatedCapes() {
        Minecraft mc = Minecraft.getMinecraft();
        Set<ResourceLocation> worn = new HashSet<>(CAPE_CACHE.values());
        for (ResourceLocation cape : ANIMATED_CAPES) {
            AnimatedCapeTexture texture = ANIMATED_TEXTURES.get(cape);
            if (!worn.contains(cape)) {
                if (texture != null) {
                    texture.setActive(false);
                }
                continue;
            }
            if (texture == null) {
                texture = new AnimatedCapeTexture(cape);
                texture.setActive(true);
                ANIMATED_TEXTURES.put(cape, texture);
                mc.getTextureManager()
                    .loadTexture(cape, texture);
            } else if (!texture.isActive()) {
                texture.setActive(true);
                try {
                    texture.loadTexture(mc.getResourceManager());
                } catch (IOException e) {
                    texture.setActive(false);
                }
            }
        }
    }

    private static final int ANIMATED_CAPES_BUTTON = 0x47544341;
    private static final int DONE_BUTTON = 200;

    @SubscribeEvent
    public static void onInitGui(GuiScreenEvent.InitGuiEvent.Post event) {
        registerAngelicaOption();
        if (!(event.gui instanceof GuiVideoSettings)) {
            return;
        }
        int x = event.gui.width / 2;
        int y = event.gui.height - 27;
        event.buttonList.removeIf(button -> ((GuiButton) button).id == DONE_BUTTON);
        event.buttonList.add(new GuiButton(ANIMATED_CAPES_BUTTON, x - 155, y, 150, 20, animatedCapesLabel()));
        event.buttonList.add(new GuiButton(DONE_BUTTON, x + 5, y, 150, 20, I18n.format("gui.done")));
    }

    @SubscribeEvent
    public static void onButtonPressed(GuiScreenEvent.ActionPerformedEvent.Post event) {
        if (!(event.gui instanceof GuiVideoSettings) || event.button.id != ANIMATED_CAPES_BUTTON) {
            return;
        }
        Client.render.renderAnimatedCapes = !Client.render.renderAnimatedCapes;
        ConfigurationManager.save(Client.class);
        event.button.displayString = animatedCapesLabel();
    }

    private static void registerAngelicaOption() {
        if (angelicaRegistered) {
            return;
        }
        angelicaRegistered = true;
        if (!Angelica.isModLoaded()) {
            return;
        }
        try {
            Class<?> api = Class.forName("com.gtnewhorizons.angelica.api.options.VideoSettings");
            Object builder = api.getMethod("booleanOption", String.class, String.class)
                .invoke(null, GregTech.ID, "GT5U.options.animated_capes");
            Class<?> type = builder.getClass();
            type.getMethod("tooltip", String.class)
                .invoke(builder, "GT5U.options.animated_capes.tooltip");
            type.getMethod("binding", BooleanSupplier.class, Consumer.class)
                .invoke(
                    builder,
                    (BooleanSupplier) () -> Client.render.renderAnimatedCapes,
                    (Consumer<Boolean>) value -> Client.render.renderAnimatedCapes = value);
            type.getMethod("onSave", Runnable.class)
                .invoke(builder, (Runnable) () -> ConfigurationManager.save(Client.class));
            type.getMethod("register")
                .invoke(builder);
        } catch (ReflectiveOperationException | LinkageError ignored) {}
    }

    private static String animatedCapesLabel() {
        return I18n.format("GT5U.options.animated_capes") + ": "
            + I18n.format(Client.render.renderAnimatedCapes ? "options.on" : "options.off");
    }

    @SubscribeEvent
    public static void onDisconnect(ClientDisconnectionFromServerEvent event) {
        CAPE_CACHE.clear();
        animatedCapesDirty = true;
    }

    @SubscribeEvent
    public static void onEntityJoinWorld(EntityJoinWorldEvent event) {
        if (event.entity instanceof AbstractClientPlayerAccessor accessor) {
            accessor.gt5u$setCape(CAPE_CACHE.get(event.entity.getUniqueID()));
        }
    }

    public static void setCapes(Map<UUID, String> capes) {
        Minecraft mc = Minecraft.getMinecraft();
        for (Entry<UUID, String> p : capes.entrySet()) {
            UUID uuid = p.getKey();
            String capeName = p.getValue();
            ResourceLocation cape = capeFromString(capeName);
            EntityPlayer player = mc.theWorld.func_152378_a(uuid);
            if (player instanceof AbstractClientPlayerAccessor accessor) {
                // if the player exists in the current world, set the cape directly
                accessor.gt5u$setCape(cape);
            }
            if (player == mc.thePlayer) {
                // the server acknowledged the selected cape
                Client.preference.selectedCape = capeName;
                ConfigurationManager.save(Client.class);
            }
            // cache the ResourceLocation
            CAPE_CACHE.put(uuid, cape);
        }
        refreshAnimatedCapes();
    }

    public static List<String> sortedCapes(Collection<String> capes) {
        List<String> out = new ArrayList<>();
        for (String cape : capes) {
            if (!"cape_mc".equals(cape)) {
                out.add(cape);
            }
        }
        out.sort(
            Comparator.comparing((String cape) -> cape.endsWith("GC") || cape.endsWith("GS"))
                .thenComparing(cape -> cape.toLowerCase(Locale.ROOT)));
        return out;
    }

    public static void printCapes(Collection<String> capes) {
        List<String> sorted = sortedCapes(capes);
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        if (sorted.isEmpty()) {
            player.addChatMessage(new ChatComponentTranslation("GT5U.chat.cape.none"));
            return;
        }
        String current = Client.preference.selectedCape;
        IChatComponent message = new ChatComponentTranslation("GT5U.chat.cape.list").appendText(" ");
        for (int i = 0; i < sorted.size(); i++) {
            String cape = sorted.get(i);
            boolean worn = cape.equals(current);
            IChatComponent entry = new ChatComponentText(cape);
            entry.getChatStyle()
                .setColor(worn ? EnumChatFormatting.GREEN : EnumChatFormatting.AQUA)
                .setChatClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/cape " + cape))
                .setChatHoverEvent(
                    new HoverEvent(
                        HoverEvent.Action.SHOW_TEXT,
                        new ChatComponentTranslation(
                            worn ? "GT5U.chat.cape.hover_worn" : "GT5U.chat.cape.hover_wear")));
            message.appendSibling(entry);
            if (i < sorted.size() - 1) {
                message.appendSibling(new ChatComponentText(", "));
            }
        }
        player.addChatMessage(message);
    }

    private static ResourceLocation capeFromString(@Nullable String capeName) {
        return switch (capeName) {
            case "capefriedi" -> CAPE_BRAINTECHCAPE;
            case "capebrain" -> CAPE_MRBRAINCAPE;
            case "capegregoriust" -> CAPE_GREGORIUSCAPE;
            case "capedonor" -> CAPE_DONORCAPE;
            case "capedev" -> CAPE_DEVCAPE;
            case "cape_dev_code" -> CAPE_DEV_CODE;
            case "cape_steam" -> CAPE_STEAM;
            case "cape_titanium" -> CAPE_TITANIUM;
            case "cape_neutronium" -> CAPE_NEUTRONIUM;
            case "cape_stargate" -> CAPE_STARGATE;
            case "cape_sound" -> CAPE_SFX;
            case "cape_art" -> CAPE_VFX;
            case "cape_dev_world" -> CAPE_DEV_WORLD;
            case "cape_gt" -> CAPE_GREGTECHCAPE;

            case "capeBlueGC" -> CAPE_BLUE_GC;
            case "capeBrownGC" -> CAPE_BROWN_GC;
            case "capeCyanGC" -> CAPE_CYAN_GC;
            case "capeDarkGrayGC" -> CAPE_DARK_GRAY_GC;
            case "capeDarkGreenGC" -> CAPE_DARK_GREEN_GC;
            case "capeLightBlueGC" -> CAPE_LIGHT_BLUE_GC;
            case "capeLightGrayGC" -> CAPE_LIGHT_GRAY_GC;
            case "capeLimeGC" -> CAPE_LIME_GC;
            case "capeMagentaGC" -> CAPE_MAGENTA_GC;
            case "capeOrangeGC" -> CAPE_ORANGE_GC;
            case "capePinkGC" -> CAPE_PINK_GC;
            case "capePurpleGC" -> CAPE_PURPLE_GC;
            case "capeRainbowGC" -> CAPE_RAINBOW_GC;
            case "capeRedGC" -> CAPE_RED_GC;
            case "capeYellowGC" -> CAPE_YELLOW_GC;

            case "capeBlueGS" -> CAPE_BLUE_GS;
            case "capeBrownGS" -> CAPE_BROWN_GS;
            case "capeCyanGS" -> CAPE_CYAN_GS;
            case "capeDarkGrayGS" -> CAPE_DARK_GRAY_GS;
            case "capeDarkGreenGS" -> CAPE_DARK_GREEN_GS;
            case "capeDevGS" -> CAPE_DEV_GS;
            case "capeGrayCGS" -> CAPE_GRAYC_GS;
            case "capeLightBlueGS" -> CAPE_LIGHT_BLUE_GS;
            case "capeLightGrayGS" -> CAPE_LIGHT_GRAY_GS;
            case "capeLimeGS" -> CAPE_LIME_GS;
            case "capeMagentaGS" -> CAPE_MAGENTA_GS;
            case "capeOrangeGS" -> CAPE_ORANGE_GS;
            case "capePinkGS" -> CAPE_PINK_GS;
            case "capePurpleGS" -> CAPE_PURPLE_GS;
            case "capeRedGS" -> CAPE_RED_GS;
            case "capeYellowGS" -> CAPE_YELLOW_GS;
            default -> null; // indirectly includes "cape_mc"
        };
    }
}
