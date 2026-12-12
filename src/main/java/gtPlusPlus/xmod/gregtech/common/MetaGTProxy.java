package gtPlusPlus.xmod.gregtech.common;

import gregtech.api.enums.TAE;
import gtPlusPlus.core.handler.AchievementHandler;
import gtPlusPlus.xmod.gregtech.common.covers.CoverManager;

public class MetaGTProxy {

    public static void preInit() {
        CoverManager.generateCustomCovers();
    }

    public static void postInit() {
        new AchievementHandler();
        // Finalise TAE
        TAE.finalizeTAE();
    }
}
