package gregtech.api.pollution;

import net.minecraft.world.World;

public interface EmittingPollutionType extends PollutionType {

    void emit(World world, int x, int y, int z, double strength);

    default double getValueFromOthers(World world, int x, int y, int z) {
        return getValue(world, x, y, z);
    }
}
