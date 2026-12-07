package gregtech.api.interfaces.metatileentity;

import static gregtech.common.misc.WirelessNetworkManager.TICKS_BETWEEN_ENERGY_ADDITION;

/** A hatch that transfers energy between its buffer and the wireless network of the owner's team. */
public interface IWirelessHatch {

    boolean isValid();

    void transferEnergy();

    default long getTicksBetweenEnergyAddition() {
        return TICKS_BETWEEN_ENERGY_ADDITION;
    }
}
