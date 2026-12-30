package gregtech.common.tileentities.machines.multi.turbines;

import gregtech.api.util.TurbineStatCalculator;

/** A rotor has a separate optimal flow and efficiency for each kind of fuel. */
public enum TurbineFuel {

    STEAM(0.5, 1),
    /** Superheated or supercritical steam. */
    HOT_STEAM(1, 1),
    GAS(1, 1),
    PLASMA(1, 20);

    /** The EU per litre of a gas or a plasma is in the fuel recipe. */
    final double euPerLitre;
    public final int runTicks;

    TurbineFuel(double euPerLitre, int runTicks) {
        this.euPerLitre = euPerLitre;
        this.runTicks = runTicks;
    }

    /** Returns the EU/t at the optimal flow and 100% efficiency. */
    double readOptimalFuelEUt(TurbineStatCalculator rotor, boolean isLoose) {
        return switch (this) {
            case STEAM, HOT_STEAM -> euPerLitre
                * (isLoose ? rotor.getOptimalLooseSteamFlow() : rotor.getOptimalSteamFlow());
            case GAS -> isLoose ? rotor.getOptimalLooseGasFlow() : rotor.getOptimalGasFlow();
            case PLASMA -> isLoose ? rotor.getOptimalLoosePlasmaFlow() : rotor.getOptimalPlasmaFlow();
        };
    }

    double readEfficiency(TurbineStatCalculator rotor, boolean isLoose) {
        return switch (this) {
            case STEAM, HOT_STEAM -> isLoose ? rotor.getLooseSteamEfficiency() : rotor.getSteamEfficiency();
            case GAS -> isLoose ? rotor.getLooseGasEfficiency() : rotor.getGasEfficiency();
            case PLASMA -> isLoose ? rotor.getLoosePlasmaEfficiency() : rotor.getPlasmaEfficiency();
        };
    }
}
