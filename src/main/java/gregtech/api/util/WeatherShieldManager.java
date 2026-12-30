package gregtech.api.util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.MathHelper;

import com.gtnewhorizon.gtnhlib.datastructs.space.ArrayProximityCheck4D;
import com.gtnewhorizon.gtnhlib.datastructs.space.VolumeShape;

import gregtech.api.enums.GTValues;
import gregtech.api.net.GTPacketWeatherShields;
import gregtech.api.util.WeatherShieldField.Area;

public final class WeatherShieldManager {

    private record Position(int x, int y, int z) {

        Position(Area area) {
            this(area.x(), area.y(), area.z());
        }
    }

    private record Snapshot(int dimension, List<Area> areas) {}

    private final ArrayProximityCheck4D protection = new ArrayProximityCheck4D(VolumeShape.SPHERE);
    private final Map<Integer, Map<Position, WeatherShieldField>> fields = new HashMap<>();
    private final Map<EntityPlayerMP, Snapshot> lastSent = new WeakHashMap<>();

    void register(int dimension, WeatherShieldField field) {
        fields.computeIfAbsent(dimension, ignored -> new LinkedHashMap<>())
            .put(new Position(field.area()), field);
        refresh(dimension, field);
    }

    void refresh(int dimension, WeatherShieldField field) {
        Area area = field.area();
        var active = fields.get(dimension);
        if (active == null || active.get(new Position(area)) != field) return;
        if (area.radius() == 0) protection.remove(dimension, area.x(), area.y(), area.z());
        else protection.put(dimension, area.x(), area.y(), area.z(), area.radius());
    }

    void remove(int dimension, WeatherShieldField field) {
        var active = fields.get(dimension);
        Area area = field.area();
        if (active == null || !active.remove(new Position(area), field)) return;
        protection.remove(dimension, area.x(), area.y(), area.z());
        if (active.isEmpty()) fields.remove(dimension);
    }

    public boolean protects(int dimension, int x, int y, int z) {
        return protection.isInRange(dimension, x + 0.5, y + 0.5, z + 0.5);
    }

    public List<Area> nearby(int dimension, int x, int z) {
        var active = fields.get(dimension);
        if (active == null) return List.of();
        List<Area> areas = new ArrayList<>();
        for (var field : active.values()) {
            if (field.nearby(x, z)) areas.add(field.area());
        }
        return areas;
    }

    public void sync(EntityPlayerMP player) {
        List<Area> areas = nearby(
            player.dimension,
            MathHelper.floor_double(player.posX),
            MathHelper.floor_double(player.posZ));
        Snapshot previous = lastSent.get(player);
        if (areas.isEmpty() && previous == null) return;
        if (previous != null && previous.dimension == player.dimension
            && previous.areas.equals(areas)
            && player.ticksExisted % 200 != 0) return;
        var packet = new GTPacketWeatherShields(player.dimension, areas);
        GTValues.NW.sendToPlayer(packet, player);
        if (areas.isEmpty()) lastSent.remove(player);
        else lastSent.put(player, new Snapshot(player.dimension, areas));
    }

    public void forget(EntityPlayerMP player) {
        lastSent.remove(player);
    }

    public void unload(int dimension) {
        var active = fields.remove(dimension);
        if (active != null) {
            for (var pos : active.keySet()) protection.remove(dimension, pos.x(), pos.y(), pos.z());
        }
        lastSent.values()
            .removeIf(snapshot -> snapshot.dimension() == dimension);
    }

    public void clear() {
        fields.clear();
        protection.clear();
        lastSent.clear();
    }
}
