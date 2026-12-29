package gtnhlanth.common.tileentity;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.getFluidUnit;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static gregtech.api.enums.GTValues.VN;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.ExoticEnergy;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_OIL_CRACKER;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_OIL_CRACKER_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_OIL_CRACKER_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_OIL_CRACKER_GLOW;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTUtility.max;
import static gregtech.common.tileentities.machines.multi.beamcrafting.MTEBeamMultiBase.BeamHatchElement.BeamlineInput;
import static gregtech.common.tileentities.machines.multi.beamcrafting.MTEBeamMultiBase.BeamHatchElement.BeamlineOutput;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureUtility;

import gregtech.api.casing.Casings;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Textures;
import gregtech.api.enums.TickTime;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.structure.error.ErrorType;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.ExoticEnergyInputHelper;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.scanner.ChatComponentFluidUnit;
import gregtech.api.util.shutdown.ShutDownReason;
import gregtech.api.util.shutdown.SimpleShutDownReason;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.tileentities.machines.multi.beamcrafting.MTEBeamMultiBase;
import gtnhlanth.common.beamline.BeamInformation;
import gtnhlanth.common.beamline.BeamLinePacket;
import gtnhlanth.common.beamline.Particle;
import gtnhlanth.common.block.BlockAntennaCasing;
import gtnhlanth.common.hatch.MTEHatchInputBeamline;
import gtnhlanth.common.hatch.MTEHatchOutputBeamline;
import gtnhlanth.common.register.LanthItemList;
import gtnhlanth.common.tileentity.recipe.beamline.BeamlineRecipeLoader;
import gtnhlanth.util.Util;

@IMetaTileEntity.SkipGenerateDescription
public class MTESynchrotron extends MTEBeamMultiBase<MTESynchrotron>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private static final IStructureDefinition<MTESynchrotron> STRUCTURE_DEFINITION;

    protected static final String STRUCTURE_PIECE_ENTRANCE = "entrance";
    protected static final String STRUCTURE_PIECE_BASE = "base";

    public static final int CONSUMED_FLUID = 32_000; // Fluid consumed per processed recipe, maybe increase with EU
    public static final int MIN_INPUT_FOCUS = 25; // Inclusive

    public ArrayList<BlockAntennaCasing> mAntennaCasings = new ArrayList<>();
    private static final int ShieldedAccCasingTextureID = Casings.ShieldedAcceleratorCasing.getTextureId();

    private int energyHatchTier;
    private boolean usingExotic = false;
    private int antennaeTier = -1;
    private int glassTier = -1;
    private float machineFocus;
    private int machineTemp;
    private long energyHatchAmperage;

    private float outputEnergy;
    private int outputRate;
    private int outputParticleID;
    private float outputFocus;

    /*
     * c: Shielded accelerator casing v: Vacuum k: Superconducting coil d: Coolant Delivery casing
     */

    // TODO: E > 1200eV for x-ray lithography
    // spotless:off
    static {

        STRUCTURE_DEFINITION = StructureDefinition.<MTESynchrotron>builder().addShape(
                STRUCTURE_PIECE_ENTRANCE,
                new String[][] {
                		{
                			"                                    ",
                			"  ccc                               ",
                			" cgggc                              ",
                        	" cgvgc                              ",
                        	" cgggc                              ",
                        	"  ccc                               "
                		}
                })
                .addShape(
                    STRUCTURE_PIECE_BASE,

                    new String[][] {
                    	{
                    		"                                    ",
                    		"  ccc                               ",
                    		" ccccc       cjjjjjc                ",
                    		" cc-cc      cjjc~cjjc               ",
                    		" ccccc       cjjjjjc                ",
                    		"  ccc                               ",
                    		"                                    "
                    	},
                    	{
                    		"                                    ",
                    		"  ccc      ccccccccccc              ",
                    		" c---c    ccc-------ccc             ",
                    		" c---c    ccc-------ccc             ",
                    		" c---c    ccc-------ccc             ",
                    		"  ccc      ccccccccccc              ",
                    		"                                    "
                    	},
                    	{
                    		"           ccccccccccc              ",
                    		"  ccc    cc-----------cc            ",
                    		" c---c  cc-------------cc           ",
                    		" c---c  cc-------------cc           ",
                    		" c---c  cc-------------cc           ",
                    		"  ccc    ccc---------ccc            ",
                    		"           ccccccccccc              "
                    	},
                    	{
                    		"         ccccccccccccccc            ",
                    		"  ccc  cc---------------cc          ",
                    		" c---ccc-----------------c          ",
                    		" c---ccc-----------------cc         ",
                    		" c---ccc-----------------c          ",
                    		"  ccc  cc---------------cc          ",
                    		"         ccccccccccccccc            ",

                    	},
                    	{
                    		"  ccc  cccccccccccccccccc           ",
                    		" ckkkccc-----------------cc         ",
                    		"ck---kc-------------------cc        ",
                    		"ck---kc--------------------c        ",
                    		"ck---kc-------------------cc        ",
                    		" ckkkccc-----------------cc         ",
                    		"  ccc  cccccccccccccccccc           "

                    	},
                    	{
                    		"  cccccccccccc     ccccccc          ",
                    		" cdddcc-------ccccc-------cc        ",
                    		"cd---d----------------------c       ",
                    		"cd---d----------------------c       ",
                    		"cd---d----------------------c       ",
                    		" cdddcc-------ccccc-------cc        ",
                    		"  cccccccccccc     ccccccc          ",
                    	},
                    	{
                    		"  ccccccccc           ccccc         ",
                    		" ckkkc-----cccc   cccc-----cc       ",
                    		"ck---k-------ccccccc--------c       ",
                    		"ck---k-------ccccccc---------c      ",
                    		"ck---k-------ccccccc--------c       ",
                    		" ckkkc-----cccc   cccc-----cc       ",
                    		"  ccccccccc           ccccc         "
                    	},
                    	{
                    		"  cccccccc             ccccc        ",
                    		" c--------cc         cc-----cc      ",
                    		"c----------cc       cc-------c      ",
                    		"c----------cc       cc-------c      ",
                    		"c----------cc       cc-------c      ",
                    		" c--------cc         cc-----cc      ",
                    		"  cccccccc             ccccc        "

                    	},
                    	{
                    		"  ccccccc               ccccc       ",
                    		" c-------c             c-----c      ",
                    		"c---------c           c-------c     ",
                    		"c---------c           c-------c     ",
                    		"c---------c           c-------c     ",
                    		" c-------c             c-----c      ",
                    		"  ccccccc               ccccc       "

                    	},
                    	{
                    		"  cccccc                 ccccc      ",
                    		" c------c               c-----c     ",
                    		"c--------c             c------c     ",
                    		"c--------c             c------c     ",
                    		"c--------c             c------c     ",
                    		" c------c               c-----c     ",
                    		"  cccccc                 ccccc      "

                    	},
                    	{
                    		"  ccccc                   cccc      ",
                    		" c-----c                 c----c     ",
                    		"c-------c               c------c    ",
                    		"c-------c               c------c    ",
                    		"c-------c               c------c    ",
                    		" c-----c                 c----c     ",
                    		"  ccccc                   cccc      "

                    	},
                    	{
                    		"  cccc                     ccc      ",
                    		" c----cc                 cc---cc    ",
                    		"c------c                 c-----c    ",
                    		"c------c                 c-----c    ",
                    		"c------c                 c-----c    ",
                    		" c----cc                 cc---cc    ",
                    		"  cccc                     ccc      "

                    	},
                    	{
                    		"  cccc                     cccc     ",
                    		" c---cc                   c----c    ",
                    		"c------c                 c-----c    ",
                    		"c------c                 c-----cc   ",
                    		"c------c                 c-----c    ",
                    		" c---cc                   cc---c    ",
                    		"  cccc                     cccc     "

                    	},
                    	{
                    		"  cccc                     cccc     ",
                    		" c---cc                   c----c    ",
                    		"c-----c                   c----cc   ",
                    		"c-----c                   c----cc   ",
                    		"c-----c                   c----cc   ",
                    		" c---cc                   cc---c    ",
                    		"  cccc                     cccc     "

                    	},
                    	{
                    		"  ccc                       ccc     ",
                    		" ckkkcc                   cckkkc    ",
                    		"ck---kc                   ck---kc   ",
                    		"ck---kc                   ck---kc   ",
                    		"ck---kc                   ck---kc   ",
                    		" ckkkcc                   cckkkc    ",
                    		"  ccc                       ccc     "

                    	},
                    	{
                    		"  cec                       cec     ",
                    		" cnanc                     cnanc    ",
                    		"cn---nc                   cn---nc   ",
                    		"cn---nc                   cn---nc   ",
                    		"cn---nc                   cn---nc   ",
                    		" cnnnc                     cnnnc    ",
                    		"  ccc                       ccc     "

                    	},
                    	{
                    		"  cic                       cic     ",
                    		" cndnc                     cndnc    ",
                    		"cn---nc                   cn---nc   ",
                    		"cn---nc                   cn---nc   ",
                    		"cn---nc                   cn---nc   ",
                    		" cndnc                     cndnc    ",
                    		"  coc                       coc     "

                    	},
                    	{
                    		"  cec                       cec     ",
                    		" cnanc                     cnanc    ",
                    		"cn---nc                   cn---nc   ",
                    		"cn---nc                   cn---nc   ",
                    		"cn---nc                   cn---nc   ",
                    		" cnnnc                     cnnnc    ",
                    		"  ccc                       ccc     "

                    	},
                    	{
                    		"  ccc                       ccc     ",
                    		" ckkkcc                   cckkkc    ",
                    		"ck---kc                   ck---kc   ",
                    		"ck---kc                   ck---kc   ",
                    		"ck---kc                   ck---kc   ",
                    		" ckkkcc                   cckkkc    ",
                    		"  ccc                       ccc     "

                    	},
                    	{
                    		"  cccc                     cccc     ",
                    		" c----c                   c----c    ",
                    		"cc----c                   c----cc   ",
                    		"cc----c                   c----cc   ",
                    		"cc----c                   c----cc   ",
                    		" c---cc                   cc---c    ",
                    		"  cccc                     cccc     "

                    	},
                    	{
                    		"  cccc                     cccc     ",
                    		" c----c                   c----c    ",
                    		" c-----c                 c-----c    ",
                    		"cc-----c                 c-----cc   ",
                    		" c-----c                 c-----c    ",
                    		" c---cc                   cc---c    ",
                    		"  cccc                     cccc     "

                    	},
                    	{
                    		"   ccc                     ccc      ",
                    		" cc---cc                 cc---cc    ",
                    		" c-----c                 c-----c    ",
                    		" c-----c                 c-----c    ",
                    		" c-----c                 c-----c    ",
                    		" cc---cc                 cc---cc    ",
                    		"   ccc                     ccc      "

                    	},
                    	{
                    		"   cccc                   cccc      ",
                    		"  c----c                 c----c     ",
                    		" c------c               c------c    ",
                    		" c------c               c------c    ",
                    		" c------c               c------c    ",
                    		"  c----c                 c----c     ",
                    		"   cccc                   cccc      "

                    	},
                    	{
                    		"   ccccc                 ccccc      ",
                    		"  c-----c               c-----c     ",
                    		"  c------c             c------c     ",
                    		"  c------c             c------c     ",
                    		"  c------c             c------c     ",
                    		"  c-----c               c-----c     ",
                    		"   ccccc                 ccccc      "

                    	},
                    	{
                    		"    ccccc               ccccc       ",
                    		"   c-----c             c-----c      ",
                    		"  c-------c           c-------c     ",
                    		"  c-------c           c-------c     ",
                    		"  c-------c           c-------c     ",
                    		"   c-----c             c-----c      ",
                    		"    ccccc               ccccc       "

                    	},
                    	{
                    		"     ccccc             cccccc       ",
                    		"    c-----cc         cc------c      ",
                    		"   c-------cc       cc-------cc     ",
                    		"   c-------cc       cc-------cc     ",
                    		"   c-------cc       cc-------cc     ",
                    		"    c-----cc         cc------c      ",
                    		"     ccccc             cccccc       "

                    	},
                    	{
                    		"      ccccc           ccccccc       ",
                    		"    cc-----cccc   cccc-----ccc      ",
                    		"    c--------ccccccc--------cccc    ",
                    		"    c--------ccccccc--------cccc    ",
                    		"    c--------ccccccc--------cccc    ",
                    		"    cc-----cccc   cccc------cc      ",
                    		"      ccccc           ccccccc       "

                    	},
                    	{
                    		"       ccccccc     cccccccccc       ",
                    		"     cc-------ccccc--------cccc     ",
                    		"    c---------kdkdk--------ccccccccc",
                    		"    c---------kdkdk--------ccccccccc",
                    		"    c---------kdkdk--------ccccccccc",
                    		"     cc-------ccccc--------cccc     ",
                    		"       ccccccc     cccccccccc       "

                    	},
                    	{
                    		"        cccccccccccccccccccc        ",
                    		"      cc-------------------ccccccccc",
                    		"     cc---------------------------cg",
                    		"     c----------------------------cg",
                    		"     cc---------------------------cg",
                    		"      cc-------------------ccccccccc",
                    		"        cccccccccccccccccccc        "

                    	},
                    	{
                    		"         ccccccccccccccccccc        ",
                    		"       cc-----------------cccccccccc",
                    		"       c--------------------------cg",
                    		"      cc---------------------------b",
                    		"       c--------------------------cg",
                    		"       cc-----------------cccccccccc",
                    		"         ccccccccccccccccccc        "

                    	},
                    	{
                    		"            ccccccccccccccc         ",
                    		"         ccc-------------ccccccccccc",
                    		"        cc------------------------cg",
                    		"        cc------------------------cg",
                    		"        cc------------------------cg",
                    		"         ccc-------------ccccccccccc",
                    		"            ccccccccccccccc         "

                    	},
                    	{
                    		"                                    ",
                    		"           cccccccccccccccccc       ",
                    		"          ccc-kdkdk------ccccccccccc",
                    		"          cc--kdkdk------ccccccccccc",
                    		"          ccc-kdkdk------ccccccccccc",
                    		"           cccccccccccccccccc       "

                    	},
                    	{
                    		"                                    ",
                    		"                                    ",
                    		"             cccccccccccccccc       ",
                    		"            ccccccccccccccccc       ",
                    		"             cccccccccccccccc       ",
                    		"                                    ",
                    		"                                    "

                    	}

                   }

                ).addElement('c', Casings.ShieldedAcceleratorCasing.asElement())
                .addElement('k', Casings.SuperconductingCoilBlock.asElement())
                .addElement('d', ofBlock(LanthItemList.COOLANT_DELIVERY_CASING, 0))
                // Adder overriden due to ExoticEnergy originally calling its own adder, giving false positives
                .addElement('e', buildHatchAdder(MTESynchrotron.class).atLeast(ImmutableMap.of(Energy.or(ExoticEnergy), 4)).adder(MTESynchrotron::addEnergyInputToMachineList).hint(4).casingIndex(ShieldedAccCasingTextureID).build())
                .addElement('n', ofBlock(LanthItemList.NIOBIUM_CAVITY_CASING, 0))
                .addElement('a', GTStructureChannels.SYNCHROTRON_ANTENNA.use(StructureUtility.ofBlocksTiered(
                		MTESynchrotron::getAntennaBlockTier,
                		ImmutableList.of(
                				Pair.of(LanthItemList.ANTENNA_CASING_T1, 0),
                				Pair.of(LanthItemList.ANTENNA_CASING_T2, 0)),
                		-1, MTESynchrotron::setAntennaTier, MTESynchrotron::getAntennaTier)))
                .addElement('i', buildHatchAdder(MTESynchrotron.class).atLeast(ImmutableMap.of(InputHatch, 2)).hint(2).casingIndex(ShieldedAccCasingTextureID).build())
                .addElement('o', buildHatchAdder(MTESynchrotron.class).atLeast(ImmutableMap.of(OutputHatch, 2)).hint(3).casingIndex(ShieldedAccCasingTextureID).build())
                .addElement('v', buildHatchAdder(MTESynchrotron.class).atLeast(BeamlineInput)
                .casingIndex(ShieldedAccCasingTextureID)
                .hint(1)
                .exclusive()
                .build())
                .addElement('b', buildHatchAdder(MTESynchrotron.class).atLeast(BeamlineOutput)
                .casingIndex(ShieldedAccCasingTextureID)
                .hint(6)
                .exclusive()
                .build())
                .addElement('g', chainAllGlasses(-1, (te, t) -> te.glassTier = t, te -> te.glassTier))
                .addElement('j',
                		buildHatchAdder(MTESynchrotron.class).atLeast(Maintenance).hint(5).casingIndex(ShieldedAccCasingTextureID)
                		.buildAndChain(Casings.ShieldedAcceleratorCasing.asElement()))
                .build();
    }
    // spotless:on

    public MTESynchrotron(String aName) {
        super(aName);
        this.hasMaintenanceChecks = true;
    }

    public MTESynchrotron(int id, String name, String nameRegional) {
        super(id, name, nameRegional);
        this.hasMaintenanceChecks = true;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTESynchrotron(this.mName);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final Map<String, Object> tooltipVars = Map.of("fluidUnit", getFluidUnit());
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gtnhlanth.tt.synch.machinetype"))
            .addMarkdown(new ResourceLocation("gregtech", "beam/synchrotron"), tooltipVars)
            .addSupportAny()
            .beginStructureBlock(36, 7, 34, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_4th_layer"))
            .addCasing("1690", Casings.ShieldedAcceleratorCasing.getLocalizedName(), false)
            .addCasing("90", Casings.SuperconductingCoilBlock.getLocalizedName(), false)
            .addCasing("64", LanthItemList.NIOBIUM_CAVITY_CASING.getLocalizedName(), false)
            .addCasing("28", LanthItemList.COOLANT_DELIVERY_CASING.getLocalizedName(), false)
            .addCasing("16", StatCollector.translateToLocalFormatted("gt.mbtt.structure.min_tiered_glass", GTValues.VN[VoltageIndex.LuV]), false)
            .addCasing("4", StatCollector.translateToLocal("gtnhlanth.tt.synch.structure.antenna_casing"), true)
            .addMiscHatch("1", StatCollector.translateToLocal("gtnhlanth.tt.hatch.beaminput"), StatCollector.translateToLocal("gtnhlanth.tt.synch.structure.beam_input_pos"), 1)
            .addMiscHatch(
                "1",
                StatCollector.translateToLocal("gtnhlanth.tt.hatch.beamoutput"),
                StatCollector.translateToLocal("gtnhlanth.tt.synch.structure.beam_output_pos"),
                6)
            .addEnergyHatch("4", StatCollector.translateToLocal("gtnhlanth.tt.synch.structure.energy_pos"), 4)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.around_controller"), 5)
            .addInputHatch("2", StatCollector.translateToLocal("gtnhlanth.tt.synch.structure.input_hatch_pos"), 2)
            .addOutputHatch("2", StatCollector.translateToLocal("gtnhlanth.tt.synch.structure.output_hatch_pos"), 3)
            .addAir(StatCollector.translateToLocal("gt.mbtt.structure.interior"))
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .addSubChannel(GTStructureChannels.SYNCHROTRON_ANTENNA)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    public boolean addEnergyInputToMachineList(IGregTechTileEntity aTileEntity, int aBaseCasingIndex) {
        if (aTileEntity == null) {
            return false;
        }
        IMetaTileEntity aMetaTileEntity = aTileEntity.getMetaTileEntity();
        if (aMetaTileEntity == null) return false;

        boolean firstHatch = this.mEnergyHatches.isEmpty() && this.mExoticEnergyHatches.isEmpty();

        if (aMetaTileEntity instanceof MTEHatch hatch) {
            if (firstHatch) {
                this.energyHatchTier = hatch.mTier;
                this.energyHatchAmperage = hatch.maxWorkingAmperesIn();
            }

            // Disallow any hatches that don't match the tier of the first hatch added
            if (hatch.mTier != this.energyHatchTier) return false;
            if (hatch.maxWorkingAmperesIn() != this.energyHatchAmperage) // Prevent mixing amperages within a tier
                return false;

            if (aMetaTileEntity instanceof MTEHatchEnergy hatchNormal) {
                if (this.usingExotic) // usingExotic defaults to false, only set when known to be using exotics
                    return false; // If exotics are already being used, disallow non-exotics

                hatchNormal.updateTexture(aBaseCasingIndex);
                hatchNormal.updateCraftingIcon(this.getMachineCraftingIcon(), getBaseMetaTileEntity());
                return mEnergyHatches.add(hatchNormal);
            } else if (aMetaTileEntity instanceof MTEHatch hatchExotic
                && ExoticEnergyInputHelper.isExoticEnergyInput(aMetaTileEntity)) {
                    if (firstHatch) this.usingExotic = true;

                    if (!this.usingExotic) return false; // If normal hatches are already being used, disallow
                                                         // exotics

                    hatchExotic.updateTexture(aBaseCasingIndex);
                    hatchExotic.updateCraftingIcon(this.getMachineCraftingIcon(), getBaseMetaTileEntity());
                    return mExoticEnergyHatches.add(hatchExotic);
                } else return false; // Not an energy hatch
        } else return false; // Not a hatch of any kind
    }

    public void setAntennaTier(int t) {
        this.antennaeTier = t;
    }

    public int getAntennaTier() {
        return this.antennaeTier;
    }

    @Nullable
    public static Integer getAntennaBlockTier(Block block, int meta) {
        if (block == LanthItemList.ANTENNA_CASING_T1) return 1;
        else if (block == LanthItemList.ANTENNA_CASING_T2) return 2;
        else return null;
    }

    @NotNull
    @Override
    public CheckRecipeResult checkProcessing() {
        ArrayList<FluidStack> fluidList = this.getStoredFluids();
        if (fluidList.isEmpty()) {
            this.stopMachine(SimpleShutDownReason.ofCritical("gtnhlanth.nocoolant"));
            return CheckRecipeResultRegistry.NO_RECIPE;
        }
        FluidStack fluidCoolant = fluidList.get(0);

        BeamInformation inputInfo = this.getInputInformation();
        if (inputInfo == null) return CheckRecipeResultRegistry.NO_RECIPE;

        float inputEnergy = inputInfo.getEnergy();
        Particle inputParticle = Particle.getParticleFromId(inputInfo.getParticleId());
        float inputFocus = inputInfo.getFocus();
        int inputRate = inputInfo.getRate();
        if (inputEnergy == 0 || inputFocus < MIN_INPUT_FOCUS) return CheckRecipeResultRegistry.NO_RECIPE;

        if (!inputParticle.canAccelerate()) {
            stopMachine(SimpleShutDownReason.ofCritical("gtnhlanth.noaccel"));
            return CheckRecipeResultRegistry.NO_RECIPE;
        }

        this.machineTemp = Util.coolantFluidTemperature(fluidCoolant); // Used for tricorder too
        this.machineFocus = getMachineFocus(this.machineTemp);

        this.mEfficiency = (10000 - (this.getIdealStatus() - this.getRepairStatus()) * 1000);
        this.mEfficiencyIncrease = 10000;
        this.mMaxProgresstime = TickTime.SECOND;
        this.lEUt = -GTValues.VP[GTUtility.getTier(this.getAverageInputVoltage())] * this.getMaxInputAmps();

        long voltage = this.getMaxInputEu();
        float voltageFactor = getVoltageFactor(voltage);
        this.outputEnergy = (float) calculateOutputParticleEnergy(voltage, inputEnergy, this.antennaeTier);

        this.outputParticleID = Particle.PHOTON.getId();

        /*
         * If input focus > machine focus, divide their sum by 2.5, else weigh the former by the latter. This punishes
         * having too low a machine focus for low values of input focus. EX: An input focus of 50 requires a machine
         * focus of 100 to get an output focus of 50, whereas an input focus of 60 only requires around 80. In general,
         * as input focus increases, output scales better with machine focus
         */
        this.outputFocus = (inputFocus > this.machineFocus) ? ((inputFocus + this.machineFocus) / 2.5f)
            : inputFocus * (this.machineFocus / 100);

        this.outputRate = (int) (inputRate * getOutputRatio(voltageFactor, this.antennaeTier));

        if (this.outputRate == 0) {
            stopMachine(SimpleShutDownReason.ofCritical("gtnhlanth.low_input_eut"));
            return CheckRecipeResultRegistry.NO_RECIPE;
        }

        if (Util.coolantFluidCheck(fluidCoolant, CONSUMED_FLUID)) {
            stopMachine(SimpleShutDownReason.ofCritical("gtnhlanth.inscoolant"));
            return CheckRecipeResultRegistry.NO_RECIPE;
        }

        Fluid fluidOutput = BeamlineRecipeLoader.coolantMap.get(
            fluidCoolant.getFluid()
                .getName());
        if (Objects.isNull(fluidOutput)) return CheckRecipeResultRegistry.NO_RECIPE;

        fluidCoolant.amount -= CONSUMED_FLUID;
        FluidStack fluidOutputStack = new FluidStack(fluidOutput, CONSUMED_FLUID);
        this.addFluidOutputs(new FluidStack[] { fluidOutputStack });

        outputPacketAfterRecipe();
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    private void outputPacketAfterRecipe() {
        if (!this.mOutputBeamline.isEmpty()) {
            BeamLinePacket packet = new BeamLinePacket(
                new BeamInformation(this.outputEnergy, this.outputRate, this.outputParticleID, this.outputFocus));
            for (MTEHatchOutputBeamline o : this.mOutputBeamline) {
                o.dataPacket = packet;
            }
        }
    }

    @Override
    public void stopMachine(@NotNull ShutDownReason reason) {
        this.outputFocus = 0;
        this.outputEnergy = 0;
        this.outputParticleID = 0;
        this.outputRate = 0;
        this.machineFocus = 0;
        this.machineTemp = 0;
        super.stopMachine(reason);
    }

    private BeamInformation getInputInformation() {
        for (MTEHatchInputBeamline in : this.mInputBeamline) {
            if (in.dataPacket == null) return new BeamInformation(0, 0, 0, 0);
            return in.dataPacket.getContent();
        }
        return null;
    }

    private static float getVoltageFactor(long mEU) {
        return (float) (Math.sqrt(mEU) / 1500);
    }

    /**
     * Calculates the energy of the output particle as a function of machine voltage, input particle's energy, and the
     * antenna tier. LaTeX: E_{Out} = \frac{E_{In}^{1.13*AntennaTier^{\frac{4}{9}}}}{40,000,000} *
     * (-0.15^{\frac{2*EU_{In}}{60768*AntennaTier^{2.5}}}+1)
     *
     * @return The particle energy, in kEV
     */
    private static double calculateOutputParticleEnergy(long voltage, double inputParticleEnergy, int antennaTier) {
        return (Math.pow(inputParticleEnergy, 1.13 * Math.pow(antennaTier, 4.0 / 9.0)) / 40_000_000)
            * (1 - (Math.pow(0.15, (voltage) / ((Math.pow(antennaTier, 2.5) * 30384.0)))));

    }

    private static float getMachineFocus(int temperature) {
        return (float) Math.clamp(Math.pow(1.5, -1.0 / 40.0 * (temperature - 480)), 10, 90);
    }

    private static float getOutputRatio(float voltageFactor, int antennaTier) {
        // Scale ratio with antenna tier, such a high exponential should be fine so long as
        // there are only a few antenna tiers
        return (float) (voltageFactor / (10.0 / GTUtility.powInt(2.5, antennaTier)));
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        this.mAntennaCasings.clear();
        this.mEnergyHatches.clear();
        this.mExoticEnergyHatches.clear();

        this.energyHatchTier = 0;
        this.energyHatchAmperage = 0;
        this.usingExotic = false;
        this.antennaeTier = -1;
        this.glassTier = -1;

        this.outputEnergy = 0;
        this.outputRate = 0;
        this.outputFocus = 0;
        this.outputParticleID = 0;

        if (!checkPiece(STRUCTURE_PIECE_ENTRANCE, 16, 3, 1, errors)) return;
        if (!checkPiece(STRUCTURE_PIECE_BASE, 16, 3, 0, errors)) return;
        if (this.antennaeTier <= 0) {
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.synchrotron_antenna"));
        }
        if (this.mEnergyHatches.size() != 4 && this.mExoticEnergyHatches.size() != 4) {
            errors.add(
                StructureErrors.hatchCount(
                    ErrorType.NOT_MATCH,
                    Energy,
                    max(this.mEnergyHatches.size(), this.mExoticEnergyHatches.size()),
                    4));
        }
        checkHasMaintenanceHatch(errors);
        checkHatchMin(errors, InputHatch, 2);
        checkHatchMin(errors, OutputHatch, 2);
        if (glassTier < VoltageIndex.LuV) {
            errors.add(StructureErrors.glassTierNotEnough(VoltageIndex.LuV));
        }
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_ENTRANCE, stackSize, hintsOnly, 16, 3, 1);
        buildPiece(STRUCTURE_PIECE_BASE, stackSize, hintsOnly, 16, 3, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        elementBudget = 200;
        if (mMachine) return -1;

        int build = survivalBuildPiece(STRUCTURE_PIECE_ENTRANCE, stackSize, 16, 3, 1, elementBudget, env, false, true);
        if (build >= 0) return build;

        return survivalBuildPiece(STRUCTURE_PIECE_BASE, stackSize, 16, 3, 0, elementBudget, env, false, true);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            OVERLAY_FRONT_OIL_CRACKER,
            OVERLAY_FRONT_OIL_CRACKER_GLOW,
            OVERLAY_FRONT_OIL_CRACKER_ACTIVE,
            OVERLAY_FRONT_OIL_CRACKER_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.ShieldedAcceleratorCasing.getCasingTexture();
    }

    @Override
    public void getInfoData(List<IChatComponent> info) {
        long storedEnergy = 0;
        long maxEnergy = 0;
        for (MTEHatch tHatch : getExoticAndNormalEnergyHatchList()) {
            storedEnergy += tHatch.getBaseMetaTileEntity()
                .getStoredEU();
            maxEnergy += tHatch.getBaseMetaTileEntity()
                .getEUCapacity();
        }

        BeamInformation information = this.getInputInformation();
        if (information == null) {
            information = new BeamInformation(0, 0, 0, 0);
        }

        // from super()
        /* 1 */
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.Progress.fmt.s",
                new ChatComponentNumber(mProgresstime / 20)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)),
                new ChatComponentNumber(mMaxProgresstime / 20)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        /* 2 */
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.energy.fmt",
                new ChatComponentNumber(storedEnergy).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)),
                new ChatComponentNumber(maxEnergy).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        /* 3 */
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.usage.fmt",
                new ChatComponentNumber(getActualEnergyUsage())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED))));
        /* 4 */
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.mei.fmt.xA",
                new ChatComponentNumber(getAverageInputVoltage())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW)),
                new ChatComponentNumber(getMaxInputAmps())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW)),
                new ChatComponentText(VN[GTUtility.getTier(getAverageInputVoltage())])
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        /* 5 */
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.problems.efficiency.fmt",
                new ChatComponentNumber(getIdealStatus() - getRepairStatus())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED)),
                new ChatComponentNumber(mEfficiency / 100.0F).appendText(" %")
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        /* 6 Pollution not included */
        /* 7 */
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.recipesDone.fmt",
                new ChatComponentNumber(recipesDone).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))));
        // Beamline-specific
        info.add(new ChatComponentTranslation("beamline.info.hdr"));
        info.add(
            new ChatComponentTranslation(
                "beamline.focus.fmt",
                new ChatComponentNumber(machineFocus).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.BLUE))));
        info.add(
            new ChatComponentTranslation(
                "beamline.temperature.fmt",
                new ChatComponentNumber(machineTemp)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.DARK_RED))));
        info.add(
            new ChatComponentTranslation(
                "beamline.coolusage.fmt",
                ChatComponentFluidUnit.amount(32_000, EnumChatFormatting.AQUA)));
        info.add(new ChatComponentTranslation("beamline.in_pre.hdr"));
        info.add(
            Particle.getParticleFromId(information.getParticleId())
                .getInfoComponent());
        info.add(
            new ChatComponentTranslation(
                "beamline.energy.keV.fmt",
                new ChatComponentNumber(information.getEnergy())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.DARK_RED))));
        info.add(
            new ChatComponentTranslation(
                "beamline.focus.fmt",
                new ChatComponentNumber(information.getFocus())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.BLUE))));
        info.add(
            new ChatComponentTranslation(
                "beamline.amount.fmt",
                new ChatComponentNumber(information.getRate())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.LIGHT_PURPLE))));
        info.add(new ChatComponentTranslation("beamline.out_pre.hdr"));
        info.add(
            Particle.getParticleFromId(this.outputParticleID)
                .getInfoComponent());
        info.add(
            new ChatComponentTranslation(
                "beamline.energy.eV.fmt",
                new ChatComponentNumber(this.outputEnergy * 1000)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.DARK_RED))));
        info.add(
            new ChatComponentTranslation(
                "beamline.focus.fmt",
                new ChatComponentNumber(this.outputFocus)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.BLUE))));
        info.add(
            new ChatComponentTranslation(
                "beamline.amount.fmt",
                new ChatComponentNumber(this.outputRate)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.LIGHT_PURPLE))));
    }

    @Override
    public IStructureDefinition<MTESynchrotron> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public boolean supportsPowerPanel() {
        return false;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    private String createFocusText(String text) {
        return String.format("%s%s%s", EnumChatFormatting.RED, text, EnumChatFormatting.GRAY);
    }

    private String createEnergyText(String text) {
        return String.format("%s%s%s", EnumChatFormatting.BLUE, text, EnumChatFormatting.GRAY);
    }

    private String createRateText(String text) {
        return String.format("%s%s%s", EnumChatFormatting.GOLD, text, EnumChatFormatting.GRAY);
    }

    private String coolantLine(String coolant, int kelvin) {
        return "  " + EnumChatFormatting.AQUA
            + coolant
            + EnumChatFormatting.GRAY
            + " : "
            + EnumChatFormatting.GOLD
            + kelvin
            + "K";
    }

}
