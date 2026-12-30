package gregtech.common.tileentities.machines.basic;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.junit.jupiter.api.Test;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gregtech.api.util.WeatherShieldField;
import gregtech.common.blocks.BlockMachines;

class MTEWeatherShieldTest {

    @Test
    void dustConnectsToBareShield() {
        var world = mock(World.class);
        var tile = mock(BaseMetaTileEntity.class);
        var block = mock(BlockMachines.class, CALLS_REAL_METHODS);
        when(world.getTileEntity(1, 2, 3)).thenReturn(tile);
        var shield = mock(MTEWeatherShield.class);
        when(tile.getMetaTileEntity()).thenReturn(shield);
        for (int side = 0; side < 4; side++) {
            assertTrue(block.canConnectRedstone(world, 1, 2, 3, side));
        }
    }

    @Test
    void directSignalSuspendsFieldWithoutChangingManualControl() {
        var world = mock(World.class);
        var tile = mock(IGregTechTileEntity.class);
        when(tile.getWorld()).thenReturn(world);
        when(tile.isServerSide()).thenReturn(true);
        when(tile.isAllowedToWork()).thenReturn(true);
        when(tile.getStoredEU()).thenReturn(200L);
        var shield = mock(MTEWeatherShield.class, CALLS_REAL_METHODS);
        doReturn(tile).when(shield)
            .getBaseMetaTileEntity();
        shield.onPreTick(tile, 1);
        assertTrue(WeatherShieldField.protects(world, 16, 0, 0));
        when(tile.getRedstone()).thenReturn(true);
        when(tile.isActive()).thenReturn(true);
        shield.onPreTick(tile, 2);
        assertFalse(WeatherShieldField.protects(world, 0, 0, 0));
        verify(tile).setActive(false);
        verify(tile, never()).disableWorking();
        verify(tile, never()).decreaseStoredEnergyUnits(anyLong(), anyBoolean());
        when(tile.getRedstone()).thenReturn(false);
        shield.onPreTick(tile, 3);
        assertTrue(WeatherShieldField.protects(world, 16, 0, 0));
        when(tile.isAllowedToWork()).thenReturn(false);
        shield.onDisableWorking();
        shield.onPreTick(tile, 4);
        assertFalse(WeatherShieldField.protects(world, 0, 0, 0));
        verify(tile, never()).enableWorking();
    }

    @Test
    void controlAndChunkLifecycle() {
        var world = mock(World.class);
        var tile = mock(IGregTechTileEntity.class);
        when(tile.getWorld()).thenReturn(world);
        when(tile.isServerSide()).thenReturn(true);
        when(tile.isAllowedToWork()).thenReturn(true);
        var shield = mock(MTEWeatherShield.class, CALLS_REAL_METHODS);
        doReturn(tile).when(shield)
            .getBaseMetaTileEntity();
        shield.onPreTick(tile, 1);
        assertTrue(WeatherShieldField.protects(world, 0, 0, 0));
        when(tile.isAllowedToWork()).thenReturn(false);
        shield.onDisableWorking();
        shield.onPreTick(tile, 2);
        assertFalse(WeatherShieldField.protects(world, 0, 0, 0));
        assertFalse(shield.willExplodeInRain());
        when(tile.isAllowedToWork()).thenReturn(true);
        when(tile.getStoredEU()).thenReturn(200L);
        shield.onPreTick(tile, 3);
        assertTrue(WeatherShieldField.protects(world, 16, 0, 0));
        var tag = new NBTTagCompound();
        shield.setShowWorkArea(true);
        shield.saveNBTData(tag);
        shield.onUnload();
        assertFalse(WeatherShieldField.protects(world, 0, 0, 0));
        var restored = mock(MTEWeatherShield.class, CALLS_REAL_METHODS);
        doReturn(tile).when(restored)
            .getBaseMetaTileEntity();
        restored.loadNBTData(tag);
        assertTrue(restored.isShowWorkArea());
        when(tile.getStoredEU()).thenReturn(1L);
        restored.onPreTick(tile, 1);
        assertTrue(WeatherShieldField.protects(world, 16, 0, 0));
        restored.onRemoval();
        assertFalse(WeatherShieldField.protects(world, 0, 0, 0));
    }
}
