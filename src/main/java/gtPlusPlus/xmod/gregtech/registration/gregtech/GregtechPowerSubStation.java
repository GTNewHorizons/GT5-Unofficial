package gtPlusPlus.xmod.gregtech.registration.gregtech;

import static gregtech.api.enums.MetaTileEntityIDs.PowerSubStation;

import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.storage.MTEPowerSubStation;

public class GregtechPowerSubStation {

    public static void run() {
        run1();
    }

    private static void run1() {
        // Steam Condensors
        GregtechItemList.PowerSubStation.set(
            new MTEPowerSubStation(PowerSubStation.ID, "substation.01.input.single", "Power Station Control Node")
                .getStackForm(1L));
    }
}
