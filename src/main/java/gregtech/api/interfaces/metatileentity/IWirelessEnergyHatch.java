package gregtech.api.interfaces.metatileentity;

import static gregtech.common.misc.WirelessNetworkManager.TICKS_BETWEEN_ENERGY_ADDITION;

/** A hatch whose energy the wireless network manager exchanges with the wireless network of the owner's team. */
public interface IWirelessEnergyHatch {

    boolean isValid();

    void transferEnergy();

    default long getTicksBetweenEnergyAddition() {
        return TICKS_BETWEEN_ENERGY_ADDITION;
    }
}
