package gregtech.api.util;

import static gregtech.api.util.GTUtility.validMTEList;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatch;
import tectech.thing.metaTileEntity.hatch.MTEHatchEnergyMulti;
import tectech.thing.metaTileEntity.hatch.MTEHatchEnergyTunnel;

public class ExoticEnergyInputHelper {

    /**
     * The Valid Types of TecTech Hatch List.
     */
    private static final List<Class<? extends MTEHatch>> sExoticEnergyHatchType = new ArrayList<>();

    static {
        register(MTEHatchEnergyMulti.class);
        register(MTEHatchEnergyTunnel.class);
    }

    public static void register(Class<? extends MTEHatch> clazz) {
        if (!MTEHatch.class.isAssignableFrom(clazz))
            throw new IllegalArgumentException(clazz.getName() + " is not a subclass of " + MTEHatch.class.getName());
        sExoticEnergyHatchType.add(clazz);
    }

    public static boolean drainEnergy(long aEU, Iterable<? extends MTEHatch> hatches) {
        for (MTEHatch hatch : hatches) {
            aEU -= drainFromHatch(hatch, aEU);
            if (aEU <= 0) return true;
        }
        return aEU <= 0;
    }

    public static long drainFromHatch(MTEHatch hatch, long requestedEU) {
        if (!hatch.isValid()) return 0;
        long drain = Math.min(
            hatch.getBaseMetaTileEntity()
                .getStoredEU(),
            requestedEU);
        hatch.getBaseMetaTileEntity()
            .decreaseStoredEnergyUnits(drain, false);
        return drain;
    }

    public static boolean isExoticEnergyInput(IMetaTileEntity aHatch) {
        for (Class<?> clazz : sExoticEnergyHatchType) {
            if (clazz.isInstance(aHatch)) return true;
        }
        return false;
    }

    public static long getTotalEuMulti(Collection<? extends MTEHatch> hatches) {
        long rEU = 0L;
        for (MTEHatch tHatch : validMTEList(hatches)) {
            rEU = GTUtility.addSafe(
                rEU,
                GTUtility.mulSafe(
                    tHatch.getBaseMetaTileEntity()
                        .getInputVoltage(),
                    tHatch.maxWorkingAmperesIn()));
        }
        return rEU;
    }

    public static long getMaxInputVoltageMulti(Collection<? extends MTEHatch> hatches) {
        long rVoltage = 0;
        for (MTEHatch tHatch : validMTEList(hatches)) {
            rVoltage += tHatch.getBaseMetaTileEntity()
                .getInputVoltage();
        }
        return rVoltage;
    }

    public static long getAverageInputVoltageMulti(Collection<? extends MTEHatch> hatches) {
        long rVoltage = 0;
        for (MTEHatch tHatch : validMTEList(hatches)) {
            rVoltage += tHatch.getBaseMetaTileEntity()
                .getInputVoltage();
        }
        if (hatches.isEmpty()) {
            return 0;
        }
        return rVoltage / hatches.size();
    }

    public static long getMaxInputAmpsMulti(Collection<? extends MTEHatch> hatches) {
        long rAmp = 0;
        for (MTEHatch tHatch : validMTEList(hatches)) {
            rAmp += tHatch.getBaseMetaTileEntity()
                .getInputAmperage();
        }
        return rAmp;
    }

    public static long getMaxWorkingInputAmpsMulti(Collection<? extends MTEHatch> hatches) {
        long rAmp = 0;
        for (MTEHatch tHatch : validMTEList(hatches)) {
            rAmp += tHatch.maxWorkingAmperesIn();
        }
        return rAmp;
    }

    public static List<Class<? extends MTEHatch>> getAllClasses() {
        return Collections.unmodifiableList(sExoticEnergyHatchType);
    }
}
