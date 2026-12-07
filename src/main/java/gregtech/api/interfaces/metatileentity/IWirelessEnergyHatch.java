package gregtech.api.interfaces.metatileentity;

/** A hatch whose energy the wireless network manager exchanges with the wireless network of the owner's team. */
public interface IWirelessEnergyHatch {

    boolean isValid();

    void transferEnergy();

    long getTicksBetweenEnergyAddition();
}
