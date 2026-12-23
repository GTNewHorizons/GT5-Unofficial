package gregtech.client;

import static gregtech.api.enums.Mods.GregTech;

import com.gtnewhorizon.gtnhlib.config.ConfigurationManager;
import com.gtnewhorizons.angelica.api.options.VideoSettings;

import gregtech.common.config.Client;

public final class AngelicaCapeOption {

    private AngelicaCapeOption() {}

    public static void register() {
        VideoSettings.booleanOption(GregTech.ID, "GT5U.options.animated_capes")
            .tooltip("GT5U.options.animated_capes.tooltip")
            .binding(() -> Client.render.renderAnimatedCapes, value -> Client.render.renderAnimatedCapes = value)
            .onSave(() -> ConfigurationManager.save(Client.class))
            .register();
    }
}
