package gregtech.api.pollution;

import java.util.Locale;

import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

public interface PollutionType {

    String getId();

    double getValue(World world, int x, int y, int z);

    default String formatValue(World world, int x, int y, int z) {
        return String.format(Locale.ROOT, "%.1f", getValue(world, x, y, z));
    }

    default String getUnlocalizedName() {
        return "GT5U.pollution.type." + getId();
    }

    default String getLocalizedName() {
        String key = getUnlocalizedName();
        return StatCollector.canTranslate(key) ? StatCollector.translateToLocal(key) : getId();
    }

    default String getShortName() {
        String key = getUnlocalizedName() + ".short";
        return StatCollector.canTranslate(key) ? StatCollector.translateToLocal(key) : getLocalizedName();
    }

    default void onWorldTick(World world) {}

    default void onWorldLoad(World world) {}

    default void onWorldUnload(World world) {}

    default void onServerStopped() {}
}
