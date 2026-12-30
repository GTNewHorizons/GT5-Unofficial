package gregtech.api.util;

import java.lang.ref.WeakReference;
import java.util.List;

import net.minecraft.world.World;

import gregtech.api.util.WeatherShieldField.Area;

public final class ClientWeatherShields {

    private record State(WeakReference<World> world, List<Area> areas, int revision) {}

    private static volatile State state = new State(new WeakReference<>(null), List.of(), 0);

    private ClientWeatherShields() {}

    public static void update(World world, List<Area> areas) {
        State previous = state;
        if (previous.world.get() == world && previous.areas.equals(areas)) return;
        state = new State(new WeakReference<>(world), List.copyOf(areas), previous.revision + 1);
    }

    public static void clear(World world) {
        if (state.world.get() == world) update(null, List.of());
    }

    public static int revision() {
        return state.revision;
    }

    public static List<Area> areas(World world) {
        State current = state;
        return current.world.get() == world ? current.areas : List.of();
    }

    public static int rainFloor(World world, int x, int z, int terrain) {
        int floor = terrain;
        for (Area area : areas(world)) floor = Math.max(floor, area.rainFloor(x, z));
        return floor;
    }

    public static boolean protects(World world, int x, int y, int z) {
        return y < rainFloor(world, x, z, Integer.MIN_VALUE);
    }

    public static int splashHeight(World world, int x, int z, int terrain) {
        return protects(world, x, terrain - 1, z) ? Integer.MAX_VALUE : terrain;
    }
}
