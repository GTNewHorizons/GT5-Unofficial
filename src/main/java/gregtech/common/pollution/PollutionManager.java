package gregtech.common.pollution;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;

import com.gtnewhorizons.pvnrt.api.GasProtection;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import gregtech.GTMod;
import gregtech.api.pollution.PollutionType;
import gregtech.api.pollution.PollutionTypes;
import gregtech.api.pollution.effect.DimensionProfiles;
import gregtech.common.pollution.pvnrt.HazmatGasProtection;

public final class PollutionManager {

    public void register() {
        GasProtection.register(new HazmatGasProtection());
        MinecraftForge.EVENT_BUS.register(this);
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        if (event.world.isRemote) return;
        for (PollutionType type : PollutionTypes.all()) type.onWorldLoad(event.world);
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.world.isRemote) return;
        for (PollutionType type : PollutionTypes.all()) type.onWorldUnload(event.world);
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (!GTMod.proxy.mPollution || event.phase != TickEvent.Phase.END || event.world.isRemote) return;
        for (PollutionType type : PollutionTypes.all()) type.onWorldTick(event.world);
    }

    public void onServerAboutToStart() {
        DimensionProfiles.loadBaselines(PollutionConfig.dimensionBaselines);
    }

    public void onServerStopped() {
        for (PollutionType type : PollutionTypes.all()) type.onServerStopped();
    }
}
