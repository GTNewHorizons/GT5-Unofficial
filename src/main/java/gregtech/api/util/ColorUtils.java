package gregtech.api.util;

import com.gtnewhorizon.gtnhlib.color.ColorResource;

public class ColorUtils {

    private static final ColorResource.Factory color = new ColorResource.Factory("gregtech");

    public static final ColorResource
    // spotless:off
        networkAnalyzerNodeInput          = color.rgb("networkAnalyzerNodeInput",      "0xF18F01"),
        networkAnalyzerNodeOutput         = color.rgb("networkAnalyzerNodeOutput",     "0x66CCFF"),
        networkAnalyzerNodeFork           = color.rgb("networkAnalyzerNodeFork",       "0x00FF00"),

        networkAnalyzerSeverityNone       = color.rgb("networkAnalyzerSeverityNone",    "0x7D7D7D"),
        networkAnalyzerSeveritySuccess    = color.rgb("networkAnalyzerSeveritySuccess", "0x00FF00"),
        networkAnalyzerSeverityWarning    = color.rgb("networkAnalyzerSeverityWarning", "0xE9C46A"),
        networkAnalyzerSeverityAlert      = color.rgb("networkAnalyzerSeverityAlert",   "0xD62828"),

        networkAnalyzerLabelBackground    = color.argb("networkAnalyzerLabelBackground", "0x80000000"),

        progressBarTop                    = color.argb("progressBarTop", "0xFF69BF3D"),
        progressBarBottom                 = color.argb("progressBarBottom", "0xFF4B8230"),

        euBarTop                          = color.argb("euBarTop", "0xFFE6C920"),
        euBarBottom                       = color.argb("euBarBottom", "0xFF8A6E00"),
        SPACE_ELEVATOR_SELECTOR_WHITELIST = color.argb("spaceElevatorSelectorWhitelist", "0xFF00FF00"),
        SPACE_ELEVATOR_SELECTOR_BLACKLIST = color.argb("spaceElevatorSelectorBlacklist", "0xFFFF0000"),

        modificationTableCarbon       = color.rgb("modificationTableCarbon",        "0x181A20"),
        modificationTableCarbonWeave  = color.rgb("modificationTableCarbonWeave",   "0x22252D"),
        modificationTableSteel0       = color.rgb("modificationTableSteel0",        "0x2C313D"),
        modificationTableSteel1       = color.rgb("modificationTableSteel1",        "0x464E60"),
        modificationTableSteel2       = color.rgb("modificationTableSteel2",        "0x626D84"),
        modificationTableSteel3       = color.rgb("modificationTableSteel3",        "0x8491AA"),
        modificationTablePlate0       = color.rgb("modificationTablePlate0",        "0x787E8C"),
        modificationTablePlate1       = color.rgb("modificationTablePlate1",        "0xA0A6B4"),
        modificationTablePlate2       = color.rgb("modificationTablePlate2",        "0xC4C9D4"),
        modificationTablePlate3       = color.rgb("modificationTablePlate3",        "0xE2E5EC"),
        modificationTableFoot         = color.rgb("modificationTableFoot",          "0x101216"),
        modificationTableRecess       = color.rgb("modificationTableRecess",        "0x14161B"),
        modificationTableCyan         = color.rgb("modificationTableCyan",          "0x6ED2FF"),
        modificationTableCyanDim      = color.rgb("modificationTableCyanDim",       "0x1E5A82"),
        modificationTableLaser        = color.rgb("modificationTableLaser",         "0xFF3C1E"),
        modificationTableHot          = color.rgb("modificationTableHot",           "0xFF7828"),
        modificationTableSpark        = color.rgb("modificationTableSpark",         "0xFFF0D2"),
        modificationTableSlotValid    = color.argb("modificationTableSlotValid",    "0x506ED2FF"),
        modificationTableSlotInvalid  = color.argb("modificationTableSlotInvalid",  "0x70E03030"),
        modificationTableHiddenDim    = color.argb("modificationTableHiddenDim",    "0xB00A0C10"),
        modificationTableFlash        = color.rgb("modificationTableFlash",         "0x6ED2FF"),
        modificationTableGrooveDark   = color.argb("modificationTableGrooveDark",   "0xFF07090C"),
        modificationTableGrooveLight  = color.argb("modificationTableGrooveLight",  "0xFF384156"),
        modificationTableSwatchBorder = color.argb("modificationTableSwatchBorder", "0xFF07090C"),
        modificationTableSliderHandle = color.argb("modificationTableSliderHandle", "0xFFFFFFFF"),
        modificationTableMeshDefault  = color.rgb("modificationTableMeshDefault",   "0x2A2D34"),
        modificationTableNoFrame      = color.rgb("modificationTableNoFrame",       "0x808080"),
        modificationTableCursorOuter  = color.argb("modificationTableCursorOuter",  "0xFFFFFFFF"),
        modificationTableCursorInner  = color.argb("modificationTableCursorInner",  "0xFF000000"),

        mechArmorCore1                = color.rgb("mechArmorCore1",                 "0xCB041B"),
        mechArmorCore2                = color.rgb("mechArmorCore2",                 "0x2FB419"),
        mechArmorCore3                = color.rgb("mechArmorCore3",                 "0x2B8FD0"),
        mechArmorCore4                = color.rgb("mechArmorCore4",                 "0xDE6C1E"),
        mechArmorVisor                = color.rgb("mechArmorVisor",                 "0xD9EDFF"),
        mechArmorNightVisionVisor     = color.rgb("mechArmorNightVisionVisor",      "0x15662A"),
        mechArmorAntennaGlow          = color.rgb("mechArmorAntennaGlow",           "0xFF2828"),
        mechArmorRevealingGlow        = color.rgb("mechArmorRevealingGlow",         "0xB070FF"),
        mechArmorJetpackGlow          = color.rgb("mechArmorJetpackGlow",           "0xFF9924"),
        mechArmorGravityGlow          = color.rgb("mechArmorGravityGlow",           "0x3C8CFF");
    // spotless:on
}
