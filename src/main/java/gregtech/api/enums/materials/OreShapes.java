package gregtech.api.enums.materials;

import static gregtech.api.enums.materials.GTShapeStore.reg;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import net.minecraft.block.Block;

import com.ruling_0.materiallib.api.MaterialLibAPI;
import com.ruling_0.materiallib.api.Shape;
import com.ruling_0.materiallib.api.StandardProperties;

import gregtech.api.enums.StoneType;
import gregtech.api.util.GTUtility;
import gregtech.common.ores.GTOreAdapter;

/// Block [Shape] declarations for GT's ores.
///
/// Variants are the lowercased names of [StoneType]'s constants (see [#STONE_TYPE_BASES]). A variant name is part
/// of a placed block's save identity, so the list must never be reordered or renamed. `oreSmall` has no variants
/// for ice stone, where small ores never generate.
///
/// [#init] runs before [Materials#init], too early to load [StoneType]. The variant data is therefore plain
/// strings, and [#stoneTypeOf] resolves a [StoneType] lazily.
public class OreShapes {

    // spotless:off
    public static Shape ore;
    public static Shape oreSmall;

    /// [StoneType]s of [gregtech.api.enums.StoneCategory#Ice], excluded from [#oreSmall]'s variants.
    private static final String[] SMALL_ORE_EXCLUDED = { "PackedIce", "BlueIce" };
    // spotless:on

    /// [StoneType]'s constant names, in declaration order and copied by hand, each with its untinted background texture
    /// as a block atlas icon name. [com.ruling_0.materiallib.api.BlockShapeBuilder#variantBase] does not check that a
    /// texture exists.
    private static final Map<String, String> STONE_TYPE_BASES = stoneTypeBases();

    /// The variant whose icon stands for the whole shape wherever GregTech draws ore art with no block behind it.
    public static final String ICON_VARIANT = variantOf("Stone");

    public static void init() {
        String[] oreVariants = STONE_TYPE_BASES.keySet()
            .stream()
            .map(OreShapes::variantOf)
            .toArray(String[]::new);
        String[] smallOreVariants = new String[STONE_TYPE_BASES.size() - SMALL_ORE_EXCLUDED.length];
        int smallIndex = 0;
        for (String stoneTypeName : STONE_TYPE_BASES.keySet()) {
            if (!isSmallOreExcluded(stoneTypeName)) {
                smallOreVariants[smallIndex++] = variantOf(stoneTypeName);
            }
        }

        var oreBuilder = MaterialLibAPI.newBlockShape("gregtech", "ore")
            .localizationFormatKey("gt.oreprefix.material_ore")
            .property(StandardProperties.EMISSIVE_LAYERS, true)
            .oreDict("ore")
            .variants(oreVariants)
            .drops(
                (material, variant, fortune, isSilkTouch, harvester) -> GTOreAdapter.INSTANCE
                    .shapeDrops(material, variant, GTUtility.isRealPlayer(harvester) ? fortune : 0, isSilkTouch, false))
            .hardness((material, variant) -> stoneBlock(variant).blockHardness)
            .resistance((material, variant) -> stoneBlock(variant).getExplosionResistance(null))
            .harvestLevel((material, variant) -> GTOreAdapter.INSTANCE.harvestLevel(material, 0));
        for (var entry : STONE_TYPE_BASES.entrySet()) {
            oreBuilder.variantBase(variantOf(entry.getKey()), entry.getValue());
        }
        ore = reg(oreBuilder.build());

        var oreSmallBuilder = MaterialLibAPI.newBlockShape("gregtech", "oreSmall")
            .localizationFormatKey("gt.oreprefix.small_material_ore")
            .property(StandardProperties.EMISSIVE_LAYERS, true)
            .oreDict("oreSmall")
            .variants(smallOreVariants)
            .drops(
                (material, variant, fortune, isSilkTouch, harvester) -> GTOreAdapter.INSTANCE
                    .shapeDrops(material, variant, GTUtility.isRealPlayer(harvester) ? fortune : 0, isSilkTouch, true))
            .hardness((material, variant) -> stoneBlock(variant).blockHardness)
            .resistance((material, variant) -> stoneBlock(variant).getExplosionResistance(null))
            .harvestLevel((material, variant) -> GTOreAdapter.INSTANCE.harvestLevel(material, -1));
        for (var entry : STONE_TYPE_BASES.entrySet()) {
            if (!isSmallOreExcluded(entry.getKey())) {
                oreSmallBuilder.variantBase(variantOf(entry.getKey()), entry.getValue());
            }
        }
        oreSmall = reg(oreSmallBuilder.build());
    }

    private static Map<String, String> stoneTypeBases() {
        Map<String, String> bases = new LinkedHashMap<>();
        bases.put("Stone", "minecraft:stone");
        bases.put("Netherrack", "minecraft:netherrack");
        bases.put("Endstone", "minecraft:end_stone");
        bases.put("BlackGranite", "gregtech:iconsets/GRANITE_BLACK_STONE");
        bases.put("RedGranite", "gregtech:iconsets/GRANITE_RED_STONE");
        bases.put("Marble", "gregtech:iconsets/MARBLE_STONE");
        bases.put("Basalt", "gregtech:iconsets/BASALT_STONE");
        bases.put("Moon", "galacticraftmoon:bottom");
        bases.put("Mars", "galacticraftmars:bottom");
        bases.put("Asteroid", "galacticraftasteroids:asteroid1");
        bases.put("Phobos", "galaxyspace:phobos/phobosstone");
        bases.put("Deimos", "galaxyspace:deimos/deimossubgrunt");
        bases.put("Ceres", "galaxyspace:ceres/ceressubgrunt");
        bases.put("Io", "galaxyspace:io/iostone");
        bases.put("Europa", "galaxyspace:europa/europaice");
        bases.put("Ganymede", "galaxyspace:ganymede/ganymedesubgrunt");
        bases.put("Callisto", "galaxyspace:callisto/callistosubgrunt");
        bases.put("Enceladus", "galaxyspace:enceladus/enceladusgrunt");
        bases.put("Titan", "galaxyspace:titan/titanstone");
        bases.put("Miranda", "galaxyspace:miranda/mirandastone");
        bases.put("Oberon", "galaxyspace:oberon/oberonstone");
        bases.put("Proteus", "galaxyspace:proteus/proteusstone");
        bases.put("Triton", "galaxyspace:triton/tritonstone");
        bases.put("Pluto", "galaxyspace:pluto/plutostone");
        bases.put("Haumea", "galaxyspace:haumea/haumeagrunt");
        bases.put("MakeMake", "galaxyspace:makemake/makemakesubgrunt");
        bases.put("Venus", "galaxyspace:venus/venussubgrunt");
        bases.put("Mercury", "galaxyspace:mercury/mercurymetalcore");
        bases.put("AlphaCentauri", "galaxyspace:acentauribb/acentauribbsubgrunt");
        bases.put("TCetiE", "galaxyspace:tcetie/tcetiestone");
        bases.put("VegaB", "galaxyspace:vegaB/vegaBsubgrunt");
        bases.put("BarnardaE", "galaxyspace:barnardaE/barnardaEsubgrunt");
        bases.put("BarnardaF", "galaxyspace:barnardaF/barnardaFsubgrunt");
        bases.put("Horus", "minecraft:obsidian");
        bases.put("AnubisAndMaahes", "amunra:basalt");
        bases.put("PackedIce", "minecraft:ice_packed");
        bases.put("SethIce", "minecraft:ice_packed");
        bases.put("SethClay", "minecraft:hardened_clay");
        bases.put("Deepslate", "minecraft:deepslate");
        bases.put("Tuff", "minecraft:tuff");
        bases.put("BlueIce", "minecraft:blue_ice");
        return bases;
    }

    private static boolean isSmallOreExcluded(String stoneTypeName) {
        for (String excluded : SMALL_ORE_EXCLUDED) {
            if (excluded.equals(stoneTypeName)) return true;
        }
        return false;
    }

    private static Block stoneBlock(String variant) {
        StoneType stoneType = stoneTypeOf(variant);
        return (stoneType == null ? StoneType.Stone : stoneType).getStone()
            .getBlock();
    }

    public static String variantOf(String stoneTypeName) {
        return stoneTypeName.toLowerCase(Locale.ROOT);
    }

    /// Returns the variant whose icon carries `stoneType`'s ore art. Small ore on ice stone falls back to
    /// [#ICON_VARIANT].
    public static String iconVariantOf(StoneType stoneType, boolean small) {
        String stoneTypeName = stoneType.name();
        if (small && isSmallOreExcluded(stoneTypeName)) return ICON_VARIANT;
        return variantOf(stoneTypeName);
    }

    /// Returns the [StoneType] a variant name resolves to, or null if `variant` names none of [#STONE_TYPE_BASES].
    public static StoneType stoneTypeOf(String variant) {
        for (String stoneTypeName : STONE_TYPE_BASES.keySet()) {
            if (variantOf(stoneTypeName).equals(variant)) {
                return StoneType.valueOf(stoneTypeName);
            }
        }
        return null;
    }

    private OreShapes() {}
}
