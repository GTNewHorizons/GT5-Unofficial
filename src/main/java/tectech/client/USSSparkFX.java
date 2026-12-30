package tectech.client;

import net.minecraft.world.World;

import com.gtnewhorizon.structurelib.entity.fx.WeightlessParticleFX;

/** Particles have full brightness in the void. */
public class USSSparkFX extends WeightlessParticleFX {

    public USSSparkFX(World world, double x, double y, double z, double mx, double my, double mz) {
        super(world, x, y, z, mx, my, mz);
    }

    @Override
    public int getBrightnessForRender(float partialTick) {
        return 15728880;
    }

    @Override
    public float getBrightness(float partialTick) {
        return 1.0F;
    }
}
