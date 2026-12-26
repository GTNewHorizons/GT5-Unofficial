package gregtech.common.pollution;

import net.minecraft.util.MathHelper;
import net.minecraft.world.Explosion;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.ExplosionEvent;

import com.gtnewhorizons.pvnrt.api.GasProtection;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import gregtech.api.pollution.FuelExhaust;
import gregtech.api.pollution.effect.DimensionProfiles;
import gregtech.common.pollution.pvnrt.HazmatGasProtection;

public final class PollutionManager {

    public void register() {
        GasProtection.register(new HazmatGasProtection());
        MinecraftForge.EVENT_BUS.register(this);
    }

    public void onServerAboutToStart() {
        DimensionProfiles.loadBaselines(PollutionConfig.dimensionBaselines);
    }

    @SubscribeEvent
    public void onExplosion(ExplosionEvent.Detonate event) {
        Explosion explosion = event.explosion;
        float size = explosion.explosionSize / 2;
        Pollution.addPollution(
            event.world,
            MathHelper.floor_double(explosion.explosionX),
            MathHelper.floor_double(explosion.explosionY),
            MathHelper.floor_double(explosion.explosionZ),
            size * PollutionConfig.explosionPollutionAmount,
            FuelExhaust.EXPLOSION);
    }
}
