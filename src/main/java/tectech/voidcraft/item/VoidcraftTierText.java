package tectech.voidcraft.item;

import net.minecraft.util.EnumChatFormatting;

import gregtech.api.enums.GTValues;
import tectech.voidcraft.ship.VoidcraftTier;

/** Formats a {@link VoidcraftTier} mark and voltage in GregTech tier colors. */
public final class VoidcraftTierText {

    private VoidcraftTierText() {}

    /** Formats the tier mark and voltage, using the GregTech tier color for the voltage. */
    public static String label(VoidcraftTier tier, EnumChatFormatting base) {
        return base + tier.mark()
            + " ("
            + GTValues.TIER_COLORS[tier.voltage()]
            + tier.voltageName()
            + EnumChatFormatting.RESET
            + base
            + ")";
    }

    /** Formats a tier level from 1 to 3 in gray. */
    public static String label(int level) {
        return label(VoidcraftTier.of(level), EnumChatFormatting.GRAY);
    }
}
