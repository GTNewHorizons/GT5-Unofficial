package gregtech.api.material;

import static gregtech.api.enums.Mods.GregTech;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;

import net.minecraftforge.common.util.ForgeDirection;

import com.ruling_0.materiallib.api.Material;
import com.ruling_0.materiallib.api.StandardProperties;
import com.ruling_0.materiallib.api.TextureSet;

import gregtech.GTLoggers;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.materials.OreShapes;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.render.PipeFaceState;
import gregtech.api.util.client.ResourceUtils;
import gregtech.client.iconContainers.blocks.MLBlockIconContainer;
import gregtech.client.iconContainers.items.MLItemIconContainer;

/// Looks up the [IIconContainer] GregTech's own renderers draw a material's art through.
///
/// Tools, pipes, ores and covers pick their art per material at draw time, so they cannot reach it through a
/// shape's item or block. Each container resolves its art from the MaterialLib shape or [GTMaterialIconSets] icon
/// set of the same name, with the same texture-set handling every shape gets.
///
/// Containers are interned per name and material, since [gregtech.api.render.TextureFactory] deduplicates
/// textures by container identity.
public final class GTMaterialIcons {

    private GTMaterialIcons() {}

    private static final Map<String, Map<Material, IIconContainer>> itemContainers = new ConcurrentHashMap<>();
    private static final Map<String, Map<Material, IIconContainer>> blockContainers = new ConcurrentHashMap<>();
    private static final Map<String, Map<Material, IIconContainer>> oreContainers = new ConcurrentHashMap<>();
    private static final Map<String, Map<Material, IIconContainer>> fallbackChoices = new ConcurrentHashMap<>();

    /// Returns `material`'s item-atlas art filed under `name`.
    public static IIconContainer item(String name, Material material) {
        return intern(itemContainers, name, material, () -> new MLItemIconContainer(name, material));
    }

    /// Same as [#item(String, Material)], filed under `prefix`'s name.
    public static IIconContainer item(OrePrefixes prefix, Material material) {
        return item(prefix.name(), material);
    }

    /// Returns `material`'s block-atlas art filed under `name`.
    public static IIconContainer block(String name, Material material) {
        return intern(blockContainers, name, material, () -> new MLBlockIconContainer(name, null, material, 0));
    }

    /// Returns `material`'s art for an unconnected pipe or wire face drawing `base` (one of
    /// [GTMaterialIconSets#FACE_STATE_BASES]), in the face's [PipeFaceState]. Falls back to `base` as
    /// [#blockOrFallback] does.
    public static IIconContainer faceState(String base, ForgeDirection face, int connections, Material material) {
        String name = GTMaterialIconSets.faceStateName(base, PipeFaceState.of(face, connections));
        return blockOrFallback(name, base, material);
    }

    /// Returns `material`'s block-atlas art filed under `name`, or under `fallback` when the first of the material's
    /// texture sets to ship either file lacks `name`. The sets are tried in the order
    /// [StandardProperties#TEXTURE_SET], then [StandardProperties#FALLBACK_TEXTURE_SETS]. The choice holds until the
    /// next atlas stitch.
    public static IIconContainer blockOrFallback(String name, String fallback, Material material) {
        return intern(fallbackChoices, name, material, () -> {
            String chosen = firstShipped(textureSets(material), name, fallback, GTMaterialIcons::blockTextureExists);
            return block(chosen, material);
        });
    }

    /// Forgets every choice made by [#blockOrFallback].
    public static void onAtlasStitched() {
        fallbackChoices.clear();
    }

    /// Returns `name` or `fallback`, whichever the first set in `sets` to ship either has, preferring `name`.
    /// Returns `fallback` when no set ships either.
    static String firstShipped(List<TextureSet> sets, String name, String fallback, Predicate<String> exists) {
        for (TextureSet set : sets) {
            if (exists.test(set.iconPath(name))) return name;
            if (exists.test(set.iconPath(fallback))) return fallback;
        }
        return fallback;
    }

    private static List<TextureSet> textureSets(Material material) {
        List<TextureSet> sets = new ArrayList<>();
        sets.add(material.getProperty(StandardProperties.TEXTURE_SET));
        List<TextureSet> fallbacks = material.getProperty(StandardProperties.FALLBACK_TEXTURE_SETS);
        if (fallbacks != null) sets.addAll(fallbacks);
        return sets;
    }

    private static boolean blockTextureExists(String path) {
        int separator = path.indexOf(':');
        String domain = path.substring(0, separator);
        String key = path.substring(separator + 1);
        return ResourceUtils.resourceExists(ResourceUtils.getCompleteBlockTextureResourceLocation(domain, key));
    }

    /// Same as [#oreBlock(String, String, Material)], in the [OreShapes#ICON_VARIANT] variant. For ore art drawn
    /// with no stone type behind it.
    public static IIconContainer oreBlock(String name, Material material) {
        return oreBlock(name, OreShapes.ICON_VARIANT, material);
    }

    /// Returns `material`'s ore art from the `variant` backing block of the `ore` or `oreSmall` shape named `name`,
    /// drawn in render pass 1 over a stone background the caller composites underneath.
    ///
    /// A texture set shipping `<name>_<variant>.png` reskins that one stone type. Every other variant uses the
    /// set's shared `<name>.png`. `variant` must be one the shape declares (see [OreShapes#iconVariantOf]).
    public static IIconContainer oreBlock(String name, String variant, Material material) {
        return intern(
            oreContainers,
            name + "_" + variant,
            material,
            () -> new MLBlockIconContainer(name, variant, material, 1));
    }

    /// Returns the item-atlas icon identifier for `name` in the texture set `setName`, falling back to the `NONE`
    /// set when that set ships no such file. For items that register material art straight into the atlas.
    public static String itemIconPath(String setName, String name) {
        String path = "gregtech:materials/" + setName + "/" + name;
        if (itemTextureExists(path)) return path;
        String fallback = "gregtech:materials/NONE/" + name;
        if (!itemTextureExists(fallback)) {
            GTLoggers.GT_FML_LOGGER.warn("No item texture for icon set {} under the name {}", setName, name);
        }
        return fallback;
    }

    /// Returns whether the item atlas ships a file for an icon identifier. An identifier without a domain resolves
    /// in GregTech's.
    public static boolean itemTextureExists(String path) {
        int separator = path.indexOf(':');
        String domain = separator < 0 ? GregTech.resourceDomain : path.substring(0, separator);
        String key = separator < 0 ? path : path.substring(separator + 1);
        return ResourceUtils.resourceExists(ResourceUtils.getCompleteItemTextureResourceLocation(domain, key));
    }

    private static IIconContainer intern(Map<String, Map<Material, IIconContainer>> containers, String name,
        Material material, Supplier<IIconContainer> create) {
        return containers.computeIfAbsent(name, key -> new ConcurrentHashMap<>())
            .computeIfAbsent(material, key -> create.get());
    }
}
