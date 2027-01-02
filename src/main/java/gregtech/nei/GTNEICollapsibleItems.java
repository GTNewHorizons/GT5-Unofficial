package gregtech.nei;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import bartworks.common.items.ItemLabParts;
import bartworks.common.loaders.BioItemList;
import bartworks.common.tileentities.tiered.MTEDiode;
import bartworks.common.tileentities.tiered.MTEEnergyDistributor;
import bartworks.common.tileentities.tiered.MTEGiantOutputHatch;
import bartworks.common.tileentities.tiered.MTEHumongousInputHatch;
import bartworks.common.tileentities.tiered.MTERadioHatch;
import bartworks.system.material.BWMetaGeneratedOres;
import bartworks.system.material.WerkstoffLoader;
import codechicken.nei.ItemStackSet;
import codechicken.nei.api.API;
import detrav.enums.IDDetraveMetaGeneratedTool01;
import detrav.items.DetravMetaGeneratedTool01;
import ggfab.items.SingleUseTool;
import ggfab.mte.MTELinkedInputBus;
import goodgenerator.blocks.tileEntity.GTMetaTileEntity.MTENeutronAccelerator;
import goodgenerator.loader.Loaders;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.Mods;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ILocalizedMetaPipeEntity;
import gregtech.api.items.ItemShapeExtruder;
import gregtech.api.items.MetaGeneratedItemX32;
import gregtech.api.items.MetaGeneratedTool;
import gregtech.api.metatileentity.implementations.MTEBasicBatteryBuffer;
import gregtech.api.metatileentity.implementations.MTEBasicHull;
import gregtech.api.metatileentity.implementations.MTECable;
import gregtech.api.metatileentity.implementations.MTEFluidPipe;
import gregtech.api.metatileentity.implementations.MTEHatchDynamo;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.metatileentity.implementations.MTEHatchEnergyDebug;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.metatileentity.implementations.MTEHatchInputBusDebug;
import gregtech.api.metatileentity.implementations.MTEHatchInputDebug;
import gregtech.api.metatileentity.implementations.MTEHatchMuffler;
import gregtech.api.metatileentity.implementations.MTEHatchMultiInput;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.metatileentity.implementations.MTEHatchOutputBus;
import gregtech.api.metatileentity.implementations.MTEHatchQuadrupleHumongous;
import gregtech.api.metatileentity.implementations.MTEItemPipe;
import gregtech.api.metatileentity.implementations.MTETransformer;
import gregtech.api.metatileentity.implementations.MTEWetTransformer;
import gregtech.api.metatileentity.implementations.MTEWirelessEnergy;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;
import gregtech.common.blocks.GTBlockOre;
import gregtech.common.items.IDMetaTool01;
import gregtech.common.items.MetaGeneratedItem98;
import gregtech.common.items.MetaGeneratedItem99;
import gregtech.common.items.MetaGeneratedTool01;
import gregtech.common.tileentities.automation.MTEChestBuffer;
import gregtech.common.tileentities.automation.MTEFilter;
import gregtech.common.tileentities.automation.MTEItemDistributor;
import gregtech.common.tileentities.automation.MTERecipeFilter;
import gregtech.common.tileentities.automation.MTERegulator;
import gregtech.common.tileentities.automation.MTESuperBuffer;
import gregtech.common.tileentities.automation.MTETypeFilter;
import gregtech.common.tileentities.machines.MTEBasicHullBronze;
import gregtech.common.tileentities.machines.MTEBasicHullBronzeBricks;
import gregtech.common.tileentities.machines.MTEBasicHullSteel;
import gregtech.common.tileentities.machines.MTEBasicHullSteelBricks;
import gregtech.common.tileentities.machines.MTEHatchCraftingInputME;
import gregtech.common.tileentities.machines.MTEHatchInputBusME;
import gregtech.common.tileentities.machines.MTEHatchInputME;
import gregtech.common.tileentities.machines.basic.MTECharger;
import gregtech.common.tileentities.machines.basic.MTETurboCharger;
import gregtech.common.tileentities.machines.basic.MTEWorldAccelerator;
import gregtech.common.tileentities.machines.multi.beamcrafting.MTEHatchAdvancedOutputBeamline;
import gregtech.common.tileentities.machines.outputme.MTEHatchOutputBusME;
import gregtech.common.tileentities.machines.outputme.MTEHatchOutputME;
import gregtech.common.tileentities.storage.MTELocker;
import gregtech.common.tileentities.storage.MTEQuantumChest;
import gregtech.common.tileentities.storage.MTEQuantumTank;
import gregtech.common.tileentities.storage.MTESuperChest;
import gregtech.common.tileentities.storage.MTESuperTank;
import gregtech.loaders.misc.GTBees;
import gtPlusPlus.core.block.base.BlockBaseModular;
import gtPlusPlus.core.block.base.BlockBaseOre;
import gtPlusPlus.core.item.base.BaseItemComponent;
import gtPlusPlus.core.item.base.ore.BaseOreComponent;
import gtPlusPlus.core.item.crafting.ItemDummyResearch;
import gtPlusPlus.core.item.general.spawn.ItemCustomSpawnEgg;
import gtPlusPlus.xmod.forestry.bees.registry.GTPP_Bees;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.MTEHatchChiselBus;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.MTEHatchExtrusion;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.MTEHatchMufflerAdvanced;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.MTEHatchSolidifier;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.base.MTETransformerHiAmp;
import gtPlusPlus.xmod.gregtech.common.covers.CoverManager;
import gtPlusPlus.xmod.gregtech.common.tileentities.automation.MTEElectricAutoWorkbench;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.basic.MTEWirelessCharger;
import gtneioreplugin.plugin.block.ModBlocks;
import gtnhlanth.common.hatch.MTEBusInputFocus;
import gtnhlanth.common.hatch.MTEHatchInputBeamline;
import gtnhlanth.common.hatch.MTEHatchOutputBeamline;
import kubatech.loaders.ItemLoader;
import kubatech.loaders.item.kubaitem.KubaItems;
import kubatech.loaders.item.kubaitem.items.ItemTea;
import tectech.thing.metaTileEntity.hatch.MTEHatchDynamoMulti;
import tectech.thing.metaTileEntity.hatch.MTEHatchDynamoTunnel;
import tectech.thing.metaTileEntity.hatch.MTEHatchEnergyMulti;
import tectech.thing.metaTileEntity.hatch.MTEHatchEnergyTunnel;
import tectech.thing.metaTileEntity.hatch.MTEHatchWirelessMulti;

final class GTNEICollapsibleItems {

    private enum ExtendedGroup {

        ORE,
        FRAME,
        METAL_BLOCK,
        GRANITE_BLACK,
        SPAWN_EGG,
        BUCKET,
        MOLD,
        COMB,
        DROP,
        ITEM_CASING(OrePrefixes.itemCasing),
        STICK(OrePrefixes.stick),
        STICK_LONG(OrePrefixes.stickLong),
        CELL(OrePrefixes.CELL_TYPES.toArray(new OrePrefixes[0])),
        DUST_SMALL(OrePrefixes.dustSmall),
        CRUSHED_PURIFIED(OrePrefixes.crushedPurified),
        CRUSHED(OrePrefixes.crushed),
        DUST(OrePrefixes.dust, OrePrefixes.dustTiny, OrePrefixes.dustImpure, OrePrefixes.dustPure),
        TOOL_HEAD_SAW(OrePrefixes.toolHeadSaw),
        INGOT_HOT(OrePrefixes.ingotHot),
        INGOT(OrePrefixes.ingot),
        PLATE_DENSE(OrePrefixes.plateDense),
        PLATE(OrePrefixes.plate),
        GEM_EXQUISITE(OrePrefixes.gemExquisite),
        GEM_FLAWLESS(OrePrefixes.gemFlawless),
        GEM_FLAWED(OrePrefixes.gemFlawed),
        GEM_CHIPPED(OrePrefixes.gemChipped),
        LENS(OrePrefixes.lens);

        private final String id = "gregtech:" + name().toLowerCase(Locale.ROOT);
        private final OrePrefixes[] prefixes;

        ExtendedGroup(OrePrefixes... prefixes) {
            this.prefixes = prefixes;
        }
    }

    private final Map<Object, ItemStackSet> groups = new LinkedHashMap<>();

    private GTNEICollapsibleItems() {}

    static void register() {
        GTNEICollapsibleItems items = new GTNEICollapsibleItems();
        items.machines();
        items.materials();
        items.materialBlocks();
        items.components();
        items.tools();
        items.addonItems();
        items.groups.forEach((key, variants) -> {
            if (variants.size() < 2) return;
            var registered = API.addCollapsibleGroup(variants.values());
            if (key instanceof ExtendedGroup group) registered.setId(group.id);
        });
    }

    private void add(Object key, ItemStack stack) {
        if (GTUtility.isStackValid(stack)) {
            groups.computeIfAbsent(key, ignored -> new ItemStackSet())
                .add(stack);
        }
    }

    private void add(Object key, ItemList... entries) {
        for (ItemList entry : entries) {
            if (entry.hasBeenSet()) add(key, entry.getInternalStack_unsafe());
        }
    }

    private void materials() {
        Set<OrePrefixes> components = Set.of(
            OrePrefixes.bolt,
            OrePrefixes.gearGtSmall,
            OrePrefixes.gearGt,
            OrePrefixes.ring,
            OrePrefixes.springSmall,
            OrePrefixes.spring,
            OrePrefixes.nugget,
            OrePrefixes.round,
            OrePrefixes.screw,
            OrePrefixes.foil,
            OrePrefixes.turbineBlade,
            OrePrefixes.wireFine,
            OrePrefixes.rotor,
            OrePrefixes.toolHeadHammer,
            OrePrefixes.toolHeadWrench,
            OrePrefixes.rawOre,
            OrePrefixes.plateDouble,
            OrePrefixes.plateTriple,
            OrePrefixes.plateQuadruple,
            OrePrefixes.plateQuintuple,
            OrePrefixes.plateSuperdense);
        Map<OrePrefixes, Object> keys = new LinkedHashMap<>();
        for (OrePrefixes prefix : components) keys.put(prefix, prefix);
        for (ExtendedGroup group : ExtendedGroup.values()) {
            for (OrePrefixes prefix : group.prefixes) keys.put(prefix, group);
        }
        for (Object item : Item.itemRegistry) {
            if (item instanceof MetaGeneratedItemX32 generated) {
                for (ItemStack stack : variants(generated)) {
                    OrePrefixes prefix = generated.getOrePrefix(stack.getItemDamage());
                    addMaterial(keys, prefix, stack);
                }
            } else if (item instanceof ItemCustomSpawnEgg egg) {
                variants(egg).forEach(stack -> add(ExtendedGroup.SPAWN_EGG, stack));
            } else if (item instanceof BaseItemComponent part) {
                OrePrefixes prefix = part.componentType.getGtOrePrefix();
                if (prefix == OrePrefixes.dustTiny) add(prefix, new ItemStack(part));
                else addMaterial(keys, prefix, new ItemStack(part));
            } else if (item instanceof BaseOreComponent ore) {
                switch (ore.componentType) {
                    case CRUSHED -> add(ExtendedGroup.CRUSHED, new ItemStack(ore));
                    case CRUSHEDPURIFIED -> add(ExtendedGroup.CRUSHED_PURIFIED, new ItemStack(ore));
                    case RAWORE -> add(OrePrefixes.rawOre, new ItemStack(ore));
                    case CRUSHEDCENTRIFUGED, DUSTIMPURE, DUSTPURE -> add(ore.componentType, new ItemStack(ore));
                    default -> {}
                }
            }
        }
        variants(MetaGeneratedItem98.INSTANCE).forEach(stack -> add(ExtendedGroup.CELL, stack));
        variants(MetaGeneratedItem99.INSTANCE).forEach(stack -> add(ExtendedGroup.CELL, stack));
        for (OrePrefixes prefix : keys.keySet()) {
            variants(WerkstoffLoader.items.get(prefix)).forEach(stack -> addMaterial(keys, prefix, stack));
        }

        blocks("gems", GregTechAPI.sBlockGem1, GregTechAPI.sBlockGem2, GregTechAPI.sBlockGem3);
        blocks("sheetmetal", GregTechAPI.sBlockSheetmetalGT, GregTechAPI.sBlockSheetmetalBW);
        blocks("casings", WerkstoffLoader.BWBlockCasings);
        blocks("advancedCasings", WerkstoffLoader.BWBlockCasingsAdvanced);
    }

    private void materialBlocks() {
        for (Object entry : Block.blockRegistry) {
            if (entry instanceof GTBlockOre || entry instanceof BWMetaGeneratedOres || entry instanceof BlockBaseOre) {
                blocks(ExtendedGroup.ORE, (Block) entry);
            } else if (entry instanceof BlockBaseModular block) {
                switch (block.blockType) {
                    case STANDARD -> blocks(ExtendedGroup.METAL_BLOCK, block);
                    case FRAME -> blocks(ExtendedGroup.FRAME, block);
                    case ORE -> blocks(ExtendedGroup.ORE, block);
                }
            }
        }
        blocks(ExtendedGroup.FRAME, GregTechAPI.sBlockFrames, GregTechAPI.sBlockFramesBW);
        blocks(
            ExtendedGroup.METAL_BLOCK,
            WerkstoffLoader.BWBlocks,
            GregTechAPI.sBlockMetal1,
            GregTechAPI.sBlockMetal2,
            GregTechAPI.sBlockMetal3,
            GregTechAPI.sBlockMetal4,
            GregTechAPI.sBlockMetal5,
            GregTechAPI.sBlockMetal6,
            GregTechAPI.sBlockMetal7,
            GregTechAPI.sBlockMetal8,
            GregTechAPI.sBlockMetal9,
            GregTechAPI.sBlockMetal10);
        for (ItemStack stack : variants(Item.getItemFromBlock(GregTechAPI.sBlockGranites))) {
            if (GTOreDictUnificator.isItemStackInstanceOf(stack, OrePrefixes.stone.get(Materials.GraniteBlack))) {
                add(ExtendedGroup.GRANITE_BLACK, stack);
            }
        }
    }

    private void addMaterial(Map<OrePrefixes, Object> keys, OrePrefixes prefix, ItemStack stack) {
        Object key = keys.get(prefix);
        if (key == null) return;
        if (key == ExtendedGroup.CELL && GTOreDictUnificator.isItemStackInstanceOf(stack, "cellEmpty")) return;
        if (key == ExtendedGroup.INGOT && (GTOreDictUnificator.isItemStackInstanceOf(stack, "itemRubber")
            || GTOreDictUnificator.isItemStackInstanceOf(stack, OrePrefixes.ingot.get(Materials.Steeleaf)))) return;
        add(key, stack);
    }

    private void blocks(Object key, Block... blocks) {
        for (Block block : blocks) {
            if (block != null) variants(Item.getItemFromBlock(block)).forEach(stack -> add(key, stack));
        }
    }

    private static List<ItemStack> variants(Item item) {
        List<ItemStack> stacks = new ArrayList<>();
        if (item != null) item.getSubItems(item, null, stacks);
        return stacks;
    }

    private void components() {
        add("dyes", ItemList.DYE_ONLY_ITEMS);
        add("sprays", ItemList.SPRAY_CAN_DYES);
        add("sprays", ItemList.SPRAY_CAN_DYES_USED);
        add("wirelessCovers", ItemList.WIRELESS_ENERGY_COVERS);
        add("wirelessCovers", ItemList.Cover_Wireless_Energy_Debug);
        add("extruderShapes", ItemList.Shape_Empty);
        for (Item shape : ItemShapeExtruder.shapes) add("extruderShapes", new ItemStack(shape));

        for (ItemList entry : ItemList.values()) {
            String name = entry.name();
            if (name.startsWith("Shape_Mold_")) add(ExtendedGroup.MOLD, entry);
            if (name.startsWith("Coin_") || name.startsWith("Credit_Greg_")) add("coins", entry);
            if (name.startsWith("ThermosCan_") && entry != ItemList.ThermosCan_Empty) add("thermos", entry);
            if (name.startsWith("Ice_Cream_") && entry != ItemList.Ice_Cream_Trophy) add("iceCream", entry);
        }
    }

    private void tools() {
        Set<Integer> pocket = new HashSet<>();
        for (IDMetaTool01 tool : IDMetaTool01.values()) {
            if (tool.name()
                .startsWith("POCKET_")) pocket.add(tool.ID);
        }
        tools(MetaGeneratedTool01.INSTANCE, pocket);
        Set<Integer> scanners = new HashSet<>();
        for (IDDetraveMetaGeneratedTool01 tool : IDDetraveMetaGeneratedTool01.values()) {
            if (tool.name()
                .startsWith("ProspectorScanner")) scanners.add(tool.ID);
        }
        tools(DetravMetaGeneratedTool01.INSTANCE, scanners);
    }

    private void tools(MetaGeneratedTool item, Set<Integer> ids) {
        for (ItemStack stack : variants(item)) {
            if (ids.contains(stack.getItemDamage())) add(item, stack);
        }
    }

    private void addonItems() {
        if (GregtechItemList.PyrotheumBucket.hasBeenSet()) {
            variants(GregtechItemList.PyrotheumBucket.getItem()).forEach(stack -> add(ExtendedGroup.BUCKET, stack));
        }
        for (SingleUseTool tool : SingleUseTool.values()) {
            if (tool.mold.hasBeenSet()) add(ExtendedGroup.MOLD, tool.mold.get(1));
        }
        if (GregtechItemList.Laser_Lens_WoodsGlass.hasBeenSet()) {
            add(ExtendedGroup.LENS, GregtechItemList.Laser_Lens_WoodsGlass.get(1));
        }
        if (Mods.Forestry.isModLoaded()) {
            variants(GTBees.combs).forEach(stack -> add(ExtendedGroup.COMB, stack));
            variants(GTPP_Bees.combs).forEach(stack -> add(ExtendedGroup.COMB, stack));
            variants(GTBees.drop).forEach(stack -> add(ExtendedGroup.DROP, stack));
            variants(GTPP_Bees.drop).forEach(stack -> add(ExtendedGroup.DROP, stack));
        }
        for (ItemStack stack : variants(BioItemList.vanillaBioLabParts)) {
            switch (stack.getItemDamage()) {
                case ItemLabParts.PETRI_DISH -> add("petriDishes", stack);
                case ItemLabParts.DNA_FLASK -> add("dnaFlasks", stack);
                case ItemLabParts.PLASMID_CELL -> add("plasmids", stack);
            }
        }
        variants(Loaders.fluidCore).forEach(stack -> add("fluidCores", stack));
        variants(CoverManager.Cover_Gt_Machine_Casing).forEach(stack -> add("casingCovers", stack));
        for (ItemStack stack : variants(ItemLoader.kubaitems)) {
            if (KubaItems.getItemProxy(stack) instanceof ItemTea) add("tea", stack);
        }
        for (Block block : ModBlocks.blocks.values()) add("dimensions", new ItemStack(block));
        for (ItemDummyResearch.ASSEMBLY_LINE_RESEARCH research : ItemDummyResearch.ASSEMBLY_LINE_RESEARCH.values()) {
            add("research", ItemDummyResearch.getResearchStack(research, 1));
        }
        for (GregtechItemList entry : GregtechItemList.values()) {
            if (entry.hasBeenSet() && entry.name()
                .startsWith("Energy_Core_")) add("energyCores", entry.get(1));
        }
        if (GregtechItemList.SimpleHandPump.hasBeenSet()) {
            variants(GregtechItemList.SimpleHandPump.getItem()).forEach(stack -> add("pumps", stack));
        }
    }

    private void machines() {
        Map<Class<?>, Class<?>> families = new HashMap<>();
        family(families, MTEBasicBatteryBuffer.class);
        family(
            families,
            MTEBasicHull.class,
            MTEBasicHullBronze.class,
            MTEBasicHullBronzeBricks.class,
            MTEBasicHullSteel.class,
            MTEBasicHullSteelBricks.class);
        family(families, MTEHatchDynamo.class, MTEHatchDynamoMulti.class);
        family(
            families,
            MTEHatchInput.class,
            MTEHatchMultiInput.class,
            MTEHatchInputME.class,
            MTEHatchInputDebug.class,
            MTEHatchInputBeamline.class,
            MTEHumongousInputHatch.class,
            MTEHatchQuadrupleHumongous.class);
        family(
            families,
            MTEHatchOutput.class,
            MTEHatchOutputME.class,
            MTEHatchOutputBeamline.class,
            MTEGiantOutputHatch.class,
            MTEHatchAdvancedOutputBeamline.class);
        family(families, MTEHatchEnergyTunnel.class);
        family(families, MTEHatchDynamoTunnel.class);
        family(families, MTEHatchMuffler.class, MTEHatchMufflerAdvanced.class);
        family(
            families,
            MTEHatchInputBus.class,
            MTEHatchInputBusME.class,
            MTEHatchInputBusDebug.class,
            MTELinkedInputBus.class,
            MTEBusInputFocus.class,
            MTEHatchCraftingInputME.class);
        family(families, MTEHatchOutputBus.class, MTEHatchOutputBusME.class);
        family(
            families,
            MTEHatchEnergy.class,
            MTEHatchEnergyMulti.class,
            MTEHatchEnergyDebug.class,
            MTEWirelessEnergy.class,
            MTEHatchWirelessMulti.class);
        family(families, MTENeutronAccelerator.class);
        family(families, MTEHatchSolidifier.class);
        family(families, MTEHatchExtrusion.class);
        family(families, MTEHatchChiselBus.class);
        family(families, MTESuperTank.class);
        family(families, MTEQuantumTank.class);
        family(families, MTESuperChest.class);
        family(families, MTEQuantumChest.class);
        family(families, MTELocker.class);
        family(families, MTETransformer.class);
        family(families, MTETransformerHiAmp.class);
        family(families, MTEChestBuffer.class);
        family(families, MTEFilter.class);
        family(families, MTETypeFilter.class);
        family(families, MTERegulator.class);
        family(families, MTESuperBuffer.class);
        family(families, MTEItemDistributor.class);
        family(families, MTERecipeFilter.class);
        family(families, MTEElectricAutoWorkbench.class);
        family(families, MTEWetTransformer.class);
        family(families, MTECharger.class);
        family(families, MTETurboCharger.class);
        family(families, MTEEnergyDistributor.class);
        family(families, MTEWorldAccelerator.class);
        family(families, MTEWirelessCharger.class);
        family(families, MTERadioHatch.class);

        for (IMetaTileEntity machine : GregTechAPI.METATILEENTITIES) {
            if (machine == null) continue;
            Object key = groupKey(machine, families);
            if (key == null) continue;
            add(key, machine.getStackForm(1));
        }
    }

    private static void family(Map<Class<?>, Class<?>> families, Class<?> first, Class<?>... others) {
        families.put(first, first);
        for (Class<?> other : others) families.put(other, first);
    }

    private static Object groupKey(IMetaTileEntity machine, Map<Class<?>, Class<?>> families) {
        if (machine instanceof MTEItemPipe || machine instanceof MTEFluidPipe || machine instanceof MTECable) {
            return ((ILocalizedMetaPipeEntity) machine).getPrefixKey();
        }
        if (machine instanceof MTEDiode diode) return diode.maxAmperesOut();
        if (machine instanceof MTEHatchCraftingInputME bus && bus.supportsFluids()) return null;
        return families.get(machine.getClass());
    }
}
