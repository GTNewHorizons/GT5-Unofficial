package gregtech.client;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityRainFX;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import gregtech.api.util.ClientWeatherShields;
import gregtech.api.util.WeatherShieldField.Area;

public final class WeatherShieldRain extends EntityRainFX {

    private WeatherShieldRain(World world, double x, double y, double z) {
        super(world, x, y, z);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (motionY <= 0) setDead();
    }

    static double impactHeight(List<Area> areas, double x, double z) {
        double height = Double.NEGATIVE_INFINITY;
        for (Area area : areas) {
            if (area.radius() <= 0) continue;
            double dx = x - area.x() - 0.5;
            double dz = z - area.z() - 0.5;
            double remaining = area.radius() * area.radius() - dx * dx - dz * dz;
            if (remaining >= 0) height = Math.max(height, area.y() + 0.5 + Math.sqrt(remaining));
        }
        return height;
    }

    public static void tick(Minecraft mc, long tick) {
        var world = mc.theWorld;
        var camera = mc.renderViewEntity;
        if (world == null || camera == null || world.provider.hasNoSky) return;
        var areas = ClientWeatherShields.areas(world);
        if (areas.isEmpty()) return;
        float rain = world.getRainStrength(1);
        if (rain <= 0) return;
        var random = ThreadLocalRandom.current();
        boolean sound = tick % 5 == 0;
        int particles = mc.gameSettings.particleSetting;
        if (!sound && particles == 2) return;
        for (int i = 0; i < 32 * rain; i++) {
            double x = camera.posX + random.nextDouble(-10, 10);
            double z = camera.posZ + random.nextDouble(-10, 10);
            double y = impactHeight(areas, x, z);
            if (camera.getDistanceSq(x, y, z) > 144) continue;
            int bx = MathHelper.floor_double(x), bz = MathHelper.floor_double(z);
            if (world.getPrecipitationHeight(bx, bz) > y) continue;
            var biome = world.getBiomeGenForCoords(bx, bz);
            if (!biome.canSpawnLightningBolt() || biome.getFloatTemperature(bx, MathHelper.floor_double(y), bz) < 0.15F)
                continue;
            if (sound) {
                world.playSound(x, y, z, "ambient.weather.rain", 0.08F * rain, 0.6F, false);
                sound = false;
                if (particles == 2) return;
            }
            if (particles == 0 || random.nextBoolean())
                mc.effectRenderer.addEffect(new WeatherShieldRain(world, x, y, z));
        }
    }
}
