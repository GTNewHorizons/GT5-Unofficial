package gregtech.loaders.preload;

import static gregtech.GTLoggers.GT_FML_LOGGER;

import gregtech.common.redstonecircuits.CircuitBasicLogic;
import gregtech.common.redstonecircuits.CircuitBitAnd;
import gregtech.common.redstonecircuits.CircuitCombinationLock;
import gregtech.common.redstonecircuits.CircuitEquals;
import gregtech.common.redstonecircuits.CircuitPulser;
import gregtech.common.redstonecircuits.CircuitRandomizer;
import gregtech.common.redstonecircuits.CircuitRedstoneMeter;
import gregtech.common.redstonecircuits.CircuitRepeater;
import gregtech.common.redstonecircuits.CircuitTimer;

public final class LoaderCircuitBehaviors {

    private LoaderCircuitBehaviors() {}

    public static void load() {
        GT_FML_LOGGER.debug("GTMod: Register Redstone Circuit behaviours.");
        new CircuitTimer(0);
        new CircuitBasicLogic(1);
        new CircuitRepeater(2);
        new CircuitPulser(3);
        new CircuitRedstoneMeter(4);

        new CircuitRandomizer(8);

        new CircuitCombinationLock(16);
        new CircuitBitAnd(17);
        new CircuitEquals(18);
    }
}
