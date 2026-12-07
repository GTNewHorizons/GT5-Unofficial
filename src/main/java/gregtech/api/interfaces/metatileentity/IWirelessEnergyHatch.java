package gregtech.api.interfaces.metatileentity;

/** A hatch that the wireless network manager refills from the wireless network of the owner's team. */
public interface IWirelessEnergyHatch {

    boolean isValid();

    void tryFetchingEnergy();

    long getTicksBetweenEnergyAddition();
}
