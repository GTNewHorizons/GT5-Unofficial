package gregtech.common.data;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import gregtech.api.interfaces.metatileentity.IWirelessHatch;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

public final class WirelessEnergyHatchManager {

    private final Long2ObjectMap<List<IWirelessHatch>> hatchesByInterval = new Long2ObjectOpenHashMap<>();
    private long tick = 0;

    public WirelessEnergyHatchManager() {}

    public void addHatch(IWirelessHatch hatch) {
        final long interval = hatch.getTicksBetweenEnergyAddition();
        if (interval < 1) {
            throw new AssertionError(
                hatch.getClass()
                    .getName() + ".getTicksBetweenEnergyAddition() returned "
                    + interval
                    + ", expected greater than zero");
        }

        hatchesByInterval.computeIfAbsent(interval, _ -> new ArrayList<>())
            .add(hatch);
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) return;
        tick++;
        // This is set up in a way to be as optimized as possible.
        // If a user has a relatively plentiful energy network, it should make no difference to them.
        // Minimizing the number of operations on BigInteger is essential.
        for (Long2ObjectMap.Entry<List<IWirelessHatch>> intervalHatches : Long2ObjectMaps
            .fastIterable(hatchesByInterval)) {
            if (tick % intervalHatches.getLongKey() != 0L) continue;
            Iterator<IWirelessHatch> it = intervalHatches.getValue()
                .iterator();
            while (it.hasNext()) {
                IWirelessHatch hatch = it.next();
                if (!hatch.isValid()) {
                    it.remove();
                    continue;
                }
                hatch.transferEnergy();
            }
        }
    }
}
