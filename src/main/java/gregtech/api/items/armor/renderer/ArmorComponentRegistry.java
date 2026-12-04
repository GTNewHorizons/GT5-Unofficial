package gregtech.api.items.armor.renderer;

import static gregtech.GTLoggers.GT_FML_LOGGER;

import java.awt.image.BufferedImage;
import java.io.FileNotFoundException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import gregtech.api.items.armor.MechArmorAugmentRegistries.Augments;
import gregtech.api.items.armor.MechArmorAugmentRegistries.Cores;
import gregtech.api.items.armor.MechArmorAugmentRegistries.Frames;

public class ArmorComponentRegistry {

    public static final Map<String, ArmorComponent> componentCache = new HashMap<>();
    public static final String BASE_ARMOR_FOLDER = "textures/model/armor/";

    private static final String FRAMELESS = "frameless";

    public static void loadAllAssets() {
        clearCache();

        loadModelFile("frames/" + FRAMELESS, FRAMELESS);
        for (Frames frame : Frames.values()) loadModelFile("frames/" + idOf(frame), idOf(frame));
        for (Cores core : Cores.values()) loadModelFile("cores/" + idOf(core), idOf(core));
        for (Augments augment : Augments.values()) loadModelFile("augments/" + idOf(augment), idOf(augment));

        GT_FML_LOGGER.info("[GTNH-VoxelArmor] Loaded {} armor components", componentCache.size());
    }

    private static String idOf(Enum<?> entry) {
        return entry.name()
            .toLowerCase();
    }

    private static void loadModelFile(String path, String componentPrefix) {
        ResourceLocation location = new ResourceLocation("gregtech", BASE_ARMOR_FOLDER + path + ".bbmodel");
        IResourceManager resourceManager = Minecraft.getMinecraft()
            .getResourceManager();

        try (InputStreamReader reader = new InputStreamReader(
            resourceManager.getResource(location)
                .getInputStream(),
            StandardCharsets.UTF_8)) {

            JsonObject root = new JsonParser().parse(reader)
                .getAsJsonObject();

            BufferedImage texture = BlockbenchModelParser.readEmbeddedTexture(root);
            if (texture == null) {
                GT_FML_LOGGER.error("[GTNH-VoxelArmor] '{}' has no embedded texture, skipping", path);
                return;
            }

            for (Map.Entry<String, BakedArmorModel> piece : BlockbenchModelParser.parse(root)
                .entrySet()) {
                String componentId = componentPrefix + "_"
                    + piece.getKey()
                        .toLowerCase();
                componentCache.put(componentId, new ArmorComponent(componentId, piece.getValue(), texture));
            }
        } catch (FileNotFoundException _) {

        } catch (Exception e) {
            GT_FML_LOGGER.error("[GTNH-VoxelArmor] Failed to load '{}'", path, e);
        }
    }

    public static void clearCache() {
        componentCache.clear();
    }

    public static ArmorComponent getComponent(String key) {
        return componentCache.get(key);
    }
}
