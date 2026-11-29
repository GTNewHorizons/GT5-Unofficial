package gregtech.api.pollution;

import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

public interface PollutionType {

    String getId();

    double getValue(World world, BlockPos pos);

    default String getUnlocalizedName() {
        return "GT5U.pollution.type." + getId();
    }

    default String getLocalizedName() {
        String key = getUnlocalizedName();
        return StatCollector.canTranslate(key) ? StatCollector.translateToLocal(key) : getId();
    }

    default void onWorldTick(World world) {}

    default void onWorldLoad(World world) {}

    default void onWorldUnload(World world) {}

    default void onServerStopped() {}
}
