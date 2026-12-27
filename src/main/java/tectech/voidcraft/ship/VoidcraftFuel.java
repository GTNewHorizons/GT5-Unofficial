package tectech.voidcraft.ship;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import bartworks.system.material.WerkstoffLoader;
import gregtech.api.enums.Materials;

/**
 * The fuel FLUIDS of the Voidcraft mechanics (runtime registry — the bare-JVM model only knows engine types and
 * mB amounts; the fluid identity is a load-time concern).
 *
 * <p>
 * Engine families (the fuel tank, consumed by travel legs):
 *
 * <ul>
 * <li>Ion Drive — Xenon</li>
 * <li>Fusion Rocket — Deuterium</li>
 * <li>Magnetoplasma Drive — Argon</li>
 * <li>Fusion Torch — Helium-3</li>
 * <li>Antimatter Torch — Semi-Stable Antimatter</li>
 * </ul>
 *
 * <p>
 * Reactor launch fees (paid at the Gateway, scaled by the number of reactors of each type):
 *
 * <ul>
 * <li>Fission Reactor — molten Uranium-238</li>
 * <li>Fusion Reactor — Deuterium</li>
 * <li>Antimatter Reactor — Semi-Stable Antimatter</li>
 * </ul>
 *
 * <p>
 * The Plasma Nozzle, Light Sail and Field Drive burn no fuel. {@link #init()} must run in the POST-init phase on both
 * sides: BartWorks registers its Werkstoff fluids (Xenon) during its own init, which is declared {@code after:tectech},
 * so the load phase is too early (WerkstoffLoader.fluids is still empty there).
 */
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

    /** The material's gas, falling back to its fluid (whichever GT registered). */
    private static Fluid gas(Materials material) {
        Fluid gas = fluid(material.getGas(1));
        return gas != null ? gas : fluid(material.getFluid(1));
    }

    private static Fluid fluid(FluidStack stack) {
        return stack == null ? null : stack.getFluid();
    }

    /**
     * @param type the engine family (null or a fuel-less family → null).
     * @return the tank fluid for that family, or null when the family burns no fuel (or is unresolved).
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
     * @return the launch-fee fluid for that reactor type, or null when it is not a reactor (or is unresolved).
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
