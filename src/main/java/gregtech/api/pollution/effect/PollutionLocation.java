package gregtech.api.pollution.effect;

import net.minecraft.world.World;

public interface PollutionLocation {

    World getWorld();

    int getX();

    int getY();

    int getZ();
}
