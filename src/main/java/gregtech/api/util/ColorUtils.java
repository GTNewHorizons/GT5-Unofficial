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

        modificationTableLens         = color.rgb("modificationTableLens",          "0x2391AC"),
        modificationTableLensLit      = color.rgb("modificationTableLensLit",       "0x9AF4FF"),
        modificationTableLight        = color.rgb("modificationTableLight",         "0x28C8E8"),
        modificationTableHologram     = color.rgb("modificationTableHologram",      "0x2ECDEC"),
        modificationTablePaintRed     = color.rgb("modificationTablePaintRed",       "0xD0443C"),
        modificationTablePaintOrange  = color.rgb("modificationTablePaintOrange",    "0xE07F2E"),
        modificationTablePaintYellow  = color.rgb("modificationTablePaintYellow",    "0xF0C94A"),
        modificationTablePaintGreen   = color.rgb("modificationTablePaintGreen",     "0x54B858"),
        modificationTablePaintBlue    = color.rgb("modificationTablePaintBlue",      "0x3F7FE0"),
        modificationTablePaintIndigo  = color.rgb("modificationTablePaintIndigo",    "0x5448C8"),
        modificationTablePaintViolet  = color.rgb("modificationTablePaintViolet",    "0xA45FD6"),
        modificationTableSlotValid    = color.argb("modificationTableSlotValid",    "0x506ED2FF"),
        modificationTableSlotInvalid  = color.argb("modificationTableSlotInvalid",  "0x70E03030"),
        modificationTableHiddenDim    = color.argb("modificationTableHiddenDim",    "0xB00A0C10"),
        modificationTableFlash        = color.rgb("modificationTableFlash",         "0x02DE8E"),
        modificationTableDimmed       = color.argb("modificationTableDimmed",       "0xFF616161"),
        modificationTablePickerBorder = color.argb("modificationTablePickerBorder", "0xFF2B4A5C"),
        modificationTableSwatchBorder = color.argb("modificationTableSwatchBorder", "0xFF07090C"),
        modificationTableMeshDefault  = color.rgb("modificationTableMeshDefault",   "0x2A2D34"),
        modificationTableNoFrame      = color.rgb("modificationTableNoFrame",       "0x808080"),
        modificationTableLightsOff    = color.rgb("modificationTableLightsOff",     "0x11151D"),
        modificationTableCursorOuter  = color.argb("modificationTableCursorOuter",  "0xFF0A0C10"),
        modificationTableCursorInner  = color.argb("modificationTableCursorInner",  "0xFFFFFFFF"),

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
