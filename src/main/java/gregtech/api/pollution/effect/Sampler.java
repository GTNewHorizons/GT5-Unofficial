package gregtech.api.pollution.effect;

import net.minecraft.world.World;

import gregtech.api.pollution.EmittingPollutionType;
import gregtech.api.pollution.PollutionType;

@FunctionalInterface
public interface Sampler<T> {

    Sampler<PollutionLocation> POINT = (type, location) -> DimensionProfiles.baseline(location.getWorld(), type)
        + type.getValue(location.getWorld(), location.getX(), location.getY(), location.getZ());

    Sampler<PollutionLocation> FROM_OTHERS = (type, location) -> {
        World world = location.getWorld();
        double local = type instanceof EmittingPollutionType field
            ? field.getValueFromOthers(world, location.getX(), location.getY(), location.getZ())
            : type.getValue(world, location.getX(), location.getY(), location.getZ());
        return DimensionProfiles.baseline(world, type) + local;
    };

    double sample(PollutionType type, T target);
}
