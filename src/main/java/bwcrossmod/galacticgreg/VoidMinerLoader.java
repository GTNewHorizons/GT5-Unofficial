package bwcrossmod.galacticgreg;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.ruling_0.materiallib.api.Material;
import com.ruling_0.materiallib.api.MaterialLibAPI;

import cpw.mods.fml.common.registry.GameRegistry;
import galacticgreg.api.enums.DimensionDef;
import gregtech.api.enums.Mods;
import gregtech.api.enums.StoneType;
import gregtech.api.enums.materials.Materials;
import gregtech.api.material.MaterialUtils;
import gregtech.common.config.Gregtech;
import gregtech.common.ores.GTOreAdapter;
import it.unimi.dsi.fastutil.objects.Object2FloatMap;
import it.unimi.dsi.fastutil.objects.Object2FloatOpenHashMap;

public class VoidMinerLoader {

    private static final Logger LOGGER = LogManager.getLogger(VoidMinerLoader.class);

    /// Adds every material with an ore on [StoneType#Stone] to the Deep Dark void miner list, plus HEE's endium ore,
    /// which stands in for Endium's, weighted by [Gregtech.VoidMiners#oreWeightsDD].
    public static void init() {
        var weights = parseWeights(Gregtech.voidMiners.oreWeightsDD);

        for (Material mat : MaterialLibAPI.getMaterials()) {
            if (GTOreAdapter.INSTANCE.getVariantStack(mat, StoneType.Stone, false) == null) continue;

            VoidMinerUtility.addMaterialToDimensionList(
                DimensionDef.DimNames.DEEPDARK,
                mat,
                weights.getFloat(MaterialUtils.internalName(mat)));
        }
        if (Mods.HardcoreEnderExpansion.isModLoaded()) {
            VoidMinerUtility.addBlockToDimensionList(
                DimensionDef.DimNames.DEEPDARK,
                GameRegistry.findBlock(Mods.HardcoreEnderExpansion.ID, "endium_ore"),
                0,
                weights.getFloat(MaterialUtils.internalName(Materials.Endium)));
        }
    }

    private static Object2FloatMap<String> parseWeights(String[] lines) {
        Object2FloatMap<String> out = new Object2FloatOpenHashMap<>();

        out.defaultReturnValue(1f);

        for (String line : lines) {
            String[] pieces = line.split(":");

            if (pieces.length != 2) {
                LOGGER.error("Malformed weight config: \"{}\"", line);
                continue;
            }

            float weight;
            try {
                weight = Float.parseFloat(pieces[1]);
            } catch (NumberFormatException e) {
                LOGGER.error("Unable to parse weight: \"{}\"", line);
                continue;
            }

            // We should maybe check this since we actually do have an ore named "InfinityCatalyst"...
            if (Float.isNaN(weight) || Float.isInfinite(weight)) {
                LOGGER.error("Invalid weight: \"{}\"", line);
                continue;
            }

            out.put(pieces[0].trim(), weight);
        }

        return out;
    }
}
