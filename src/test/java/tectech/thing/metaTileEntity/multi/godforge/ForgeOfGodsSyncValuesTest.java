package tectech.thing.metaTileEntity.multi.godforge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;

import java.lang.reflect.Field;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import gregtech.api.util.GTUtility;
import gregtech.common.gui.modularui.multiblock.godforge.sync.Panels;
import gregtech.common.gui.modularui.multiblock.godforge.sync.SyncHypervisor;
import gregtech.common.gui.modularui.multiblock.godforge.sync.SyncValues;
import tectech.thing.metaTileEntity.multi.godforge.upgrade.ForgeOfGodsUpgrade;
import tectech.thing.metaTileEntity.multi.godforge.util.ForgeOfGodsData;

class ForgeOfGodsSyncValuesTest {

    private final ForgeOfGodsData data = new ForgeOfGodsData();
    private final SyncHypervisor hypervisor = new SyncHypervisor(Panels.MAIN);

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        Field field = SyncHypervisor.class.getDeclaredField("data");
        field.setAccessible(true);
        field.set(hypervisor, data);
    }

    @Test
    void onlySettingsAreEditable() {
        assertTrue(
            SyncValues.FUEL_FACTOR.create(hypervisor)
                .isAllowC2S());
        assertTrue(
            SyncValues.BATTERY_CHARGING.create(hypervisor)
                .isAllowC2S());
        assertFalse(
            SyncValues.INTERNAL_BATTERY.create(hypervisor)
                .isAllowC2S());
        assertFalse(
            SyncValues.UPGRADES_LIST.create(hypervisor)
                .isAllowC2S());
        assertFalse(
            SyncValues.INVERSION.create(null, hypervisor)
                .isAllowC2S());
    }

    @Test
    void settingsStayInRange() {
        try (var side = mockStatic(GTUtility.class, CALLS_REAL_METHODS)) {
            side.when(GTUtility::isClient)
                .thenReturn(false);

            var fuelFactor = SyncValues.FUEL_FACTOR.create(hypervisor);
            fuelFactor.setIntValue(1000, true, false);
            assertEquals(5, data.getFuelConsumptionFactor());
            fuelFactor.setIntValue(-1, true, false);
            assertEquals(1, data.getFuelConsumptionFactor());

            var batterySize = SyncValues.MAX_BATTERY_CHARGE.create(hypervisor);
            batterySize.setLongValue(500, true, false);
            assertEquals(ForgeOfGodsData.DEFAULT_MAX_BATTERY_CHARGE, data.getMaxBatteryCharge());
            data.getUpgrades()
                .unlockUpgrade(ForgeOfGodsUpgrade.REC);
            batterySize.setLongValue(500, true, false);
            assertEquals(500, data.getMaxBatteryCharge());
        }
    }
}
