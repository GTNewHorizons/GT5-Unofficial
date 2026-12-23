package gregtech.loaders.oreprocessing;

import static gregtech.api.recipe.RecipeMaps.millingRecipes;
import static gregtech.api.util.GTRecipeBuilder.MINUTES;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;

import com.ruling_0.materiallib.api.Material;
import com.ruling_0.materiallib.api.MaterialLibAPI;
import com.ruling_0.materiallib.api.Shape;

import gregtech.GTMod;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.StoneType;
import gregtech.api.enums.materials.Materials;
import gregtech.api.enums.materials.Shapes;
import gregtech.api.material.GTMaterialProperties;
import gregtech.api.util.GTRecipeBuilder;
import gregtech.api.util.GTUtility;
import gregtech.common.ores.GTOreAdapter;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;

/// Milling recipes making a material's milled ore from its ore blocks, raw ore and crushed ore, at the material's
/// [GTMaterialProperties#MILLING_VOLTAGE]. Netherrack mills from netherrack blocks. Ore blocks of equal yield share one
/// recipe per milling ball, with each stone variant as an alternative input.
public class ProcessingMilled implements PartRecipeGenerator {

    public static final ProcessingMilled INSTANCE = new ProcessingMilled();

    private ProcessingMilled() {}

    @Override
    public void generate(OrePrefixes prefix, Material material, Shape shape, ItemStack stack) {
        Long voltage = material.getProperty(GTMaterialProperties.MILLING_VOLTAGE);
        if (voltage == null) return;
        ItemStack soapstone = GregtechItemList.Milling_Ball_Soapstone.get(0);
        ItemStack alumina = GregtechItemList.Milling_Ball_Alumina.get(0);

        List<ItemStack> regularOres = new ArrayList<>();
        List<ItemStack> richOres = new ArrayList<>();
        for (StoneType stoneType : StoneType.VALUES) {
            ItemStack ore = GTOreAdapter.INSTANCE.getVariantStack(material, stoneType, false);
            if (ore == null) continue;
            OrePrefixes orePrefix = stoneType.getPrefix();
            boolean rich = GTMod.proxy.mNetherOreYieldMultiplier && orePrefix == OrePrefixes.oreNetherrack
                || GTMod.proxy.mEndOreYieldMultiplier && orePrefix == OrePrefixes.oreEndstone;
            (rich ? richOres : regularOres).add(GTUtility.copyAmount(rich ? 8 : 16, ore));
        }
        for (List<ItemStack> ores : Arrays.asList(regularOres, richOres)) {
            if (ores.isEmpty()) continue;
            ItemStack[] alternatives = ores.toArray(new ItemStack[0]);
            mill(material, alternatives, soapstone, 11, 48, 2 * MINUTES + 30 * SECONDS, voltage);
            mill(material, alternatives, alumina, 10, 64, 2 * MINUTES, voltage);
        }

        ItemStack raw = MaterialLibAPI.findStack(material, Shapes.rawOre, 16);
        if (raw != null) {
            mill(material, raw, soapstone, 12, 48, 2 * MINUTES + 30 * SECONDS, voltage);
            mill(material, raw, alumina, 12, 64, 2 * MINUTES, voltage);
        }
        ItemStack crushed = MaterialLibAPI.findStack(material, Shapes.crushed, 16);
        if (crushed != null) {
            mill(material, crushed, soapstone, 11, 16, 1 * MINUTES + 15 * SECONDS, voltage);
            mill(material, crushed, alumina, 10, 32, 1 * MINUTES, voltage);
        }
        if (material == Materials.Netherrack) {
            ItemStack netherrack = new ItemStack(Blocks.netherrack, 256);
            mill(material, netherrack, alumina, 10, 32, 1 * MINUTES, voltage);
            mill(material, netherrack, soapstone, 11, 16, 1 * MINUTES, voltage);
        }
    }

    private static void mill(Material material, ItemStack input, ItemStack ball, int circuit, int milled, int duration,
        long voltage) {
        addMillingRecipe(
            material,
            GTValues.RA.stdBuilder()
                .itemInputs(input, ball),
            circuit,
            milled,
            duration,
            voltage);
    }

    private static void mill(Material material, ItemStack[] alternatives, ItemStack ball, int circuit, int milled,
        int duration, long voltage) {
        addMillingRecipe(
            material,
            GTValues.RA.stdBuilder()
                .itemInputs(alternatives, ball),
            circuit,
            milled,
            duration,
            voltage);
    }

    private static void addMillingRecipe(Material material, GTRecipeBuilder builder, int circuit, int milled,
        int duration, long voltage) {
        builder.circuit(circuit)
            .itemOutputs(MaterialLibAPI.getStack(material, Shapes.milled, milled))
            .duration(duration)
            .eut(voltage)
            .addTo(millingRecipes);
    }
}
