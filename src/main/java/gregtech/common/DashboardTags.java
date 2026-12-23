package gregtech.common;

import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.util.MathHelper;

import com.gtnewhorizons.dashboard.api.InfoTagRegistry;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Info Text tags for Dashboard. The only class using Dashboard's tag API, so only call it while Dashboard is loaded.
 * Both tags are unknown until the server has sent its ore layout.
 */
@SideOnly(Side.CLIENT)
public final class DashboardTags {

    private static final String GROUP = "gregtech";

    private DashboardTags() {}

    public static void register() {
        InfoTagRegistry.registerPlayer("gregtech:ore_chunk", GROUP, 10, DashboardTags::isInOreChunk);
        InfoTagRegistry.register("gregtech:new_ore_gen", GROUP, 20, DashboardTags::isEquallySpaced);
    }

    private static Boolean isInOreChunk(EntityClientPlayerMP player) {
        if (!GTWorldgenerator.isOregenPatternResolved()) {
            return null;
        }
        return GTWorldgenerator
            .isOreChunk(MathHelper.floor_double(player.posX) >> 4, MathHelper.floor_double(player.posZ) >> 4);
    }

    private static Boolean isEquallySpaced() {
        if (!GTWorldgenerator.isOregenPatternResolved()) {
            return null;
        }
        return GTWorldgenerator.getOregenPattern() == GTWorldgenerator.OregenPattern.EQUAL_SPACING;
    }
}
