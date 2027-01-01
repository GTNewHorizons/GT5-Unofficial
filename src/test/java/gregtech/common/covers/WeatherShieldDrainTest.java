package gregtech.common.covers;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.IFluidHandler;

import org.junit.jupiter.api.Test;

import gregtech.api.covers.CoverContext;
import gregtech.api.interfaces.tileentity.ICoverable;
import gregtech.api.util.WeatherShieldField;

class WeatherShieldDrainTest extends gregtech.WeatherShieldTestBase {

    private interface Tank extends ICoverable, IFluidHandler {
    }

    @Test
    void skipsRainCollectionUntilShieldIsRemoved() {
        World world = serverWorld(0);
        Tank tank = mock(Tank.class);
        when(tank.getWorld()).thenReturn(world);
        when(tank.getXCoord()).thenReturn(32);
        when(tank.getZCoord()).thenReturn(-40);
        when(tank.getBiome()).thenReturn(BiomeGenBase.desert);
        when(world.isRaining()).thenReturn(true);
        var drain = new CoverDrain(new CoverContext(null, ForgeDirection.UP, tank), null);
        var field = new WeatherShieldField(32, 0, -40, 1, false);
        field.register(world);
        drain.doCoverThings((byte) 0, 1);
        verify(tank, never()).getBiome();
        field.remove();
        drain.doCoverThings((byte) 0, 2);
        verify(tank).getBiome();
    }
}
