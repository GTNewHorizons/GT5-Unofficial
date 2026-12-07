package gregtech.api.pollution;

import net.minecraft.world.World;

public interface EmittingPollutionType extends PollutionType {

    void emit(World world, int x, int y, int z, double strength, int radius);

    boolean remove(World world, int x, int y, int z);

    int getMaxRadius();

    default double getValueFromOthers(World world, int x, int y, int z) {
        return getValue(world, x, y, z);
    }
}
