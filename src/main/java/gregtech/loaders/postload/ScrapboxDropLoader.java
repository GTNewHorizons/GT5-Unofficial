package gregtech.loaders.postload;

import static gregtech.GTLoggers.GT_FML_LOGGER;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import com.ruling_0.materiallib.api.MaterialLibAPI;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.materials.CellShapes;
import gregtech.api.enums.materials.Materials;
import gregtech.api.enums.materials.Shapes;
import gregtech.api.util.GTModHandler;

public class ScrapboxDropLoader implements Runnable {

    @Override
    public void run() {
        GT_FML_LOGGER.debug("GTMod: adding Scrapbox Drops.");

        GTModHandler.addScrapboxDrop(200.0F, ItemList.Scrap.get(1L));
        GTModHandler.addScrapboxDrop(9.5F, new ItemStack(Items.wooden_hoe));
        GTModHandler.addScrapboxDrop(2.0F, new ItemStack(Items.wooden_axe));
        GTModHandler.addScrapboxDrop(2.0F, new ItemStack(Items.wooden_sword));
        GTModHandler.addScrapboxDrop(2.0F, new ItemStack(Items.wooden_shovel));
        GTModHandler.addScrapboxDrop(2.0F, new ItemStack(Items.wooden_pickaxe));
        GTModHandler.addScrapboxDrop(2.0F, new ItemStack(Items.sign));
        GTModHandler.addScrapboxDrop(9.5F, new ItemStack(Items.stick));
        GTModHandler.addScrapboxDrop(5.0F, new ItemStack(Blocks.dirt));
        GTModHandler.addScrapboxDrop(3.0F, new ItemStack(Blocks.grass));
        GTModHandler.addScrapboxDrop(3.0F, new ItemStack(Blocks.gravel));
        GTModHandler.addScrapboxDrop(0.5F, new ItemStack(Blocks.pumpkin));
        GTModHandler.addScrapboxDrop(1.0F, new ItemStack(Blocks.soul_sand));
        GTModHandler.addScrapboxDrop(2.0F, new ItemStack(Blocks.netherrack));
        GTModHandler.addScrapboxDrop(1.0F, new ItemStack(Items.bone));
        GTModHandler.addScrapboxDrop(9.0F, new ItemStack(Items.rotten_flesh));
        GTModHandler.addScrapboxDrop(0.4F, new ItemStack(Items.cooked_porkchop));
        GTModHandler.addScrapboxDrop(0.4F, new ItemStack(Items.cooked_beef));
        GTModHandler.addScrapboxDrop(0.4F, new ItemStack(Items.cooked_chicken));
        GTModHandler.addScrapboxDrop(0.5F, new ItemStack(Items.apple));
        GTModHandler.addScrapboxDrop(0.5F, new ItemStack(Items.bread));
        GTModHandler.addScrapboxDrop(0.1F, new ItemStack(Items.cake));
        GTModHandler.addScrapboxDrop(1.0F, ItemList.IC2_Food_Can_Filled.get(1L));
        GTModHandler.addScrapboxDrop(2.0F, ItemList.IC2_Food_Can_Spoiled.get(1L));
        GTModHandler.addScrapboxDrop(0.2F, MaterialLibAPI.getStack(Materials.Silicon, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(1.0F, MaterialLibAPI.getStack(Materials.Water, CellShapes.cell, 1));
        GTModHandler.addScrapboxDrop(2.0F, ItemList.Cell_Empty.get(1L));
        GTModHandler.addScrapboxDrop(5.0F, MaterialLibAPI.getStack(Materials.Paper, Shapes.plate, 1));
        GTModHandler.addScrapboxDrop(1.0F, new ItemStack(Items.leather));
        GTModHandler.addScrapboxDrop(1.0F, new ItemStack(Items.feather));
        GTModHandler.addScrapboxDrop(0.7F, ItemList.IC2_Plantball.get(1L));
        GTModHandler.addScrapboxDrop(3.8F, MaterialLibAPI.getStack(Materials.Wood, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(0.6F, new ItemStack(Items.slime_ball));
        GTModHandler.addScrapboxDrop(0.8F, MaterialLibAPI.getStack(Materials.Rubber, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(2.7F, ItemList.IC2_SuBattery.get(1L));
        GTModHandler.addScrapboxDrop(3.6F, ItemList.Circuit_Primitive.get(1L));
        GTModHandler.addScrapboxDrop(0.8F, ItemList.Circuit_Parts_Advanced.get(1L));
        GTModHandler.addScrapboxDrop(1.8F, ItemList.Circuit_Board_Basic.get(1L));
        GTModHandler.addScrapboxDrop(0.4F, ItemList.Circuit_Board_Advanced.get(1L));
        GTModHandler.addScrapboxDrop(0.2F, ItemList.Circuit_Board_Elite.get(1L));
        GTModHandler.addScrapboxDrop(0.9F, MaterialLibAPI.getStack(Materials.Redstone, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(0.8F, MaterialLibAPI.getStack(Materials.Glowstone, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(0.8F, MaterialLibAPI.getStack(Materials.Coal, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(2.5F, MaterialLibAPI.getStack(Materials.Charcoal, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(1.0F, MaterialLibAPI.getStack(Materials.Iron, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(1.0F, MaterialLibAPI.getStack(Materials.Gold, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(0.5F, MaterialLibAPI.getStack(Materials.Silver, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(0.5F, MaterialLibAPI.getStack(Materials.Electrum, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(1.2F, MaterialLibAPI.getStack(Materials.Tin, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(1.2F, MaterialLibAPI.getStack(Materials.Copper, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(0.5F, MaterialLibAPI.getStack(Materials.Bauxite, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(0.5F, MaterialLibAPI.getStack(Materials.Aluminium, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(0.5F, MaterialLibAPI.getStack(Materials.Lead, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(0.5F, MaterialLibAPI.getStack(Materials.Nickel, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(0.5F, MaterialLibAPI.getStack(Materials.Zinc, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(0.5F, MaterialLibAPI.getStack(Materials.Brass, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(0.5F, MaterialLibAPI.getStack(Materials.Steel, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(1.5F, MaterialLibAPI.getStack(Materials.Obsidian, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(1.5F, MaterialLibAPI.getStack(Materials.Sulfur, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(2.0F, MaterialLibAPI.getStack(Materials.Saltpeter, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(2.0F, MaterialLibAPI.getStack(Materials.Lazurite, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(2.0F, MaterialLibAPI.getStack(Materials.Pyrite, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(2.0F, MaterialLibAPI.getStack(Materials.Calcite, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(2.0F, MaterialLibAPI.getStack(Materials.Sodalite, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(4.0F, MaterialLibAPI.getStack(Materials.Netherrack, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(4.0F, MaterialLibAPI.getStack(Materials.Flint, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(0.03F, MaterialLibAPI.getStack(Materials.Platinum, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(0.03F, MaterialLibAPI.getStack(Materials.Tungsten, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(0.03F, MaterialLibAPI.getStack(Materials.Chrome, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(0.03F, MaterialLibAPI.getStack(Materials.Titanium, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(0.03F, MaterialLibAPI.getStack(Materials.Magnesium, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(0.03F, MaterialLibAPI.getStack(Materials.Endstone, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(0.5F, MaterialLibAPI.getStack(Materials.GarnetRed, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(0.5F, MaterialLibAPI.getStack(Materials.GarnetYellow, Shapes.dust, 1));
        GTModHandler.addScrapboxDrop(0.05F, MaterialLibAPI.getStack(Materials.Olivine, Shapes.gem, 1));
        GTModHandler.addScrapboxDrop(0.05F, MaterialLibAPI.getStack(Materials.Ruby, Shapes.gem, 1));
        GTModHandler.addScrapboxDrop(0.05F, MaterialLibAPI.getStack(Materials.Sapphire, Shapes.gem, 1));
        GTModHandler.addScrapboxDrop(0.05F, MaterialLibAPI.getStack(Materials.GreenSapphire, Shapes.gem, 1));
        GTModHandler.addScrapboxDrop(0.05F, MaterialLibAPI.getStack(Materials.Emerald, Shapes.gem, 1));
        GTModHandler.addScrapboxDrop(0.05F, MaterialLibAPI.getStack(Materials.Diamond, Shapes.gem, 1));
    }
}
