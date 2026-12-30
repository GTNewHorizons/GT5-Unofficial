package gregtech.api.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WeatherShieldFieldTest extends gregtech.WeatherShieldTestBase {

    private final World world = serverWorld(0);

    @ParameterizedTest
    @CsvSource({ "1,16,64,4,4800,800", "2,28,112,16,19200,3200", "3,40,160,64,76800,12800", "4,52,208,256,307200,51200",
        "5,64,256,1024,1228800,204800" })
    void runsForOneMinute(int tier, int base, int radius, long cost, long energy, long threshold) {
        when(world.getBiomeGenForCoords(0, 0)).thenReturn(BiomeGenBase.plains);
        when(world.blockExists(0, 0, 0)).thenReturn(true);
        var field = new WeatherShieldField(0, 0, 0, tier, false);
        field.register(world);
        assertEquals(0, field.tick(world, threshold - 1, true));
        assertTrue(WeatherShieldField.protects(world, base - 1, 0, 0));
        assertFalse(WeatherShieldField.protects(world, base, 0, 0));
        for (int i = 0; i < 1200; i++) {
            assertEquals(cost, field.tick(world, energy, true));
            energy -= cost;
            assertTrue(field.isExpanded());
        }
        assertEquals(0, energy);
        assertFalse(field.canResume());
        assertTrue(WeatherShieldField.protects(world, 0, 0, 1 - radius));
        assertFalse(WeatherShieldField.protects(world, 0, 0, -radius));
        assertEquals(0, field.tick(world, threshold - 1, true));
        assertFalse(field.isExpanded());
        assertEquals(cost, field.tick(world, threshold, true));
        assertEquals(0, field.tick(world, cost, false));
        assertTrue(field.isExpanded());
    }

    @Test
    void checksBlockCentersAndKeepsOverlappingFieldsIndependent() {
        var a = new WeatherShieldField(-10, 0, 0, 1, false);
        var b = new WeatherShieldField(10, 0, 0, 1, false);
        a.register(world);
        assertTrue(WeatherShieldField.protects(world, 5, 0, 4));
        assertFalse(WeatherShieldField.protects(world, 5, 0, 6));
        assertTrue(WeatherShieldField.protects(world, 1, 0, 11));
        assertFalse(WeatherShieldField.protects(world, 2, 0, 12));
        b.register(world);
        assertFalse(WeatherShieldField.protects(serverWorld(1), 0, 0, 0));
        a.remove();
        assertTrue(WeatherShieldField.protects(world, 0, 0, 0));
        b.remove();
        assertFalse(WeatherShieldField.protects(world, 0, 0, 0));
    }

    @Test
    void cachesDryChunksAndRechecksEveryColumnWithinTenSeconds() {
        var field = new WeatherShieldField(0, 0, 0, 1, false);
        when(world.blockExists(16, 0, 0)).thenReturn(true);
        when(world.getBiomeGenForCoords(anyInt(), anyInt())).thenReturn(BiomeGenBase.desert);
        for (int i = 0; i <= 20; i++) assertEquals(0, field.tick(world, 800, true));
        verify(world).getBiomeGenForCoords(23, 7);
        when(world.getBiomeGenForCoords(23, 7)).thenReturn(BiomeGenBase.plains);
        for (int i = 0; i < 200; i++) {
            if (field.tick(world, 800, true) == 4) return;
        }
        org.junit.jupiter.api.Assertions.fail("Changed biome was not detected");
    }

    @Test
    void onlyLoadedSnowInsideTheCircleCostsEnergy() {
        var field = new WeatherShieldField(0, 0, 0, 1, false);
        when(world.getBiomeGenForCoords(anyInt(), anyInt())).thenReturn(BiomeGenBase.desert);
        when(world.getBiomeGenForCoords(64, 0)).thenReturn(BiomeGenBase.icePlains);
        when(world.getBiomeGenForCoords(65, 0)).thenReturn(BiomeGenBase.plains);
        assertEquals(0, field.tick(world, 800, true));
        when(world.blockExists(64, 0, 0)).thenReturn(true);
        for (int i = 0; i < 19; i++) assertEquals(0, field.tick(world, 800, true));
        assertEquals(4, field.tick(world, 800, true));
        when(world.getBiomeGenForCoords(64, 0)).thenReturn(BiomeGenBase.desert);
        assertEquals(0, field.tick(world, 800, true));
    }

    @Test
    void replacementSurvivesStaleUpdatesAndRemoval() {
        var old = new WeatherShieldField(0, 0, 0, 1, false);
        var replacement = new WeatherShieldField(0, 0, 0, 1, false);
        old.register(world);
        replacement.register(world);
        old.tick(world, 800, false);
        old.remove();
        assertTrue(manager.protects(0, 0, 0, 0));
        assertFalse(manager.protects(0, 0, 16, 0));
        assertEquals(
            1,
            manager.nearby(0, 0, 0)
                .size());
        replacement.remove();
        replacement.remove();
        assertFalse(manager.protects(0, 0, 0, 0));
    }

    @Test
    void unloadingOneDimensionLeavesTheOtherActive() {
        new WeatherShieldField(2, 4, 6, 1, false).register(world);
        new WeatherShieldField(2, 4, 6, 1, false).register(serverWorld(-1));
        manager.unload(0);
        assertFalse(manager.protects(0, 2, 4, 6));
        assertTrue(
            manager.nearby(0, 2, 6)
                .isEmpty());
        assertTrue(manager.protects(-1, 2, 4, 6));
        manager.clear();
        assertFalse(manager.protects(-1, 2, 4, 6));
        assertTrue(
            manager.nearby(-1, 2, 6)
                .isEmpty());
    }
}
