package gregtech.common.networkanalyzer.events;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;

import appeng.api.util.DimensionalCoord;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerRespawnEvent;

public final class NetworkAnalyzerPlayerTracker {

    private static final long UPDATE_INTERVAL_TICKS = 30L;

    private static class Entry {

        public DimensionalCoord coord;
        public long last;

        public Entry(DimensionalCoord coord, long last) {
            this.coord = coord;
            this.last = last;
        }
    }

    private final Map<UUID, Entry> map = new HashMap<>();

    public void clear() {
        map.clear();
    }

    public boolean needToUpdate(EntityPlayer player, DimensionalCoord coord) {
        final long now = player.worldObj.getTotalWorldTime();
        final Entry last = map.get(player.getUniqueID());
        if (last != null && Math.abs(now - last.last) < UPDATE_INTERVAL_TICKS && last.coord.isEqual(coord)) {
            return false;
        }
        map.put(player.getUniqueID(), new Entry(coord, now));
        return true;
    }

    public void reset(EntityPlayer player) {
        map.remove(player.getUniqueID());
    }

    @SubscribeEvent
    public void handlePlayerLogout(PlayerLoggedOutEvent ev) {
        reset(ev.player);
    }

    @SubscribeEvent
    public void handlePlayerChangedDimension(PlayerChangedDimensionEvent ev) {
        reset(ev.player);
    }

    @SubscribeEvent
    public void handlePlayerRespawn(PlayerRespawnEvent ev) {
        reset(ev.player);
    }

}
