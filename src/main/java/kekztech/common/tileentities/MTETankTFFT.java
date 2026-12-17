package kekztech.common.tileentities;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.interfaces.tileentity.IGregTechDeviceInformation.trueFalse;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.tooltip.TooltipHelper.anyCasingText;
import static net.minecraft.util.StatCollector.translateToLocal;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentFluid;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentFluidName;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
import com.gtnewhorizon.structurelib.StructureLibAPI;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.AutoPlaceEnvironment;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureUtility;
import com.gtnewhorizon.structurelib.util.ItemStackPredicate;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.Mods;
import gregtech.api.enums.Textures;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.fluid.GTFluidTank;
import gregtech.api.interfaces.IHatchElement;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEEnhancedMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTUtility;
import gregtech.api.util.IGTHatchAdder;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.items.ItemIntegratedCircuit;
import gregtech.common.misc.GTStructureChannels;
import kekztech.common.Blocks;

@IMetaTileEntity.SkipGenerateDescription
public class MTETankTFFT extends MTEEnhancedMultiBlockBase<MTETankTFFT>
    implements ISurvivalConstructable, ICasingTextureProvider {

    public enum Field {

        T1(1_000_000L, 1), // LV
        T2(4_000_000L, 2), // MV
        T3(16_000_000L, 5), // HV
        T4(64_000_000L, 14), // EV
        T5(256_000_000L, 42), // IV

        T6(2_048_000_000L, 132), // LuV
        T7(131_072_000_000L, 429), // UV
        T8(8_388_608_000_000L, 1430), // UEV
        T9(536_870_912_000_000L, 4862), // UMV

        T10(1_099_511_627_776_000_000L, 0); // UXV

        public static final MTETankTFFT.Field[] VALUES = values();
        private final long capacity;
        private final int cost;

        Field(long capacity, int cost) {
            this.capacity = capacity;
            this.cost = cost;
        }

        public long getCapacity() {
            return capacity;
        }

        public int getCost() {
            return cost;
        }
    }

    private enum TFFTMultiHatch implements IHatchElement<MTETankTFFT> {

        INSTANCE("GT5U.MBTT.TFFTHatch");

        private final String name;
        private final List<? extends Class<? extends IMetaTileEntity>> mteClasses;

        @SafeVarargs
        TFFTMultiHatch(String name, Class<? extends IMetaTileEntity>... mteClasses) {
            this.name = name;
            this.mteClasses = Arrays.asList(mteClasses);
        }

        @Override
        public List<? extends Class<? extends IMetaTileEntity>> mteClasses() {
            return mteClasses;
        }

        @Override
        public IGTHatchAdder<? super MTETankTFFT> adder() {
            return MTETankTFFT::addMultiHatchToMachineList;
        }

        @Override
        public long count(MTETankTFFT t) {
            return t.tfftHatch == null ? 0 : 1;
        }

        @Override
        public String getDisplayName() {
            return StatCollector.translateToLocal(name);
        }

        @Override
        public String getDescriptionLangKey() {
            return name;
        }
    }

    private enum TFFTStorageFieldElement implements IStructureElement<MTETankTFFT> {

        INSTANCE;

        @Override
        public boolean check(MTETankTFFT t, World world, int x, int y, int z) {
            Block worldBlock = world.getBlock(x, y, z);
            int meta = worldBlock.getDamageValue(world, x, y, z);
            if (TFFT_FIELD != worldBlock || meta == 0) return false;
            t.FIELDS[meta - 1]++;
            return true;
        }

        @Override
        public boolean couldBeValid(MTETankTFFT t, World world, int x, int y, int z, ItemStack trigger) {
            Block worldBlock = world.getBlock(x, y, z);
            int meta = worldBlock.getDamageValue(world, x, y, z);
            return TFFT_FIELD == worldBlock && meta != 0;
        }

        private int getHint(ItemStack stack) {
            return GTStructureChannels.TFFT_FIELD.getValueClamped(stack, 1, Field.VALUES.length);
        }

        @Override
        public boolean spawnHint(MTETankTFFT t, World world, int x, int y, int z, ItemStack trigger) {
            StructureLibAPI.hintParticle(world, x, y, z, TFFT_FIELD, getHint(trigger));
            return true;
        }

        @Override
        public boolean placeBlock(MTETankTFFT t, World world, int x, int y, int z, ItemStack trigger) {
            world.setBlock(x, y, z, TFFT_FIELD, getHint(trigger), 3);
            return true;
        }

        @Override
        public PlaceResult survivalPlaceBlock(MTETankTFFT t, World world, int x, int y, int z, ItemStack trigger,
            AutoPlaceEnvironment env) {
            if (check(t, world, x, y, z)) return PlaceResult.SKIP;
            int fieldTier = getHint(trigger);
            boolean isPreview = !(env.getActor() instanceof EntityPlayerMP);
            ItemStack result = env.getSource()
                .takeOne(
                    s -> s != null && s.stackSize >= 0
                        && s.getItem() == TFFT_FIELD_ITEM
                        && s.getItemDamage() != CASING_META
                        && (isPreview ? s.getItemDamage() == fieldTier : s.getItemDamage() <= fieldTier),
                    true);
            if (result == null) return PlaceResult.REJECT;

            return StructureUtility.survivalPlaceBlock(
                result,
                ItemStackPredicate.NBTMode.EXACT,
                null,
                true,
                world,
                x,
                y,
                z,
                env.getSource(),
                env.getActor(),
                env.getChatter());
        }
    }

    private static final IIconContainer TEXTURE_TFFT = Textures.BlockIcons
        .custom(Mods.GregTech.resourceDomain, "iconsets/TFFT");
    private static final IIconContainer TEXTURE_TFFT_GLOW = Textures.BlockIcons
        .customOptional(Mods.GregTech.resourceDomain, "iconsets/TFFT_GLOW");
    private static final IIconContainer TEXTURE_TFFT_ACTIVE = Textures.BlockIcons
        .custom(Mods.GregTech.resourceDomain, "iconsets/TFFT_ACTIVE");
    private static final IIconContainer TEXTURE_TFFT_ACTIVE_GLOW = Textures.BlockIcons
        .customOptional(Mods.GregTech.resourceDomain, "iconsets/TFFT_ACTIVE_GLOW");
    private static final int CASING_TEXTURE_ID_1 = (12 << 7) | 127;
    private static final int CASING_TEXTURE_ID_2 = 176;

    private static final Block TFFT_FIELD = Blocks.tfftStorageField;
    private static final Item TFFT_FIELD_ITEM = Item.getItemFromBlock(TFFT_FIELD);
    public static final int MAX_DISTINCT_FLUIDS = 25;
    private static final BigInteger MAX_CAPACITY = BigInteger.valueOf(Long.MAX_VALUE)
        .multiply(BigInteger.valueOf(25));
    private static final int CASING_META = 0;
    private static final int MIN_CASING_AMOUNT = 20;
    private static final int MAX_LAYER_AMOUNT = 13;
    private static final int DEFAULT_LAYER_AMOUNT = 3;
    private int glassTier = -1;

    private static final String STRUCTURE_PIECE_TOP = "top";
    private static final String STRUCTURE_PIECE_MID = "mid";
    private static final String STRUCTURE_PIECE_BOTTOM = "bottom";

    @Override
    public String[] getStructureDescription(ItemStack stackSize) {
        return description;
    }

    private static final String[] description = new String[] {
        translateToLocal("tile.kekztech_tfftstoragefield_block.hint.1"), // Casing, Energy Hatch, Maintenance Hatch
        translateToLocal("tile.kekztech_tfftstoragefield_block.hint.2"), // Casing, Energy Hatch, Maintenance Hatch,
                                                                         // TFFT Multi
                                                                         // I/O Hatch, Input/Output Hatch
        translateToLocal("tile.kekztech_tfftstoragefield_block.hint.3") // Glass, TFFT Multi I/O Hatch,
                                                                        // Input/Output Hatch
    };

    // length channel for length
    // field channel for field
    private static final IStructureDefinition<MTETankTFFT> STRUCTURE_DEFINITION = IStructureDefinition
        .<MTETankTFFT>builder()
        .addShape(
            STRUCTURE_PIECE_TOP,
            transpose(new String[][] { { "ccccc" }, { "cCCCc" }, { "cC~Cc" }, { "cCCCc" }, { "ccccc" } }))
        .addShape(
            STRUCTURE_PIECE_MID,
            transpose(new String[][] { { "gGGGg" }, { "GfffG" }, { "GfffG" }, { "GfffG" }, { "gGGGg" } }))
        .addShape(
            STRUCTURE_PIECE_BOTTOM,
            transpose(new String[][] { { "ccccc" }, { "cCCCc" }, { "cCCCc" }, { "cCCCc" }, { "ccccc" } }))
        .addElement(
            'c',
            buildHatchAdder(MTETankTFFT.class).atLeast(Energy, Maintenance)
                .casingIndex(CASING_TEXTURE_ID_1)
                .hint(1)
                .buildAndChain(onElementPass(te -> te.casingAmount++, ofBlock(TFFT_FIELD, CASING_META))))
        .addElement(
            'C',
            buildHatchAdder(MTETankTFFT.class).casingIndex(CASING_TEXTURE_ID_1)
                .atLeast(
                    Energy,
                    Maintenance,
                    InputHatch.or(TFFTMultiHatch.INSTANCE),
                    OutputHatch.or(TFFTMultiHatch.INSTANCE))
                .hint(2)
                .buildAndChain(onElementPass(te -> te.casingAmount++, ofBlock(TFFT_FIELD, CASING_META))))
        .addElement(
            'G',
            buildHatchAdder(MTETankTFFT.class)
                .atLeast(InputHatch.or(TFFTMultiHatch.INSTANCE), OutputHatch.or(TFFTMultiHatch.INSTANCE))
                .casingIndex(CASING_TEXTURE_ID_2)
                .hint(3)
                .buildAndChain(chainAllGlasses(-1, (te, t) -> te.glassTier = t, te -> te.glassTier)))
        .addElement('g', chainAllGlasses(-1, (te, t) -> te.glassTier = t, te -> te.glassTier))
        .addElement('f', ofChain(TFFTStorageFieldElement.INSTANCE))
        .addChannel(GTStructureChannels.STRUCTURE_LENGTH.get(), 1, MAX_LAYER_AMOUNT - 2)
        .build();

    public final GTFluidTank[] STORE = new GTFluidTank[MAX_DISTINCT_FLUIDS];

    {
        for (int i = 0; i < MAX_DISTINCT_FLUIDS; i++) {
            STORE[i] = new GTFluidTank(0);
        }
    }

    private final int[] FIELDS = new int[Field.VALUES.length];

    private BigInteger capacity = BigInteger.ZERO;
    private long capacityPerFluid = 0L;
    private int casingAmount = 0;
    private int runningCost = 0;

    private boolean locked = true;
    private boolean doVoidExcess = false;
    private byte fluidSelector = -1;

    public MTEHatchTFFT tfftHatch = null;

    public MTETankTFFT(String aName) {
        super(aName);
    }

    public MTETankTFFT(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    @Override
    public IStructureDefinition<MTETankTFFT> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTETankTFFT(super.mName);
    }

    @Override
    public boolean supportsPowerPanel() {
        return false;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            TEXTURE_TFFT,
            TEXTURE_TFFT_GLOW,
            TEXTURE_TFFT_ACTIVE,
            TEXTURE_TFFT_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Textures.BlockIcons.getCasingTextureForId(CASING_TEXTURE_ID_1);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("kekztech.multiblock.TankTFFT.machine_type"))
            .addMarkdown(new ResourceLocation("gregtech", "tfft-fluid-tank"))
            .beginVariableStructureBlock(5, 5, 5, 5, 5, 15, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center"))
            .addEnergyHatch("0+", anyCasingText(), 1, 2)
            .addMaintenanceHatch("1", anyCasingText(), 1, 2)
            .addMiscHatch(
                "0-1",
                StatCollector.translateToLocal("kekztech.multiblock.TankTFFT.multi_io_hatch"),
                StatCollector.translateToLocal("kekztech.multiblock.TankTFFT.any_casing_glass_adjacent"),
                2,
                3)
            .addInputHatch(
                "1+",
                StatCollector.translateToLocal("kekztech.multiblock.TankTFFT.any_casing_glass_adjacent"),
                2,
                3)
            .addOutputHatch(
                "1+",
                StatCollector.translateToLocal("kekztech.multiblock.TankTFFT.any_casing_glass_adjacent"),
                2,
                3)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Structure.Base"))
            .addCasing(
                "12-48",
                StatCollector
                    .translateToLocalFormatted("gt.mbtt.structure.min_tiered_glass", GTValues.VN[VoltageIndex.EV]),
                false)
            .addCasing(
                MIN_CASING_AMOUNT + "-46",
                StatCollector.translateToLocal("tile.kekztech_tfftstoragefield_block.0.name"),
                false)
            .addCasing(
                "27",
                StatCollector.translateToLocal("kekztech.multiblock.TankTFFT.field_storage_block"),
                true,
                true)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Structure.Slice"))
            .addCasing(
                "4-16",
                StatCollector
                    .translateToLocalFormatted("gt.mbtt.structure.min_tiered_glass", GTValues.VN[VoltageIndex.EV]),
                false)
            .addCasing(
                "9",
                StatCollector.translateToLocal("kekztech.multiblock.TankTFFT.field_storage_block"),
                true,
                true)
            .addStructureInfo("")
            .addStructureFooter(StatCollector.translateToLocal("kekztech.multiblock.TankTFFT.footer1"))
            .addStructureFooter(StatCollector.translateToLocal("kekztech.multiblock.TankTFFT.footer2"))
            .addSubChannel(GTStructureChannels.STRUCTURE_LENGTH)
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .addSubChannel(GTStructureChannels.TFFT_FIELD)
            .toolTipFinisher();
        return tt;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        int layer = GTStructureChannels.STRUCTURE_LENGTH
            .getValueClamped(stackSize, DEFAULT_LAYER_AMOUNT, MAX_LAYER_AMOUNT);
        buildPiece(STRUCTURE_PIECE_TOP, stackSize, hintsOnly, 2, 2, 0);
        for (int i = 1; i <= layer; i++) {
            buildPiece(STRUCTURE_PIECE_MID, stackSize, hintsOnly, 2, 2, -i);
        }
        buildPiece(STRUCTURE_PIECE_BOTTOM, stackSize, hintsOnly, 2, 2, -layer - 1);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        int build = survivalBuildPiece(STRUCTURE_PIECE_TOP, stackSize, 2, 2, 0, elementBudget, env, false, true);
        if (build >= 0) return build;
        int layer = GTStructureChannels.STRUCTURE_LENGTH
            .getValueClamped(stackSize, DEFAULT_LAYER_AMOUNT, MAX_LAYER_AMOUNT);
        for (int i = 1; i <= layer; i++) {
            build = survivalBuildPiece(STRUCTURE_PIECE_MID, stackSize, 2, 2, -i, elementBudget, env, false, true);
            if (build >= 0) return build;
        }
        return survivalBuildPiece(STRUCTURE_PIECE_BOTTOM, stackSize, 2, 2, -layer - 1, elementBudget, env, false, true);
    }

    @Override
    public void clearHatches() {
        super.clearHatches();
        // do not call tfftHatch.unbind() here
        // if tfftHatch is actually removed, tfftHatch will unbind itself later
        // if tfftHatch is not removed, this will save a pair of unbind()/bind() call
        tfftHatch = null;

    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        Arrays.fill(FIELDS, 0);

        this.capacity = BigInteger.ZERO;
        this.capacityPerFluid = 0L;
        this.casingAmount = 0;
        this.runningCost = 0;
        this.glassTier = -1;

        if (!checkPiece(STRUCTURE_PIECE_TOP, 2, 2, 0, errors)) return;

        int layer = 1;
        while (checkPiece(STRUCTURE_PIECE_MID, 2, 2, -layer, errors)) layer++;
        errors.clear();
        if (layer - 1 > MAX_LAYER_AMOUNT) {
            errors.add(StructureErrorRegistry.TOO_TALL);
            return;
        }
        if (layer - 1 < DEFAULT_LAYER_AMOUNT) {
            errors.add(StructureErrorRegistry.TOO_SHORT_LENGTH);
            return;
        }
        if (!checkPiece(STRUCTURE_PIECE_BOTTOM, 2, 2, -layer, errors)) return;
        checkCasingMin(errors, casingAmount, MIN_CASING_AMOUNT);
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        if (tfftHatch == null) {
            checkHasInputHatch(errors);
            checkHasOutputHatch(errors);
        }
        if (mInputHatches.size() + mOutputHatches.size() > MAX_DISTINCT_FLUIDS * 2) {
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.tfft_too_many_hatch"));
        }
        if (!errors.isEmpty()) return;
        BigInteger tempCap = BigInteger.ZERO;
        for (int i = 0; i < this.FIELDS.length; i++) {
            tempCap = tempCap.add(
                BigInteger.valueOf(Field.VALUES[i].getCapacity())
                    .multiply(BigInteger.valueOf(this.FIELDS[i])));
            this.runningCost += Field.VALUES[i].getCost() * this.FIELDS[i];
        }
        this.setCapacity(tempCap);

        if (tfftHatch != null) tfftHatch.bind(this);

        if (this.runningCost == 0) {
            // skip later check
            return;
        }

        if (glassTier < VoltageIndex.EV) {
            errors.add(StructureErrors.glassTierNotEnough(VoltageIndex.EV));
        }
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        mEfficiency = getCurrentEfficiency(null);
        mEfficiencyIncrease = 10000;
        mEUt = this.runningCost;
        mMaxProgresstime = 20;

        ItemStack itemStack = getControllerSlot();
        this.fluidSelector = (itemStack != null && itemStack.getItem() instanceof ItemIntegratedCircuit)
            ? (byte) itemStack.getItemDamage()
            : -1;

        // Suck in fluids
        final ArrayList<FluidStack> inputFluids = getStoredFluids();

        if (!inputFluids.isEmpty()) {
            for (FluidStack aFluid : inputFluids) {
                final FluidStack toDeplete = aFluid.copy();
                toDeplete.amount = this.pull(aFluid, true);
                depleteInput(toDeplete);
                notifyMultiHatch(true, toDeplete);
            }
        }

        // Push out fluids
        if (!this.mOutputHatches.isEmpty()) {
            final GTFluidTank sFluid = this.getSelectedFluid();
            boolean isFluidSelected = this.fluidSelector != -1;

            if (!isFluidSelected || !sFluid.isEmpty()) {
                for (MTEHatchOutput tHatch : this.mOutputHatches) {
                    int hatchCapacity = tHatch.getCapacity();
                    int hatchAmount = tHatch.getFluidAmount();
                    int remaining = hatchCapacity - hatchAmount;

                    if (remaining <= 0) continue;

                    final FluidStack tFluid = tHatch.getFluid();

                    String lockedFluidName = tHatch.getLockedFluid() == null ? ""
                        : tHatch.getLockedFluid()
                            .getName();
                    String tFluidName = tFluid == null ? ""
                        : tFluid.getFluid()
                            .getName();

                    boolean isFluidLocked = tHatch.isFluidLocked();
                    boolean isFluidEmpty = tFluid == null || tHatch.getFluidAmount() == 0;

                    if (isFluidLocked && !this.contains(lockedFluidName)) continue;
                    if (!isFluidEmpty && !this.contains(tFluid)) continue;
                    if ((isFluidLocked && !isFluidEmpty) && !lockedFluidName.equals(tFluidName)) continue;

                    if (isFluidSelected) {
                        if (isFluidLocked && !lockedFluidName.equals(sFluid.name())) continue;
                        if (!isFluidEmpty && !sFluid.contains(tFluid)) continue;
                        FluidStack tofill = this.push(sFluid.get(remaining), true);
                        tHatch.fill(tofill, true);
                        notifyMultiHatch(false, tofill);
                    } else if (isFluidLocked) {
                        if (!isFluidEmpty && !lockedFluidName.equals(
                            tFluid.getFluid()
                                .getName()))
                            continue;

                        FluidStack aFluid = FluidRegistry.getFluidStack(lockedFluidName, remaining);
                        FluidStack tofill = this.push(aFluid, true);
                        tHatch.fill(tofill, true);
                        notifyMultiHatch(false, tofill);
                    } else if (isFluidEmpty) {
                        if (this.firstNotNull() != null) {
                            FluidStack tofill = this.push(hatchCapacity, true);
                            tHatch.fill(tofill, true);
                            notifyMultiHatch(false, tofill);
                        }
                    } else {
                        FluidStack tofill = this.push(new FluidStack(tFluid, remaining), true);
                        tHatch.fill(tofill, true);
                        notifyMultiHatch(false, tofill);
                    }
                }
            }
        }

        if (this.mEUt > 0) this.mEUt = -this.mEUt;

        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);
        if (aBaseMetaTileEntity.isServerSide()) this.locked = !aBaseMetaTileEntity.isActive();
    }

    @Override
    public void getInfoData(List<IChatComponent> ll) {
        ll.add(new ChatComponentTranslation("kekztech.infodata.tank.tfft.stored_fluids"));
        for (int i = 0; i < MAX_DISTINCT_FLUIDS; i++) {
            GTFluidTank tank = STORE[i];
            final boolean empty = tank.isEmpty();
            ll.add(
                new ChatComponentText(i + " - ")
                    .appendSibling(
                        empty ? new ChatComponentTranslation("kekztech.infodata.tank.tfft.stored_fluids.null")
                            : new ChatComponentFluidName(tank.get()))
                    .appendText(": ")
                    .appendSibling(new ChatComponentFluid(empty ? 0 : tank.amount()))
                    .appendText(" (")
                    .appendSibling(
                        new ChatComponentNumber(
                            empty || capacityPerFluid <= 0 ? 0 : tank.amount() * 100 / capacityPerFluid))
                    .appendText("%)"));
        }
        ll.add(new ChatComponentTranslation("kekztech.infodata.operational_data"));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.tank.tfft.used",
                new ChatComponentFluid(getStoredAmount())));
        ll.add(new ChatComponentTranslation("kekztech.infodata.tank.tfft.total", new ChatComponentFluid(capacity)));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.tank.tfft.per_fluid_capacity",
                new ChatComponentFluid(capacityPerFluid)));
        ll.add(
            new ChatComponentTranslation(
                "kekztech.infodata.tank.tfft.running_cost",
                new ChatComponentNumber(getActualEnergyUsage())));
        ll.add(new ChatComponentTranslation("kekztech.infodata.tank.tfft.auto_voiding", trueFalse(doVoidExcess)));
        ll.add(
            new ChatComponentTranslation(
                getRepairStatus() == getIdealStatus() ? "kekztech.infodata.multi.maintenance_status.ok"
                    : "kekztech.infodata.multi.maintenance_status.bad"));
        ll.add(
            new ChatComponentText("---------------------------------------------")
                .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.STRIKETHROUGH)));
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        aNBT.setByteArray("capacity", capacity.toByteArray());
        aNBT.setBoolean("doVoidExcess", doVoidExcess);
        aNBT.setInteger("runningCost", runningCost);
        aNBT.setBoolean("lockFluid", locked);
        aNBT.setByte("fluidSelector", fluidSelector);

        NBTTagCompound fluidNBT = new NBTTagCompound();
        aNBT.setTag("STORE", fluidNBT);

        for (int i = 0; i < MAX_DISTINCT_FLUIDS; i++) {
            STORE[i].writeToNBT(fluidNBT, String.valueOf(i));
        }

        super.saveNBTData(aNBT);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        this.setCapacity(new BigInteger(aNBT.getByteArray("capacity")));
        this.setDoVoidExcess(aNBT.getBoolean("doVoidExcess"));
        this.runningCost = aNBT.getInteger("runningCost");
        this.locked = aNBT.getBoolean("lockFluid");
        this.fluidSelector = aNBT.getByte("fluidSelector");

        NBTTagCompound fluidNBT = (NBTTagCompound) aNBT.getTag("STORE");
        for (int i = 0; i < MAX_DISTINCT_FLUIDS; i++) {
            STORE[i].readFromNBT(fluidNBT, String.valueOf(i));
        }

        super.loadNBTData(aNBT);
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        super.onScrewdriverRightClick(side, aPlayer, aX, aY, aZ, aTool);
        this.setDoVoidExcess(!doVoidExcess);
        GTUtility.sendChatTrans(
            aPlayer,
            this.doVoidExcess ? "yottank.chat.voidExcessEnabled" : "yottank.chat.voidExcessDisabled");
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    private boolean addMultiHatchToMachineList(IGregTechTileEntity aTileEntity, int aBaseCasingIndex) {
        if (aTileEntity != null) {
            final IMetaTileEntity aMetaTileEntity = aTileEntity.getMetaTileEntity();
            if (aMetaTileEntity instanceof MTEHatchTFFT) {
                if (this.tfftHatch != null) return false;
                this.tfftHatch = (MTEHatchTFFT) aMetaTileEntity;
                this.tfftHatch.updateTexture(aBaseCasingIndex);
                return true;
            }
        }
        return false;
    }

    public int pull(FluidStack aFluid, boolean doPull) {
        if (locked) return 0;
        int index = getFluidPosition(aFluid);
        if (index >= 0) {
            return STORE[index].fill(aFluid, doPull);
        } else if (fluidCount() < MAX_DISTINCT_FLUIDS) {
            return STORE[getNullSlot()].setCapacity(capacityPerFluid)
                .fill(aFluid, doPull);
        }
        return 0;
    }

    public long pull(FluidStack aFluid, long amount, boolean doPull) {
        if (locked) return 0;
        int index = getFluidPosition(aFluid);
        if (index >= 0) {
            GTFluidTank tank = STORE[index];
            if (doPull) return tank.add(amount);
            return doVoidExcess ? amount
                : tank.amount() + amount > tank.capacity() ? tank.capacity() - tank.amount() : amount;
        } else if (fluidCount() < MAX_DISTINCT_FLUIDS) {
            GTFluidTank tank = STORE[getNullSlot()];
            if (doPull) return tank.add(amount, aFluid);
            return doVoidExcess ? amount : Math.min(amount, tank.capacity());
        }
        return 0;
    }

    public FluidStack push(FluidStack aFluid, boolean doPush) {
        if (locked) return null;
        int index = getFluidPosition(aFluid);
        if (index < 0) return null;
        return STORE[index].drain(aFluid.amount, doPush);
    }

    public FluidStack push(int amount, boolean doPush) {
        if (locked) return null;
        int index = firstNotNullSlot();
        if (index < 0) return null;
        return STORE[index].drain(amount, doPush);
    }

    public long push(FluidStack aFluid, long amount, boolean doPush) {
        if (locked) return 0;
        int index = getFluidPosition(aFluid);
        if (index < 0) return 0;
        if (doPush) return STORE[index].remove(amount);
        return STORE[index].amount(amount);
    }

    public long getCapacityPerFluid() {
        return this.capacityPerFluid;
    }

    public void setCapacity(BigInteger capacity) {
        if (capacity.compareTo(MAX_CAPACITY) > 0) {
            this.capacity = MAX_CAPACITY;
            this.capacityPerFluid = Long.MAX_VALUE;
        } else {
            this.capacity = capacity;
            this.capacityPerFluid = capacity.divide(BigInteger.valueOf(MAX_DISTINCT_FLUIDS))
                .longValue();
        }

        for (int i = 0; i < MAX_DISTINCT_FLUIDS; i++) {
            GTFluidTank tank = STORE[i];
            if (tank.setCapacity(capacityPerFluid)
                .amount() > capacityPerFluid) {
                STORE[i] = new GTFluidTank(tank.get(), capacityPerFluid, capacityPerFluid);
            }
        }
    }

    public int fluidCount() {
        int tCount = 0;
        for (int i = 0; i < MAX_DISTINCT_FLUIDS; i++) {
            if (!STORE[i].isEmpty()) tCount++;
        }
        return tCount;
    }

    public int getFluidPosition(String fluidName) {
        for (int i = 0; i < MAX_DISTINCT_FLUIDS; i++) {
            if (!STORE[i].isEmpty() && STORE[i].name()
                .equals(fluidName)) return i;
        }
        return -1;
    }

    public int getFluidPosition(FluidStack aFluid) {
        for (int i = 0; i < MAX_DISTINCT_FLUIDS; i++) {
            if (STORE[i].contains(aFluid)) return i;
        }
        return -1;
    }

    public int getNullSlot() {
        for (int i = 0; i < MAX_DISTINCT_FLUIDS; i++) {
            if (STORE[i].isEmpty()) return i;
        }
        return -1;
    }

    public boolean contains(String fluidName) {
        return getFluidPosition(fluidName) >= 0;
    }

    public boolean contains(FluidStack aFluid) {
        return getFluidPosition(aFluid) >= 0;
    }

    public int firstNotNullSlot() {
        for (int i = 0; i < MAX_DISTINCT_FLUIDS; i++) {
            if (!STORE[i].isEmpty()) return i;
        }
        return -1;
    }

    public GTFluidTank firstNotNull() {
        for (int i = 0; i < MAX_DISTINCT_FLUIDS; i++) {
            if (!STORE[i].isEmpty()) return STORE[i];
        }
        return null;
    }

    public BigInteger getStoredAmount() {
        BigInteger amount = BigInteger.ZERO;
        for (int i = 0; i < MAX_DISTINCT_FLUIDS; i++) {
            amount = amount.add(BigInteger.valueOf(STORE[i].amount()));
        }
        return amount;
    }

    public byte getFluidSelector() {
        return fluidSelector;
    }

    public GTFluidTank getSelectedFluid() {
        return fluidSelector != -1 ? STORE[fluidSelector] : null;
    }

    public void setDoVoidExcess(boolean doVoidExcess) {
        this.doVoidExcess = doVoidExcess;
        for (int i = 0; i < MAX_DISTINCT_FLUIDS; i++) {
            STORE[i].setVoidExcess(doVoidExcess);
        }
    }

    public FluidTankInfo[] getTankInfo() {
        FluidTankInfo[] info = new FluidTankInfo[MAX_DISTINCT_FLUIDS];
        for (int i = 0; i < MAX_DISTINCT_FLUIDS; i++) {
            STORE[i].getFluid(); //
            info[i] = STORE[i].getInfo();
        }
        return info;
    }

    public void notifyMultiHatch(boolean isIncrement, FluidStack stack) {
        if (tfftHatch != null && tfftHatch.isValid()) {
            tfftHatch.notifyListeners(isIncrement, stack);
        }
    }
}
