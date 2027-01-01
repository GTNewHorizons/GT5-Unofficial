package gregtech.api.interfaces.metatileentity;

import static gregtech.common.misc.WirelessNetworkManager.ticks_between_energy_addition;

/** A hatch that transfers energy between its buffer and the wireless network of the owner's team. */
public interface IWirelessHatch {

    boolean isValid();

    void transferEnergy();

    /**
     * The period of {@link #transferEnergy()} in ticks, at least 1. The value must not change during the life of the
     * hatch.
     */
    default long getTicksBetweenEnergyAddition() {
        return ticks_between_energy_addition;
    }
}
