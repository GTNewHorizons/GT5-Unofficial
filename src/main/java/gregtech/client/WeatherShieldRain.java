package gregtech.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityRainFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

import gregtech.api.util.ClientWeatherShields;
import gregtech.api.util.WeatherShieldField.Area;

public final class WeatherShieldRain extends EntityRainFX {

    private static final ResourceLocation RAIN = new ResourceLocation("textures/environment/rain.png");
    private static final ResourceLocation SNOW = new ResourceLocation("textures/environment/snow.png");

    record Span(double bottom, double top) {}

    static void gaps(List<Area> areas, int x, int z, double bottom, double top, List<Span> spans) {
        spans.clear();
        for (Area area : areas) {
            double half = area.halfHeight(x, z);
            if (half <= 0) continue;
            double center = area.y() + 0.5;
            if (center + half > bottom) spans.add(new Span(center - half, center + half));
        }
        if (spans.isEmpty()) return;
        if (spans.size() > 1) spans.sort(Comparator.comparingDouble(Span::bottom));
        int count = 0;
        for (Span dry : spans) {
            if (bottom >= top) break;
            if (bottom < dry.bottom) spans.set(count++, new Span(bottom, Math.min(top, dry.bottom)));
            bottom = Math.max(bottom, dry.top);
        }
        while (spans.size() > count) spans.remove(spans.size() - 1);
    }

    static void drawBelow(Minecraft mc, List<Area> areas, double cameraX, double cameraY, double cameraZ,
        float partialTicks, float strength) {
        var world = mc.theWorld;
        int range = mc.gameSettings.fancyGraphics ? 10 : 5;
        boolean nearby = false;
        for (Area area : areas) {
            double dx = area.x() + 0.5 - cameraX, dz = area.z() + 0.5 - cameraZ;
            int reach = area.radius() + range;
            if (area.radius() > 0 && dx * dx + dz * dz < reach * reach && area.y() + 0.5 > cameraY - range) {
                nearby = true;
                break;
            }
        }
        if (!nearby) return;
        int cx = MathHelper.floor_double(cameraX), cz = MathHelper.floor_double(cameraZ);
        double time = world.getTotalWorldTime() % 512 + partialTicks;
        List<Span> spans = new ArrayList<>();
        Tessellator t = Tessellator.instance;
        ResourceLocation texture = null;
        for (int x = cx - range; x <= cx + range; x++) {
            for (int z = cz - range; z <= cz + range; z++) {
                double dx = x + 0.5 - cameraX, dz = z + 0.5 - cameraZ;
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance >= range || !world.blockExists(x, 0, z)) continue;
                int terrain = world.getPrecipitationHeight(x, z);
                gaps(areas, x, z, Math.max(terrain, cameraY - range), cameraY + range, spans);
                if (spans.isEmpty()) continue;
                var biome = world.getBiomeGenForCoords(x, z);
                if (!biome.canSpawnLightningBolt() && !biome.getEnableSnow()) continue;
                boolean snow = biome.getFloatTemperature(x, terrain, z) < 0.15F;
                ResourceLocation next = snow ? SNOW : RAIN;
                if (next != texture) {
                    if (texture != null) t.draw();
                    GL11.glEnable(GL11.GL_TEXTURE_2D);
                    mc.getTextureManager()
                        .bindTexture(next);
                    texture = next;
                    t.startDrawingQuads();
                }
                double sideX = distance == 0 ? 0.5 : -dz * 0.5 / distance;
                double sideZ = distance == 0 ? 0 : dx * 0.5 / distance;
                double offset = ((x * 3121 ^ z * 418711) & 255) / 256.0 + time * (snow ? 0.03125 : 0.25);
                t.setColorRGBA_F(1, 1, 1, (float) (strength * (1 - distance * distance / (range * range)) * 0.7));
                for (Span span : spans) {
                    double v0 = span.bottom / 4 + offset, v1 = span.top / 4 + offset;
                    t.addVertexWithUV(x + 0.5 - sideX, span.bottom, z + 0.5 - sideZ, 0, v0);
                    t.addVertexWithUV(x + 0.5 + sideX, span.bottom, z + 0.5 + sideZ, 1, v0);
                    t.addVertexWithUV(x + 0.5 + sideX, span.top, z + 0.5 + sideZ, 1, v1);
                    t.addVertexWithUV(x + 0.5 - sideX, span.top, z + 0.5 - sideZ, 0, v1);
                }
            }
        }
        if (texture != null) t.draw();
    }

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
        var areas = ClientWeatherShields.get()
            .areas(world);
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
