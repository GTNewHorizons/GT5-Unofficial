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
    SaccharomycesCerevisiae("Saccharomyces cerevisiae", 1, EnumRarity.common, 75_00, VoltageIndex.HV, null, null),
    NullBioData("Null", 2, EnumRarity.epic, 75_00, VoltageIndex.HV, ItemList.DNANull, ItemList.PlasmidNull),
    SaccharomycesCerevisiaeVarBayanus("Saccharomyces cerevisiae var bayanus", 3, EnumRarity.uncommon, 75_00,
        VoltageIndex.HV, null, null),
    SaccharomycesCerevisiaeVarCerevisiae("Saccharomyces cerevisiae var cerevisiae", 4, EnumRarity.uncommon, 75_00,
        VoltageIndex.HV, null, null),
    EscherichiaKoli("Escherichia koli", 5, EnumRarity.uncommon, 100_00, VoltageIndex.HV, ItemList.DNAEscherichiaKoli,
        null),
    PseudomonasVeronii("Pseudomonas Veronii", 6, EnumRarity.uncommon, 75_00, VoltageIndex.HV, null, null),
    PseudomonasVeronii2("Pseudomonas Veronii", 7, EnumRarity.uncommon, 50_00, VoltageIndex.EV, null, null),
    BarnadafisArboriatoris("Barnadafis Arboriatoris", 8, EnumRarity.epic, 38_70, VoltageIndex.IV,
        ItemList.DNABarnadafisArboriatoris, null),
    TcetieisFucusSerratus("TCetiEis Fucus Serratus", 9, EnumRarity.epic, 38_70, VoltageIndex.IV,
        ItemList.DNATcetieisFucusSerratus, null),
    Binnigrowthmedium("BinniGrowthMedium", 12, EnumRarity.common, 90_00, VoltageIndex.HV, null, null),
    Binnibacteria("BinniBacteria", 13, EnumRarity.common, 60_00, VoltageIndex.HV, null, null),
    Bacterialsludgebac("BacterialSludgeBac", 14, EnumRarity.uncommon, 30_00, VoltageIndex.EV, null, null),
    Mutagen("Mutagen", 15, EnumRarity.rare, 15_00, VoltageIndex.EV, null, null),
    PenicilliumChrysogenum("Penicillium chrysogenum", 16, EnumRarity.uncommon, 75_00, VoltageIndex.HV,
        ItemList.DNAPenicilliumChrysogenum, null),
    PenicillinSynthase("Penicillin synthase", 17, EnumRarity.uncommon, 75_00, VoltageIndex.HV,
        ItemList.DNAPenicillinSynthase, ItemList.PlasmidPenicillinSynthase),
    EscherichiaCadaver("Escherichia cadaver", 18, EnumRarity.uncommon, 75_00, VoltageIndex.HV,
        ItemList.DNAEscherichiaCadaver, null),
    MammalianGenome("Mammalian genome", 19, EnumRarity.uncommon, 75_00, VoltageIndex.IV, ItemList.DNAMammalianGenome,
        null),
    Oct4Sox2Klf4cMyc("Oct4/Sox2/Klf4/c-Myc", 20, EnumRarity.rare, 75_00, VoltageIndex.IV, ItemList.DNAOct4Sox2Klf4cMyc,
        ItemList.PlasmidOct4Sox2Klf4cMyc),
    XenoxeneSynthase("Xenoxene synthase", 21, EnumRarity.rare, 75_00, 15_00, VoltageIndex.UV,
        ItemList.DNAXenoxeneSynthase, ItemList.PlasmidXenoxeneSynthase),
    TcetiEPSIII("T Ceti E PSI/II", 22, EnumRarity.rare, 75_00, 15_00, VoltageIndex.UV, ItemList.DNATcetiEPSIII, null),
    XenoxeneTransformation("Xenoxene transformation plasmid", 23, EnumRarity.epic, 5_00, 5_00, VoltageIndex.UV, null,
        ItemList.PlasmidXenoxeneTransformation),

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
            if (data.DNASampleFlask == null) continue;
            ItemStack stack = new ItemStack(BioItemList.vanillaBioLabParts, 1, ItemLabParts.DNA_FLASK);
            stack.setTagCompound(BioData.getNBTTagFromBioData(data.getBioData()));
            data.DNASampleFlask.set(stack);
        }
    }

    public static void registerAllPlasmidItemStacks() {
        for (BioDataEnum data : BioDataEnum.values()) {
            if (data.plasmidCell == null) continue;
            ItemStack stack = new ItemStack(BioItemList.vanillaBioLabParts, 1, ItemLabParts.PLASMID_CELL);
            stack.setTagCompound(BioData.getNBTTagFromBioData(data.getBioData()));
            data.plasmidCell.set(stack);
        }
    }

    public static ItemStack getDNASampleFlask(@Nonnull BioData dna) {
        BioDataEnum data = BioDataEnum.LOOKUPS_BY_BIODATA.getOrDefault(dna, BioDataEnum.NullBioData);
        if (data.DNASampleFlask == null) data = BioDataEnum.NullBioData;
        return data.DNASampleFlask.get(1);
    }

    public static ItemStack getPlasmidCell(@Nonnull BioData plasmid) {
        BioDataEnum data = BioDataEnum.LOOKUPS_BY_BIODATA.getOrDefault(plasmid, BioDataEnum.NullBioData);
        if (data.plasmidCell == null) data = BioDataEnum.NullBioData;
        return data.plasmidCell.get(1);
    }

    public BioData getBioData() {
        return new BioData(this);
    }
}
