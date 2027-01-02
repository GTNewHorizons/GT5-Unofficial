package gregtech.loaders.postload;

import static gregtech.GTLoggers.GT_FML_LOGGER;

import galacticgreg.WorldGeneratorSpace;
import gregtech.api.enums.GTStones;
import gregtech.api.enums.OreMixes;
import gregtech.api.enums.SmallOres;
import gregtech.common.GTWorldgenerator;
import gregtech.common.WorldgenDeepDarkOres;

public final class GTWorldgenloader {

    private GTWorldgenloader() {}

    public static void load() {
        new GTWorldgenerator();
        new WorldGeneratorSpace();

        // GT Stones
        for (GTStones stone : GTStones.VALUES) {
            stone.addGTStone();
        }

        // GT Default Small Ores
        for (SmallOres smallOre : SmallOres.values()) {
            smallOre.addGTSmallOre();
        }

        new WorldgenDeepDarkOres();

        // GT Veins registration
        for (OreMixes oreMix : OreMixes.VALUES) {
            oreMix.addGTOreLayer();
        }

        GT_FML_LOGGER.debug("Started Galactic Greg ore gen code");
    }
}
