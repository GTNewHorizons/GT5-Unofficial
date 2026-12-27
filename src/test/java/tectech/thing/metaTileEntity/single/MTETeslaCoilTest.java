package tectech.thing.metaTileEntity.single;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import tectech.mechanics.tesla.ITeslaConnectable.TeslaUtil;

class MTETeslaCoilTest {

    private MTETeslaCoil createdCoil;

    @AfterEach
    void cleanupNodeSet() {
        if (createdCoil != null) {
            TeslaUtil.teslaSimpleNodeSetRemove(createdCoil);
            createdCoil = null;
        }
    }

    private MTETeslaCoil createCoil(long storedEU, long capacityEU) {
        IGregTechTileEntity base = mock(IGregTechTileEntity.class);
        when(base.getEUCapacity()).thenReturn(capacityEU);
        when(base.getStoredEU()).thenReturn(storedEU);

        MTETeslaCoil coil = new MTETeslaCoil("test.tesla.coil", 4, new String[0], null, 1) {

            @Override
            public void markDirty() {}
        };
        coil.setBaseMetaTileEntity(base);
        createdCoil = coil;
        return coil;
    }

    @Test
    void savesAndRestoresHysteresisAndCoilSettingsAcrossReload() {
        MTETeslaCoil original = createCoil(500L, 1000L);
        original.powerPassToggle = true;

        // Simulate custom hysteresis, overdrive, and radius saved before unload.
        NBTTagCompound saved = new NBTTagCompound();
        original.saveNBTData(saved);
        saved.setInteger("eHistLow", 5);
        saved.setInteger("eHistHigh", 18);
        saved.setInteger("eTransferRadius", 8);
        saved.setBoolean("eOverdrive", true);
        saved.setBoolean("ePowerPass", true);

        MTETeslaCoil reloaded = createCoil(500L, 1000L);
        reloaded.loadNBTData(saved);

        assertTrue(reloaded.powerPassToggle);
        assertFalse(reloaded.isTeslaReadyToReceive());
        assertEquals(8, reloaded.getTeslaTransmissionRange());
        assertTrue(reloaded.isOverdriveEnabled());

        // Round-trip save after reload preserves every persisted setting, including false powerPassToggle in deadband.
        reloaded.powerPassToggle = false;
        NBTTagCompound reSaved = new NBTTagCompound();
        reloaded.saveNBTData(reSaved);

        MTETeslaCoil reloadedReceiving = createCoil(500L, 1000L);
        reloadedReceiving.loadNBTData(reSaved);
        assertFalse(reloadedReceiving.powerPassToggle);
        assertTrue(reloadedReceiving.isTeslaReadyToReceive());
    }

    @Test
    void legacyNbtAboveHistLowDefaultsToIdleSending() {
        // 50% stored EU is above default histLow (15%), so a legacy save without ePowerPass should not demand power.
        MTETeslaCoil coil = createCoil(500L, 1000L);
        coil.loadNBTData(new NBTTagCompound());

        assertTrue(coil.powerPassToggle);
        assertFalse(coil.isTeslaReadyToReceive());
    }

    @Test
    void legacyNbtBelowHistLowDefaultsToReceiving() {
        // 10% stored EU is below default histLow (15%), so a legacy save should remain ready to receive.
        MTETeslaCoil coil = createCoil(100L, 1000L);
        coil.loadNBTData(new NBTTagCompound());

        assertFalse(coil.powerPassToggle);
        assertTrue(coil.isTeslaReadyToReceive());
    }
}
