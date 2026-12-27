package tectech.voidcraft.item;

import net.minecraft.util.EnumChatFormatting;

import gregtech.api.enums.GTValues;
import tectech.voidcraft.ship.VoidcraftTier;

/** Tooltip text for a {@link VoidcraftTier}: the mark plus its voltage in GregTech's tier colour. */
public final class VoidcraftTierText {

    private VoidcraftTierText() {}

    /** "Mk II (UMV)" with the voltage in its GregTech tier colour, the rest in the given base colour. */
    public static String label(VoidcraftTier tier, EnumChatFormatting base) {
        return base + tier.mark()
            + " ("
            + GTValues.TIER_COLORS[tier.voltage()]
            + tier.voltageName()
            + EnumChatFormatting.RESET
            + base
            + ")";
    }

    /** {@link #label(VoidcraftTier, EnumChatFormatting)} for a tier level (1..3), in gray. */
    public static String label(int level) {
        return label(VoidcraftTier.of(level), EnumChatFormatting.GRAY);
    }
}
