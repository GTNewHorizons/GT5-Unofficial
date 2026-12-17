package gregtech.common.tileentities.machines.multi;

import static gregtech.api.casing.Casings.AlchemicalCasing;
import static gregtech.api.casing.Casings.AlchemicalConstructTiered;
import static gregtech.api.casing.Casings.BorosilicateGlassAny;
import static gregtech.api.casing.Casings.WardedGlass;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;

import java.util.Arrays;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;

import gregtech.api.casing.ICasingGroup;
import gregtech.api.enums.Mods;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobList;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.IStructureInstance;
import gregtech.api.structure.IStructureProvider;
import gregtech.api.structure.StructureWrapper;
import gregtech.api.structure.StructureWrapperInstanceInfo;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.common.misc.GTStructureChannels;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;
import io.netty.buffer.ByteBuf;

@IMetaTileEntity.SkipGenerateDescription
public class MTEEntropicProcessor extends MTEExtendedPowerMultiBlockBase<MTEEntropicProcessor>
    implements ISurvivalConstructable, IStructureProvider<MTEEntropicProcessor>, ICasingTextureProvider {

    private static final int BASE_PARALLELS = 8;
    private static final int CONSTRUCT_PARALLELS = 32;

    protected final StructureWrapper<MTEEntropicProcessor> structure;
    protected final StructureWrapperInstanceInfo<MTEEntropicProcessor> structureInstanceInfo;

    public MTEEntropicProcessor(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);

        structure = new StructureWrapper<>(this);
        structureInstanceInfo = null;

        structure.loadStructure();
    }

    protected MTEEntropicProcessor(MTEEntropicProcessor prototype) {
        super(prototype.mName);

        structure = prototype.structure;
        structureInstanceInfo = new StructureWrapperInstanceInfo<>(structure);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity igte) {
        return new MTEEntropicProcessor(this);
    }

    @Override
    public String[][] getDefinition() {
        // spotless:off
        return new String[][]{{
            "  BBB  ",
            "   B   ",
            "   ~   ",
            "   B   ",
            "  BBB  "
        },{
            " BBBBB ",
            " BA AB ",
            " BA AB ",
            " BA AB ",
            " BBBBB "
        },{
            "BBBBBBB",
            " A   A ",
            " A   A ",
            " A   A ",
            "BBBBBBB"
        },{
            "BBBBBBB",
            "B  C  B",
            "B  C  B",
            "B  C  B",
            "BBBBBBB"
        },{
            "BBBBBBB",
            " A   A ",
            " A   A ",
            " A   A ",
            "BBBBBBB"
        },{
            " BBBBB ",
            " BA AB ",
            " BA AB ",
            " BA AB ",
            " BBBBB "
        },{
            "  BBB  ",
            "   B   ",
            "   B   ",
            "   B   ",
            "  BBB  "
        }};
        // spotless:on
    }

    @Override
    public IStructureDefinition<MTEEntropicProcessor> compile(String[][] def) {
        if (Mods.Thaumcraft.isModLoaded()) {
            structure.addCasing('A', WardedGlass);
        } else {
            structure.addCasing('A', BorosilicateGlassAny);
        }

        structure.addCasing('B', AlchemicalCasing)
            .withHatches(1, 32, Arrays.asList(InputHatch, OutputHatch, InputBus, OutputBus, Maintenance, Energy))
            .withChannel(GTStructureChannels.ALCHEMICAL_CASING);

        if (Mods.Thaumcraft.isModLoaded()) {
            structure.addCasing('C', AlchemicalConstructTiered)
                .withChannel(GTStructureChannels.ALCHEMICAL_CONSTRUCT);
        } else {
            structure.addCasing('C', AlchemicalCasing);
        }

        return structure.buildStructure(def);
    }

    @Override
    public IStructureInstance<MTEEntropicProcessor> getStructureInstance() {
        return structureInstanceInfo;
    }

    @Override
    public IStructureDefinition<MTEEntropicProcessor> getStructureDefinition() {
        return structure.structureDefinition;
    }

    @Override
    public void clearHatches() {
        super.clearHatches();

        structureInstanceInfo.clearHatches();
    }

    @Override
    public void construct(ItemStack trigger, boolean hintsOnly) {
        structure.construct(this, trigger, hintsOnly);
    }

    @Override
    public int survivalConstruct(ItemStack trigger, int elementBudget, ISurvivalBuildEnvironment env) {
        return structure.survivalConstruct(this, trigger, elementBudget, env);
    }

    @Override
    public void checkMachine(IGregTechTileEntity base, ItemStack itemStack, List<StructureError> errors) {
        if (!structure.checkStructure(this, errors)) return;
        structureInstanceInfo.validate(errors);

        base.issueTileUpdate();
        structureInstanceInfo.onPostCheck(this);
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasAnyInput(errors);
        checkHasAnyOutput(errors);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.entropic_processor"))
            .addMarkdown(
                new ResourceLocation("gregtech", "entropic-processor"),
                ImmutableMap.<String, Object>builder()
                    .put("base_parallels", BASE_PARALLELS)
                    .put("advanced_parallels", CONSTRUCT_PARALLELS)
                    .build())
            .beginStructureBlock(7, 5, 7, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center"))
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    public boolean isCorrectMachinePart(ItemStack itemStack) {
        return true;
    }

    @Override
    public int getMaxEfficiency(ItemStack itemStack) {
        return 10_000;
    }

    @Override
    public int getDamageToComponent(ItemStack itemStack) {
        return 0;
    }

    @Override
    public boolean explodesOnComponentBreak(ItemStack itemStack) {
        return false;
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @Override
    public boolean supportsBatchMode() {
        return true;
    }

    @Override
    public boolean supportsInputSeparation() {
        return true;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.entropicProcessing;
    }

    private int getCasingTier() {
        if (structureInstanceInfo == null) return 0;

        return GTUtility.clamp(structureInstanceInfo.getCasingTier(ICasingGroup.ofCasing(AlchemicalCasing), 0), 0, 2);
    }

    private int getConstructTier() {
        if (structureInstanceInfo == null) return 0;

        return GTUtility
            .clamp(structureInstanceInfo.getCasingTier(ICasingGroup.ofCasing(AlchemicalConstructTiered), 0), 0, 1);
    }

    private static final Knob<Integer> CASING_TIER = Knob.ofInt("gregtech:entropic_casing_tier", 0, 2)
        .inStructure(GTStructureChannels.ALCHEMICAL_CASING, tier -> null);
    private static final Knob<Integer> CONSTRUCT_TIER = Knob.ofInt("gregtech:entropic_construct_tier", 0, 1)
        .inStructure(GTStructureChannels.ALCHEMICAL_CONSTRUCT, tier -> null);

    @Override
    protected void declareKnobs(KnobList knobs) {
        super.declareKnobs(knobs);
        knobs.add(CASING_TIER, this::getCasingTier)
            .add(CONSTRUCT_TIER, this::getConstructTier);
    }

    @Override
    public OverclockCalculator createCalculator(KnobValues knobs) {
        final int heat = (knobs.get(CASING_TIER) + 1) * OverclockCalculator.HEAT_OVERCLOCK_THRESHOLD;
        return super.createCalculator(knobs).setMachineHeat(heat)
            .setRecipeHeat(0)
            .setHeatOC(true)
            .setHeatDiscount(false)
            .setParallel(knobs.get(CONSTRUCT_TIER) == 1 ? CONSTRUCT_PARALLELS : BASE_PARALLELS);
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);

        // Save the casing tier so that the controller background doesn't change when the world is reloaded
        // This doesn't do anything else
        aNBT.setInteger("casingTier", getCasingTier());
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);

        structureInstanceInfo.setCasingTier(ICasingGroup.ofCasing(AlchemicalCasing), aNBT.getInteger("casingTier"));
    }

    @Override
    public void writeToStream(ByteBuf buffer) {
        super.writeToStream(buffer);
        buffer.writeInt(getCasingTier());
    }

    @Override
    public void readFromStream(ByteBuf buffer) {
        super.readFromStream(buffer);
        structureInstanceInfo.setCasingTier(ICasingGroup.ofCasing(AlchemicalCasing), buffer.readInt());
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            TexturesGtBlock.Overlay_Machine_Controller_Advanced,
            Textures.BlockIcons.VOID,
            TexturesGtBlock.Overlay_Machine_Controller_Advanced_Active,
            Textures.BlockIcons.VOID);
    }

    @Override
    public ITexture getCasingTexture() {
        return switch (getCasingTier()) {
            case 1 -> TextureFactory.builder()
                .addIcon(Textures.BlockIcons.MACHINE_CASING_VOID)
                .build();
            case 2 -> TextureFactory.builder()
                .addIcon(Textures.BlockIcons.MACHINE_CASING_ICHORIUM)
                .build();
            default -> TextureFactory.builder()
                .addIcon(Textures.BlockIcons.MACHINE_CASING_THAUMIUM)
                .build();
        };
    }
}
