package gregtech.api.modularui2;

import static com.cleanroommc.modularui.drawable.UITexture.fullImage;
import static gregtech.api.enums.Mods.GTNHIntergalactic;
import static gregtech.api.enums.Mods.GTNHLanthanides;
import static gregtech.api.enums.Mods.GTPlusPlus;
import static gregtech.api.enums.Mods.GregTech;
import static gregtech.api.enums.Mods.KubaTech;
import static tectech.Reference.MODID;

import java.util.stream.IntStream;

import com.cleanroommc.modularui.api.GuiAxis;
import com.cleanroommc.modularui.drawable.ColorType;
import com.cleanroommc.modularui.drawable.TabTexture;
import com.cleanroommc.modularui.drawable.UITexture;

import bartworks.MainMod;
import gregtech.api.enums.Mods;
import gregtech.common.modularui2.util.SteamTexture;

/**
 * Holds all the references to GUI textures used within GregTech.
 */
public final class GTGuiTextures {

    public static void init() {}

    public static final UITexture TRANSPARENT = UITexture.fullImage(GregTech.ID, "gui/picture/transparent");

    // region background

    public static final UITexture BACKGROUND_STANDARD = UITexture.builder()
        .location(GregTech.ID, "gui/background/singleblock_default")
        .imageSize(176, 166)
        .adaptable(4)
        .canApplyTheme()
        .name(GTTextureIds.BACKGROUND_STANDARD)
        .build();
    public static final SteamTexture BACKGROUND_STEAM = SteamTexture.builder()
        .location("gui/background/%s")
        .imageSize(176, 166)
        .adaptable(4)
        .canApplyTheme()
        .name(GTTextureIds.BACKGROUND_STEAM)
        .build();
    public static final UITexture BACKGROUND_FOUNDRY = UITexture.builder()
        .location(GregTech.ID, "gui/background/foundry_default")
        .imageSize(176, 166)
        .adaptable(4)
        .canApplyTheme()
        .name(GTTextureIds.BACKGROUND_FOUNDRY)
        .build();
    public static final UITexture BACKGROUND_NANOCHIP = UITexture.builder()
        .location(GregTech.ID, "gui/background/nanochip_default")
        .imageSize(198, 203)
        .adaptable(4)
        .canApplyTheme()
        .name(GTTextureIds.BACKGROUND_NANOCHIP)
        .build();
    public static final UITexture BACKGROUND_NANOCHIP_LARGE = UITexture.builder()
        .location(GregTech.ID, "gui/background/nanochip_default_large")
        .imageSize(600, 306)
        .adaptable(4)
        .canApplyTheme()
        .build();
    public static final UITexture BACKGROUND_TITLE_STANDARD = UITexture.builder()
        .location(GregTech.ID, "gui/tab/title_dark")
        .imageSize(28, 28)
        .adaptable(4)
        .canApplyTheme()
        .name(GTTextureIds.BACKGROUND_TITLE_STANDARD)
        .build();
    public static final SteamTexture BACKGROUND_TITLE_STEAM = SteamTexture.builder()
        .location("gui/tab/title_dark_%s")
        .imageSize(28, 28)
        .adaptable(4)
        .canApplyTheme()
        .name(GTTextureIds.BACKGROUND_TITLE_STEAM)
        .build();
    public static final UITexture BACKGROUND_TITLE_FOUNDRY = UITexture.builder()
        .location(GregTech.ID, "gui/tab/title_foundry")
        .imageSize(28, 28)
        .adaptable(4)
        .canApplyTheme()
        .name(GTTextureIds.BACKGROUND_TITLE_FOUNDRY)
        .build();
    public static final UITexture BACKGROUND_TITLE_NANOCHIP = UITexture.builder()
        .location(GregTech.ID, "gui/tab/title_nanochip")
        .imageSize(28, 28)
        .adaptable(4)
        .canApplyTheme()
        .name(GTTextureIds.BACKGROUND_TITLE_NANOCHIP)
        .build();
    public static final UITexture BACKGROUND_POPUP_STANDARD = UITexture.builder()
        .location(GregTech.ID, "gui/background/popup")
        .imageSize(195, 136)
        .adaptable(4)
        .canApplyTheme()
        .name(GTTextureIds.BACKGROUND_POPUP_STANDARD)
        .build();
    public static final SteamTexture BACKGROUND_POPUP_STEAM = SteamTexture.builder()
        .location("gui/background/popup_%s")
        .imageSize(195, 136)
        .adaptable(4)
        .canApplyTheme()
        .name(GTTextureIds.BACKGROUND_POPUP_STEAM)
        .build();
    public static final UITexture BACKGROUND_TERMINAL = UITexture.builder()
        .location(GregTech.ID, "gui/background/terminal")
        .imageSize(142, 28)
        .adaptable(4)
        .build();
    public static final UITexture BACKGROUND_TEXT_FIELD = UITexture.builder()
        .location(GregTech.ID, "gui/background/text_field")
        .imageSize(142, 28)
        .adaptable(1)
        .build();

    public static final UITexture TT_BACKGROUND_TEXT_FIELD = UITexture.builder()
        .location(MODID, "gui/background/screen_blue")
        .imageSize(90, 72)
        .adaptable(2)
        .name(GTTextureIds.BACKGROUND_TERMINAL_TECTECH)
        .build();

    public static final UITexture FOUNDRY_BACKGROUND_TEXT_FIELD = UITexture.builder()
        .location(GregTech.ID, "gui/background/popup_foundry")
        .imageSize(195, 136)
        .adaptable(4)
        .name(GTTextureIds.BACKGROUND_POPUP_FOUNDRY)
        .build();
    public static final UITexture NANOCHIP_BACKGROUND_TEXT_FIELD = UITexture.builder()
        .location(GregTech.ID, "gui/background/popup_nanochip")
        .imageSize(193, 134)
        .adaptable(4)
        .name(GTTextureIds.BACKGROUND_POPUP_NANOCHIP)
        .build();
    public static final UITexture BACKGROUND_NANOCHIP_RULE_POPUP = UITexture.builder()
        .location(GregTech.ID, "gui/background/nanochip_rule")
        .imageSize(188, 70)
        .adaptable(4)
        .canApplyTheme()
        .build();
    public static final UITexture BACKGROUND_NANOCHIP_NAMEPLATE = UITexture.builder()
        .location(GregTech.ID, "gui/background/nanochip_nameplate")
        .imageSize(144, 24)
        .build();

    public static final UITexture FOUNDRY_BACKGROUND_CONTRIBUTORS = UITexture.builder()
        .location(GregTech.ID, "gui/background/contributors_foundry")
        .imageSize(298, 298)
        .adaptable(1)
        .build();

    public static final UITexture BACKGROUND_REDSTONE_SNIFFER = UITexture.builder()
        .location(GregTech.ID, "gui/background/redstone_sniffer")
        .imageSize(195, 136)
        .adaptable(1)
        .build();

    public static final UITexture BACKGROUND_CHAOS_LOCATOR = UITexture.builder()
        .location(GregTech.ID, "gui/background/chaos_locator")
        .imageSize(176, 166)
        .adaptable(1)
        .build();

    public static final UITexture BACKGROUND_DRONE_CAMERA = UITexture.builder()
        .location(GregTech.ID, "gui/background/drone_camera")
        .imageSize(256, 256)
        .adaptable(100, 16, 100, 26)
        .nonOpaque()
        .canApplyTheme()
        .name(GTTextureIds.BACKGROUND_DRONE_CAMERA)
        .build();

    public static final UITexture BACKGROUND_TESLA_TOWER_CHART = UITexture.builder()
        .location(MODID, "gui/tesla_tower_chart_background")
        .nonOpaque()
        .build();
    public static final UITexture BACKGROUND_STAR = UITexture.fullImage(MODID, "gui/background/star");
    public static final UITexture BACKGROUND_GLOW_ORANGE = UITexture.fullImage(MODID, "gui/background/orange_glow");
    public static final UITexture BACKGROUND_GLOW_PURPLE = UITexture.fullImage(MODID, "gui/background/purple_glow");
    public static final UITexture BACKGROUND_GLOW_BLUE = UITexture.fullImage(MODID, "gui/background/blue_glow");
    public static final UITexture BACKGROUND_GLOW_GREEN = UITexture.fullImage(MODID, "gui/background/green_glow");
    public static final UITexture BACKGROUND_GLOW_RED = UITexture.fullImage(MODID, "gui/background/red_glow");
    public static final UITexture BACKGROUND_GLOW_WHITE = UITexture.fullImage(MODID, "gui/background/white_glow");
    public static final UITexture BACKGROUND_GLOW_WHITE_HALF = UITexture
        .fullImage(MODID, "gui/background/white_glow_half");
    public static final UITexture BACKGROUND_GLOW_RAINBOW = UITexture.fullImage(MODID, "gui/background/rainbow_glow");
    public static final UITexture BACKGROUND_SPACE = UITexture.fullImage(MODID, "gui/background/space");
    public static final UITexture BACKGROUND_GRAY_BORDER = UITexture.builder()
        .adaptable(1)
        .canApplyTheme()
        .location(GregTech.ID, "gui/picture/gray_rectangle")
        .build();

    public static final UITexture BW_BACKGROUND_CIRCUIT_PROGRAMMER = UITexture
        .fullImage(MainMod.MOD_ID, "GUI/background/circuit_programmer");
    // endregion background

    // region overlay
    public static final UITexture OVERLAY_GREGTECH_LOGO = fullImageGT("picture/gt_logo_standard");

    public static final UITexture OVERLAY_NEEDS_CROWBAR = UITexture.fullImage(GregTech.ID, "gui/icons/needsCrowbar");
    public static final UITexture OVERLAY_NEEDS_HARDHAMMER = UITexture
        .fullImage(GregTech.ID, "gui/icons/needsHardhammer");
    public static final UITexture OVERLAY_NEEDS_SCREWDRIVER = UITexture
        .fullImage(GregTech.ID, "gui/icons/needsScrewdriver");
    public static final UITexture OVERLAY_NEEDS_SOFTHAMMER = UITexture
        .fullImage(GregTech.ID, "gui/icons/needsSofthammer");
    public static final UITexture OVERLAY_NEEDS_SOLDERING = UITexture
        .fullImage(GregTech.ID, "gui/icons/needsSoldering");
    public static final UITexture OVERLAY_NEEDS_WRENCH = UITexture.fullImage(GregTech.ID, "gui/icons/needsWrench");

    public static final UITexture OVERLAY_TOO_DAMAGED = UITexture.fullImage(GregTech.ID, "gui/icons/needsWrench");
    public static final UITexture OVERLAY_POWER_LOSS = UITexture.builder()
        .location(GregTech.ID, "gui/picture/stalled_electricity")
        .canApplyTheme()
        .fullImage()
        .name(GTTextureIds.PICTURE_ERROR)
        .build();
    public static final UITexture OVERLAY_POWER_LOSS_STEAM = UITexture.builder()
        .location(GregTech.ID, "gui/picture/stalled_steam")
        .canApplyTheme()
        .fullImage()
        .name(GTTextureIds.PICTURE_ERROR_STEAM)
        .build();
    public static final UITexture OVERLAY_STRUCTURE_INCOMPLETE = UITexture
        .fullImage(GregTech.ID, "gui/icons/structureIncomplete");
    public static final UITexture OVERLAY_MANUAL_SHUTDOWN = UITexture
        .fullImage(GregTech.ID, "gui/icons/manualShutdown");
    public static final UITexture OVERLAY_COMPUTATION_LOSS = UITexture
        .fullImage(GregTech.ID, "gui/icons/stalled_computation");
    public static final UITexture OVERLAY_UNPOWERED = UITexture.fullImage(GregTech.ID, "gui/icons/unpowered");
    public static final UITexture OVERLAY_ROTOR = UITexture.fullImage(GregTech.ID, "gui/picture/noRotor");
    public static final UITexture OVERLAY_WIND = UITexture.fullImage(GregTech.ID, "gui/picture/wind");

    public static final UITexture OVERLAY_NO_MAINTENANCE_ISSUES = UITexture
        .fullImage(GregTech.ID, "gui/icons/maintenance_none");
    public static final UITexture OVERLAY_SOME_MAINTENANCE_ISSUES = UITexture
        .fullImage(GregTech.ID, "gui/icons/maintenance_some");
    public static final UITexture OVERLAY_ALL_MAINTENANCE_ISSUES = UITexture
        .fullImage(GregTech.ID, "gui/icons/maintenance_all");

    // endregion overlay
    // region slot

    public static final UITexture SLOT_ITEM_STANDARD = UITexture.builder()
        .location(GregTech.ID, "gui/slot/item_standard")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .name(GTTextureIds.SLOT_ITEM_STANDARD)
        .build();
    public static final UITexture SLOT_ITEM_TANK = UITexture.builder()
        .location(GregTech.ID, "gui/slot/item_tank")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .build();
    public static final SteamTexture SLOT_ITEM_STEAM = SteamTexture.builder()
        .location("gui/slot/item_%s")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .name(GTTextureIds.SLOT_ITEM_STEAM)
        .build();
    public static final UITexture SLOT_ITEM_DARK = UITexture.builder()
        .location(GregTech.ID, "gui/slot/dark_gray")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .build();
    public static final UITexture SLOT_MAINTENANCE = UITexture.builder()
        .location(GregTech.ID, "gui/slot/maintenance")
        .imageSize(20, 20)
        .adaptable(1)
        .canApplyTheme()
        .build();

    public static final UITexture SLOT_ITEM_FOUNDRY = UITexture.builder()
        .location(GregTech.ID, "gui/slot/item_foundry")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .name(GTTextureIds.SLOT_ITEM_FOUNDRY)
        .build();

    public static final UITexture SLOT_ITEM_GOLD = UITexture.builder()
        .location(GregTech.ID, "gui/slot/item_gold")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .build();
    public static final UITexture SLOT_ITEM_GREEN = UITexture.builder()
        .location(GregTech.ID, "gui/slot/item_green")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .build();
    public static final UITexture SLOT_ITEM_PURPLE = UITexture.builder()
        .location(GregTech.ID, "gui/slot/item_purple")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .build();
    public static final UITexture SLOT_ITEM_PRISMATIC = UITexture.builder()
        .location(GregTech.ID, "gui/slot/item_prismatic")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .build();
    public static final UITexture SLOT_ITEM_NANOCHIP = UITexture.builder()
        .location(GregTech.ID, "gui/slot/item_nanochip")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .name(GTTextureIds.SLOT_ITEM_NANOCHIP)
        .build();

    public static final UITexture SLOT_FLUID_STANDARD = UITexture.builder()
        .location(GregTech.ID, "gui/slot/fluid_standard")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .name(GTTextureIds.SLOT_FLUID_STANDARD)
        .build();
    public static final UITexture SLOT_FLUID_TANK = UITexture.builder()
        .location(GregTech.ID, "gui/slot/fluid_tank")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .build();
    public static final SteamTexture SLOT_FLUID_STEAM = SteamTexture.builder()
        .location("gui/slot/fluid_%s")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .name(GTTextureIds.SLOT_FLUID_STEAM)
        .build();
    public static final UITexture SLOT_FLUID_DARK = UITexture.builder()
        .location(GregTech.ID, "gui/slot/fluid_dark_gray")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .build();
    public static final UITexture SLOT_EMPTY = UITexture.builder()
        .location(GregTech.ID, "gui/slot/empty")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .build();

    public static final UITexture SLOT_OUTLINE_GREEN = UITexture.fullImage(MODID, "gui/picture/green_selector");
    public static final UITexture UNSELECTED_OPTION = UITexture.fullImage(MODID, "gui/picture/unselected_option");

    // endregion slot

    // region slot overlay

    public static final UITexture OVERLAY_SLOT_CANISTER = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_slot/canister")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture OVERLAY_SLOT_CANISTER_DARK = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_slot/canister_dark")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.OVERLAY_SLOT_CANISTER_DARK)
        .build();
    public static final SteamTexture OVERLAY_SLOT_CANISTER_STEAM = SteamTexture.builder()
        .location("gui/overlay_slot/canister_%s")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.OVERLAY_SLOT_CANISTER_STEAM)
        .build();
    public static final UITexture OVERLAY_SLOT_ARMOR = fullImageColorableGT("overlay_slot/armor");
    public static final UITexture OVERLAY_SLOT_ARMOR_CORE = fullImageColorableGT("overlay_slot/armor_core");
    public static final UITexture OVERLAY_SLOT_ARMOR_FRAME = fullImageColorableGT("overlay_slot/armor_frame");
    public static final UITexture OVERLAY_SLOT_DATA_ORB = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_slot/data_orb")
        .canApplyTheme()
        .fullImage()
        .build();
    public static final UITexture OVERLAY_SLOT_DUST_STANDARD = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_slot/dust")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.OVERLAY_SLOT_DUST_STANDARD)
        .build();
    public static final SteamTexture OVERLAY_SLOT_DUST_STEAM = SteamTexture.builder()
        .location("gui/overlay_slot/dust_%s")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.OVERLAY_SLOT_DUST_STEAM)
        .build();
    public static final UITexture OVERLAY_SLOT_INGOT_STANDARD = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_slot/ingot")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.OVERLAY_SLOT_INGOT_STANDARD)
        .build();
    public static final SteamTexture OVERLAY_SLOT_INGOT_STEAM = SteamTexture.builder()
        .location("gui/overlay_slot/ingot_%s")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.OVERLAY_SLOT_INGOT_STEAM)
        .build();
    public static final UITexture OVERLAY_SLOT_INT_CIRCUIT = fullImageColorableGT("overlay_slot/int_circuit");
    public static final UITexture OVERLAY_SLOT_FURNACE_STANDARD = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_slot/furnace")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.OVERLAY_SLOT_FURNACE_STANDARD)
        .build();
    public static final SteamTexture OVERLAY_SLOT_FURNACE_STEAM = SteamTexture.builder()
        .location("gui/overlay_slot/furnace_%s")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.OVERLAY_SLOT_FURNACE_STEAM)
        .build();
    public static final UITexture OVERLAY_SLOT_IN_STANDARD = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_slot/in")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.OVERLAY_SLOT_IN_STANDARD)
        .build();
    public static final SteamTexture OVERLAY_SLOT_IN_STEAM = SteamTexture.builder()
        .location("gui/overlay_slot/in_%s")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.OVERLAY_SLOT_IN_BRONZE, GTTextureIds.OVERLAY_SLOT_IN_STEEL, null)
        .build();
    public static final UITexture OVERLAY_SLOT_OUT_STANDARD = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_slot/out")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.OVERLAY_SLOT_OUT_STANDARD)
        .build();
    public static final SteamTexture OVERLAY_SLOT_OUT_STEAM = SteamTexture.builder()
        .location("gui/overlay_slot/out_%s")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.OVERLAY_SLOT_OUT_BRONZE, GTTextureIds.OVERLAY_SLOT_OUT_STEEL, null)
        .build();
    public static final UITexture OVERLAY_SLOT_COAL_STANDARD = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_slot/coal")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.OVERLAY_SLOT_COAL_STANDARD)
        .build();
    public static final SteamTexture OVERLAY_SLOT_COAL_STEAM = SteamTexture.builder()
        .location("gui/overlay_slot/coal_%s")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.OVERLAY_SLOT_COAL_BRONZE, GTTextureIds.OVERLAY_SLOT_COAL_STEEL, null)
        .build();
    public static final UITexture OVERLAY_SLOT_BLOCK_STANDARD = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_slot/block")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.OVERLAY_SLOT_BLOCK_STANDARD)
        .build();
    public static final UITexture OVERLAY_SLOT_EXTRUDER_SHAPE = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_slot/extruder_shape")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final SteamTexture OVERLAY_SLOT_BLOCK_STEAM = SteamTexture.builder()
        .location("gui/overlay_slot/block_%s")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.OVERLAY_SLOT_BLOCK_STEAM)
        .build();
    public static final UITexture OVERLAY_SLOT_FILTER = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_slot/filter")
        .fullImage()
        .canApplyTheme()
        .name("overlay_slot/filter")
        .build();

    public static final UITexture OVERLAY_SLOT_ARROW_4 = UITexture.fullImage(GTPlusPlus.ID, "gui/overlay_slot/arrow_4");
    public static final UITexture OVERLAY_SLOT_ARROW_ME = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_slot/arrow_me")
        .fullImage()
        .canApplyTheme()
        .build();

    public static final UITexture OVERLAY_SLOT_DRAWER = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_slot/drawer")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture OVERLAY_SLOT_DRAWER_SIDE = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_slot/drawer_side")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture OVERLAY_SLOT_DRAWER_FRONT = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_slot/drawer_front")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture OVERLAY_SLOT_DRAWER_TRIM = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_slot/drawer_trim")
        .fullImage()
        .canApplyTheme()
        .build();

    public static final UITexture OVERLAY_SLOT_MINING_PIPE = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_slot/mining_pipe")
        .fullImage()
        .canApplyTheme()
        .build();

    public static final UITexture OVERLAY_BUTTON_VOID_EXCESS_NONE = UITexture.builder()
        .nonOpaque()
        .canApplyTheme()
        .location(GregTech.ID, "gui/overlay_button/void_excess_none")
        .build();
    public static final UITexture OVERLAY_BUTTON_VOID_EXCESS_ITEM = UITexture.builder()
        .nonOpaque()
        .canApplyTheme()
        .location(GregTech.ID, "gui/overlay_button/void_excess_item")
        .build();
    public static final UITexture OVERLAY_BUTTON_VOID_EXCESS_FLUID = UITexture.builder()
        .nonOpaque()
        .canApplyTheme()
        .location(GregTech.ID, "gui/overlay_button/void_excess_fluid")
        .build();
    public static final UITexture OVERLAY_BUTTON_VOID_EXCESS_ALL = UITexture.builder()
        .nonOpaque()
        .canApplyTheme()
        .location(GregTech.ID, "gui/overlay_button/void_excess_all")
        .build();
    public static final UITexture OVERLAY_BUTTON_AUTOOUTPUT_FLUID = UITexture.builder()
        .nonOpaque()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_button/autooutput_fluid")
        .build();
    public static final UITexture OVERLAY_BUTTON_LOCK = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_button/lock")
        .build();
    public static final UITexture OVERLAY_BUTTON_INPUT_FROM_OUTPUT_SIDE = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_button/input_from_output_side")
        .build();
    public static final UITexture OVERLAY_BUTTON_TANK_VOID_EXCESS = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_button/tank_void_excess")
        .build();
    public static final UITexture OVERLAY_BUTTON_TANK_VOID_ALL = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_button/tank_void_all")
        .build();
    public static final UITexture OVERLAY_BUTTON_INPUT_SEPARATION_ON = UITexture.builder()
        .nonOpaque()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_button/input_separation_on")
        .build();
    public static final UITexture OVERLAY_BUTTON_INPUT_SEPARATION_OFF = UITexture.builder()
        .nonOpaque()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_button/input_separation_off")
        .build();
    public static final UITexture OVERLAY_BUTTON_RECIPE_UNLOCKED = UITexture.builder()
        .nonOpaque()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_button/recipe_unlocked")
        .build();
    public static final UITexture OVERLAY_BUTTON_RECIPE_LOCKED = UITexture.builder()
        .nonOpaque()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_button/recipe_locked")
        .build();
    public static final UITexture OVERLAY_BUTTON_BATCH_MODE_ON = UITexture.builder()
        .nonOpaque()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_button/batch_mode_on")
        .build();
    public static final UITexture OVERLAY_BUTTON_BATCH_MODE_OFF = UITexture.builder()
        .nonOpaque()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_button/batch_mode_off")
        .build();
    public static final UITexture OVERLAY_BUTTON_STRUCTURE_UPDATE = fullImage(
        GregTech.ID,
        "gui/overlay_button/structure_update");
    public static final UITexture OVERLAY_BUTTON_FORBIDDEN = fullImage(GregTech.ID, "gui/overlay_button/forbidden");
    public static final UITexture OVERLAY_BUTTON_CHUNK_LOADING = UITexture.builder()
        .canApplyTheme()
        .location(GregTech.ID, "gui/overlay_button/chunkloading")
        .build();
    public static final UITexture OVERLAY_BUTTON_CHUNK_LOADING_OFF = UITexture.builder()
        .canApplyTheme()
        .location(GregTech.ID, "gui/overlay_button/chunkloading_off")
        .build();
    public static final UITexture OVERLAY_BUTTON_WORK_AREA = UITexture.builder()
        .canApplyTheme()
        .location(GregTech.ID, "gui/overlay_button/work_area")
        .build();
    public static final UITexture OVERLAY_BUTTON_SHOW_WORK_AREA = UITexture.builder()
        .canApplyTheme()
        .location(GregTech.ID, "gui/overlay_button/show_work_area")
        .build();
    public static final UITexture OVERLAY_BUTTON_REPLACE_COBBLE_ON = UITexture.builder()
        .canApplyTheme()
        .location(GregTech.ID, "gui/overlay_button/replace_cobble_on")
        .build();
    public static final UITexture OVERLAY_BUTTON_REPLACE_COBBLE_OFF = UITexture.builder()
        .canApplyTheme()
        .location(GregTech.ID, "gui/overlay_button/replace_cobble_off")
        .build();
    public static final UITexture OVERLAY_BUTTON_RETRACT_PIPE = UITexture.builder()
        .canApplyTheme()
        .location(GregTech.ID, "gui/overlay_button/retract_pipes")
        .build();
    public static final UITexture OVERLAY_BUTTON_LIQUIDMODE = UITexture.builder()
        .canApplyTheme()
        .location(GregTech.ID, "gui/overlay_button/LiquidMode")
        .build();
    public static final UITexture OVERLAY_BUTTON_LIQUIDMODE_OFF = UITexture.builder()
        .canApplyTheme()
        .location(GregTech.ID, "gui/overlay_button/LiquidMode_off")
        .build();
    public static final UITexture OVERLAY_BUTTON_LOCKED = UITexture.builder()
        .canApplyTheme()
        .location(GregTech.ID, "gui/overlay_button/lock_small")
        .build();
    public static final UITexture OVERLAY_BUTTON_PRINT = fullImage(GregTech.ID, "gui/overlay_button/print");
    public static final UITexture OVERLAY_BUTTON_TRANSPOSE = fullImage(GregTech.ID, "gui/overlay_button/transpose");
    public static final UITexture OVERLAY_BUTTON_COPY = fullImage(GregTech.ID, "gui/overlay_button/copy_to_clipboard");
    public static final UITexture OVERLAY_BUTTON_REDSTONESNIFFERLOCATE = fullImage(
        GregTech.ID,
        "gui/overlay_button/redstoneSnifferLocate");
    public static final UITexture OVERLAY_BUTTON_MUFFLE_ON = UITexture.builder()
        .fullImage()
        .canApplyTheme()
        .location(GregTech.ID, "gui/overlay_button/muffle_on")
        .build();
    public static final UITexture OVERLAY_BUTTON_MUFFLE_OFF = UITexture.builder()
        .fullImage()
        .canApplyTheme()
        .location(GregTech.ID, "gui/overlay_button/muffle_off")
        .build();

    public static final UITexture OVERLAY_BUTTON_SMALL_POWER_SWITCH_ON = UITexture.builder()
        .fullImage()
        .canApplyTheme()
        .location(GregTech.ID, "gui/overlay_button/small_power_switch_on")
        .build();
    public static final UITexture OVERLAY_BUTTON_SMALL_POWER_SWITCH_OFF = UITexture.builder()
        .fullImage()
        .canApplyTheme()
        .location(GregTech.ID, "gui/overlay_button/small_power_switch_off")
        .build();

    public static final UITexture OVERLAY_EXPORT = fullImage(GregTech.ID, "gui/overlay_button/export");
    public static final UITexture OVERLAY_IMPORT = fullImage(GregTech.ID, "gui/overlay_button/import");
    public static final UITexture OVERLAY_BUTTON_BOUNDING_BOX = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_button/bounding_box")
        .fullImage()
        .canApplyTheme()
        .build();

    public static final UITexture OVERLAY_BUTTON_HIGHLIGHT_BLOCK = fullImage(
        GregTech.ID,
        "gui/overlay_button/highlight_block");

    public static final UITexture[] OVERLAY_BUTTON_THROUGHPUT = IntStream.range(0, 4) // MTEElectricAutoWorkbench#MAX_THROUGHPUT
        .mapToObj(i -> UITexture.fullImage(GTPlusPlus.ID, "gui/overlay_button/throughput_" + i))
        .toArray(UITexture[]::new);

    public static final UITexture[] OVERLAY_BUTTON_MODE = IntStream.range(0, 10) // MTEElectricAutoWorkbench#MAX_MODES
        .mapToObj(i -> UITexture.fullImage(GTPlusPlus.ID, "gui/overlay_button/mode_" + i))
        .toArray(UITexture[]::new);

    public static final UITexture TT_OVERLAY_SLOT_MESH = UITexture.builder()
        .location(MODID, "gui/overlay_slot/mesh")
        .canApplyTheme()
        .build();

    public static final UITexture TT_OVERLAY_SLOT_RACK = UITexture.builder()
        .location(MODID, "gui/overlay_slot/rack")
        .canApplyTheme()
        .fullImage()
        .build();

    public static final UITexture OVERLAY_BUTTON_TESLA_TOWER_CHART = UITexture.builder()
        .location(MODID, "gui/overlay_button/tesla_tower_chart")
        .build();
    public static final UITexture OVERLAY_BUTTON_TESLA_TOWER_HEAT_MAP = UITexture.builder()
        .location(MODID, "gui/overlay_button/tesla_tower_minimap")
        .build();
    public static final UITexture TT_SAFE_VOID_OFF = UITexture.builder()
        .location(MODID, "gui/overlay_button/safe_void_off")
        .canApplyTheme()
        .build();

    public static final UITexture TT_SAFE_VOID_ON = UITexture.builder()
        .location(MODID, "gui/overlay_button/safe_void_on")
        .canApplyTheme()
        .build();

    public static final UITexture OVERLAY_SLOT_CHARGER = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/charger")
        .build();

    public static final UITexture OVERLAY_SLOT_CHARGER_FLUID = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/charger_fluid")
        .build();

    public static final UITexture OVERLAY_SLOT_BEAKER_1 = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/beaker_1")
        .build();

    public static final UITexture OVERLAY_SLOT_BEAKER_2 = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/beaker_2")
        .build();

    public static final UITexture OVERLAY_SLOT_BENDER = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/bender")
        .build();

    public static final UITexture OVERLAY_SLOT_BOX = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/box")
        .build();

    public static final UITexture OVERLAY_SLOT_BOXED = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/boxed")
        .build();

    public static final UITexture OVERLAY_SLOT_CANNER = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/canner")
        .build();

    public static final UITexture OVERLAY_SLOT_CAULDRON = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/cauldron")
        .build();

    public static final UITexture OVERLAY_SLOT_CENTRIFUGE = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/centrifuge")
        .build();
    public static final SteamTexture OVERLAY_SLOT_CENTRIFUGE_STEAM = SteamTexture.builder()
        .location("gui/overlay_slot/centrifuge_%s")
        .fullImage()
        .canApplyTheme()
        .build();

    public static final UITexture OVERLAY_SLOT_CENTRIFUGE_FLUID = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/centrifuge_fluid")
        .build();

    public static final UITexture OVERLAY_SLOT_COMPRESSOR = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/compressor")
        .build();
    public static final SteamTexture OVERLAY_SLOT_COMPRESSOR_STEAM = SteamTexture.builder()
        .location("gui/overlay_slot/compressor_%s")
        .fullImage()
        .canApplyTheme()
        .build();

    public static final UITexture OVERLAY_SLOT_CRUSHED_ORE = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/crushed_ore")
        .build();
    public static final SteamTexture OVERLAY_SLOT_CRUSHED_ORE_STEAM = SteamTexture.builder()
        .location("gui/overlay_slot/crushed_ore_%s")
        .fullImage()
        .canApplyTheme()
        .build();

    public static final UITexture OVERLAY_SLOT_CUTTER_SLICED = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/cutter_sliced")
        .build();

    public static final UITexture OVERLAY_SLOT_DATA_STICK = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/data_stick")
        .build();

    public static final UITexture OVERLAY_SLOT_DUST = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/dust")
        .build();

    public static final UITexture OVERLAY_SLOT_EXPLOSIVE = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/explosive")
        .build();

    public static final UITexture OVERLAY_SLOT_FURNACE = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/furnace")
        .build();

    public static final UITexture OVERLAY_SLOT_GEM = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/gem")
        .build();

    public static final UITexture OVERLAY_SLOT_HAMMER = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/hammer")
        .build();
    public static final SteamTexture OVERLAY_SLOT_HAMMER_STEAM = SteamTexture.builder()
        .location("gui/overlay_slot/hammer_%s")
        .fullImage()
        .canApplyTheme()
        .build();

    public static final UITexture OVERLAY_SLOT_HEATER_1 = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/heater_1")
        .build();

    public static final UITexture OVERLAY_SLOT_HEATER_2 = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/heater_2")
        .build();

    public static final UITexture OVERLAY_SLOT_IMPLOSION = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/implosion")
        .build();

    public static final UITexture OVERLAY_SLOT_LENS = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/lens")
        .build();

    public static final UITexture OVERLAY_SLOT_MICROSCOPE = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/microscope")
        .build();

    public static final UITexture OVERLAY_SLOT_MOLD = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/mold")
        .build();

    public static final UITexture OVERLAY_SLOT_MOLECULAR_1 = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/molecular_1")
        .build();

    public static final UITexture OVERLAY_SLOT_MOLECULAR_2 = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/molecular_2")
        .build();

    public static final UITexture OVERLAY_SLOT_MOLECULAR_3 = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/molecular_3")
        .build();

    public static final UITexture OVERLAY_SLOT_PAGE_BLANK = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/page_blank")
        .build();

    public static final UITexture OVERLAY_SLOT_PAGE_PRINTED = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/page_printed")
        .build();

    public static final UITexture OVERLAY_SLOT_PRESS_1 = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/press_1")
        .build();

    public static final UITexture OVERLAY_SLOT_PRESS_2 = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/press_2")
        .build();

    public static final UITexture OVERLAY_SLOT_PRESS_3 = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/press_3")
        .build();

    public static final UITexture OVERLAY_SLOT_RECYCLE = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/recycle")
        .build();

    public static final UITexture OVERLAY_SLOT_ROD_1 = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/rod_1")
        .build();

    public static final UITexture OVERLAY_SLOT_ROD_2 = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/rod_2")
        .build();

    public static final UITexture OVERLAY_SLOT_SLICE_SHAPE = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/slice_shape")
        .build();

    public static final UITexture OVERLAY_SLOT_SLICER_SLICED = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/slicer_sliced")
        .build();

    public static final UITexture OVERLAY_SLOT_SQUARE = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/square")
        .build();

    public static final UITexture OVERLAY_SLOT_UUA = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/uua")
        .build();

    public static final UITexture OVERLAY_SLOT_UUM = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/uum")
        .build();

    public static final UITexture OVERLAY_SLOT_VIAL_1 = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/vial_1")
        .build();

    public static final UITexture OVERLAY_SLOT_VIAL_2 = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/vial_2")
        .build();

    public static final UITexture OVERLAY_SLOT_WIREMILL = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/wiremill")
        .build();

    public static final UITexture OVERLAY_SLOT_CIRCUIT = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_slot/circuit")
        .build();

    public static final UITexture[] OVERLAY_SLOTS_NUMBER = IntStream.range(0, 12)
        .mapToObj(
            i -> UITexture.builder()
                .canApplyTheme()
                .fullImage()
                .location(GregTech.ID, "gui/overlay_slot/number_" + i)
                .build())
        .toList()
        .toArray(new UITexture[0]);

    // These textures are stored in the items area since they're doing double duty as a ghost outline icon for the
    // toolbox's broken tool animation. The texture atlas that handles item rendering expects its textures to be in
    // the textures/items/ folder and won't entertain other options.
    public static final UITexture OVERLAY_TOOLBOX_WRENCH = UITexture.builder()
        .location(GregTech.ID, "items/toolbox/toolbox_slot_wrench")
        .build();
    public static final UITexture OVERLAY_TOOLBOX_WIRE_CUTTER = UITexture.builder()
        .location(GregTech.ID, "items/toolbox/toolbox_slot_wire_cutter")
        .build();
    public static final UITexture OVERLAY_TOOLBOX_SCREWDRIVER = UITexture.builder()
        .location(GregTech.ID, "items/toolbox/toolbox_slot_screwdriver")
        .build();
    public static final UITexture OVERLAY_TOOLBOX_SOFT_MALLET = UITexture.builder()
        .location(GregTech.ID, "items/toolbox/toolbox_slot_soft_mallet")
        .build();
    public static final UITexture OVERLAY_TOOLBOX_HARD_HAMMER = UITexture.builder()
        .location(GregTech.ID, "items/toolbox/toolbox_slot_hard_hammer")
        .build();
    public static final UITexture OVERLAY_TOOLBOX_CROWBAR = UITexture.builder()
        .location(GregTech.ID, "items/toolbox/toolbox_slot_crowbar")
        .build();
    public static final UITexture OVERLAY_TOOLBOX_SOLDERING_IRON = UITexture.builder()
        .location(GregTech.ID, "items/toolbox/toolbox_slot_soldering_iron")
        .build();
    public static final UITexture OVERLAY_TOOLBOX_BATTERY = UITexture.builder()
        .location(GregTech.ID, "items/toolbox/toolbox_slot_battery")
        .build();

    public static final UITexture OVERLAY_SLOT_TURBINE = UITexture.builder()
        .location(GTPlusPlus.ID, "gui/overlay_slot/turbine")
        .fullImage()
        .canApplyTheme()
        .build();

    public static final UITexture OVERLAY_SLOT_BEE_DRONE = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_slot/bee_drone")
        .canApplyTheme()
        .fullImage()
        .build();
    public static final UITexture OVERLAY_SLOT_BEE_QUEEN = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_slot/bee_queen")
        .canApplyTheme()
        .fullImage()
        .nonOpaque()
        .build();
    public static final UITexture OVERLAY_SLOT_APIARY_UPGRADE = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_slot/slot_upgrade")
        .canApplyTheme()
        .fullImage()
        .build();

    public static final UITexture OVERLAY_SLOT_MODULE = UITexture.builder()
        .location(MainMod.MOD_ID, "GUI/overlay_slot/module")
        .fullImage()
        .canApplyTheme()
        .build();

    public static final UITexture OVERLAY_SLOT_DISH = UITexture.builder()
        .location(MainMod.MOD_ID, "GUI/overlay_slot/dish")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture OVERLAY_SLOT_DNA_FLASK = UITexture.builder()
        .location(MainMod.MOD_ID, "GUI/overlay_slot/dna_flask")
        .fullImage()
        .canApplyTheme()
        .build();

    // endregion slot overlay

    // region progressbar

    public static final UITexture PROGRESSBAR_ARROW_STANDARD = fullImageColorableGT("progressbar/arrow");
    public static final SteamTexture PROGRESSBAR_ARROW_STEAM = SteamTexture.builder()
        .location("gui/progressbar/arrow_%s")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture PROGRESSBAR_ARROW_BBF = fullImageColorableGT("progressbar/arrow_bbf");
    public static final UITexture PROGRESSBAR_WINDMILL_GRINDSTONE = UITexture.builder()
        .location(GregTech.ID, "gui/progressbar/windmill_grindstone")
        .fullImage()
        .name(GTTextureIds.PROGRESSBAR_WINDMILL_GRINDSTONE)
        .build();
    public static final UITexture PROGRESSBAR_BOILER_HEAT = UITexture.builder()
        .location(GregTech.ID, "gui/progressbar/boiler_heat")
        .fullImage()
        .name(GTTextureIds.PROGRESSBAR_BOILER_HEAT)
        .build();
    public static final UITexture PROGRESSBAR_FUEL_STANDARD = UITexture.builder()
        .location(GregTech.ID, "gui/progressbar/fuel")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.PROGRESSBAR_FUEL_STANDARD)
        .build();
    public static final UITexture PROGRESSBAR_NANOCHIP_CALIBRATION = UITexture
        .fullImage(GregTech.ID, "gui/progressbar/nanochip_calibration");
    public static final SteamTexture PROGRESSBAR_FUEL_STEAM = SteamTexture.builder()
        .location("gui/progressbar/fuel_%s")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.PROGRESSBAR_FUEL_BRONZE, GTTextureIds.PROGRESSBAR_FUEL_STEEL, null)
        .build();
    public static final UITexture PROGRESSBAR_SIEVERT = UITexture.builder()
        .location(MainMod.MOD_ID, "GUI/progressbar/sievert")
        .fullImage()
        .build();
    public static final UITexture PROGRESSBAR_PURIFICATION_UNIT = UITexture.builder()
        .location(GregTech.ID, "gui/progressbar/water_purification_unit")
        .fullImage()
        .build();
    public static final UITexture PROGRESSBAR_GODFORGE_PLASMA = UITexture
        .fullImage(MODID, "gui/progressbar/godforge_plasma");
    public static final UITexture PROGRESSBAR_GODFORGE_MILESTONE_BACKGROUND = UITexture
        .fullImage(MODID, "gui/progressbar/godforge_progressbar_background");
    public static final UITexture PROGRESSBAR_GODFORGE_MILESTONE_BLUE = UITexture
        .fullImage(MODID, "gui/progressbar/godforge_progressbar_blue");
    public static final UITexture PROGRESSBAR_GODFORGE_MILESTONE_RED = UITexture
        .fullImage(MODID, "gui/progressbar/godforge_progressbar_red");
    public static final UITexture PROGRESSBAR_GODFORGE_MILESTONE_PURPLE = UITexture
        .fullImage(MODID, "gui/progressbar/godforge_progressbar_purple");
    public static final UITexture PROGRESSBAR_GODFORGE_MILESTONE_RAINBOW = UITexture
        .fullImage(MODID, "gui/progressbar/godforge_progressbar_rainbow");
    public static final UITexture PROGRESSBAR_GODFORGE_MILESTONE_BLUE_INVERTED = UITexture
        .fullImage(MODID, "gui/progressbar/godforge_progressbar_blue_inverted");
    public static final UITexture PROGRESSBAR_GODFORGE_MILESTONE_RED_INVERTED = UITexture
        .fullImage(MODID, "gui/progressbar/godforge_progressbar_red_inverted");
    public static final UITexture PROGRESSBAR_GODFORGE_MILESTONE_PURPLE_INVERTED = UITexture
        .fullImage(MODID, "gui/progressbar/godforge_progressbar_purple_inverted");
    public static final UITexture PROGRESSBAR_GODFORGE_MILESTONE_RAINBOW_INVERTED = UITexture
        .fullImage(MODID, "gui/progressbar/godforge_progressbar_rainbow_inverted");
    public static final UITexture PROGRESSBAR_ARROW_MULTIPLE = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/arrow_multiple")
        .build();

    public static final UITexture PROGRESSBAR_ASSEMBLE = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/assemble")
        .build();

    public static final UITexture PROGRESSBAR_ASSEMBLY_LINE_1 = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/assemblyline_1")
        .build();

    public static final UITexture PROGRESSBAR_ASSEMBLY_LINE_2 = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/assemblyline_2")
        .build();
    public static final UITexture PROGRESSBAR_ASSEMBLY_LINE_3 = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/assemblyline_3")
        .build();
    public static final UITexture PROGRESSBAR_BATH = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/bath")
        .build();
    public static final UITexture PROGRESSBAR_BENDING = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/bending")
        .build();
    public static final UITexture PROGRESSBAR_BOILER_STEAM = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/boiler_steam")
        .build();
    public static final UITexture PROGRESSBAR_BOILER_WATER = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/boiler_water")
        .build();
    public static final UITexture PROGRESSBAR_CANNER = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/canner")
        .build();
    public static final UITexture PROGRESSBAR_CIRCUIT_ASSEMBLER = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/circuit_assembler")
        .build();
    public static final UITexture PROGRESSBAR_COMPRESS = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/compress")
        .build();
    public static final SteamTexture PROGRESSBAR_COMPRESS_STEAM = SteamTexture.builder()
        .location("gui/progressbar/compress_%s")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture PROGRESSBAR_CUT = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/cut")
        .build();
    public static final UITexture PROGRESSBAR_EXTRACT = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/extract")
        .build();
    public static final SteamTexture PROGRESSBAR_EXTRACT_STEAM = SteamTexture.builder()
        .location("gui/progressbar/extract_%s")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture PROGRESSBAR_EXTRUDE = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/extrude")
        .build();
    public static final UITexture PROGRESSBAR_FISHING = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/fishing")
        .build();
    public static final UITexture PROGRESSBAR_HAMMER = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/hammer")
        .build();
    public static final SteamTexture PROGRESSBAR_HAMMER_STEAM = SteamTexture.builder()
        .location("gui/progressbar/hammer_%s")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture PROGRESSBAR_HAMMER_BASE = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/hammer_base")
        .build();
    public static final UITexture PROGRESSBAR_LATHE = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/lathe")
        .build();
    public static final UITexture PROGRESSBAR_LATHE_BASE = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/lathe_base")
        .build();
    public static final UITexture PROGRESSBAR_MACERATE = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/macerate")
        .build();
    public static final SteamTexture PROGRESSBAR_MACERATE_STEAM = SteamTexture.builder()
        .location("gui/progressbar/macerate_%s")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture PROGRESSBAR_MAGNET = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/magnet")
        .build();
    public static final UITexture PROGRESSBAR_MIXER = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/mixer")
        .build();
    public static final UITexture PROGRESSBAR_RECYCLE = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/recycle")
        .build();
    public static final UITexture PROGRESSBAR_SIFT = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/sift")
        .build();
    public static final UITexture PROGRESSBAR_SLICE = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/slice")
        .build();
    public static final UITexture PROGRESSBAR_STORED_EU = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/stored_eu")
        .build();
    public static final UITexture PROGRESSBAR_WIREMILL = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/wiremill")
        .build();
    public static final UITexture PROGRESSBAR_FLOCCULATION = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/flocculation")
        .build();
    public static final UITexture PROGRESSBAR_CLARIFIER = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/clarifier")
        .build();
    public static final UITexture PROGRESSBAR_PH_NEUTRALIZATION = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/phneutralization")
        .build();
    public static final UITexture PROGRESSBAR_OZONATION = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/ozonation")
        .build();
    public static final UITexture PROGRESSBAR_PLASMA_HEATER = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/water_plasma_heater")
        .build();
    public static final UITexture PROGRESSBAR_UV_TREATMENT = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/uvtreatment")
        .build();
    public static final UITexture PROGRESSBAR_STEAM_FILL = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/steam_fill")
        .build();
    public static final UITexture PROGRESSBAR_STEAM_FILL_STEEL = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/steam_fill_steel")
        .build();
    public static final UITexture PROGRESSBAR_NAME_REMOVER = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/progressbar/name_remover")
        .build();
    public static final UITexture PROGRESSBAR_FLUID_REACTOR = UITexture.builder()
        .canApplyTheme()
        .fullImage()
        .location(GTPlusPlus.ID, "gui/progressbar/fluid_reactor")
        .build();

    public static final UITexture STEAM_GAUGE_BG = UITexture.builder()
        .fullImage()
        .location(GregTech.ID, "gui/background/steam_dial")
        .build();
    public static final UITexture STEAM_GAUGE_BG_STEEL = UITexture.builder()
        .fullImage()
        .location(GregTech.ID, "gui/background/steam_dial_steel")
        .name(GTTextureIds.PICTURE_STEAM_GAUGE_STEEL)
        .build();

    public static final UITexture PROGRESSBAR_TESLA_TOWER_CURRENT = UITexture
        .fullImage(MODID, "gui/tesla_tower_current");

    public static final UITexture PROGRESSBAR_METER_MINT = UITexture.builder()
        .location(GregTech.ID, "gui/progressbar/meter_mint")
        .fullImage()
        .build();
    public static final UITexture PROGRESSBAR_METER_ORANGE = UITexture.builder()
        .location(GregTech.ID, "gui/progressbar/meter_orange")
        .fullImage()
        .build();
    public static final UITexture PROGRESSBAR_METER_ROSE = UITexture.builder()
        .location(GregTech.ID, "gui/progressbar/meter_rose")
        .fullImage()
        .build();

    // endregion progressbar

    // region button

    public static final UITexture BUTTON_STANDARD = UITexture.builder()
        .location(GregTech.ID, "gui/button/standard")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .name(GTTextureIds.BUTTON_STANDARD)
        .build();
    public static final UITexture BUTTON_STANDARD_LIGHT_16x16 = UITexture.builder()
        .location(MODID, "gui/button/standard_light_16x16")
        .imageSize(16, 16)
        .adaptable(1)
        .canApplyTheme()
        .build();
    public static final SteamTexture BUTTON_STEAM = SteamTexture.builder()
        .location("gui/button/%s")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .name(GTTextureIds.BUTTON_STEAM)
        .build();
    public static final UITexture BUTTON_STANDARD_PRESSED = UITexture.builder()
        .location(GregTech.ID, "gui/button/standard_pressed")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .name(GTTextureIds.BUTTON_STANDARD_PRESSED)
        .build();
    public static final UITexture BUTTON_STANDARD_DISABLED = UITexture.builder()
        .location(GregTech.ID, "gui/button/standard_disabled")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .build();
    public static final UITexture TOGGLE_BUTTON_STANDARD_DISABLED = UITexture.builder()
        .location(GregTech.ID, "gui/button/standard_toggle_disabled")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .build();
    public static final SteamTexture BUTTON_STEAM_PRESSED = SteamTexture.builder()
        .location("gui/button/%s_pressed")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .name(GTTextureIds.BUTTON_STEAM_PRESSED)
        .build();
    public static final UITexture BUTTON_FOUNDRY = UITexture.builder()
        .location(GregTech.ID, "gui/button/foundry")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .name(GTTextureIds.BUTTON_FOUNDRY)
        .build();

    public static final UITexture BUTTON_NANOCHIP = UITexture.builder()
        .location(GregTech.ID, "gui/button/nanochip")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .name(GTTextureIds.BUTTON_NANOCHIP)
        .build();

    public static final UITexture BUTTON_FOUNDRY_PRESSED = UITexture.builder()
        .location(GregTech.ID, "gui/button/foundry_pressed")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .name(GTTextureIds.BUTTON_FOUNDRY_PRESSED)
        .build();

    public static final UITexture BUTTON_NANOCHIP_PRESSED = UITexture.builder()
        .location(GregTech.ID, "gui/button/nanochip_pressed")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .name(GTTextureIds.BUTTON_NANOCHIP_PRESSED)
        .build();

    public static final UITexture BUTTON_COVER_TAB_NORMAL_STANDARD = UITexture.builder()
        .location(GregTech.ID, "gui/tab/cover_normal")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.BUTTON_COVER_TAB_NORMAL_STANDARD)
        .build();
    public static final UITexture BUTTON_COVER_TAB_HIGHLIGHT_STANDARD = UITexture.builder()
        .location(GregTech.ID, "gui/tab/cover_highlight")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.BUTTON_COVER_TAB_HIGHLIGHT_STANDARD)
        .build();
    public static final UITexture BUTTON_COVER_TAB_DISABLED_STANDARD = UITexture.builder()
        .location(GregTech.ID, "gui/tab/cover_disabled")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.BUTTON_COVER_TAB_DISABLED_STANDARD)
        .build();
    public static final SteamTexture BUTTON_COVER_TAB_NORMAL_STEAM = SteamTexture.builder()
        .location("gui/tab/cover_%s_normal")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.BUTTON_COVER_TAB_NORMAL_STEAM)
        .build();
    public static final SteamTexture BUTTON_COVER_TAB_HIGHLIGHT_STEAM = SteamTexture.builder()
        .location("gui/tab/cover_%s_highlight")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.BUTTON_COVER_TAB_HIGHLIGHT_STEAM)
        .build();
    public static final SteamTexture BUTTON_COVER_TAB_DISABLED_STEAM = SteamTexture.builder()
        .location("gui/tab/cover_%s_disabled")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.BUTTON_COVER_TAB_DISABLED_STEAM)
        .build();

    public static final UITexture BUTTON_SPACE_32x16 = UITexture.fullImage(MODID, "gui/button/purple");
    public static final UITexture BUTTON_SPACE_PRESSED_32x16 = UITexture.fullImage(MODID, "gui/button/purple_pressed");
    public static final UITexture BUTTON_BOXED_CHECKMARK_18x18 = UITexture
        .fullImage(MODID, "gui/button/boxed_checkmark");
    public static final UITexture BUTTON_BOXED_EXCLAMATION_POINT_18x18 = UITexture
        .fullImage(MODID, "gui/button/boxed_exclamation_point");

    // endregion button

    // region button overlay

    public static final UITexture OVERLAY_BUTTON_ALLOW_INPUT = fullImageGT("overlay_button/allow_input");
    public static final UITexture OVERLAY_BUTTON_ALLOW_OUTPUT = fullImageGT("overlay_button/allow_output");
    public static final UITexture OVERLAY_BUTTON_BLACKLIST = fullImageGT("overlay_button/blacklist");
    public static final UITexture OVERLAY_BUTTON_BLOCK_INPUT = fullImageGT("overlay_button/block_input");
    public static final UITexture OVERLAY_BUTTON_BLOCK_OUTPUT = fullImageGT("overlay_button/block_output");
    public static final UITexture OVERLAY_BUTTON_CHECKMARK = fullImageGT("overlay_button/checkmark");
    public static final UITexture OVERLAY_BUTTON_CROSS = fullImageGT("overlay_button/cross");
    public static final UITexture OVERLAY_BUTTON_DIRECTIONAL_OFF = fullImageGT("overlay_button/directional_off");
    public static final UITexture OVERLAY_BUTTON_DIRECTIONAL_ON = fullImageGT("overlay_button/directional_on");
    public static final UITexture OVERLAY_BUTTON_EXPORT = fullImageGT("overlay_button/export");
    public static final UITexture OVERLAY_BUTTON_HOURGLASS = fullImageGT("overlay_button/hourglass");
    public static final UITexture OVERLAY_BUTTON_IMPORT = fullImageGT("overlay_button/import");
    public static final UITexture OVERLAY_BUTTON_POWER_SWITCH_ON = fullImageGT("overlay_button/power_switch_on");
    public static final UITexture OVERLAY_BUTTON_POWER_SWITCH_OFF = fullImageGT("overlay_button/power_switch_off");
    public static final UITexture OVERLAY_BUTTON_POWER_SWITCH_DISABLED = fullImageGT(
        "overlay_button/power_switch_disabled");
    public static final UITexture OVERLAY_BUTTON_PROGRESS = fullImageGT("overlay_button/progress");
    public static final UITexture OVERLAY_BUTTON_REDSTONE_OFF = fullImageGT("overlay_button/redstone_off");
    public static final UITexture OVERLAY_BUTTON_REDSTONE_ON = fullImageGT("overlay_button/redstone_on");
    public static final UITexture OVERLAY_BUTTON_SCREWDRIVER = fullImageGT("overlay_button/screwdriver");
    public static final UITexture OVERLAY_BUTTON_USE_PROCESSING_STATE = fullImageGT(
        "overlay_button/use_processing_state");
    public static final UITexture OVERLAY_BUTTON_USE_INVERTED_PROCESSING_STATE = fullImageGT(
        "overlay_button/use_inverted_processing_state");
    public static final UITexture OVERLAY_BUTTON_WHITELIST = fullImageGT("overlay_button/whitelist");
    public static final UITexture OVERLAY_BUTTON_GATE_AND = fullImageGT("overlay_button/gate_and");
    public static final UITexture OVERLAY_BUTTON_GATE_NAND = fullImageGT("overlay_button/gate_nand");
    public static final UITexture OVERLAY_BUTTON_GATE_OR = fullImageGT("overlay_button/gate_or");
    public static final UITexture OVERLAY_BUTTON_GATE_NOR = fullImageGT("overlay_button/gate_nor");
    public static final UITexture OVERLAY_BUTTON_ANALOG = fullImageGT("overlay_button/analog");
    public static final UITexture OVERLAY_BUTTON_PLUS_SMALL = UITexture
        .fullImage(GregTech.ID, "gui/overlay_button/plus_small");
    public static final UITexture OVERLAY_BUTTON_PLUS_LARGE = UITexture
        .fullImage(GregTech.ID, "gui/overlay_button/plus_large");
    public static final UITexture OVERLAY_BUTTON_RESIZE_PANEL = fullImageGT("overlay_button/resize_panel");

    public static final UITexture OVERLAY_BUTTON_WIRELESS_ON = fullImage(
        Mods.ModIDs.KEKZ_TECH,
        "gui/overlay_button/wireless_on");
    public static final UITexture OVERLAY_BUTTON_WIRELESS_OFF = fullImage(
        Mods.ModIDs.KEKZ_TECH,
        "gui/overlay_button/wireless_off");
    public static final UITexture OVERLAY_BUTTON_WIRELESS_DISABLED = fullImage(
        Mods.ModIDs.KEKZ_TECH,
        "gui/overlay_button/wireless_off_disabled");
    public static final UITexture OVERLAY_BUTTON_WIRELESS_REBALANCE = fullImage(
        Mods.ModIDs.KEKZ_TECH,
        "gui/overlay_button/wireless_rebalance");
    public static final UITexture TT_OVERLAY_BUTTON_POWER_SWITCH_ON = UITexture.builder()
        .location(MODID, "gui/overlay_button/power_switch_on")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture TT_OVERLAY_BUTTON_POWER_SWITCH_OFF = UITexture.builder()
        .location(MODID, "gui/overlay_button/power_switch_off")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture TT_OVERLAY_BUTTON_POWER_SWITCH_DISABLED = UITexture
        .fullImage(MODID, "gui/overlay_button/power_switch_disabled");
    public static final UITexture TT_OVERLAY_BUTTON_ARROW_BLUE_UP = UITexture
        .fullImage(MODID, "gui/overlay_button/arrow_blue_up");
    public static final UITexture TT_OVERLAY_BUTTON_BATTERY_ON = UITexture
        .fullImage(MODID, "gui/overlay_button/battery_on");
    public static final UITexture TT_OVERLAY_BUTTON_BATTERY_OFF = UITexture
        .fullImage(MODID, "gui/overlay_button/battery_off");
    public static final UITexture TT_OVERLAY_BUTTON_FLAG = UITexture.fullImage(MODID, "gui/overlay_button/flag");
    public static final UITexture TT_OVERLAY_BUTTON_HEART = UITexture.fullImage(MODID, "gui/overlay_button/heart");
    public static final UITexture TT_OVERLAY_BUTTON_RAINBOW_SPIRAL = UITexture
        .fullImage(MODID, "gui/overlay_button/rainbow_spiral");
    public static final UITexture TT_OVERLAY_BUTTON_STATISTICS = UITexture
        .fullImage(MODID, "gui/overlay_button/statistics");
    public static final UITexture TT_OVERLAY_BUTTON_HEAT_ON = UITexture.builder()
        .location(MODID, "gui/overlay_button/heat_on")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture TT_OVERLAY_BUTTON_HEAT_OFF = UITexture.builder()
        .location(MODID, "gui/overlay_button/heat_off")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture TT_OVERLAY_BUTTON_INPUT_SEPARATION = UITexture
        .fullImage(MODID, "gui/overlay_button/input_separation_on");
    public static final UITexture TT_OVERLAY_BUTTON_INPUT_SEPARATION_OFF = UITexture
        .fullImage(MODID, "gui/overlay_button/input_separation_off");
    public static final UITexture TT_OVERLAY_BUTTON_BATCH_MODE = UITexture
        .fullImage(MODID, "gui/overlay_button/batch_mode_on");
    public static final UITexture TT_OVERLAY_BUTTON_BATCH_MODE_OFF = UITexture
        .fullImage(MODID, "gui/overlay_button/batch_mode_off");
    public static final UITexture TT_OVERLAY_BUTTON_LOAF_MODE = UITexture
        .fullImage(MODID, "gui/overlay_button/loaf_mode_on");
    public static final UITexture TT_OVERLAY_BUTTON_LOAF_MODE_OFF = UITexture
        .fullImage(MODID, "gui/overlay_button/loaf_mode_off");
    public static final UITexture TT_OVERLAY_BUTTON_RECIPE_LOCKED = UITexture
        .fullImage(MODID, "gui/overlay_button/recipe_locked");
    public static final UITexture TT_OVERLAY_BUTTON_RECIPE_UNLOCKED = UITexture
        .fullImage(MODID, "gui/overlay_button/recipe_unlocked");
    public static final UITexture TT_OVERLAY_BUTTON_VOIDING_OFF = UITexture
        .fullImage(MODID, "gui/overlay_button/voiding_disabled");
    public static final UITexture TT_OVERLAY_BUTTON_VOIDING_ITEMS = UITexture
        .fullImage(MODID, "gui/overlay_button/voiding_items");
    public static final UITexture TT_OVERLAY_BUTTON_VOIDING_FLUIDS = UITexture
        .fullImage(MODID, "gui/overlay_button/voiding_fluids");
    public static final UITexture TT_OVERLAY_BUTTON_VOIDING_BOTH = UITexture
        .fullImage(MODID, "gui/overlay_button/voiding_both");
    public static final UITexture TT_OVERLAY_BUTTON_STRUCTURE_CHECK = UITexture
        .fullImage(MODID, "gui/overlay_button/structure_check_on");
    public static final UITexture TT_OVERLAY_BUTTON_STRUCTURE_CHECK_OFF = UITexture
        .fullImage(MODID, "gui/overlay_button/structure_check_off");
    public static final UITexture TT_OVERLAY_BUTTON_FURNACE_MODE = UITexture
        .fullImage(MODID, "gui/overlay_button/furnace_mode_on");
    public static final UITexture TT_OVERLAY_BUTTON_FURNACE_MODE_OFF = UITexture
        .fullImage(MODID, "gui/overlay_button/furnace_mode_off");
    public static final UITexture TT_OVERLAY_BUTTON_POWER_PANEL = UITexture
        .fullImage(MODID, "gui/overlay_button/power_panel");
    public static final UITexture TT_OVERLAY_CYCLIC_BLUE = UITexture.fullImage(MODID, "gui/overlay_button/cyclic_blue");
    public static final UITexture TT_OVERLAY_EJECTION_LOCKED = UITexture
        .fullImage(MODID, "gui/overlay_button/eject_disabled");
    public static final UITexture TT_OVERLAY_EJECTION_ON = UITexture.fullImage(MODID, "gui/overlay_button/eject");
    public static final UITexture[] TT_OVERLAY_BUTTON_UNCERTAINTY = IntStream.range(0, 16)
        .mapToObj(
            i -> UITexture.builder()
                .location(MODID, "gui/overlay_button/uncertainty/" + i)
                .fullImage()
                .canApplyTheme()
                .build())
        .toArray(UITexture[]::new);

    public static final UITexture TT_BUTTON_CELESTIAL_32x32 = UITexture.builder()
        .location(MODID, "gui/button/celestial")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.BUTTON_GORGE)
        .build();

    public static final UITexture OVERLAY_BUTTON_POWER_PASS_ON = UITexture
        .fullImage(MODID, "gui/overlay_button/power_pass_on");
    public static final UITexture OVERLAY_BUTTON_POWER_PASS_OFF = UITexture
        .fullImage(MODID, "gui/overlay_button/power_pass_off");
    public static final UITexture OVERLAY_BUTTON_POWER_PASS_DISABLED = UITexture
        .fullImage(MODID, "gui/overlay_button/power_pass_disabled");
    public static final UITexture OVERLAY_BUTTON_EDIT_PARAMETERS_ENABLED = UITexture
        .fullImage(GTNHIntergalactic.ID, "gui/overlay_button/options");
    public static final UITexture OVERLAY_BUTTON_EDIT_PARAMETERS_DISABLED = UITexture
        .fullImage(GTNHIntergalactic.ID, "gui/overlay_button/options_disabled");
    public static final UITexture OVERLAY_BUTTON_ASSEMBLER_MODE = UITexture
        .fullImage("goodgenerator", "gui/overlay_button/assembler_mode");
    public static final UITexture OVERLAY_BUTTON_PRECISE_MODE = UITexture
        .fullImage("goodgenerator", "gui/overlay_button/precise_mode");
    public static final UITexture OVERLAY_BUTTON_AUTOOUTPUT_ITEM = UITexture.builder()
        .nonOpaque()
        .canApplyTheme()
        .fullImage()
        .location(GregTech.ID, "gui/overlay_button/autooutput_item")
        .build();
    public static final UITexture OVERLAY_BUTTON_AUTOPULL_ME = UITexture
        .fullImage(GregTech.ID, "gui/overlay_button/auto_pull_me");
    public static final UITexture OVERLAY_BUTTON_AUTOPULL_ME_DISABLED = UITexture
        .fullImage(GregTech.ID, "gui/overlay_button/auto_pull_me_disabled");

    public static final UITexture OVERLAY_BUTTON_ONE_STACK_LIMIT = UITexture
        .fullImage(GregTech.ID, "gui/overlay_button/one_stack_limit");
    public static final UITexture OVERLAY_BUTTON_LMA_ANIMATION_ON = UITexture
        .fullImage(GregTech.ID, "gui/overlay_button/lma_animation_on");
    public static final UITexture OVERLAY_BUTTON_LMA_ANIMATION_OFF = UITexture
        .fullImage(GregTech.ID, "gui/overlay_button/lma_animation_off");
    public static final UITexture FOUNDRY_CALCULATOR = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_button/foundry_calculator")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture TT_OVERLAY_BUTTON_WHITELIST = UITexture.builder()
        .location(gtnhintergalactic.GTNHIntergalactic.MODID, "gui/overlay_button/whitelist")
        .imageSize(16, 16)
        .build();
    public static final UITexture TT_OVERLAY_BUTTON_BLACKLIST = UITexture.builder()
        .location(gtnhintergalactic.GTNHIntergalactic.MODID, "gui/overlay_button/blacklist")
        .imageSize(16, 16)
        .build();
    public static final UITexture TT_OVERLAY_BUTTON_CALCULATOR = UITexture
        .fullImage(MODID, "gui/overlay_button/calculator");
    public static final UITexture TT_OVERLAY_BUTTON_UTILITY_PANEL = UITexture
        .fullImage(MODID, "gui/overlay_button/asteroid");
    public static final UITexture TT_OVERLAY_BUTTON_FILTER_NO_DRONE = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_button/disable")
        .imageSize(16, 16)
        .build();
    public static final UITexture TT_OVERLAY_BUTTON_TARGET_ASTEROID = UITexture.builder()
        .location(MODID, "gui/overlay_button/target_asteroid")
        .imageSize(16, 16)
        .build();
    public static final UITexture TT_OVERLAY_BUTTON_CALCULATE = UITexture
        .fullImage(MODID, "gui/overlay_button/calculate");
    public static final UITexture TT_OVERLAY_BUTTON_TRASH_CAN = UITexture
        .fullImage(MODID, "gui/overlay_button/trash_can");
    public static final UITexture TT_OVERLAY_BUTTON_TRASH_CAN_HOVER = UITexture
        .fullImage(MODID, "gui/overlay_button/trash_can_hover");

    public static final UITexture OVERLAY_BUTTON_FINITE_MODE_PANEL = UITexture
        .fullImage(GregTech.ID, "gui/overlay_button/finite_mode_panel");

    public static final UITexture OVERLAY_BUTTON_FINITE_MODE_ON = UITexture
        .fullImage(GregTech.ID, "gui/overlay_button/finite_mode_on");

    public static final UITexture OVERLAY_BUTTON_FINITE_MODE_OFF = UITexture
        .fullImage(GregTech.ID, "gui/overlay_button/finite_mode_off");

    public static final UITexture OVERLAY_SLOT_PATTERN_ME = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_slot/pattern_me")
        .nonOpaque()
        .build();
    public static final UITexture OVERLAY_BUTTON_PATTERN_OPTIMIZE = UITexture
        .fullImage(GregTech.ID, "gui/overlay_button/pattern_optimize");
    public static final UITexture OVERLAY_BUTTON_X2 = UITexture.fullImage(GregTech.ID, "gui/overlay_button/x2");
    public static final UITexture OVERLAY_BUTTON_CRIB_ORDER_NORMAL = UITexture
        .fullImage(GregTech.ID, "gui/overlay_button/crib_order_normal");
    public static final UITexture OVERLAY_BUTTON_CRIB_ORDER_REVERSED = UITexture
        .fullImage(GregTech.ID, "gui/overlay_button/crib_order_reversed");
    public static final UITexture OVERLAY_BUTTON_CRIB_ORDER_RANDOM = UITexture
        .fullImage(GregTech.ID, "gui/overlay_button/crib_order_random");

    public static final UITexture OVERLAY_BUTTON_EMIT_ENERGY = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_button/emit_energy")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture OVERLAY_BUTTON_EMIT_REDSTONE = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_button/emit_redstone")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture OVERLAY_BUTTON_INVERT_REDSTONE = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_button/invert_redstone")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture OVERLAY_BUTTON_STOCKING_MODE = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_button/stocking_mode")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture OVERLAY_BUTTON_SORTING_MODE = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_button/sorting_mode")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture OVERLAY_BUTTON_NBT = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_button/nbt")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture OVERLAY_BUTTON_INVERT_FILTER = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_button/invert_filter")
        .fullImage()
        .canApplyTheme()
        .build();

    public static final UITexture OVERLAY_BUTTON_CRYOTHEUM_ON = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_button/mvf_cryo_on")
        .fullImage()
        .canApplyTheme()
        .build();

    public static final UITexture OVERLAY_BUTTON_PYROTHEUM_ON = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_button/mebf_pyro_on")
        .fullImage()
        .canApplyTheme()
        .build();

    public static final UITexture OVERLAY_BUTTON_CRYOTHEUM_OFF = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_button/mvf_cryo_off")
        .fullImage()
        .canApplyTheme()
        .build();

    public static final UITexture OVERLAY_BUTTON_PYROTHEUM_OFF = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_button/mebf_pyro_off")
        .fullImage()
        .canApplyTheme()
        .build();

    public static final UITexture OVERLAY_BUTTON_SIDE_SELECTION_LEFT = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_button/side_selection_left")
        .fullImage()
        .canApplyTheme()
        .nonOpaque()
        .build();

    public static final UITexture OVERLAY_BUTTON_SIDE_SELECTION_UP = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_button/side_selection_up")
        .fullImage()
        .canApplyTheme()
        .nonOpaque()
        .build();

    public static final UITexture OVERLAY_BUTTON_SIDE_SELECTION_RIGHT = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_button/side_selection_right")
        .fullImage()
        .canApplyTheme()
        .nonOpaque()
        .build();

    public static final UITexture OVERLAY_BUTTON_SIDE_SELECTION_DOWN = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_button/side_selection_down")
        .fullImage()
        .canApplyTheme()
        .nonOpaque()
        .build();
    public static final UITexture OVERLAY_BUTTON_SIDE_SELECTION_BACK = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_button/side_selection_back")
        .fullImage()
        .canApplyTheme()
        .nonOpaque()
        .build();

    public static final UITexture OVERLAY_BUTTON_CYCLIC = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_button/cyclic")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture OVERLAY_BUTTON_SHUFFLE = UITexture.builder()
        .location(GregTech.ID, "gui/overlay_button/shuffle")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture TT_PICTURE_UNCERTAINTY_ASSIST_OFF = UITexture.builder()
        .location(MODID, "gui/overlay_button/uncertainty_assist_off")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture TT_PICTURE_UNCERTAINTY_ASSIST_ON = UITexture.builder()
        .location(MODID, "gui/overlay_button/uncertainty_assist_on")
        .fullImage()
        .canApplyTheme()
        .build();
    // endregion button overlay

    // region picture

    public static final UITexture PICTURE_GT_LOGO_STANDARD = UITexture.builder()
        .location(GregTech.ID, "gui/picture/gt_logo_standard")
        .canApplyTheme()
        .fullImage()
        .name(GTTextureIds.PICTURE_GT_LOGO_STANDARD)
        .build();
    public static final UITexture PICTURE_GT_LOGO_GRAY = UITexture.builder()
        .location(GregTech.ID, "gui/picture/gt_logo_gray")
        .fullImage()
        .build();
    public static final SteamTexture PICTURE_GT_LOGO_STEAM = SteamTexture.builder()
        .location("gui/picture/gt_logo_%s")
        .fullImage()
        .name(GTTextureIds.PICTURE_GT_LOGO_STEAM)
        .build();
    public static final UITexture TT_PICTURE_TECTECH_LOGO_DARK = UITexture.builder()
        .location(MODID, "gui/picture/tectech_logo_dark")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture TT_PICTURE_TECTECH_LOGO = UITexture.builder()
        .location(MODID, "gui/picture/tectech_logo")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.PICTURE_TECTECH_LOGO)
        .build();
    public static final UITexture PICTURE_INTERGALACTIC_LOGO = UITexture.builder()
        .location(GTNHIntergalactic.ID, "gui/picture/space_elevator_logo")
        .fullImage()
        .name(GTTextureIds.PICTURE_INTERGALACTIC_LOGO)
        .build();
    public static final UITexture PICTURE_GODFORGE_LOGO = UITexture.fullImage(MODID, "gui/picture/gorge_logo");
    public static final UITexture PICTURE_BARTWORKS_LOGO_STANDARD = UITexture.builder()
        .location(MainMod.MOD_ID, "GUI/picture/bw_logo_47x20")
        .fullImage()
        .canApplyTheme()
        .name(GTTextureIds.PICTURE_BW_LOGO_STANDARD)
        .build();
    public static final UITexture PICTURE_EXOFOUNDRY_LOGO = UITexture.builder()
        .location(GregTech.ID, "gui/picture/exofoundry_logo")
        .fullImage()
        .name(GTTextureIds.PICTURE_LOGO_EXOFOUNDRY)
        .build();
    public static final UITexture PICTURE_NANOCHIP_LOGO = UITexture.builder()
        .location(GregTech.ID, "gui/picture/nanochip_logo")
        .fullImage()
        .name(GTTextureIds.PICTURE_LOGO_NANOCHIP)
        .build();

    public static final UITexture PICTURE_NANOCHIP_ARROW = UITexture.builder()
        .location(GregTech.ID, "gui/picture/nanochip_arrow")
        .fullImage()
        .build();

    public static final UITexture PICTURE_TRANSPARENT = UITexture.builder()
        .location(GregTech.ID, "gui/picture/transparent")
        .fullImage()
        .build();
    public static final UITexture INFORMATION_SYMBOL = UITexture.builder()
        .location(GregTech.ID, "gui/picture/information_symbol")
        .fullImage()
        .build();
    // ripped from mui1
    public static final UITexture INFORMATION_BUBBLE = UITexture.builder()
        .location(GregTech.ID, "gui/picture/information_bubble")
        .fullImage()
        .build();

    public static final UITexture PICTURE_SIEVERT_CONTAINER = UITexture.builder()
        .location(MainMod.MOD_ID, "GUI/picture/sievert_container")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture PICTURE_DECAY_TIME_CONTAINER = UITexture.builder()
        .location(MainMod.MOD_ID, "GUI/picture/decay_time_container")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture PICTURE_DECAY_TIME_INSIDE = UITexture.builder()
        .location(MainMod.MOD_ID, "GUI/picture/decay_time_inside")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture PICTURE_RADIATION_SHUTTER_FRAME = UITexture.builder()
        .location(MainMod.MOD_ID, "GUI/picture/radiation_shutter_frame")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture PICTURE_RADIATION_SHUTTER_INSIDE = UITexture.builder()
        .location(MainMod.MOD_ID, "GUI/picture/radiation_shutter_inside")
        .adaptable(1, 1, 1, 1)
        .canApplyTheme()
        .build();
    public static final UITexture EXOFOUNDRY_BASE = UITexture.builder()
        .location(GregTech.ID, "gui/picture/exofoundry_base")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture EXOFOUNDRY_UNSET = UITexture.builder()
        .location(GregTech.ID, "gui/picture/exofoundry_unset")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture EXOFOUNDRY_HR = UITexture.builder()
        .location(GregTech.ID, "gui/picture/exofoundry_heliocast_reinforcement")
        .fullImage()
        .canApplyTheme()
        .build();

    public static final UITexture WATER_PURIFICATION_ONLINE = UITexture.builder()
        .location(GregTech.ID, "gui/picture/water_purification_online")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture WATER_PURIFICATION_IDLE = UITexture.builder()
        .location(GregTech.ID, "gui/picture/water_purification_idle")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture WATER_PURIFICATION_OFFLINE = UITexture.builder()
        .location(GregTech.ID, "gui/picture/water_purification_offline")
        .fullImage()
        .canApplyTheme()
        .build();

    public static final UITexture EXOFOUNDRY_HC = UITexture.builder()
        .location(GregTech.ID, "gui/picture/exofoundry_hypercooler")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture EXOFOUNDRY_TDS = UITexture.builder()
        .location(GregTech.ID, "gui/picture/exofoundry_tds")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture EXOFOUNDRY_EFF_OC = UITexture.builder()
        .location(GregTech.ID, "gui/picture/exofoundry_efficient_oc")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture EXOFOUNDRY_ECB = UITexture.builder()
        .location(GregTech.ID, "gui/picture/exofoundry_extra_casting_basins")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture EXOFOUNDRY_SLC = UITexture.builder()
        .location(GregTech.ID, "gui/picture/exofoundry_streamlined_casters")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture EXOFOUNDRY_PES = UITexture.builder()
        .location(GregTech.ID, "gui/picture/exofoundry_power_efficient_subsystems")
        .fullImage()
        .canApplyTheme()
        .build();

    public static final UITexture EXOFOUNDRY_PAIR_PES_EOC = UITexture.builder()
        .location(GregTech.ID, "gui/picture/exofoundry_pes_eoc_pair")
        .fullImage()
        .canApplyTheme()
        .nonOpaque()
        .build();
    public static final UITexture EXOFOUNDRY_PAIR_ECB_SLC = UITexture.builder()
        .location(GregTech.ID, "gui/picture/exofoundry_ecb_slc_pair")
        .fullImage()
        .canApplyTheme()
        .nonOpaque()
        .build();
    public static final UITexture EXOFOUNDRY_PAIR_UC_HC = UITexture.builder()
        .location(GregTech.ID, "gui/picture/exofoundry_uc_hc_pair")
        .fullImage()
        .canApplyTheme()
        .nonOpaque()
        .build();
    public static final UITexture EXOFOUNDRY_PAIR_HR_SELF = UITexture.builder()
        .location(GregTech.ID, "gui/picture/exofoundry_hr_self_pair")
        .fullImage()
        .canApplyTheme()
        .nonOpaque()
        .build();
    public static final UITexture EXOFOUNDRY_PAIR_PES_EOC_ACTIVE = UITexture.builder()
        .location(GregTech.ID, "gui/picture/exofoundry_pes_eoc_pair_active")
        .fullImage()
        .canApplyTheme()
        .nonOpaque()
        .build();
    public static final UITexture EXOFOUNDRY_PAIR_ECB_SLC_ACTIVE = UITexture.builder()
        .location(GregTech.ID, "gui/picture/exofoundry_ecb_slc_pair_active")
        .fullImage()
        .canApplyTheme()
        .nonOpaque()
        .build();
    public static final UITexture EXOFOUNDRY_PAIR_UC_HC_ACTIVE = UITexture.builder()
        .location(GregTech.ID, "gui/picture/exofoundry_uc_hc_pair_active")
        .fullImage()
        .canApplyTheme()
        .nonOpaque()
        .build();
    public static final UITexture EXOFOUNDRY_PAIR_HR_SELF_ACTIVE = UITexture.builder()
        .location(GregTech.ID, "gui/picture/exofoundry_hr_self_pair_active")
        .fullImage()
        .canApplyTheme()
        .nonOpaque()
        .build();

    public static final UITexture PLASMA_COLLIDER_SLIDER_BG = UITexture.builder()
        .location(GregTech.ID, "gui/picture/plasma_collider_slider_bg")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .build();

    public static final UITexture PICTURE_GODFORGE_MILESTONE_CHARGE = UITexture
        .fullImage(MODID, "gui/picture/milestone_charge");
    public static final UITexture PICTURE_GODFORGE_MILESTONE_CONVERSION = UITexture
        .fullImage(MODID, "gui/picture/milestone_conversion");
    public static final UITexture PICTURE_GODFORGE_MILESTONE_CATALYST = UITexture
        .fullImage(MODID, "gui/picture/milestone_catalyst");
    public static final UITexture PICTURE_GODFORGE_MILESTONE_COMPOSITION = UITexture
        .fullImage(MODID, "gui/picture/milestone_composition");
    public static final UITexture PICTURE_GODFORGE_THANKS = UITexture.builder()
        .location(MODID, "gui/picture/thanks")
        .nonOpaque()
        .build();
    public static final UITexture PICTURE_GODFORGE_MILESTONE_CHARGE_GLOW = UITexture.builder()
        .location(MODID, "gui/picture/milestone_charge_glow")
        .nonOpaque()
        .build();
    public static final UITexture PICTURE_GODFORGE_MILESTONE_CONVERSION_GLOW = UITexture.builder()
        .location(MODID, "gui/picture/milestone_conversion_glow")
        .nonOpaque()
        .build();
    public static final UITexture PICTURE_GODFORGE_MILESTONE_CATALYST_GLOW = UITexture.builder()
        .location(MODID, "gui/picture/milestone_catalyst_glow")
        .nonOpaque()
        .build();
    public static final UITexture PICTURE_GODFORGE_MILESTONE_COMPOSITION_GLOW = UITexture.builder()
        .location(MODID, "gui/picture/milestone_composition_glow")
        .nonOpaque()
        .build();

    public static final UITexture PICTURE_INFO = fullImage(GregTech.ID, "gui/picture/information_round");

    public static final UITexture PICTURE_OVERLAY_BLUE = UITexture.builder()
        .location(MODID, "gui/picture/overlay_blue")
        .nonOpaque()
        .build();
    public static final UITexture PICTURE_OVERLAY_ORANGE = UITexture.builder()
        .location(MODID, "gui/picture/overlay_orange")
        .nonOpaque()
        .build();
    public static final UITexture PICTURE_OVERLAY_GREEN = UITexture.builder()
        .location(MODID, "gui/picture/overlay_green")
        .nonOpaque()
        .build();
    public static final UITexture PICTURE_OVERLAY_PURPLE = UITexture.builder()
        .location(MODID, "gui/picture/overlay_purple")
        .nonOpaque()
        .build();
    public static final UITexture PICTURE_OVERLAY_RED = UITexture.builder()
        .location(MODID, "gui/picture/overlay_red")
        .nonOpaque()
        .build();
    public static final UITexture PICTURE_RAINBOW_SQUARE = UITexture.fullImage(MODID, "gui/picture/rainbow_square");
    public static final UITexture PICTURE_UPGRADE_CONNECTOR_PURPLE = UITexture.builder()
        .location(MODID, "gui/picture/connector_purple")
        .nonOpaque()
        .build();
    public static final UITexture PICTURE_UPGRADE_CONNECTOR_GREEN = UITexture.builder()
        .location(MODID, "gui/picture/connector_green")
        .nonOpaque()
        .build();
    public static final UITexture PICTURE_UPGRADE_CONNECTOR_ORANGE = UITexture.builder()
        .location(MODID, "gui/picture/connector_orange")
        .nonOpaque()
        .build();
    public static final UITexture PICTURE_UPGRADE_CONNECTOR_BLUE = UITexture.builder()
        .location(MODID, "gui/picture/connector_blue")
        .nonOpaque()
        .build();
    public static final UITexture PICTURE_UPGRADE_CONNECTOR_RED = UITexture.builder()
        .location(MODID, "gui/picture/connector_red")
        .nonOpaque()
        .build();
    public static final UITexture PICTURE_UPGRADE_CONNECTOR_PURPLE_OPAQUE = UITexture
        .fullImage(MODID, "gui/picture/connector_purple_opaque");
    public static final UITexture PICTURE_UPGRADE_CONNECTOR_GREEN_OPAQUE = UITexture
        .fullImage(MODID, "gui/picture/connector_green_opaque");
    public static final UITexture PICTURE_UPGRADE_CONNECTOR_ORANGE_OPAQUE = UITexture
        .fullImage(MODID, "gui/picture/connector_orange_opaque");
    public static final UITexture PICTURE_UPGRADE_CONNECTOR_BLUE_OPAQUE = UITexture
        .fullImage(MODID, "gui/picture/connector_blue_opaque");
    public static final UITexture PICTURE_UPGRADE_CONNECTOR_RED_OPAQUE = UITexture
        .fullImage(MODID, "gui/picture/connector_red_opaque");
    public static final UITexture PICTURE_HEAT_SINK_16x8 = UITexture.fullImage(MODID, "gui/picture/heat_sink_16x8");
    public static final UITexture TT_PICTURE_RACK_LARGE = UITexture.builder()
        .location(MODID, "gui/picture/rack_large")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture TT_PICTURE_HEAT_SINK = UITexture.builder()
        .location(MODID, "gui/picture/heat_sink")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture GREEN_CHECKMARK_11x9 = UITexture.fullImage(MODID, "gui/picture/green_checkmark");
    public static final UITexture BUTTON_OUTLINE_HOLLOW = UITexture.builder()
        .location(MODID, "gui/button/transparent_16x16")
        .imageSize(16, 16)
        .adaptable(1)
        .build();
    public static final UITexture BUTTON_OUTLINE_HOLLOW_PRESSED = UITexture.builder()
        .location(MODID, "gui/button/transparent_pressed_16x16")
        .imageSize(16, 16)
        .adaptable(1)
        .build();
    public static final UITexture CLOSE_BUTTON_HOLLOW = UITexture.fullImage(MODID, "gui/button/transparent_x_10x10");
    public static final UITexture GODFORGE_SOUND_ON = UITexture.fullImage(MODID, "gui/overlay_button/sound_on");
    public static final UITexture GODFORGE_SOUND_OFF = UITexture.fullImage(MODID, "gui/overlay_button/sound_off");

    public static final UITexture TT_CONTROLLER_SLOT_HEAT_SINK = UITexture.builder()
        .location(MODID, "gui/picture/heat_sink_small")
        .canApplyTheme()
        .build();

    public static final UITexture PICTURE_SLOTS_HOLO_3BY3 = UITexture
        .fullImage(GregTech.ID, "gui/picture/slots_holo_3by3");
    public static final UITexture PICTURE_WORKBENCH_CIRCLE = UITexture.builder()
        .location(GTPlusPlus.ID, "gui/picture/workbench_circle")
        .imageSize(16, 16)
        .canApplyTheme()
        .build();
    public static final UITexture PICTURE_ARROW_WHITE_DOWN = UITexture.builder()
        .location(GTPlusPlus.ID, "gui/picture/arrow_white_down")
        .imageSize(10, 16)
        .canApplyTheme()
        .build();
    public static final UITexture PICTURE_ARROW_DOUBLE = UITexture.fullImage(GregTech.ID, "gui/picture/arrow_double");
    public static final UITexture PICTURE_PLUS_RED = UITexture.fullImage(GregTech.ID, "gui/picture/plus_red");
    public static final UITexture PICTURE_SCREEN_BLACK = UITexture.builder()
        .location(GregTech.ID, "gui/picture/screen_black")
        .imageSize(16, 16)
        .canApplyTheme()
        .adaptable(2)
        .build();
    public static final UITexture TT_PICTURE_SCREEN_BLUE = UITexture.builder()
        .location(MODID, "gui/background/screen_blue")
        .imageSize(90, 72)
        .canApplyTheme()
        .adaptable(2)
        .build();
    public static final UITexture TT_PICTURE_UNCERTAINTY_MONITOR = UITexture.builder()
        .location(MODID, "gui/picture/uncertainty/monitor")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture[] TT_PICTURE_UNCERTAINTY_VALID = IntStream.range(0, 9)
        .mapToObj(
            i -> UITexture.builder()
                .location(MODID, "gui/picture/uncertainty/valid_" + i)
                .fullImage()
                .canApplyTheme()
                .build())
        .toArray(UITexture[]::new);
    public static final UITexture[] TT_PICTURE_UNCERTAINTY_INVALID = IntStream.range(0, 9)
        .mapToObj(
            i -> UITexture.builder()
                .location(MODID, "gui/picture/uncertainty/invalid_" + i)
                .fullImage()
                .canApplyTheme()
                .build())
        .toArray(UITexture[]::new);
    public static final UITexture TT_PICTURE_UNCERTAINTY_INDICATOR = UITexture.builder()
        .location(MODID, "gui/picture/uncertainty/indicator")
        .fullImage()
        .canApplyTheme()
        .nonOpaque()
        .build();
    public static final UITexture TT_PICTURE_UNCERTAINTY_SELECTED = UITexture.builder()
        .location(MODID, "gui/picture/uncertainty/selected")
        .fullImage()
        .canApplyTheme()
        .build();

    public static final UITexture PICTURE_ARROW_22_RED = UITexture.builder()
        .location(GregTech.ID, "gui/picture/arrow_22_red")
        .canApplyTheme()
        .imageSize(87, 22)
        .adaptable(0, 0, 11, 0)
        .build();
    public static final UITexture PICTURE_ARROW_22_BLUE = UITexture.builder()
        .location(GregTech.ID, "gui/picture/arrow_22_blue")
        .canApplyTheme()
        .imageSize(87, 22)
        .adaptable(0, 0, 11, 0)
        .build();
    public static final UITexture PICTURE_ARROW_22_WHITE = UITexture.builder()
        .location(GregTech.ID, "gui/picture/arrow_22_white")
        .canApplyTheme()
        .imageSize(87, 22)
        .adaptable(0, 0, 11, 0)
        .build();
    public static final UITexture PICTURE_ARROW_24_RED = UITexture.builder()
        .location(GregTech.ID, "gui/picture/arrow_24_red")
        .canApplyTheme()
        .imageSize(69, 24)
        .adaptable(0, 0, 12, 0)
        .build();
    public static final UITexture PICTURE_ARROW_24_BLUE = UITexture.builder()
        .location(GregTech.ID, "gui/picture/arrow_24_blue")
        .canApplyTheme()
        .imageSize(69, 24)
        .adaptable(0, 0, 12, 0)
        .build();
    public static final UITexture PICTURE_ARROW_6_WHITE_PRE = UITexture.builder()
        .location(GregTech.ID, "gui/picture/arrow_6_white_pre")
        .canApplyTheme()
        .imageSize(6, 6)
        .adaptable(3, 0, 3, 0)
        .build();
    public static final UITexture PICTURE_ARROW_24_WHITE = UITexture.builder()
        .location(GregTech.ID, "gui/picture/arrow_24_white")
        .canApplyTheme()
        .imageSize(69, 24)
        .adaptable(0, 0, 12, 0)
        .build();

    public static final UITexture PICTURE_SUPER_BUFFER = UITexture.builder()
        .location(GregTech.ID, "gui/picture/super_buffer")
        .fullImage()
        .canApplyTheme()
        .build();

    public static final UITexture PICTURE_GAUGE = UITexture.builder()
        .location(GregTech.ID, "gui/picture/gauge.png")
        .fullImage()
        .canApplyTheme()
        .nonOpaque()
        .build();
    // endregion picture

    // region machine modes

    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_DEFAULT = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_default");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_WASHPLANT = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_washplant");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_SIMPLEWASHER = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_simplewasher");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_PACKAGER = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_packager");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_UNPACKAGER = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_unpackager");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_SEPARATOR = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_separator");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_POLARIZER = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_polarizer");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_LPF_FLUID = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_lpf_fluid");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_LPF_METAL = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_lpf_metal");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_ACCELERATOR = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_lhc_accelerator");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_COLLIDER = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_lhc_collider");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_MASS_FABRICATING = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_mass_fabrication");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_DISTILLING = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_distilling");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_DISTILLATION_TOWER = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_tower");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_SCANNER = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_scanner");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_ARC = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_arc");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_PLASMA_ARC = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_plasma_arc");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_RESEARCH = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_research");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_RECYCLING = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_recycling");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_COMPRESSING = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_compressing");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_SINGULARITY = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_singularity");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_STEAM = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_dehp_steam");

    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_IOF_FORGE = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_iof_forge");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_IOF_MACERATOR = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_iof_macerator");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_IOF_WASHER = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_iof_washer");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_IOF_SIFTER = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_iof_sifter");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_IOF_THERMAL = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_iof_thermal");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_IOF_CENTRIFUGE = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_iof_centrifuge");
    public static final UITexture OVERLAY_BUTTON_MACHINEMODE_IOF_BATH = fullImage(
        GregTech.ID,
        "gui/overlay_button/machine_mode_iof_bath");

    public static final UITexture OVERLAY_BUTTON_PARTICLE_ALPHA = fullImage(GTNHLanthanides.ID, "items/particle/alpha");
    public static final UITexture OVERLAY_BUTTON_PARTICLE_ELECTRON = fullImage(
        GTNHLanthanides.ID,
        "items/particle/electron");
    public static final UITexture OVERLAY_BUTTON_PARTICLE_ELECTRONNEUTRINO = fullImage(
        GTNHLanthanides.ID,
        "items/particle/electron_neutrino");
    public static final UITexture OVERLAY_BUTTON_PARTICLE_ETA = fullImage(GTNHLanthanides.ID, "items/particle/eta");
    public static final UITexture OVERLAY_BUTTON_PARTICLE_GRAVITON = fullImage(
        GTNHLanthanides.ID,
        "items/particle/graviton");
    public static final UITexture OVERLAY_BUTTON_PARTICLE_HIGGS = fullImage(GTNHLanthanides.ID, "items/particle/higgs");
    public static final UITexture OVERLAY_BUTTON_PARTICLE_JPSI = fullImage(GTNHLanthanides.ID, "items/particle/jpsi");
    public static final UITexture OVERLAY_BUTTON_PARTICLE_LAMBDA = fullImage(
        GTNHLanthanides.ID,
        "items/particle/lambda");
    public static final UITexture OVERLAY_BUTTON_PARTICLE_PION = fullImage(GTNHLanthanides.ID, "items/particle/pion");
    public static final UITexture OVERLAY_BUTTON_PARTICLE_MUON = fullImage(GTNHLanthanides.ID, "items/particle/muon");
    public static final UITexture OVERLAY_BUTTON_PARTICLE_MUONNEUTRINO = fullImage(
        GTNHLanthanides.ID,
        "items/particle/muon_neutrino");
    public static final UITexture OVERLAY_BUTTON_PARTICLE_NEUTRON = fullImage(
        GTNHLanthanides.ID,
        "items/particle/neutron");
    public static final UITexture OVERLAY_BUTTON_PARTICLE_OMEGA = fullImage(GTNHLanthanides.ID, "items/particle/omega");
    public static final UITexture OVERLAY_BUTTON_PARTICLE_PHOTON = fullImage(
        GTNHLanthanides.ID,
        "items/particle/photon");
    public static final UITexture OVERLAY_BUTTON_PARTICLE_PROTON = fullImage(
        GTNHLanthanides.ID,
        "items/particle/proton");
    public static final UITexture OVERLAY_BUTTON_PARTICLE_TAU = fullImage(GTNHLanthanides.ID, "items/particle/tau");
    public static final UITexture OVERLAY_BUTTON_PARTICLE_TAUNEUTRINO = fullImage(
        GTNHLanthanides.ID,
        "items/particle/tau_neutrino");
    public static final UITexture OVERLAY_BUTTON_PARTICLE_UPSILON = fullImage(
        GTNHLanthanides.ID,
        "items/particle/upsilon");
    public static final UITexture OVERLAY_BUTTON_PARTICLE_GLUEBALL = fullImage(
        GTNHLanthanides.ID,
        "items/particle/glueball");
    public static final UITexture OVERLAY_BUTTON_PARTICLE_WBOSON = fullImage(
        GTNHLanthanides.ID,
        "items/particle/wboson");
    public static final UITexture OVERLAY_BUTTON_PARTICLE_ZBOSON = fullImage(
        GTNHLanthanides.ID,
        "items/particle/zboson");

    public static final UITexture OVERLAY_COKE_OVEN_FLUID_SLOT_GAUGE = fullImageColorableGT(
        "overlay_slot/overlay_coke_oven_fluid_slot_gauge");
    public static final UITexture BACKGROUND_COKE_OVEN_FLUID_SLOT = fullImageColorableGT(
        "overlay_slot/background_coke_oven_fluid_slot.png");
    public static final UITexture BACKGROUND_COKE_OVEN_COAL = fullImageColorableGT("overlay_slot/coke_oven_coal.png");
    public static final UITexture BACKGROUND_COKE_OVEN = UITexture.builder()
        .location(GregTech.ID, "gui/background/coke_oven")
        .imageSize(176, 166)
        .adaptable(4)
        .canApplyTheme()
        .name(GTTextureIds.BACKGROUND_COKE_OVEN)
        .build();

    // endregion machine modes

    public static final UITexture MODIFICATION_TABLE_BACKGROUND = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/background")
        .imageSize(198, 203)
        .adaptable(4)
        .canApplyTheme()
        .name(GTTextureIds.BACKGROUND_MODIFICATION_TABLE)
        .build();
    public static final UITexture MODIFICATION_TABLE_POPUP = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/popup")
        .imageSize(195, 136)
        .adaptable(4)
        .canApplyTheme()
        .name(GTTextureIds.BACKGROUND_POPUP_MODIFICATION_TABLE)
        .build();
    public static final UITexture MODIFICATION_TABLE_TITLE = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/title")
        .imageSize(28, 28)
        .adaptable(4)
        .canApplyTheme()
        .name(GTTextureIds.BACKGROUND_TITLE_MODIFICATION_TABLE)
        .build();
    public static final UITexture MODIFICATION_TABLE_LABEL = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/label")
        .imageSize(15, 11)
        .nonOpaque()
        .adaptable(7, 0)
        .canApplyTheme()
        .name(GTTextureIds.BACKGROUND_LABEL_MODIFICATION_TABLE)
        .build();
    public static final UITexture MODIFICATION_TABLE_LABEL_DISABLED = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/label_disabled")
        .imageSize(15, 11)
        .nonOpaque()
        .adaptable(7, 0)
        .canApplyTheme()
        .name(GTTextureIds.BACKGROUND_LABEL_MODIFICATION_TABLE_DISABLED)
        .build();
    public static final UITexture MODIFICATION_TABLE_ARMOR_WINDOW = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/armor_window")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_BOARD = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/board")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_BOARD_VISIBILITY = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/board_visibility")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final TabTexture MODIFICATION_TABLE_TAB = TabTexture.of(
        UITexture.builder()
            .location(GregTech.ID, "gui/modification_table/tabs")
            .fullImage()
            .canApplyTheme()
            .build(),
        GuiAxis.X,
        true,
        26,
        22,
        3);
    public static final UITexture MODIFICATION_TABLE_BUTTON = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/button")
        .imageSize(22, 18)
        .adaptable(2)
        .canApplyTheme()
        .name(GTTextureIds.BUTTON_MODIFICATION_TABLE)
        .build();
    public static final UITexture MODIFICATION_TABLE_BUTTON_HOVER = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/button_hover")
        .imageSize(22, 18)
        .adaptable(2)
        .canApplyTheme()
        .name(GTTextureIds.BUTTON_MODIFICATION_TABLE_HOVER)
        .build();
    public static final UITexture MODIFICATION_TABLE_BUTTON_SELECTED = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/button_selected")
        .imageSize(22, 18)
        .adaptable(2)
        .canApplyTheme()
        .name(GTTextureIds.BUTTON_MODIFICATION_TABLE_SELECTED)
        .build();
    public static final UITexture MODIFICATION_TABLE_BUTTON_DANGER = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/button_danger")
        .imageSize(22, 18)
        .adaptable(2)
        .canApplyTheme()
        .name(GTTextureIds.BUTTON_MODIFICATION_TABLE_DANGER)
        .build();
    public static final UITexture MODIFICATION_TABLE_BUTTON_DANGER_HOVER = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/button_danger_hover")
        .imageSize(22, 18)
        .adaptable(2)
        .canApplyTheme()
        .name(GTTextureIds.BUTTON_MODIFICATION_TABLE_DANGER_HOVER)
        .build();
    public static final UITexture MODIFICATION_TABLE_TEXT_FIELD = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/text_field")
        .imageSize(8, 8)
        .adaptable(1)
        .canApplyTheme()
        .name(GTTextureIds.TEXT_FIELD_MODIFICATION_TABLE)
        .build();
    public static final UITexture MODIFICATION_TABLE_SLOT = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/slot")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .name(GTTextureIds.SLOT_ITEM_MODIFICATION_TABLE)
        .build();
    public static final UITexture MODIFICATION_TABLE_SLOT_PART = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/slot_part")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_SLOT_PROTECTION = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/slot_protection")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_SLOT_MOVEMENT = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/slot_movement")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_SLOT_UTILITY = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/slot_utility")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_SLOT_PRISMATIC = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/slot_prismatic")
        .imageSize(18, 18)
        .adaptable(1)
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_SLOT_LOCKED = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/slot_locked")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_CATEGORY_PROTECTION = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/category_protection")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_CATEGORY_MOVEMENT = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/category_movement")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_CATEGORY_UTILITY = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/category_utility")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_CATEGORY_PRISMATIC = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/category_prismatic")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_CHEVRONS = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/chevrons")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_ICON_WRENCH = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/icon_wrench")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_ICON_PALETTE = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/icon_palette")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_ICON_AUGMENT = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/icon_augment")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_ICON_VISIBILITY = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/icon_visibility")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_ICON_EJECT = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/icon_eject")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_ICON_EJECT_ALL = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/icon_eject_all")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_ICON_FRAME = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/icon_frame")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_ICON_CORE = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/icon_core")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_ICON_HIDDEN = UITexture.builder()
        .location(GregTech.ID, "gui/modification_table/icon_hidden")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_EMPTY_HELMET = UITexture.builder()
        .location("minecraft", "items/empty_armor_slot_helmet")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_EMPTY_CHESTPLATE = UITexture.builder()
        .location("minecraft", "items/empty_armor_slot_chestplate")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_EMPTY_LEGGINGS = UITexture.builder()
        .location("minecraft", "items/empty_armor_slot_leggings")
        .fullImage()
        .canApplyTheme()
        .build();
    public static final UITexture MODIFICATION_TABLE_EMPTY_BOOTS = UITexture.builder()
        .location("minecraft", "items/empty_armor_slot_boots")
        .fullImage()
        .canApplyTheme()
        .build();

    // region kubatech
    public static final UITexture OVERLAY_EEC_WEAPON_PRESERVATION_ON = UITexture.builder()
        .canApplyTheme()
        .location(KubaTech.ID, "gui/overlay_button/machine_mode_eec_weapon_preservation_on")
        .build();
    public static final UITexture OVERLAY_EEC_WEAPON_PRESERVATION_OFF = UITexture.builder()
        .canApplyTheme()
        .location(KubaTech.ID, "gui/overlay_button/machine_mode_eec_weapon_preservation_off")
        .build();
    public static final UITexture OVERLAY_EEC_WEAPON_CYCLING_ON = UITexture.builder()
        .canApplyTheme()
        .location(KubaTech.ID, "gui/overlay_button/machine_mode_eec_weapon_cycling_on")
        .build();
    public static final UITexture OVERLAY_EEC_WEAPON_CYCLING_OFF = UITexture.builder()
        .canApplyTheme()
        .location(KubaTech.ID, "gui/overlay_button/machine_mode_eec_weapon_cycling_off")
        .build();
    public static final UITexture OVERLAY_EEC_VOID_DAMAGED_OFF = UITexture.builder()
        .canApplyTheme()
        .location(KubaTech.ID, "gui/overlay_button/machine_mode_eec_void_damaged_and_enchanted_off")
        .build();
    public static final UITexture OVERLAY_EEC_SPAWN_INFERNALS_ON = UITexture.builder()
        .canApplyTheme()
        .location(KubaTech.ID, "gui/overlay_button/machine_mode_eec_spawn_infernals_on")
        .build();
    public static final UITexture OVERLAY_EEC_SPAWN_INFERNALS_OFF = UITexture.builder()
        .canApplyTheme()
        .location(KubaTech.ID, "gui/overlay_button/machine_mode_eec_spawn_infernals_off")
        .build();
    public static final UITexture OVERLAY_EEC_RITUAL_MODE_ON = UITexture.builder()
        .canApplyTheme()
        .location(KubaTech.ID, "gui/overlay_button/machine_mode_eec_ritual_mode_on")
        .build();
    public static final UITexture OVERLAY_EEC_RITUAL_MODE_OFF = UITexture.builder()
        .canApplyTheme()
        .location(KubaTech.ID, "gui/overlay_button/machine_mode_eec_ritual_mode_off")
        .build();
    public static final UITexture SLOT_EEC_SPAWNER = UITexture.builder()
        .canApplyTheme()
        .location(KubaTech.ID, "gui/slot/gray_spawner")
        .build();
    public static final UITexture SLOT_EEC_SWORD = UITexture.builder()
        .canApplyTheme()
        .location(KubaTech.ID, "gui/slot/gray_sword")
        .build();
    public static final UITexture OVERLAY_EIG_INVENTORY = UITexture.builder()
        .canApplyTheme()
        .location(KubaTech.ID, "gui/overlay_button/greenhouse_inventory")
        .build();
    public static final UITexture OVERLAY_EIG_INVENTORY_FULL_WARNING = UITexture.builder()
        .canApplyTheme()
        .location(KubaTech.ID, "gui/icons/inventory_full_warning")
        .build();
    // endregion kubatech

    /**
     * Creates texture of full image. Theme of GUI does not affect how the texture is drawn.
     *
     * @param path Path to the image, excluding gregtech/textures/gui
     * @return Texture of full image
     */
    private static UITexture fullImageGT(String path) {
        return fullImage(GregTech.ID, "gui/" + path);
    }

    /**
     * Creates texture of full image. Theme color gets applied to the texture.
     *
     * @param path Path to the image, excluding gregtech/textures/gui
     * @return Texture of full image
     */
    private static UITexture fullImageColorableGT(String path) {
        return fullImage(GregTech.ID, "gui/" + path, ColorType.DEFAULT);
    }
}
