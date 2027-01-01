/*
 * spotless:off
 * KubaTech - Gregtech Addon
 * Copyright (C) 2022 - 2025  kuba6000
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 3 of the License, or (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this library. If not, see <https://www.gnu.org/licenses/>.
 * spotless:on
 */

package kubatech.tileentity.gregtech.multiblock;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTUtility.validMTEList;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import org.apache.commons.lang3.tuple.Triple;
import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentFluid;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
import com.gtnewhorizon.structurelib.alignment.IAlignmentLimits;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.HatchElement;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.enums.TierEU;
import gregtech.api.interfaces.IHatchElement;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.metatileentity.implementations.MTEHatchMultiInput;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTUtility;
import gregtech.api.util.IGTHatchAdder;
import gregtech.api.util.ItemEjectionHelper;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.scanner.SyncedChatText;
import gregtech.api.util.shutdown.ShutDownReason;
import gregtech.common.blocks.BlockCasings10;
import gregtech.common.blocks.BlockCasings13;
import gregtech.common.blocks.BlockCasings2;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.tileentities.machines.IRecipeProcessingAwareHatch;
import gregtech.common.tileentities.machines.MTEHatchInputME;
import kubatech.api.implementations.KubaTechGTMultiBlockBase;
import kubatech.gui.modularui2.MTEHighTempGasCooledReactorGui;
import kubatech.loaders.HTGRLoader;
import kubatech.loaders.item.htgritem.HTGRItem;

@IMetaTileEntity.SkipGenerateDescription
public class MTEHighTempGasCooledReactor extends KubaTechGTMultiBlockBase<MTEHighTempGasCooledReactor>
    implements ISurvivalConstructable {

    private static final int BASECASINGINDEX = Casings.IVMachineCasing.textureId;

    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final IStructureDefinition<MTEHighTempGasCooledReactor> STRUCTURE_DEFINITION = StructureDefinition
        .<MTEHighTempGasCooledReactor>builder()
        .addShape(
            STRUCTURE_PIECE_MAIN,
            transpose( // spotless:off
                new String[][]{
                    {"                             ","                             ","                             ","                             ","                             ","                             ","                             ","                             ","                             ","                 C           ","                CCC          ","               CCChC         ","                CCC          ","                 C           ","                             ","                             ","                             ","                             "},
                    {"                             ","                             ","                             ","                             ","                             ","                             ","                             ","                             ","                             ","                CCC          ","               C   C         ","               C  MC         ","               C   C         ","                CCC          ","                             ","                             ","                             ","                             "},
                    {"                             ","                             ","                             ","                             ","                             ","                             ","                             ","                             ","                             ","                CCC          ","     GGG       C  MC         ","     GfG FFFFFFFN MC         ","     GGG       CN  C         ","                CCC          ","                             ","                             ","                             ","                             "},
                    {"                             ","                             ","                             ","                             ","                             ","                             ","                             ","                             ","     GGG                     ","    GGGGG       CCC          ","   GGEEEGG     CMM C         ","   GGE EGF     CM NC         ","   GGEEEGG     C NNC         ","    GGGGG       CCC          ","     GGG                     ","                             ","                             ","                             "},
                    {"                             ","                             ","                             ","                             ","                             ","                             ","                             ","     GGG                     ","    GEEEG                    ","   GEEHEEG      CCC          ","  GEE   EEG    CNNNC         ","  GEH   HFG    C   C         ","  GEE   EEG    CMMMC         ","   GEEHEEG      CCC          ","    GEEEG                    ","     GGG                     ","                             ","                             "},
                    {"                             ","                             ","                             ","                             ","                             ","                             ","     GGG                     ","   GGEEEGG                   ","  GGE   EGG                  ","  GE  H  EG     CCC      C   "," GE       EG   C MMC    CCC  "," GE H   H EG   CN MC   CCCCC "," GE       EG   CNN C    CCC  ","  GE  H  EG     CCC      C   ","  GGE   EGG                  ","   GGEEEGG                   ","     GGG                     ","                             "},
                    {"                             ","                             ","                             ","                             ","                             ","                             ","     GGG                     ","   GGEEEGG                   ","  GGE   EGG                  ","  GE  H  EG     CCC     CCC  "," GE       EG   CM NC   C   C "," GE H   H EG   CM NC   C  Lw "," GE       EG   CM NC   C  LC ","  GE  H  EG     CCC     CCC  ","  GGE   EGG                  ","   GGEEEGG                   ","     GGG                     ","                             "},
                    {"                             ","                             ","                             ","                             ","                             ","                             ","     GGG                     ","   GGEEEGG               F   ","  GGE   EGG              F   ","  GE  H  EG     CCC     CFC  "," GE       EG   CNN C   C NNC "," GE H   H EG   CN MC   CL  C "," GE       EG   C MMC   CLL C ","  GE  H  EG     CCC     CCC  ","  GGE   EGG                  ","   GGEEEGG                   ","     GGG                     ","                             "},
                    {"                             ","                             ","                             ","                             ","                             ","                             ","     GGG                     ","   GGEEEGG               F   ","  GGE   EGG                  ","  GE  H  EG     CCC     CCC  "," GE       EG   CMMMC   CLLLC "," GE H   H EG   C   C   C  NC "," GE       EG   CNNNC   C NNC ","  GE  H  EG     CCC     CCC  ","  GGE   EGG                  ","   GGEEEGG                   ","     GGG                     ","                             "},
                    {"                             ","                             ","                             ","                             ","                             ","                             ","     GGG                     ","   GGEEEGG               F   ","  GGE   EGG                  ","  GE     EG     CCC     CCC  "," GE       EG   C NNC   CNN C "," GE       EG   CM NC   CN LC "," GE       EG   CMM C   C LLC ","  GE     EG     CCC     CCC  ","  GGE   EGG                  ","   GGEEEGG                   ","     GGG                     ","                             "},
                    {"                             ","                             ","                             ","                             ","                             ","                             ","  PPPPPPPPP                  "," PPPPGGGPPPP             F   "," PPGGEEEGGPP                 "," PPGEE EEGPP   PCCCP    CCC  "," PGEE   EEGP   CN MC   CL NC "," PGE     FGP   CN MC   CL NC "," PGEE   EEGP   CN MC   CL NC "," PPGEE EEGPP   PCCCP    CCC  "," PPGGEEEGGPP                 "," PPPPGGGPPPP                 ","  PPPPPPPPP                  ","                             "},
                    {"                             ","                             ","                             ","                             ","                             ","                             ","  PP     PP                  "," P         P             F   "," P   GDG   P                 ","    GGEGG      PCCCP   PCCCP ","   GGE EGG     CMM C   C LLC ","   GE   EF     cM NNFFFNN Ls ","   GGE EGG     C NNC   CNN C ","    GGEGG      PCCCP   PCCCP "," P   GGG   P                 "," P         P                 ","  PP     PP                  ","                             "},
                    {"                             ","               AAA           ","               AAA           ","               AAA           ","                             ","                             ","  P       P                  "," P         P   eee       F   ","      D                      ","      G        PCCCP   PCCCP ","     GGG       CCCCC   CCCCC ","    GGvGGF     CCCCC   CCCCC ","     GGG       CCCCC   CCCCC ","      G        PCCCP   PCCCP ","                             "," P         P                 ","  P       P                  ","                             "},
                    {"                             ","               A~A           ","               AIA           ","               AAA           ","                             ","                             ","  P       P                  "," P         P FFJJJFFFFFFFF   ","      D      F               ","             F PPPPP   PPPPP ","             F P   P   P   P ","         FFFFF P   P   P   P ","               P   P   P   P ","               PPPPP   PPPPP ","                             "," P         P                 ","  P       P                  ","                             "},
                    {"                             ","               AAA           ","      DDDDDDDDDDAA           ","      D        ADA           ","      D         D            ","      D         D            ","  PP  D  PP     D            "," P    D    P C KDK C  C  C   "," P    D    P                 ","             C P   P   P   P ","                             ","         C C C               ","                             ","               P   P   P   P "," P         P                 "," P         P                 ","  PP     PP                  ","                             "}
                })) // spotless:on
        .addElement('A', ofBlock(GregTechAPI.sBlockCasings1, 5)) // IV Machine Casing
        .addElement('C', ofBlock(GregTechAPI.sBlockCasings10, 3)) // Pressure Containment Casing
        .addElement('D', ofBlock(GregTechAPI.sBlockCasings13, 0)) // Cable Casing
        .addElement('E', ofBlock(GregTechAPI.sBlockCasings13, 1)) // Graphite Moderator Casing
        .addElement('F', ofBlock(GregTechAPI.sBlockCasings13, 2)) // Insulated Fluid Pipe Casing
        .addElement('G', ofBlock(GregTechAPI.sBlockCasings13, 3)) // Beryllium Integrated Reactor Casing
        .addElement('H', ofBlock(GregTechAPI.sBlockCasings13, 4)) // Refined Graphite Block
        .addElement('I', ofBlock(GregTechAPI.sBlockCasings2, 6)) // Processor Machine Casing
        .addElement('J', ofBlock(GregTechAPI.sBlockCasings2, 10)) // Pump Machine Casing
        .addElement('K', ofBlock(GregTechAPI.sBlockCasings2, 11)) // Motor Machine Casing
        .addElement('L', ofBlock(GregTechAPI.sBlockCasings2, 13)) // Steel Pipe Casing
        .addElement('M', ofBlock(GregTechAPI.sBlockCasings2, 14)) // Titanium Pipe Casing
        .addElement('N', ofBlock(GregTechAPI.sBlockCasings2, 15)) // Tungstensteel Pipe Casing
        .addElement('P', ofBlock(GregTechAPI.sBlockFrames, 81)) // Tungsten Frame Box
        .addElement(
            'e',
            buildHatchAdder(MTEHighTempGasCooledReactor.class)
                .atLeast(HTGRHatches.HeliumInputHatch, HatchElement.Maintenance, HatchElement.Energy)
                .casingIndex(((BlockCasings2) GregTechAPI.sBlockCasings2).getTextureIndex(11))
                .hint(1)
                .build())
        .addElement(
            'f',
            HatchElement.InputBus.newAny(((BlockCasings13) GregTechAPI.sBlockCasings13).getTextureIndex(3), 2))
        .addElement(
            'v',
            HatchElement.OutputBus.newAny(((BlockCasings13) GregTechAPI.sBlockCasings13).getTextureIndex(3), 3))
        .addElement(
            'h',
            HTGRHatches.CoolantOutputHatch.newAny(((BlockCasings10) GregTechAPI.sBlockCasings10).getTextureIndex(3), 4))
        .addElement(
            'c',
            HTGRHatches.CoolantInputHatch.newAny(((BlockCasings10) GregTechAPI.sBlockCasings10).getTextureIndex(3), 5))
        .addElement(
            'w',
            HTGRHatches.WaterInputHatch.newAny(((BlockCasings10) GregTechAPI.sBlockCasings10).getTextureIndex(3), 6))
        .addElement(
            's',
            HTGRHatches.SteamOutputHatch.newAny(((BlockCasings10) GregTechAPI.sBlockCasings10).getTextureIndex(3), 7))
        .build();

    private static final int HELIUM_NEEDED = 512000;

    private static final int MIN_HELIUM_NEEDED = HELIUM_NEEDED / 10;

    // conversion factor per operation ππππππππππππππππππππππππππππππππππππππππππππππππππππππππ
    private static final double CONVERSION_FACTOR = 0.00141592653589793238462643383279502884197169399375105820974944592307816406286208998628034825342117067982148086513282306647093844609550582231725359408128481117450284102701938521105559644622948954930381964429d;

    private static final long POWER_USAGE = (long) (TierEU.RECIPE_IV * 0.2d); // Minimum power usage
    private static final double POWER_PENALTY_WHEN_MINIMUM_HELIUM = 39d; // When minimum Helium power usage by the pump
                                                                         // will be multiplied by this number+1

    private static final double BASE_PROCESSING_TIME = 2000d; // Minimum operation time
    private static final double SCALING_PROCESSING_TIME = 18000; // Scaling operation time with amount of balls in
                                                                 // the reactor

    private static final int MAX_CAPACITY = 10000; // Max balls in reactor
    private static final int MIN_CAPACITY = MAX_CAPACITY / 100; // min 1% reactor fill to start

    private static final double COOLANT_SPEEDUP = 0.07d / 20d; // 7% recipe time per second if supplied with 100% of all
                                                               // needed coolant
    private static final double WATER_SPEEDUP = 0.03d / 20d; // 3% recipe time per second if supplied with 100% of all
                                                             // needed water

    private static final double COOLANT_PER_BALL = 0.5d; // coolant needed per tick to cool one ball
    private static final double WATER_PER_BALL = 0.1d; // water needed per tick to cool one ball

    private static final double HELIUM_LOST_PER_CYCLE = 0.0005d; // Helium lost per one operation

    private int heliumSupply;
    private double fuelsupply = 0;
    private final HashMap<Materials, Double> mStoredFuels = new HashMap<>();
    private final HashMap<Materials, Double> mStoredBurnedFuels = new HashMap<>();
    private boolean empty;
    private int emptyticksnodiff = 0;
    private int coolanttaking = 0;
    private int watertaking = 0;
    private double energyMultiplier = 0;
    private double timeMultiplier = 0;
    private double fuelMultiplier = 0;
    private double fuelExponent = 0;
    private double fuelBase = 0;

    private MTEHatchInput heliumInputHatch;
    private MTEHatchInput coolantInputHatch;
    private MTEHatchOutput coolantOutputHatch;
    private MTEHatchInput waterInputHatch;
    private MTEHatchOutput steamOutputHatch;
    private final ArrayList<MTEHatch> mCustomHatches = new ArrayList<>(5);

    public MTEHighTempGasCooledReactor(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    private MTEHighTempGasCooledReactor(String aName) {
        super(aName);
    }

    @Override
    public IStructureDefinition<MTEHighTempGasCooledReactor> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    private boolean addHeliumInputToMachineList(IGregTechTileEntity aTileEntity, int aBaseCasingIndex) {
        if (heliumInputHatch != null) return false;
        if (aTileEntity == null) return false;
        IMetaTileEntity aMetaTileEntity = aTileEntity.getMetaTileEntity();
        if (aMetaTileEntity == null) return false;
        if (aMetaTileEntity instanceof MTEHatchInput hatch) {
            addIfSmartInput(hatch);
            hatch.updateTexture(aBaseCasingIndex);
            hatch.updateCraftingIcon(this.getMachineCraftingIcon(), getBaseMetaTileEntity());
            setHatchRecipeMap(hatch);
            heliumInputHatch = hatch;
            mCustomHatches.add(hatch);
            return true;
        }
        return false;
    }

    private boolean addCoolantInputToMachineList(IGregTechTileEntity aTileEntity, int aBaseCasingIndex) {
        if (coolantInputHatch != null) return false;
        if (aTileEntity == null) return false;
        IMetaTileEntity aMetaTileEntity = aTileEntity.getMetaTileEntity();
        if (aMetaTileEntity == null) return false;
        if (aMetaTileEntity instanceof MTEHatchInput hatch) {
            addIfSmartInput(hatch);
            hatch.updateTexture(aBaseCasingIndex);
            hatch.updateCraftingIcon(this.getMachineCraftingIcon(), getBaseMetaTileEntity());
            setHatchRecipeMap(hatch);
            coolantInputHatch = hatch;
            mCustomHatches.add(hatch);
            return true;
        }
        return false;
    }

    private boolean addCoolantOutputToMachineList(IGregTechTileEntity aTileEntity, int aBaseCasingIndex) {
        if (coolantOutputHatch != null) return false;
        if (aTileEntity == null) return false;
        IMetaTileEntity aMetaTileEntity = aTileEntity.getMetaTileEntity();
        if (aMetaTileEntity == null) return false;
        if (aMetaTileEntity instanceof MTEHatchOutput hatch) {
            addIfSmartInput(aMetaTileEntity);
            hatch.updateTexture(aBaseCasingIndex);
            hatch.updateCraftingIcon(this.getMachineCraftingIcon(), getBaseMetaTileEntity());
            coolantOutputHatch = hatch;
            mCustomHatches.add(hatch);
            return true;
        }
        return false;
    }

    private boolean addWaterInputToMachineList(IGregTechTileEntity aTileEntity, int aBaseCasingIndex) {
        if (waterInputHatch != null) return false;
        if (aTileEntity == null) return false;
        IMetaTileEntity aMetaTileEntity = aTileEntity.getMetaTileEntity();
        if (aMetaTileEntity == null) return false;
        if (aMetaTileEntity instanceof MTEHatchInput hatch) {
            addIfSmartInput(hatch);
            hatch.updateTexture(aBaseCasingIndex);
            hatch.updateCraftingIcon(this.getMachineCraftingIcon(), getBaseMetaTileEntity());
            waterInputHatch = hatch;
            mCustomHatches.add(hatch);
            return true;
        }
        return false;
    }

    private boolean addSteamOutputToMachineList(IGregTechTileEntity aTileEntity, int aBaseCasingIndex) {
        if (steamOutputHatch != null) return false;
        if (aTileEntity == null) return false;
        IMetaTileEntity aMetaTileEntity = aTileEntity.getMetaTileEntity();
        if (aMetaTileEntity == null) return false;
        if (aMetaTileEntity instanceof MTEHatchOutput hatch) {
            addIfSmartInput(aMetaTileEntity);
            hatch.updateTexture(aBaseCasingIndex);
            hatch.updateCraftingIcon(this.getMachineCraftingIcon(), getBaseMetaTileEntity());
            steamOutputHatch = hatch;
            mCustomHatches.add(hatch);
            return true;
        }
        return false;
    }

    @Override
    public void clearHatches() {
        super.clearHatches();
        heliumInputHatch = null;
        coolantInputHatch = null;
        coolantOutputHatch = null;
        waterInputHatch = null;
        steamOutputHatch = null;
        mCustomHatches.clear();
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.breeder_reactor_htgr"))
            .addMarkdown(
                new ResourceLocation("gregtech", "high-temperature-gas-cooled-reactor"),
                ImmutableMap.<String, Object>builder()
                    .put("fuel_percent", formatNumber(CONVERSION_FACTOR * 100))
                    .put("power", formatNumber(POWER_USAGE))
                    .put("power_penalty", formatNumber(POWER_PENALTY_WHEN_MINIMUM_HELIUM + 1))
                    .put("helium_lost", formatNumber(HELIUM_LOST_PER_CYCLE * 100))
                    .put("min_helium", formatNumber(100 * MIN_HELIUM_NEEDED / HELIUM_NEEDED))
                    .put("min_time", formatNumber(BASE_PROCESSING_TIME / 20))
                    .put("max_time", formatNumber((BASE_PROCESSING_TIME + SCALING_PROCESSING_TIME) / 20))
                    .put("coolant_speedup", formatNumber(COOLANT_SPEEDUP * 20 * 100))
                    .put("water_speedup", formatNumber(WATER_SPEEDUP * 20 * 100))
                    .put("total_speedup", formatNumber((COOLANT_SPEEDUP + WATER_SPEEDUP) * 20 * 100))
                    .put("coolant_per_ball", formatNumber(COOLANT_PER_BALL))
                    .put("water_per_ball", formatNumber(WATER_PER_BALL))
                    .build())
            .beginStructureBlock(27, 15, 16, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_2nd_layer"))
            .addCasing("273", Casings.BerylliumIntegratedReactorCasing.getLocalizedName(), false)
            .addCasing("272", Casings.PressureContainmentCasing.getLocalizedName(), false)
            .addCasing("164", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.Tungsten), false)
            .addCasing("162", Casings.GraphiteModeratorCasing.getLocalizedName(), false)
            .addCasing("45", Casings.TungstensteelPipeCasing.getLocalizedName(), false)
            .addCasing("41", Casings.InsulatedFluidPipeCasing.getLocalizedName(), false)
            .addCasing("30", Casings.TitaniumPipeCasing.getLocalizedName(), false)
            .addCasing("24", Casings.CableCasing.getLocalizedName(), false)
            .addCasing("23", Casings.IVMachineCasing.getLocalizedName(), false)
            .addCasing("20", Casings.RefinedGraphiteBlock.getLocalizedName(), false)
            .addCasing("17", Casings.SteelPipeCasing.getLocalizedName(), false)
            .addCasing("3", Casings.PumpMachineCasing.getLocalizedName(), false)
            .addCasing("2", Casings.MotorMachineCasing.getLocalizedName(), false)
            .addCasing("1", Casings.ProcessorMachineCasing.getLocalizedName(), false)
            .addEnergyHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_top_pump_casing"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_top_pump_casing"), 1)
            .addInputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.top_of_reactor_triso"), 2)
            .addInputHatch("3+", StatCollector.translateToLocal("gt.mbtt.structure.htgr_input_hatches"), 1, 5, 6)
            .addOutputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.bottom_of_reactor_burned_triso"), 3)
            .addOutputHatch("2+", StatCollector.translateToLocal("gt.mbtt.structure.htgr_output_hatches"), 4, 7)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        return (d, r, f) -> d.offsetY == 0 && r.isNotRotated() && f.isNotFlipped();
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        this.buildPiece("main", stackSize, hintsOnly, 16, 13, 1);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece("main", stackSize, 16, 13, 1, elementBudget, env, false, true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack itemStack,
        List<StructureError> errors) {
        if (!checkPiece("main", 16, 13, 1, errors)) return;
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasInputBus(errors);
        if (heliumInputHatch == null) {
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.htgr_missing_helium_hatch"));
        }
        checkHasOutputBus(errors);
    }

    @Override
    public void startRecipeProcessing() {
        for (MTEHatch hatch : validMTEList(mCustomHatches)) {
            if (hatch instanceof IRecipeProcessingAwareHatch aware) {
                aware.startRecipeProcessing();
            }
        }
        super.startRecipeProcessing();
    }

    @Override
    public void endRecipeProcessing() {
        super.endRecipeProcessing();
        for (MTEHatch hatch : validMTEList(mCustomHatches)) {
            if (hatch instanceof IRecipeProcessingAwareHatch aware) {
                setResultIfFailure(aware.endRecipeProcessing(this));
            }
        }
    }

    @Override
    public void updateSlots() {
        super.updateSlots();
        for (MTEHatch hatch : validMTEList(mCustomHatches)) {
            if (hatch instanceof MTEHatchInput input) input.updateSlots();
        }
    }

    private FluidStack getInputFromHatch(MTEHatchInput hatch, FluidStack filter) {
        if (hatch == null || !hatch.isValid()) return null;
        if (hatch instanceof MTEHatchInputME meHatch) {
            for (FluidStack tFluid : meHatch.getStoredFluids()) {
                if (tFluid != null && tFluid.isFluidEqual(filter)) {
                    return tFluid;
                }
            }
        } else if (hatch instanceof MTEHatchMultiInput multiHatch) {
            for (final FluidStack tFluid : multiHatch.getStoredFluid()) {
                if (tFluid != null && tFluid.isFluidEqual(filter)) {
                    return tFluid;
                }
            }
        } else {
            if (hatch.getFillableStack() != null) {
                final FluidStack tStack = hatch.getFillableStack();
                if (tStack != null && tStack.isFluidEqual(filter)) {
                    return tStack;
                }
            }
        }
        return null;
    }

    private boolean addOutputToHatch(MTEHatchOutput hatch, FluidStack fluidStack) {
        if (hatch == null || !hatch.isValid()) return false;
        if (!hatch.canStoreFluid(fluidStack)) return false;

        int tAmount = hatch.fill(fluidStack, false);
        if (tAmount >= fluidStack.amount) {
            return hatch.fill(fluidStack, true) >= fluidStack.amount;
        } else if (tAmount > 0) {
            fluidStack.amount = fluidStack.amount - hatch.fill(fluidStack, true);
        }
        return false;
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        this.heliumSupply = aNBT.getInteger("HeliumSupply");
        this.fuelsupply = aNBT.getDouble("fuelsupply");
        this.empty = aNBT.getBoolean("EmptyMode");
        this.coolanttaking = aNBT.getInteger("coolanttaking");
        this.watertaking = aNBT.getInteger("watertaking");
        int fuels = aNBT.getInteger("fuels");
        int burnedfuels = aNBT.getInteger("burnedfuels");
        for (int i = 0; i < fuels; i++) {
            String name = aNBT.getString("fuels" + i);
            double amount = aNBT.getDouble("fuelsamount" + i);
            Materials m = Materials.get(name);
            if (m != null) {
                this.mStoredFuels.put(m, amount);
            }
        }
        for (int i = 0; i < burnedfuels; i++) {
            String name = aNBT.getString("burnedfuels" + i);
            double amount = aNBT.getDouble("burnedfuelsamount" + i);
            Materials m = Materials.get(name);
            if (m != null) {
                this.mStoredBurnedFuels.put(m, amount);
            }
        }
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setInteger("HeliumSupply", this.heliumSupply);
        aNBT.setDouble("fuelsupply", this.fuelsupply);
        aNBT.setBoolean("EmptyMode", this.empty);
        aNBT.setInteger("coolanttaking", this.coolanttaking);
        aNBT.setInteger("watertaking", this.watertaking);
        aNBT.setInteger("fuels", this.mStoredFuels.size());
        aNBT.setInteger("burnedfuels", this.mStoredBurnedFuels.size());
        int i = 0;
        for (Map.Entry<Materials, Double> entry : this.mStoredFuels.entrySet()) {
            aNBT.setString("fuels" + i, entry.getKey().mName);
            aNBT.setDouble("fuelsamount" + i, entry.getValue());
            i++;
        }
        i = 0;
        for (Map.Entry<Materials, Double> entry : this.mStoredBurnedFuels.entrySet()) {
            aNBT.setString("burnedfuels" + i, entry.getKey().mName);
            aNBT.setDouble("burnedfuelsamount" + i, entry.getValue());
            i++;
        }
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);
        if (aBaseMetaTileEntity.isServerSide() && !this.empty) {
            boolean updateneeded = false;
            if (this.heliumSupply < MTEHighTempGasCooledReactor.HELIUM_NEEDED) {
                this.startRecipeProcessing();
                FluidStack fluidStack = this.getInputFromHatch(heliumInputHatch, Materials.Helium.getGas(1));
                if (fluidStack != null) {
                    int toGet = Math
                        .min(MTEHighTempGasCooledReactor.HELIUM_NEEDED - this.heliumSupply, fluidStack.amount);
                    fluidStack.amount -= toGet;
                    this.heliumSupply += toGet;
                    updateneeded = true;
                }
                this.endRecipeProcessing();
            }
            if (MAX_CAPACITY - this.fuelsupply >= 1) {
                this.startRecipeProcessing();
                for (ItemStack itemStack : this.getStoredInputs()) {
                    if (itemStack == null || itemStack.getItem() != HTGRItem.TRISO) continue;
                    Materials m = HTGRItem.getItemMaterial(itemStack);
                    int toget = (int) Math.min(MAX_CAPACITY - this.fuelsupply, itemStack.stackSize);
                    this.fuelsupply += toget;
                    itemStack.stackSize -= toget;
                    mStoredFuels.merge(m, (double) toget, Double::sum);
                    updateneeded = true;
                }
                this.endRecipeProcessing();
            }
            if (updateneeded) this.updateSlots();
        }
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return HTGRLoader.HTGRRecipes;
    }

    @Override
    protected boolean filtersFluid() {
        return false;
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        if (this.empty) {
            if (this.heliumSupply > 0 || this.fuelsupply > 0) {
                this.mEfficiency = 10000;
                this.mMaxProgresstime = 100;
                return CheckRecipeResultRegistry.SUCCESSFUL;
            }
            return CheckRecipeResultRegistry.NO_RECIPE;
        }

        if (this.heliumSupply < MIN_HELIUM_NEEDED) return SimpleCheckRecipeResult.ofFailure("no_helium");
        if (this.fuelsupply < MIN_CAPACITY) return CheckRecipeResultRegistry.NO_FUEL_FOUND;

        // 1 - Math.pow(1 - x, 3)

        double eff = (0.1d + (1d - GTUtility.powInt(1 - (this.fuelsupply / MAX_CAPACITY), 3)) * 0.9d);

        if (eff <= 0) return CheckRecipeResultRegistry.NO_RECIPE;

        double totalFuel = this.fuelsupply;
        double toReduce = totalFuel * CONVERSION_FACTOR * eff;

        double sum = 0;
        fuelBase = 0;
        fuelMultiplier = 1d;
        fuelExponent = 1d;

        for (Map.Entry<Materials, Double> entry : mStoredFuels.entrySet()) {
            Materials m = entry.getKey();
            double amount = entry.getValue();
            if (amount > 0) {
                sum += amount;
                Triple<Double, Double, Double> prop = HTGRItem.getFuelProperties(m);
                fuelBase += prop.getLeft() * amount;
                fuelMultiplier += ((prop.getMiddle() - 1d) / MAX_CAPACITY) * amount;
                fuelExponent += ((prop.getRight() - 1d) / MAX_CAPACITY) * amount;

                double toUse = (amount / totalFuel) * toReduce;
                mStoredBurnedFuels.merge(m, toUse, Double::sum);
                entry.setValue(amount - toUse);
            }
        }

        if (sum > 0) {
            fuelBase /= sum;
        }
        this.fuelsupply = Math.max(0d, this.fuelsupply - toReduce);

        // Simulate all fuel types together to avoid counting the same output slot twice
        ItemEjectionHelper outputs = new ItemEjectionHelper(getOutputBusses(), protectsExcessItem(), true);
        List<ItemStack> toOutput = new ArrayList<>();
        for (Map.Entry<Materials, Double> entry : mStoredBurnedFuels.entrySet()) {
            int available = entry.getValue()
                .intValue();
            if (available <= 0) continue;

            ItemStack stack = HTGRItem.createBurnedTRISOFuel(entry.getKey());
            int accepted = outputs.ejectItems(Collections.singletonList(stack), available);
            if (accepted == 0) continue;

            entry.setValue(entry.getValue() - accepted);
            stack.stackSize = accepted;
            toOutput.add(stack);
        }
        this.mOutputItems = toOutput.toArray(new ItemStack[0]);

        /*
         * each fuel ball has 3 values:
         * fuelbase responsible for base generation, averaged from all balls in the reactor
         * fuelmultiplier and fuelexponent are defined as "full reactor" values (at MAX_CAPACITY Balls)
         * per-ball contribution is (value - 1) / MAX_CAPACITY because multiplier/exponent start from 1
         * example: uranium (1,1,1) plutonium (2,1.2,1.1) tungsten (0.5,0.9,0.5)
         * exponent affects the strength of multiplier at the cost of reactor recipe time (overclocking basically, but
         * depending on multiplier can be a hindrance or a boost)
         * exponent cannot be < 0 otherwise math happens
         */

        this.energyMultiplier = fuelBase * Math.pow(fuelMultiplier, fuelExponent);
        this.timeMultiplier = 1 / Math.pow(fuelExponent, 2);

        this.coolanttaking = (int) (energyMultiplier
            * ((COOLANT_PER_BALL * this.fuelsupply * this.heliumSupply / HELIUM_NEEDED)
                * (1 - (this.getIdealStatus() - this.getRepairStatus()) / 5d)));

        this.watertaking = (int) (energyMultiplier
            * ((WATER_PER_BALL * this.fuelsupply * this.heliumSupply / HELIUM_NEEDED)
                * (1 - (this.getIdealStatus() - this.getRepairStatus()) / 5d)));

        this.mEfficiency = (int) (eff * 10000D);
        this.mEfficiencyIncrease = 0;
        this.lEUt = (long) -(POWER_USAGE + POWER_USAGE
            * (1d - (double) (this.heliumSupply - MIN_HELIUM_NEEDED) / (HELIUM_NEEDED - MIN_HELIUM_NEEDED))
            * POWER_PENALTY_WHEN_MINIMUM_HELIUM);

        this.heliumSupply = (int) ((double) this.heliumSupply * (1d - HELIUM_LOST_PER_CYCLE));

        this.updateSlots();

        this.mMaxProgresstime = (int) (timeMultiplier * (BASE_PROCESSING_TIME + (SCALING_PROCESSING_TIME * eff)));
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    @Override
    public boolean addItemOutputs(@NotNull ItemStack[] outputItems) {
        // Output space can change between the recipe check and the end of the burn
        boolean complete = true;
        for (ItemStack stack : outputItems) {
            if (GTUtility.isStackInvalid(stack)) continue;
            ItemStack remaining = stack.copy();
            addOutputPartial(remaining);
            if (remaining.stackSize == 0) continue;

            complete = false;
            returnBurnedFuel(remaining);
        }
        return complete;
    }

    @Override
    public void stopMachine(@NotNull ShutDownReason reason) {
        // The pending output was already deducted from the fuel buffer at the start of the burn
        if (mOutputItems != null) {
            for (ItemStack stack : mOutputItems) {
                returnBurnedFuel(stack);
            }
        }
        super.stopMachine(reason);
    }

    private void returnBurnedFuel(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0 || stack.getItem() != HTGRItem.BURNED_TRISO) return;
        Materials material = HTGRItem.getItemMaterial(stack);
        if (material != null) mStoredBurnedFuels.merge(material, (double) stack.stackSize, Double::sum);
    }

    @Override
    protected long getActualEnergyUsage() {
        return -lEUt;
    }

    @Override
    public boolean onRunningTick(ItemStack aStack) {
        if (!super.onRunningTick(aStack)) return false;

        if (this.empty) {
            if (this.emptyticksnodiff > 20 && this.emptyticksnodiff % 20 != 0) {
                this.emptyticksnodiff++;
                return true;
            }
            if (this.fuelsupply >= 1d) {
                for (Map.Entry<Materials, Double> entry : mStoredFuels.entrySet()) {
                    if (entry.getValue() >= 1d) {
                        ItemStack fuelStack = HTGRItem.createTRISOFuel(entry.getKey());
                        int toOutput = (int) Math.floor(entry.getValue());
                        int didOutput = 0;
                        int outputNow = fuelStack.stackSize = Math.min(toOutput, 64);
                        while (this.addOutputAtomic(fuelStack)) {
                            toOutput -= outputNow;
                            didOutput += outputNow;
                            if (toOutput <= 0) break;
                            outputNow = fuelStack.stackSize = Math.min(toOutput, 64);
                        }
                        entry.setValue(entry.getValue() - didOutput);
                        this.fuelsupply -= didOutput;
                    }
                }
            }
            return true;
        }

        {
            int takecoolant = this.coolanttaking;
            int drainedamount = 0;

            FluidStack tLiquid = getInputFromHatch(coolantInputHatch, GTModHandler.getIC2Coolant(1));
            if (tLiquid != null) {
                int toDrain = Math.min(takecoolant, tLiquid.amount);
                FluidStack drained = coolantInputHatch.drain(toDrain, true);
                drainedamount += drained.amount;
            }

            if (drainedamount > 0) {
                addOutputToHatch(coolantOutputHatch, FluidRegistry.getFluidStack("ic2hotcoolant", drainedamount));

                double eff = drainedamount / ((double) this.coolanttaking);
                double addedTime = (int) (this.mMaxProgresstime * COOLANT_SPEEDUP
                    * eff
                    * this.heliumSupply
                    / HELIUM_NEEDED);
                addedTime *= (1 - (this.getIdealStatus() - this.getRepairStatus()) / 5d);
                if (addedTime > 0) this.mProgresstime += (int) addedTime;
            }
        }
        {
            int takeWater = this.watertaking;
            int drainedAmount = 0;

            FluidStack tLiquid = getInputFromHatch(waterInputHatch, GTModHandler.getDistilledWater(1));
            if (tLiquid != null) {
                int toDrain = Math.min(takeWater, tLiquid.amount);
                FluidStack drained = waterInputHatch.drain(ForgeDirection.UNKNOWN, tLiquid, toDrain, true);
                drainedAmount += drained.amount;
            }

            if (drainedAmount > 0) {
                addOutputToHatch(steamOutputHatch, Materials.Steam.getGas(drainedAmount * 160L));

                double eff = drainedAmount / ((double) this.watertaking);
                double addedTime = (int) (this.mMaxProgresstime * WATER_SPEEDUP
                    * eff
                    * this.heliumSupply
                    / HELIUM_NEEDED);
                addedTime *= (1 - (this.getIdealStatus() - this.getRepairStatus()) / 5d);
                if (addedTime > 0) this.mProgresstime += (int) addedTime;
            }
        }

        this.updateSlots();

        return true;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity iGregTechTileEntity) {
        return new MTEHighTempGasCooledReactor(this.mName);
    }

    /** The reactor's fuel and coolant lines, shown by the scanner and the controller GUI. */
    public List<IChatComponent> getReactorInfo() {
        final List<IChatComponent> info = new ArrayList<>();
        info.add(new ChatComponentTranslation("kubatech.infodata.htgr.stored_fuel"));
        for (Map.Entry<Materials, Double> entry : mStoredFuels.entrySet()) {
            Triple<Double, Double, Double> prop = HTGRItem.getFuelProperties(entry.getKey());
            info.add(
                new ChatComponentTranslation(
                    "kubatech.infodata.htgr.stored_fuel_entry",
                    new ChatComponentTranslation(
                        entry.getKey()
                            .getLocalizedNameKey()).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.AQUA)),
                    new ChatComponentNumber(entry.getValue())
                        .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GOLD)),
                    new ChatComponentNumber(prop.getLeft())
                        .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GOLD)),
                    new ChatComponentNumber(prop.getMiddle())
                        .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GOLD)),
                    new ChatComponentNumber(prop.getRight())
                        .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GOLD))));
        }
        info.add(
            new ChatComponentTranslation(
                "kubatech.infodata.htgr.fuel_supply",
                new ChatComponentNumber(this.fuelsupply)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.WHITE)),
                new ChatComponentNumber(MAX_CAPACITY)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.WHITE))));
        info.add(
            new ChatComponentTranslation(
                "kubatech.infodata.htgr.fuel_properties",
                new ChatComponentNumber(this.fuelBase).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.WHITE)),
                new ChatComponentNumber(this.fuelMultiplier)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.WHITE)),
                new ChatComponentNumber(this.fuelExponent)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.WHITE))));
        info.add(new ChatComponentTranslation("kubatech.infodata.htgr.burned_fuel"));
        for (Map.Entry<Materials, Double> entry : mStoredBurnedFuels.entrySet()) {
            info.add(
                new ChatComponentTranslation(
                    "kubatech.infodata.htgr.burned_fuel_entry",
                    new ChatComponentTranslation(
                        entry.getKey()
                            .getLocalizedNameKey()).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.AQUA)),
                    new ChatComponentNumber(entry.getValue() * 100d)
                        .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GOLD))));
        }
        info.add(
            new ChatComponentTranslation(
                "kubatech.infodata.htgr.helium_supply",
                new ChatComponentFluid(this.heliumSupply)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GOLD))));
        info.add(
            new ChatComponentTranslation(
                "kubatech.infodata.htgr.coolant_per_tick",
                new ChatComponentFluid(this.coolanttaking)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GOLD))));
        info.add(
            new ChatComponentTranslation(
                "kubatech.infodata.htgr.water_per_tick",
                new ChatComponentFluid(this.watertaking)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GOLD))));
        return info;
    }

    /** {@link #getReactorInfo()} as one string for the GUI sync, read back with {@link SyncedChatText#format}. */
    public String getReactorInfoText() {
        final IChatComponent text = new ChatComponentText("");
        final List<IChatComponent> info = getReactorInfo();
        for (int i = 0; i < info.size(); i++) {
            if (i > 0) text.appendText("\n");
            text.appendSibling(info.get(i));
        }
        return SyncedChatText.encode(text);
    }

    @Override
    public void getInfoData(List<IChatComponent> ll) {
        super.getInfoData(ll);
        ll.add(
            empty ? new ChatComponentTranslation("kubatech.infodata.mia.running_mode.output")
                : new ChatComponentTranslation("kubatech.infodata.mia.running_mode.operating.normal"));
        ll.addAll(getReactorInfo());
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTEHighTempGasCooledReactorGui(this);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side,
        ForgeDirection forgeDirection, int aColorIndex, boolean aActive, boolean aRedstone) {
        if (side == forgeDirection) {
            if (aActive) return new ITexture[] {
                Textures.BlockIcons.getCasingTextureForId(MTEHighTempGasCooledReactor.BASECASINGINDEX),
                TextureFactory.builder()
                    .addIcon(Textures.BlockIcons.OVERLAY_FRONT_HEAT_EXCHANGER_ACTIVE)
                    .extFacing()
                    .build(),
                TextureFactory.builder()
                    .addIcon(Textures.BlockIcons.OVERLAY_FRONT_HEAT_EXCHANGER_ACTIVE_GLOW)
                    .extFacing()
                    .glow()
                    .build() };
            return new ITexture[] {
                Textures.BlockIcons.getCasingTextureForId(MTEHighTempGasCooledReactor.BASECASINGINDEX),
                TextureFactory.builder()
                    .addIcon(Textures.BlockIcons.OVERLAY_FRONT_HEAT_EXCHANGER)
                    .extFacing()
                    .build(),
                TextureFactory.builder()
                    .addIcon(Textures.BlockIcons.OVERLAY_FRONT_HEAT_EXCHANGER_GLOW)
                    .extFacing()
                    .glow()
                    .build() };
        }
        return new ITexture[] {
            Textures.BlockIcons.getCasingTextureForId(MTEHighTempGasCooledReactor.BASECASINGINDEX) };
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        if (this.mMaxProgresstime > 0) {
            GTUtility.sendChatTrans(aPlayer, "kubatech.chat.forbidden_while_running");
            return;
        }
        this.empty = !this.empty;
        GTUtility.sendChatTrans(aPlayer, this.empty ? "GT5U.chat.htgr.emptying" : "GT5U.chat.htgr.normal");
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    private enum HTGRHatches implements IHatchElement<MTEHighTempGasCooledReactor> {

        CoolantInputHatch("kubatech.MBTT.CoolantInputHatch", MTEHighTempGasCooledReactor::addCoolantInputToMachineList,
            MTEHatchInput.class) {

            @Override
            public long count(MTEHighTempGasCooledReactor t) {
                if (t.coolantInputHatch == null) return 0;
                return 1;
            }
        },
        HeliumInputHatch("kubatech.MBTT.HeliumInputHatch", MTEHighTempGasCooledReactor::addHeliumInputToMachineList,
            MTEHatchInput.class) {

            @Override
            public long count(MTEHighTempGasCooledReactor t) {
                if (t.heliumInputHatch == null) return 0;
                return 1;
            }
        },
        WaterInputHatch("kubatech.MBTT.WaterInputHatch", MTEHighTempGasCooledReactor::addWaterInputToMachineList,
            MTEHatchInput.class) {

            @Override
            public long count(MTEHighTempGasCooledReactor t) {
                if (t.waterInputHatch == null) return 0;
                return 1;
            }
        },
        CoolantOutputHatch("kubatech.MBTT.CoolantOutputHatch",
            MTEHighTempGasCooledReactor::addCoolantOutputToMachineList, MTEHatchOutput.class) {

            @Override
            public long count(MTEHighTempGasCooledReactor t) {
                if (t.coolantOutputHatch == null) return 0;
                return 1;
            }
        },
        SteamOutputHatch("kubatech.MBTT.SteamOutputHatch", MTEHighTempGasCooledReactor::addSteamOutputToMachineList,
            MTEHatchOutput.class) {

            @Override
            public long count(MTEHighTempGasCooledReactor t) {
                if (t.steamOutputHatch == null) return 0;
                return 1;
            }
        },;

        private final String displayName;
        private final List<Class<? extends IMetaTileEntity>> mteClasses;
        private final IGTHatchAdder<MTEHighTempGasCooledReactor> adder;

        @SafeVarargs
        HTGRHatches(String displayName, IGTHatchAdder<MTEHighTempGasCooledReactor> adder,
            Class<? extends IMetaTileEntity>... mteClasses) {
            this.displayName = displayName;
            this.mteClasses = Collections.unmodifiableList(Arrays.asList(mteClasses));
            this.adder = adder;
        }

        @Override
        public List<? extends Class<? extends IMetaTileEntity>> mteClasses() {
            return mteClasses;
        }

        @Override
        public IGTHatchAdder<? super MTEHighTempGasCooledReactor> adder() {
            return adder;
        }

        @Override
        public String getDisplayName() {
            return StatCollector.translateToLocal(displayName);
        }

        @Override
        public String getDescriptionLangKey() {
            return displayName;
        }
    }
}
