package gregtech.api.pollution;

import net.minecraft.world.World;

public interface PollutionType {

    String getId();

    double getValue(World world, int x, int y, int z);

    default void onWorldTick(World world) {}

    default void onWorldLoad(World world) {}

    default void onWorldUnload(World world) {}

    default void onServerStopped() {}
}
