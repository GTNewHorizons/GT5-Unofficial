package gregtech.api.util;

import java.lang.ref.WeakReference;
import java.util.List;

import net.minecraft.world.World;

import gregtech.GTMod;
import gregtech.api.util.WeatherShieldField.Area;

public final class ClientWeatherShields {

    private record State(WeakReference<World> world, List<Area> areas, int revision) {}

    private volatile State state = new State(new WeakReference<>(null), List.of(), 0);

    public static ClientWeatherShields get() {
        return GTMod.proxy.clientWeatherShields();
    }

    public void update(World world, List<Area> areas) {
        State previous = state;
        if (previous.world.get() == world && previous.areas.equals(areas)) return;
        state = new State(new WeakReference<>(world), List.copyOf(areas), previous.revision + 1);
    }

    public void clear(World world) {
        if (state.world.get() == world) update(null, List.of());
    }

    public int revision() {
        return state.revision;
    }

    public List<Area> areas(World world) {
        State current = state;
        return current.world.get() == world ? current.areas : List.of();
    }

    public int rainFloor(World world, int x, int z, int terrain) {
        int floor = terrain;
        for (Area area : areas(world)) {
            double half = area.halfHeight(x, z);
            if (half > 0) floor = Math.max(floor, (int) Math.ceil(area.y() + 0.5 + half));
        }
        return floor;
    }

    public boolean protects(World world, int x, int y, int z) {
        for (Area area : areas(world)) if (area.contains(x, y, z)) return true;
        return false;
    }

    public int splashHeight(World world, int x, int z, int terrain) {
        return protects(world, x, terrain - 1, z) ? Integer.MAX_VALUE : terrain;
    }
}
