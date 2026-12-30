package gregtech.api.metatileentity;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import net.minecraft.block.BlockFire;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import gregtech.api.util.GTLog;
import gregtech.api.util.WeatherShieldField;

class WeatherShieldExposureTest extends gregtech.WeatherShieldTestBase {

    private final BaseMetaTileEntity machine = mock(BaseMetaTileEntity.class);
    private final World world = serverWorld(0);
    private final WeatherShieldField field = new WeatherShieldField(0, 0, 0, 1, false);

    @BeforeEach
    void prepare() {
        doCallRealMethod().when(machine)
            .setWorldObj(world);
        machine.setWorldObj(world);
        machine.yCoord = -15;
        machine.mMetaTileEntity = mock(MetaTileEntity.class);
        when(machine.mMetaTileEntity.willExplodeInRain()).thenReturn(true);
        when(machine.getEUCapacity()).thenReturn(4800L);
        when(machine.hasValidMetaTileEntity()).thenReturn(true);
        when(machine.isRainPossible()).thenReturn(true);
        when(machine.isRainExposed()).thenReturn(true);
        when(machine.handleEnvironmentalEffects()).thenCallRealMethod();
        field.register(world);
    }

    @ParameterizedTest
    @CsvSource({ "true,0", "true,1", "false,0" })
    void blocksWeatherOnlyInsideField(boolean rain, int roll) {
        when(world.isRaining()).thenReturn(rain);
        when(world.isThundering()).thenReturn(!rain);
        when(machine.getRandomNumber(10)).thenReturn(roll);
        try (var log = mockStatic(GTLog.class)) {
            machine.handleEnvironmentalEffects();
            verify(machine, never()).setOnFire();
            verify(machine, never()).doEnergyExplosion();
            machine.yCoord = -16;
            machine.handleEnvironmentalEffects();
            if (roll == 1) verify(machine).setOnFire();
            else verify(machine).doEnergyExplosion();
        }
    }

    @Test
    void adjacentFireStillExplodes() {
        BlockFire fire = mock(BlockFire.class);
        when(machine.getBlockAtSide(any(ForgeDirection.class))).thenReturn(fire);
        machine.handleEnvironmentalEffects();
        verify(machine).doEnergyExplosion();
    }
}
