package gregtech.loaders.postload.postea;

import static gregtech.api.enums.Mods.BuildCraftCore;
import static gregtech.api.util.GTRecipeBuilder.WILDCARD;
import static gregtech.loaders.postload.postea.Transformers.remapItem;
import static gregtech.loaders.postload.postea.Transformers.renameFluid;
import static gregtech.loaders.postload.postea.Transformers.replaceBlock;
import static gregtech.loaders.postload.postea.Transformers.replaceElectricItem;
import static gregtech.loaders.postload.postea.Transformers.replaceFluidContainer;
import static gregtech.loaders.postload.postea.Transformers.replaceItem;
import static gregtech.loaders.postload.postea.Transformers.replaceItemWithTag;
import static gregtech.loaders.postload.postea.Transformers.replacePlacedBlock;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagByte;

import org.jetbrains.annotations.Nullable;

import com.ruling_0.materiallib.api.MaterialLibAPI;

import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.materials.BlockShapes;
import gregtech.api.enums.materials.Materials;
import gregtech.api.enums.materials.Shapes;
import gregtech.api.material.MaterialParts;
import gregtech.api.util.GTModHandler;
import gregtech.common.blocks.BlockMiningPipe;
import gregtech.common.items.MetaGeneratedItem98;
import tectech.thing.CustomItemList;

final class IC2Transformers {

    private IC2Transformers() {}

    static void register() {
        registerItems();
        if (BuildCraftCore.isModLoaded()) registerPainters();
        // TODO: Activate when IC2 is removed to convert existing fluids
        // registerFluids();
        registerBlocks();
    }

    // spotless:off
    private static void registerItems() {
        replaceItem("IC2:itemUran238", MaterialLibAPI.getStack(Materials.Uranium, Shapes.ingot, 1));
        replaceItem("IC2:itemUran235", MaterialLibAPI.getStack(Materials.Uranium235, Shapes.ingot, 1));
        replaceItem("IC2:itemUran235small", MaterialLibAPI.getStack(Materials.Uranium235, Shapes.nugget, 1));
        replaceItem("IC2:itemPlutonium", MaterialLibAPI.getStack(Materials.Plutonium, Shapes.ingot, 1));
        replaceItem("IC2:itemPlutoniumsmall", MaterialLibAPI.getStack(Materials.Plutonium, Shapes.nugget, 1));
        replaceItem("IC2:itemFuelPlantBall", ItemList.IC2_Plantball.get(1));
        replaceItem("IC2:itemBiochaff", ItemList.IC2_BioChaff.get(1));
        replaceItem("IC2:itemDynamite", ItemList.Dynamite.get(1));

        // IC2 still registers, run on the live id
        replaceItem("IC2:itemPartCircuit", ItemList.Circuit_BasicElectronic.get(1));
        replaceItem("IC2:itemPartCircuitAdv", ItemList.Circuit_Integrated_Advanced.get(1));
        replaceItem("IC2:itemRecipePart", 0, ItemList.LV_Coil.get(1));
        replaceItem("IC2:itemOreIridium", MaterialLibAPI.getStack(Materials.IridiumMetalResidue, Shapes.dust, 1));
        // ForeignPartTable converts the other IC2:itemIngot metas
        replaceItem("IC2:itemIngot", 4, ItemList.MixedAlloyIngot.get(1));
        replaceItem("IC2:itemPartAlloy", ItemList.MixedAlloyPlate.get(1));
        replaceItem("IC2:itemPartIridium", ItemList.IridiumAlloyPlate.get(1));
        replaceItem("IC2:itemPartCarbonFibre", ItemList.RawCarbonFiber.get(1));
        replaceItem("IC2:itemPartCarbonMesh", ItemList.CarbonFiberMesh.get(1));
        replaceItem("IC2:itemPartCarbonPlate", ItemList.CarbonFiberPlate.get(1));
        replaceItem("IC2:itemDust2", 2, MaterialLibAPI.getStack(Materials.Energium, Shapes.dust, 1));
        replaceItem("IC2:blockMiningPipe", ItemList.MiningPipe.get(1));
        replaceItem("IC2:blockMiningTip", ItemList.MiningPipe.get(1));
        replaceItem("IC2:itemDoorAlloy", ItemList.ReinforcedDoor.get(1));
        replaceElectricItem("IC2:itemBatCrystal", ItemList.EnergyCrystal.get(1));
        replaceElectricItem("IC2:itemBatLamaCrystal", ItemList.LapotronCrystal.get(1));
        replaceElectricItem("IC2:itemBatRE", ItemList.Battery_RE_LV_Sodium.get(1));
        replaceElectricItem("IC2:itemBatREDischarged", ItemList.Battery_RE_LV_Sodium.get(1));
        replaceElectricItem("IC2:itemAdvBat", ItemList.Battery_RE_MV_Sodium.get(1));
        // `replaceItem` would also replace the placed blocks, since GT's machine items are block items. Convert the
        // items only
        remapItem("IC2:blockElectric", IC2Transformers::getBlockElectricReplacement);

        // IC2's empty and filled cells share one id. The IC2 air cell holds 2000 mB and the MaterialLib cell 1000 mB,
        // and so does the meta-15 cell
        replaceItem("IC2:itemCellEmpty", 0, ItemList.Cell_Empty.get(1));
        replaceItem("IC2:itemCellEmpty", 1, MaterialParts.cell(Materials.Water, 1));
        replaceItem("IC2:itemCellEmpty", 2, MaterialParts.cell(Materials.Lava, 1));
        replaceItem("IC2:itemCellEmpty", 3, MaterialParts.cell(Materials.UUMatter, 1));
        replaceItem("IC2:itemCellEmpty", 5, MaterialParts.cell(Materials.Air, 1));
        replaceItem("IC2:itemCellEmpty", 6, MaterialParts.cell(Materials.Biomass, 1));
        replaceItem("IC2:itemCellEmpty", 7, MaterialParts.cell(Materials.Biogas, 1));
        replaceItem("IC2:itemCellEmpty", 8, MaterialParts.cell(Materials.Water, 1));
        replaceItem("IC2:itemCellEmpty", 9, MaterialParts.cell(Materials.Coolant, 1));
        replaceItem("IC2:itemCellEmpty", 10, MaterialParts.cell(Materials.HotCoolant, 1));
        replaceItem("IC2:itemCellEmpty", 12, MaterialParts.cell(Materials.DistilledWater, 1));
        replaceItem("IC2:itemCellEmpty", 13, MaterialParts.cell(Materials.SuperheatedSteam, 1));
        replaceItem("IC2:itemCellEmpty", 14, MetaGeneratedItem98.FluidCell.STEAM.get());
        // metas 15-20 are the cells gtPlusPlus registered on IC2's cell item
        replaceItem("IC2:itemCellEmpty", 15, MaterialParts.cell(Materials.IndustrialStrengthHydrofluoricAcid, 1));
        replaceItem("IC2:itemCellEmpty", 16, MaterialParts.cell(Materials.SulfurousAcid, 1));
        replaceItem("IC2:itemCellEmpty", 17, MaterialParts.cell(Materials.SulfuricApatiteMix, 1));
        replaceItem("IC2:itemCellEmpty", 18, MaterialParts.cell(Materials.IndustrialStrengthHydrogenChloride, 1));
        replaceItem("IC2:itemCellEmpty", 19, MaterialParts.cell(Materials.SulfuricLithiumMix, 1));
        replaceItem("IC2:itemCellEmpty", 20, MaterialParts.cell(Materials.LithiumHydroxide, 1));
        replaceFluidContainer("IC2:itemFluidCell", ItemList.Cell_Universal_Fluid.get(1));

        // IC2 still registers its casing item, so these run on the live id
        replaceItem("IC2:itemCasing", 0, MaterialLibAPI.getStack(Materials.Copper, Shapes.itemCasing, 1));
        replaceItem("IC2:itemCasing", 1, MaterialLibAPI.getStack(Materials.Tin, Shapes.itemCasing, 1));
        replaceItem("IC2:itemCasing", 2, MaterialLibAPI.getStack(Materials.Bronze, Shapes.itemCasing, 1));
        replaceItem("IC2:itemCasing", 3, MaterialLibAPI.getStack(Materials.Gold, Shapes.itemCasing, 1));
        replaceItem("IC2:itemCasing", 4, MaterialLibAPI.getStack(Materials.Iron, Shapes.itemCasing, 1));
        replaceItem("IC2:itemCasing", 5, MaterialLibAPI.getStack(Materials.Steel, Shapes.itemCasing, 1));
        replaceItem("IC2:itemCasing", 6, MaterialLibAPI.getStack(Materials.Lead, Shapes.itemCasing, 1));
    }
    // spotless:on

    private static @Nullable ItemStack getBlockElectricReplacement(int meta) {
        return switch (meta) {
            case 0 -> ItemList.Battery_Buffer_2by2_LV.get(1); // BatBox
            case 1 -> ItemList.Battery_Buffer_2by2_HV.get(1); // MFE
            case 2 -> ItemList.Battery_Buffer_2by2_EV.get(1); // MFSU
            case 3 -> ItemList.Transformer_MV_LV.get(1); // LV Transformer
            case 4 -> ItemList.Transformer_HV_MV.get(1); // MV Transformer
            case 5 -> ItemList.Transformer_EV_HV.get(1); // HV Transformer
            case 6 -> ItemList.Transformer_IV_EV.get(1); // EV Transformer
            case 7 -> ItemList.Battery_Buffer_2by2_MV.get(1); // CESU
            default -> null;
        };
    }

    // the colors of IC2's painters in the order of BuildCraft's `EnumColor`
    private static final String[] PAINTER_COLORS = { "Black", "Red", "Green", "Brown", "Blue", "Purple", "Cyan",
        "LightGrey", "DarkGrey", "Pink", "Lime", "Yellow", "Cloud", "Magenta", "Orange", "White" };

    private static void registerPainters() {
        final ItemStack cleanBrush = GTModHandler.getModItem(BuildCraftCore.ID, "paintbrush", 1);
        replaceItem("IC2:itemToolPainter", cleanBrush);
        for (int color = 0; color < PAINTER_COLORS.length; color++) {
            final ItemStack brush = cleanBrush.copy();
            // `ItemPaintbrush` reads the brush color from the `color` tag, as an `EnumColor` id
            brush.setTagInfo("color", new NBTTagByte((byte) color));
            replaceItemWithTag("IC2:itemToolPainter" + PAINTER_COLORS[color], brush);
        }
    }

    // spotless:off
    static void registerFluids() {
        renameFluid("ic2distilledwater", "fluidliquid.distilledwater");
        renameFluid("ic2coolant", "fluidliquid.coolant");
        renameFluid("ic2hotcoolant", "fluidliquid.hotcoolant");
        renameFluid("ic2steam", "steam");
        renameFluid("ic2superheatedsteam", "fluidgas.superheatedsteam");
        renameFluid("ic2biogas", "fluidgas.biogas");
        renameFluid("ic2hotwater", "fluidliquid.distilledwater");
        renameFluid("ic2uumatter", "fluidliquid.uumatter");
        renameFluid("ic2biomass", "biomass");
    }
    // spotless: on


    // spotless:off
    private static void registerBlocks() {
        replaceBlock("IC2:blockAlloyGlass", GregTechAPI.sBlockGlass1, 10);
        replaceBlock("IC2:blockRubber", ItemList.PadBouncy.getBlock(), 0);
        replaceBlock("IC2:blockAlloy", ItemList.Block_ReinforcedConcrete.getBlock(), 13);
        replaceBlock("IC2:blockITNT", ItemList.Block_IndustrialExplosives.getBlock(), 14);
        replaceBlock("IC2:blockFenceIron", Casings.IronFence.getBlock(), 0);
        replaceBlock("IC2:blockMachine", 0, ItemList.Casing_LV.getBlock(), 1);
        replaceBlock("IC2:blockMachine", 12, ItemList.Casing_MV.getBlock(), 2);
        replaceBlock("IC2:blockMachine2", 1, CustomItemList.TeslaCoil.get(1));
        replaceBlock("IC2:blockDoorAlloy", GregTechAPI.sBlockReinforcedDoor, WILDCARD);
        replaceBlock("IC2:blockMiningPipe", GregTechAPI.sBlockMiningPipe, BlockMiningPipe.PIPE);
        // `registerItems` turns IC2 tip items into pipes
        replacePlacedBlock("IC2:blockMiningTip", GregTechAPI.sBlockMiningPipe, BlockMiningPipe.TIP);
        replaceBlock("IC2:blockMetal", 0, MaterialLibAPI.getStack(Materials.Copper, BlockShapes.block, 1));
        replaceBlock("IC2:blockMetal", 1, MaterialLibAPI.getStack(Materials.Tin, BlockShapes.block, 1));
        replaceBlock("IC2:blockMetal", 2, MaterialLibAPI.getStack(Materials.Bronze, BlockShapes.block, 1));
        replaceBlock("IC2:blockMetal", 3, MaterialLibAPI.getStack(Materials.Uranium, BlockShapes.block, 1));
        replaceBlock("IC2:blockMetal", 4, MaterialLibAPI.getStack(Materials.Lead, BlockShapes.block, 1));
        replaceBlock("IC2:blockMetal", 5, MaterialLibAPI.getStack(Materials.Steel, BlockShapes.block, 1));
    }
    // spotless:on
}
