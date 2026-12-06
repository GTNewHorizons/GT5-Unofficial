package bartworks.API.enums;

import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nonnull;

import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;

import bartworks.common.items.ItemLabParts;
import bartworks.common.loaders.BioItemList;
import bartworks.util.BioData;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.VoltageIndex;

// Todo: change the NullBioData rarity later because it's the fallback in ItemLabParts
public enum BioDataEnum {

    BetaLactamase("beta-Lactamase", 0, EnumRarity.uncommon, 100_00, VoltageIndex.HV, ItemList.DNABetaLactamase,
        ItemList.PlasmidBetaLactamase),
    SaccharomycesCerevisiae("Saccharomyces cerevisiae", 1, EnumRarity.common, 75_00, VoltageIndex.HV,
        ItemList.DNASaccharomycesCerevisiae, ItemList.PlasmidSaccharomycesCerevisiae),
    NullBioData("Null", 2, EnumRarity.epic, 75_00, VoltageIndex.HV, ItemList.DNANull, ItemList.PlasmidNull),
    SaccharomycesCerevisiaeVarBayanus("Saccharomyces cerevisiae var bayanus", 3, EnumRarity.uncommon, 75_00,
        VoltageIndex.HV, ItemList.DNASaccharomycesCerevisiaeVarBayanus,
        ItemList.PlasmidSaccharomycesCerevisiaeVarBayanus),
    SaccharomycesCerevisiaeVarCerevisiae("Saccharomyces cerevisiae var cerevisiae", 4, EnumRarity.uncommon, 75_00,
        VoltageIndex.HV, ItemList.DNASaccharomycesCerevisiaeVarCerevisiae,
        ItemList.PlasmidSaccharomycesCerevisiaeVarCerevisiae),
    EscherichiaKoli("Escherichia koli", 5, EnumRarity.uncommon, 100_00, VoltageIndex.HV, ItemList.DNAEscherichiaKoli,
        ItemList.PlasmidEscherichiaKoli),
    PseudomonasVeronii("Pseudomonas Veronii", 6, EnumRarity.uncommon, 75_00, VoltageIndex.HV,
        ItemList.DNAPseudomonasVeronii, ItemList.PlasmidPseudomonasVeronii),
    PseudomonasVeronii2("Pseudomonas Veronii", 7, EnumRarity.uncommon, 50_00, VoltageIndex.EV,
        ItemList.DNAPseudomonasVeronii2, ItemList.PlasmidPseudomonasVeronii2),
    BarnadafisArboriatoris("Barnadafis Arboriatoris", 8, EnumRarity.epic, 38_70, VoltageIndex.IV,
        ItemList.DNABarnadafisArboriatoris, ItemList.PlasmidBarnadafisArboriatoris),
    TcetieisFucusSerratus("TCetiEis Fucus Serratus", 9, EnumRarity.epic, 38_70, VoltageIndex.IV,
        ItemList.DNATcetieisFucusSerratus, ItemList.PlasmidTcetieisFucusSerratus),
    Stemcellbac("StemCellBac", 10, EnumRarity.rare, 7_50, VoltageIndex.LuV, ItemList.DNAStemcellbac,
        ItemList.PlasmidStemcellbac),
    Biocellbac("BioCellBac", 11, EnumRarity.epic, 3_00, VoltageIndex.ZPM, ItemList.DNABiocellbac,
        ItemList.PlasmidBiocellbac),
    Binnigrowthmedium("BinniGrowthMedium", 12, EnumRarity.common, 90_00, VoltageIndex.HV, ItemList.DNABinnigrowthmedium,
        ItemList.PlasmidBinnigrowthmedium),
    Binnibacteria("BinniBacteria", 13, EnumRarity.common, 60_00, VoltageIndex.HV, ItemList.DNABinnibacteria,
        ItemList.PlasmidBinnibacteria),
    Bacterialsludgebac("BacterialSludgeBac", 14, EnumRarity.uncommon, 30_00, VoltageIndex.EV,
        ItemList.DNABacterialsludgebac, ItemList.PlasmidBacterialsludgebac),
    Mutagen("Mutagen", 15, EnumRarity.rare, 15_00, VoltageIndex.EV, ItemList.DNAMutagen, ItemList.PlasmidMutagen),
    PenicilliumChrysogenum("Penicillium chrysogenum", 16, EnumRarity.uncommon, 75_00, VoltageIndex.HV,
        ItemList.DNAPenicilliumChrysogenum, ItemList.PlasmidPenicilliumChrysogenum),
    PenicillinSynthase("Penicillin synthase", 17, EnumRarity.uncommon, 75_00, VoltageIndex.HV,
        ItemList.DNAPenicillinSynthase, ItemList.PlasmidPenicillinSynthase),
    EscherichiaCadaver("Escherichia cadaver", 18, EnumRarity.uncommon, 75_00, VoltageIndex.HV,
        ItemList.DNAEscherichiaCadaver, ItemList.PlasmidEscherichiaCadaver),
    MammalianGenome("Mammalian genome", 19, EnumRarity.uncommon, 75_00, VoltageIndex.IV, ItemList.DNAMammalianGenome,
        ItemList.PlasmidMammalianGenome),
    Oct4Sox2Klf4cMyc("Oct4/Sox2/Klf4/c-Myc", 20, EnumRarity.rare, 75_00, VoltageIndex.IV, ItemList.DNAOct4Sox2Klf4cMyc,
        ItemList.PlasmidOct4Sox2Klf4cMyc),
    XenoxeneSynthase("Xenoxene synthase", 21, EnumRarity.rare, 75_00, 15_00, VoltageIndex.UV,
        ItemList.DNAXenoxeneSynthase, ItemList.PlasmidXenoxeneSynthase),
    TcetiEPSIII("T Ceti E PSI/II", 22, EnumRarity.rare, 75_00, 15_00, VoltageIndex.UV, ItemList.DNATcetiEPSIII,
        ItemList.PlasmidTcetiEPSIII),
    XenoxeneTransformation("Xenoxene transformation plasmid", 23, EnumRarity.epic, 5_00, 5_00, VoltageIndex.UV,
        ItemList.DNAXenoxeneTransformation, ItemList.PlasmidXenoxeneTransformation),

    ;

    public static final Map<String, BioDataEnum> LOOKUPS_BY_NAME = new HashMap<>();
    public static final Map<BioData, BioDataEnum> LOOKUPS_BY_BIODATA = new HashMap<>();
    public final String name;
    public final int id;
    public final EnumRarity rarity;
    public final int chance;
    public final int plasmidChance;
    public final int tier;
    public final ItemList DNASampleFlask;
    public final ItemList plasmidCell;

    BioDataEnum(String name, int id, EnumRarity rarity, int chance, int tier, ItemList DNASampleFlask,
        ItemList plasmidCell) {
        this(name, id, rarity, chance, chance, tier, DNASampleFlask, plasmidCell);
    }

    BioDataEnum(String name, int id, EnumRarity rarity, int chance, int plasmidChance, int tier,
        ItemList DNASampleFlask, ItemList plasmidCell) {
        this.name = name;
        this.id = id;
        this.rarity = rarity;
        this.chance = chance;
        this.plasmidChance = plasmidChance;
        this.tier = tier;
        this.DNASampleFlask = DNASampleFlask;
        this.plasmidCell = plasmidCell;
    }

    public static void registerLoopkups() {
        for (BioDataEnum data : BioDataEnum.values()) {
            LOOKUPS_BY_NAME.put(data.name, data);
            LOOKUPS_BY_BIODATA.put(data.getBioData(), data);
        }
    }

    public static void registerAllDNAItemStacks() {
        for (BioDataEnum data : BioDataEnum.values()) {
            ItemStack stack = new ItemStack(BioItemList.vanillaBioLabParts, 1, ItemLabParts.DNA_FLASK);
            stack.setTagCompound(BioData.getNBTTagFromBioData(data.getBioData()));
            data.DNASampleFlask.set(stack);
        }
    }

    public static void registerAllPlasmidItemStacks() {
        for (BioDataEnum data : BioDataEnum.values()) {
            ItemStack stack = new ItemStack(BioItemList.vanillaBioLabParts, 1, ItemLabParts.PLASMID_CELL);
            stack.setTagCompound(BioData.getNBTTagFromBioData(data.getBioData()));
            data.plasmidCell.set(stack);
        }
    }

    public static ItemStack getDNASampleFlask(@Nonnull BioData dna) {
        return BioDataEnum.LOOKUPS_BY_BIODATA.getOrDefault(dna, BioDataEnum.NullBioData).DNASampleFlask.get(1);
    }

    public static ItemStack getPlasmidCell(@Nonnull BioData plasmid) {
        return BioDataEnum.LOOKUPS_BY_BIODATA.getOrDefault(plasmid, BioDataEnum.NullBioData).plasmidCell.get(1);
    }

    public BioData getBioData() {
        return new BioData(this);
    }
}
