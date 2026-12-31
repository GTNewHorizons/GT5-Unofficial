package bartworks.util;

import java.util.List;
import java.util.function.Predicate;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import bartworks.API.enums.BioCultureEnum;
import bartworks.API.enums.BioDataEnum;
import bartworks.common.loaders.FluidLoader;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;
import gregtech.common.items.MetaGeneratedItem98;
import gregtech.common.items.behaviors.BehaviourDataOrb;

public final class BioLabModuleRecipe {

    public static final int PRIMER_SYNTHESIS = 0;
    public static final int PCR_THERMOCYCLE = 1;
    public static final int PLASMID_SYNTHESIS = 2;
    public static final int TRANSFORMATION = 3;

    private static final int STEMCELL_CHANCE = 25_00;
    private static final int FULL_CHANCE = 100_00;

    private BioLabModuleRecipe() {}

    public static final class Match {

        public final int tier;
        public final int[] consumedSlots;
        public final FluidStack fluid;
        public final ItemStack[] outputs;
        public final int[] outputChances;

        private Match(int tier, int[] consumedSlots, FluidStack fluid, ItemStack[] outputs, int[] outputChances) {
            this.tier = tier;
            this.consumedSlots = consumedSlots;
            this.fluid = fluid;
            this.outputs = outputs;
            this.outputChances = outputChances;
        }
    }

    public static Match find(int module, List<ItemStack> inputs) {
        return switch (module) {
            case PRIMER_SYNTHESIS -> primerSynthesis(inputs);
            case PCR_THERMOCYCLE -> pcrThermocycle(inputs);
            case PLASMID_SYNTHESIS -> plasmidSynthesis(inputs);
            case TRANSFORMATION -> transformation(inputs);
            default -> null;
        };
    }

    private static Match primerSynthesis(List<ItemStack> inputs) {
        int[] slots = matchSlots(
            inputs,
            BioLabModuleRecipe::isDataball,
            stack -> isCell(stack, MetaGeneratedItem98.FluidCell.BENZENESULFONIC_ACID),
            stack -> GTUtility.areStacksEqual(stack, Materials.Ammonia.getCells(1)),
            stack -> GTOreDictUnificator.isItemStackInstanceOf(stack, "dustIodine"));
        if (slots == null) return null;
        BioData gene = getBioDataFromOrb(inputs.get(slots[0]));
        if (gene == null) return null;
        ItemStack primer = ItemList.Primer.get(1);
        primer.setTagCompound(BioData.getNBTTagFromBioData(gene));
        return new Match(
            1 + gene.getTier(),
            new int[] { slots[1], slots[2], slots[3] },
            new FluidStack(FluidLoader.ProtectedMononucleotides, 1_000),
            new ItemStack[] { primer, ItemList.Cell_Empty.get(2) },
            new int[] { FULL_CHANCE, FULL_CHANCE });
    }

    private static Match pcrThermocycle(List<ItemStack> inputs) {
        int[] slots = matchSlots(
            inputs,
            stack -> isDNAFlask(stack, true) || isPlasmidFlask(stack, true),
            BioLabModuleRecipe::isPrimer,
            stack -> isCell(stack, MetaGeneratedItem98.FluidCell.POLYMERASE),
            stack -> GTUtility.areStacksEqual(stack, Materials.Magnesiumchloride.getDust(1)));
        if (slots == null) return null;
        BioData template = getBioDataFromFlaskOrPlasmid(inputs.get(slots[0]));
        BioData primer = getBioDataFromFlaskOrPlasmid(inputs.get(slots[1]));
        if (template == null || primer == null) return null;
        boolean directTemplate = template.getName()
            .equals(primer.getName());
        boolean genomeTemplate = (template.getName()
            .equals(BioDataEnum.PenicilliumChrysogenum.name)
            && primer.getName()
                .equals(BioDataEnum.PenicillinSynthase.name))
            || (template.getName()
                .equals(BioDataEnum.EscherichiaCadaver.name)
                && primer.getName()
                    .equals(BioDataEnum.BetaLactamase.name))
            || (template.getName()
                .equals(BioDataEnum.MammalianGenome.name)
                && primer.getName()
                    .equals(BioDataEnum.Oct4Sox2Klf4cMyc.name))
            || (template.getName()
                .equals(BioDataEnum.BarnadafisArboriatoris.name)
                && primer.getName()
                    .equals(BioDataEnum.XenoxeneSynthase.name))
            || (template.getName()
                .equals(BioDataEnum.TcetieisFucusSerratus.name)
                && primer.getName()
                    .equals(BioDataEnum.TcetiEPSIII.name));
        if (!directTemplate && !genomeTemplate) return null;
        return new Match(
            1 + primer.getTier(),
            slots,
            new FluidStack(FluidLoader.Mononucleotides, 1_000),
            new ItemStack[] { BioDataEnum.getDNASampleFlask(primer), ItemList.Cell_Empty.get(1) },
            new int[] { primer.getChance(), FULL_CHANCE });
    }

    private static Match plasmidSynthesis(List<ItemStack> inputs) {
        int[] slots = matchSlots(
            inputs,
            stack -> isCell(stack, MetaGeneratedItem98.FluidCell.RESTRICTION_ENDONUCLEASE),
            stack -> isCell(stack, MetaGeneratedItem98.FluidCell.DNA_LIGASE),
            stack -> isDNAFlask(stack, true),
            stack -> isPlasmidFlask(stack, true),
            stack -> GTUtility.areStacksEqual(stack, Materials.Magnesiumchloride.getDust(1)));
        boolean dnaVector = false;
        if (slots == null) {
            slots = matchSlots(
                inputs,
                stack -> isCell(stack, MetaGeneratedItem98.FluidCell.RESTRICTION_ENDONUCLEASE),
                stack -> isCell(stack, MetaGeneratedItem98.FluidCell.DNA_LIGASE),
                stack -> isDNAFlaskOf(stack, BioDataEnum.BetaLactamase),
                stack -> isDNAFlaskOf(stack, BioDataEnum.EscherichiaKoli),
                stack -> GTUtility.areStacksEqual(stack, Materials.Magnesiumchloride.getDust(1)));
            if (slots == null) return null;
            dnaVector = true;
        }
        BioData gene = getBioDataFromFlaskOrPlasmid(inputs.get(slots[2]));
        BioData vector = getBioDataFromFlaskOrPlasmid(inputs.get(slots[3]));
        if (gene == null || vector == null) return null;
        boolean xenoxeneVector = BioDataEnum.XenoxeneSynthase.name.equals(vector.getName());
        if (!dnaVector && !BioDataEnum.BetaLactamase.name.equals(vector.getName()) && !xenoxeneVector) return null;
        if (!dnaVector && xenoxeneVector && !BioDataEnum.TcetiEPSIII.name.equals(gene.getName())) return null;
        int plasmidChance = BioDataEnum.LOOKUPS_BY_BIODATA.getOrDefault(gene, BioDataEnum.NullBioData).plasmidChance;
        ItemStack plasmid = !dnaVector && xenoxeneVector ? BioDataEnum.XenoxeneTransformation.plasmidCell.get(1)
            : BioDataEnum.getPlasmidCell(gene);
        return new Match(
            1 + gene.getTier(),
            slots,
            GTModHandler.getDistilledWater(1_000),
            new ItemStack[] { plasmid, ItemList.Cell_Empty.get(2) },
            new int[] { plasmidChance, FULL_CHANCE });
    }

    private static Match transformation(List<ItemStack> inputs) {
        int[] slots = matchSlots(
            inputs,
            stack -> isValidCulture(stack) || isFibroblastCluster(stack) || isStemCell(stack),
            stack -> isPlasmidFlask(stack, true),
            BioLabModuleRecipe::isPenicillinCell,
            stack -> GTUtility.areStacksEqual(stack, Materials.TricalciumPhosphate.getDust(1)));
        if (slots == null) return null;
        boolean fibroblast = isFibroblastCluster(inputs.get(slots[0]));
        boolean stemCell = isStemCell(inputs.get(slots[0]));
        BioData cultureDNABioData = getBioDataFromFlaskOrPlasmid(inputs.get(slots[1]));
        if (cultureDNABioData == null) return null;
        BioCulture bioCulture = null;
        if (!fibroblast && !stemCell) {
            bioCulture = BioCulture.getBioCultureFromNBTTag(
                inputs.get(slots[0])
                    .getTagCompound());
            if (bioCulture == null) return null;
        }
        if (fibroblast && !BioDataEnum.Oct4Sox2Klf4cMyc.name.equals(cultureDNABioData.getName())) return null;
        if (stemCell && !BioDataEnum.XenoxeneTransformation.name.equals(cultureDNABioData.getName())) return null;
        if (!fibroblast && !stemCell) bioCulture = bioCulture.setPlasmid(cultureDNABioData);
        int chance = fibroblast ? STEMCELL_CHANCE : cultureDNABioData.getChance();
        ItemStack output = stemCell ? ItemList.Xenoxene_Stemcell.get(1)
            : fibroblast ? ItemList.Circuit_Chip_Stemcell.get(1) : BioCultureEnum.getPetriDish(bioCulture);
        return new Match(
            1 + cultureDNABioData.getTier(),
            slots,
            GTModHandler.getDistilledWater(1_000),
            new ItemStack[] { output, ItemList.Cell_Empty.get(1) },
            new int[] { chance, FULL_CHANCE });
    }

    @SafeVarargs
    private static int[] matchSlots(List<ItemStack> inputs, Predicate<ItemStack>... predicates) {
        int[] slots = new int[predicates.length];
        for (int i = 0; i < slots.length; i++) slots[i] = -1;
        for (int i = 0; i < inputs.size(); i++) {
            ItemStack stack = inputs.get(i);
            if (stack == null || !GTUtility.isStackValid(stack)) continue;
            for (int p = 0; p < predicates.length; p++) {
                if (slots[p] == -1 && predicates[p].test(stack)) {
                    slots[p] = i;
                    break;
                }
            }
        }
        for (int slot : slots) if (slot == -1) return null;
        return slots;
    }

    private static boolean isValidCulture(ItemStack stack) {
        // hyp: if it has a NBT then the Name field exist and is correct
        return GTUtility.areStacksEqual(stack, BioCultureEnum.NullBioCulture.culture.get(1), true)
            && stack.getTagCompound() != null;
    }

    private static boolean isDNAFlask(ItemStack stack, boolean isFilled) {
        return GTUtility.areStacksEqual(stack, ItemList.EmptyDNAFlask.get(1), isFilled)
            && isFilled == (stack.getTagCompound() != null);
    }

    private static boolean isPlasmidFlask(ItemStack stack, boolean isFilled) {
        return GTUtility.areStacksEqual(stack, ItemList.EmptyPlasmid.get(1), isFilled)
            && isFilled == (stack.getTagCompound() != null);
    }

    private static boolean isDNAFlaskOf(ItemStack stack, BioDataEnum data) {
        if (!isDNAFlask(stack, true)) return false;
        BioData bioData = getBioDataFromFlaskOrPlasmid(stack);
        return bioData != null && data.name.equals(bioData.getName());
    }

    private static boolean isFibroblastCluster(ItemStack stack) {
        return GTUtility.areStacksEqual(stack, ItemList.Fibroblast_Cell_Cluster.get(1));
    }

    private static boolean isStemCell(ItemStack stack) {
        return GTUtility.areStacksEqual(stack, ItemList.Circuit_Chip_Stemcell.get(1));
    }

    private static boolean isCell(ItemStack stack, MetaGeneratedItem98.FluidCell cell) {
        return GTUtility.areStacksEqual(stack, cell.get());
    }

    private static boolean isPenicillinCell(ItemStack stack) {
        return GTUtility.areStacksEqual(stack, MetaGeneratedItem98.FluidCell.PENICILLIN.get());
    }

    private static boolean isDataball(ItemStack stack) {
        return GTUtility.areStacksEqual(stack, ItemList.Tool_DataOrb.get(1), true)
            && "DNA Sample".equals(BehaviourDataOrb.getDataTitle(stack))
            && !BehaviourDataOrb.getDataName(stack)
                .isEmpty();
    }

    private static boolean isPrimer(ItemStack stack) {
        return GTUtility.areStacksEqual(stack, ItemList.Primer.get(1), true) && stack.getTagCompound() != null
            && !stack.getTagCompound()
                .getString("Name")
                .isEmpty();
    }

    private static BioData getBioDataFromOrb(ItemStack stack) {
        BioDataEnum gene = BioDataEnum.LOOKUPS_BY_NAME.get(BehaviourDataOrb.getDataName(stack));
        return gene == null ? null : gene.getBioData();
    }

    private static BioData getBioDataFromFlaskOrPlasmid(ItemStack stack) {
        if (stack == null || stack.getTagCompound() == null) return null;
        BioDataEnum gene = BioDataEnum.LOOKUPS_BY_NAME.get(
            stack.getTagCompound()
                .getString("Name"));
        return gene == null ? null : gene.getBioData();
    }
}
