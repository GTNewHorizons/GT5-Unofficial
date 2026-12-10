/*
 * Copyright (c) 2018-2020 bartimaeusnek Permission is hereby granted, free of charge, to any person obtaining a copy of
 * this software and associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following
 * conditions: The above copyright notice and this permission notice shall be included in all copies or substantial
 * portions of the Software. THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
 * INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.
 * IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN
 * ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER
 * DEALINGS IN THE SOFTWARE.
 */

package bwcrossmod.tectech;

import static gregtech.api.util.GTRecipeBuilder.INGOTS;
import static gregtech.api.util.GTRecipeBuilder.MINUTES;
import static gregtech.api.util.GTRecipeBuilder.STACKS;

import net.minecraftforge.fluids.FluidStack;

import bartworks.common.loaders.ItemRegistry;
import bartworks.system.material.WerkstoffLoader;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.util.GTOreDictUnificator;
import gtPlusPlus.core.material.MaterialMisc;
import gtPlusPlus.core.material.MaterialsAlloy;
import tectech.recipe.TTRecipeAdder;

public class TecTechResearchLoader {

    public static void runResearches() {
        TTRecipeAdder.addResearchableAssemblylineRecipe(
            ItemRegistry.voidminer[0].copy(),
            1024000,
            256,
            (int) TierEU.RECIPE_ZPM,
            24,
            new Object[] { ItemRegistry.voidminer[0].copy(),
                GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.BlackPlutonium, 9L),
                Materials.BlackPlutonium.getPlates(3), ItemList.Electric_Motor_ZPM.get(9L), ItemList.Sensor_ZPM.get(9L),
                ItemList.Field_Generator_ZPM.get(9L),
                GTOreDictUnificator.get(OrePrefixes.screw, Materials.BlackPlutonium, 36L) },
            new FluidStack[] { MaterialsAlloy.INDALLOY_140.getFluidStack(10 * INGOTS),
                WerkstoffLoader.Krypton.getFluidOrGas(20_000) },
            ItemRegistry.voidminer[1].copy(),
            2 * MINUTES,
            (int) TierEU.RECIPE_ZPM);

        // Void Miner Mk III
        TTRecipeAdder.addResearchableAssemblylineRecipe(
            ItemRegistry.voidminer[1].copy(),
            8192000,
            512,
            (int) TierEU.RECIPE_UV,
            64,
            new Object[] { ItemRegistry.voidminer[1].copy(),
                GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Neutronium, 9L),
                Materials.Neutronium.getPlates(3), ItemList.Electric_Motor_UV.get(9L), ItemList.Sensor_UV.get(9L),
                ItemList.Field_Generator_UV.get(9L),
                GTOreDictUnificator.get(OrePrefixes.screw, Materials.Neutronium, 36L) },
            new FluidStack[] { MaterialsAlloy.INDALLOY_140.getFluidStack(10 * INGOTS),
                WerkstoffLoader.Oganesson.getFluidOrGas(20_000) },
            ItemRegistry.voidminer[2].copy(),
            2 * MINUTES,
            (int) TierEU.RECIPE_UV);

        // Electric Implosion Compressor
        TTRecipeAdder.addResearchableAssemblylineRecipe(
            ItemList.Machine_Multi_ImplosionCompressor.get(1L),
            64000,
            48,
            (int) TierEU.RECIPE_UV,
            8,
            new Object[] { ItemList.Machine_Multi_ImplosionCompressor.get(1L), ItemList.Electric_Piston_UHV.get(32),
                ItemList.Electric_Motor_UHV.get(16), ItemList.Field_Generator_UHV.get(16),
                new Object[] { OrePrefixes.circuit.get(Materials.UEV), 16L },
                GTOreDictUnificator.get(OrePrefixes.wireGt16, Materials.SuperconductorUHV, 16),
                GTOreDictUnificator.get(OrePrefixes.plateSuperdense, Materials.Neutronium, 8),
                GTOreDictUnificator.get(OrePrefixes.stickLong, Materials.Neutronium, 64),
                GTOreDictUnificator.get(OrePrefixes.ring, Materials.Neutronium, 64) },
            new FluidStack[] { MaterialMisc.MUTATED_LIVING_SOLDER.getFluidStack(2 * STACKS),
                Materials.Neutronium.getMolten(4 * STACKS), Materials.Quantium.getMolten(2 * STACKS),
                Materials.DraconiumAwakened.getMolten(2 * STACKS) },
            ItemList.ElectricImplosionCompressor.get(1L),
            2 * MINUTES,
            (int) TierEU.RECIPE_UV);

    }
}
