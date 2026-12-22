package kekztech.common.recipeLoaders;

import static gregtech.api.util.GTRecipeBuilder.WILDCARD;

import net.minecraft.item.ItemStack;

import com.ruling_0.materiallib.api.MaterialLibAPI;

import gregtech.api.enums.Circuits;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.materials.Materials;
import gregtech.api.enums.materials.Shapes;
import gregtech.api.util.GTModHandler;
import kekztech.common.Blocks;
import kekztech.common.TileEntities;

public class Crafting implements Runnable {

    @Override
    public void run() {
        // TFFT Controller
        GTModHandler.addCraftingRecipe(
            TileEntities.tfft.getStackForm(1),
            new Object[] { "ESE", "FTF", "CVC", 'E', MaterialLibAPI.getStack(Materials.EnderEye, Shapes.screw, 1), 'S',
                ItemList.Cover_Screen.get(1), 'F', ItemList.Field_Generator_LV.get(1), 'T',
                new ItemStack(Blocks.tfftStorageField, 1), 'C', "circuitData", 'V',
                MaterialLibAPI.getStack(Materials.VibrantAlloy, Shapes.rotor, 1), });

        // LSC Controller
        final Object[] lsc_recipe = { "LPL", "CBC", "LPL", 'L', ItemList.IC2_LapotronCrystal.getWildcard(1L), 'P',
            ItemList.Circuit_Chip_PIC.get(1L), 'C', Circuits.LuV.getIngredient(), 'B',
            new ItemStack(Blocks.lscLapotronicEnergyUnit, 1, 0), };
        GTModHandler.addCraftingRecipe(TileEntities.lsc.getStackForm(1), lsc_recipe);

        // LSC casing
        final Object[] lcBase_recipe = { "WBW", "RLR", "WBW", 'W', OrePrefixes.plate.ingredient(Materials.Tantalum),
            'B', OrePrefixes.frameGt.ingredient(Materials.TungstenSteel), 'R',
            OrePrefixes.stickLong.ingredient(Materials.TungstenSteel), 'L',
            OrePrefixes.block.ingredient(Materials.Lapis) };
        GTModHandler.addCraftingRecipe(new ItemStack(Blocks.lscLapotronicEnergyUnit, 1, 0), lcBase_recipe);

        // Empty Capacitor
        final Object[] lcEmpty_recipe = { "SLS", "L L", "SLS", 'S', OrePrefixes.screw.ingredient(Materials.Lapis), 'L',
            OrePrefixes.plate.ingredient(Materials.Lapis) };
        GTModHandler.addCraftingRecipe(new ItemStack(Blocks.lscLapotronicEnergyUnit, 1, 6), lcEmpty_recipe);

        // EV Capacitor
        final Object[] lcEV_recipe = { "SLS", "LCL", "SLS", 'S', OrePrefixes.screw.ingredient(Materials.Lapis), 'L',
            OrePrefixes.plate.ingredient(Materials.Lapis), 'C',
            GTModHandler.getIC2Item("lapotronCrystal", 1L, WILDCARD) };
        GTModHandler.addCraftingRecipe(new ItemStack(Blocks.lscLapotronicEnergyUnit, 1, 7), lcEV_recipe);

        // IV Capacitor
        final Object[] lcIV_recipe = { "SLS", "LOL", "SLS", 'S', OrePrefixes.screw.ingredient(Materials.Lapis), 'L',
            OrePrefixes.plate.ingredient(Materials.Lapis), 'O', ItemList.Energy_LapotronicOrb.get(1L) };
        GTModHandler.addCraftingRecipe(new ItemStack(Blocks.lscLapotronicEnergyUnit, 1, 1), lcIV_recipe);
    }
}
