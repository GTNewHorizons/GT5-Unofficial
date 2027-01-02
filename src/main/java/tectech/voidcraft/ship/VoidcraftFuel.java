package tectech.voidcraft.ship;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import bartworks.system.material.WerkstoffLoader;
import gregtech.api.enums.Materials;

/** Engine fluids are resolved on both sides after BartWorks registers its Werkstoff fluids. */
public final class VoidcraftFuel {

    private static Fluid ionFuel;
    private static Fluid fusionRocketFuel;
    private static Fluid magnetoplasmaFuel;
    private static Fluid fusionFuel;
    private static Fluid antimatterFuel;
    private static Fluid reactorFissionFuel;
    private static Fluid reactorFusionFuel;
    private static Fluid reactorAntimatterFuel;
    private static boolean initialized;

    private VoidcraftFuel() {
        throw new AssertionError("Static registry");
    }

    /**
     * Resolve all fuel fluids (post-init phase, both sides). Idempotent.
     */
    public static synchronized void init() {
        if (initialized) {
            return;
        }
        ionFuel = fluid(WerkstoffLoader.Xenon.getFluidOrGas(1_000));
        fusionRocketFuel = gas(Materials.Deuterium);
        magnetoplasmaFuel = gas(Materials.Argon);
        fusionFuel = gas(Materials.Helium3);
        antimatterFuel = Materials.Antimatter.mFluid;
        reactorFissionFuel = fluid(Materials.Uranium.getMolten(1));
        reactorFusionFuel = gas(Materials.Deuterium);
        reactorAntimatterFuel = Materials.Antimatter.mFluid;
        initialized = true;
    }

    private static Fluid gas(Materials material) {
        Fluid gas = fluid(material.getGas(1));
        return gas != null ? gas : fluid(material.getFluid(1));
    }

    private static Fluid fluid(FluidStack stack) {
        return stack == null ? null : stack.getFluid();
    }

    /**
     * @param type the engine family (null or a fuel-less family → null).
     */
    public static synchronized Fluid engineFuel(VoidcraftEngineType type) {
        if (type == null || !type.requiresFuel() || !initialized) {
            return null;
        }
        switch (type) {
            case ION:
                return ionFuel;
            case FUSION_ROCKET:
                return fusionRocketFuel;
            case MAGNETOPLASMA:
                return magnetoplasmaFuel;
            case FUSION:
                return fusionFuel;
            case ANTIMATTER:
                return antimatterFuel;
            default:
                return null;
        }
    }

    /**
     * @param reactor the reactor cover (must be a reactor, per {@link VoidcraftCoverComponent#isReactor()}).
     */
    public static synchronized Fluid reactorLaunchFluid(VoidcraftCoverComponent reactor) {
        if (!initialized || reactor == null) {
            return null;
        }
        switch (reactor) {
            case FISSION_REACTOR:
                return reactorFissionFuel;
            case FUSION_REACTOR:
                return reactorFusionFuel;
            case ANTIMATTER_REACTOR:
                return reactorAntimatterFuel;
            default:
                return null;
        }
    }
}
