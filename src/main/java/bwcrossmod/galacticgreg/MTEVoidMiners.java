/*
 * Copyright (c) 2018-2020 bartimaeusnek Permission is hereby granted, free of charge, to any person obtaining a copy of
 * this software and associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following
 * conditions: The above copyright notice and this permission notice shall be included in all copies or substantial
 * portions of the Software. THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
 * INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.
 * IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN
 * ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER
 * DEALINGS IN THE SOFTWARE.
 */

package bwcrossmod.galacticgreg;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.GTValues.VN;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofBlockCasing;
import static gregtech.api.util.GTStructureUtility.ofBlockCasingAdvanced;
import static gregtech.api.util.GTStructureUtility.ofFrame;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.ruling_0.materiallib.api.MaterialLibAPI;

import gregtech.api.casing.Casings;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.materials.BlockShapes;
import gregtech.api.enums.materials.Materials;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.material.MaterialUtils;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gtPlusPlus.core.block.ModBlocks;

public class MTEVoidMiners {

    @IMetaTileEntity.SkipGenerateDescription
    public static class VMLUV extends MTEVoidMinerBase<VMLUV> {

        private static final String STRUCTURE_PIECE_MAIN = "main";

        private static final IStructureDefinition<VMLUV> STRUCTURE_DEFINITION = StructureDefinition.<VMLUV>builder()
            // spotless:off
            .addShape(
                STRUCTURE_PIECE_MAIN,
                transpose(
                    new String[][] {
                        { "       ", "       ", "       ", "   B   ", "       ", "       ", "       " },
                        { "       ", "       ", "       ", "   B   ", "       ", "       ", "       " },
                        { "       ", "       ", "       ", "   B   ", "       ", "       ", "       " },
                        { "       ", "       ", "   B   ", "  BCB  ", "   B   ", "       ", "       " },
                        { "       ", "       ", "   B   ", "  BCB  ", "   B   ", "       ", "       " },
                        { "       ", "       ", "   B   ", "  BCB  ", "   B   ", "       ", "       " },
                        { "       ", " B   B ", "  DAD  ", "  ACA  ", "  DAD  ", " B   B ", "       " },
                        { "  D D  ", " BA~AB ", " A   A ", " B C B ", " A   A ", " BABAB ", "       " },
                        { "  E E  ", " BBBBB ", "EB   BE", " B C B ", "EB   BE", " BBBBB ", "  E E  " } }))
            // spotless:on
            .addElement('A', Casings.MiningOsmiridiumCasing.asElement())
            .addElement('B', ofFrame(Materials.Osmiridium))
            .addElement('C', ofBlockCasingAdvanced(Materials.Osmiridium))
            .addElement('D', ofBlockCasing(Materials.Osmiridium))
            .addElement(
                'E',
                buildHatchAdder(VMLUV.class).atLeast(InputHatch, OutputBus, InputBus, Maintenance, Energy)
                    .hint(1)
                    .casingIndex(Casings.MiningOsmiridiumCasing.getTextureId())
                    .buildAndChain(Casings.MiningOsmiridiumCasing.asElement()))
            .build();

        @Override
        public IStructureDefinition<VMLUV> getStructureDefinition() {
            return STRUCTURE_DEFINITION;
        }

        @Override
        protected MultiblockTooltipBuilder createTooltip() {
            // spotless:off
            final MultiblockTooltipBuilder tt = super.createTooltip();
            tt.beginStructureBlock(7, 9, 7, false)
                .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_2nd_layer"))
                .addCasing("42", OrePrefixes.frameGt.getLocalizedNameForItem(MaterialUtils.internalName(Materials.Osmiridium)), false)
                .addCasing("12-17", Casings.MiningOsmiridiumCasing.getLocalizedName(), false)
                .addCasing("6", MaterialLibAPI.getStack(Materials.Osmiridium, BlockShapes.blockCasing, 1).getDisplayName(), false)
                .addCasing("6", MaterialLibAPI.getStack(Materials.Osmiridium, BlockShapes.blockCasingAdvanced, 1).getDisplayName(), false)
                .addEnergyHatch("1+",StatCollector.translateToLocalFormatted("gt.mbtt.structure.any_leg_casing_min_tier", VN[this.getMinTier()]), 1)
                .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_leg_casing"), 1)
                .addInputBus("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_leg_casing"), 1)
                .addInputHatch("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_leg_casing"), 1)
                .addOutputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_leg_casing"), 1)
                .addStructureInfo("")
                .addStructureFooter(StatCollector.translateToLocal("GT5U.MBTT.Structure.Rain"))
                .toolTipFinisher();
            // spotless:on
            return tt;
        }

        @Override
        public void construct(ItemStack stackSize, boolean hintsOnly) {
            buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 3, 7, 1);
        }

        @Override
        public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
            if (mMachine) return -1;
            return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 3, 7, 1, elementBudget, env, false, true);
        }

        @Override
        public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack,
            List<StructureError> errors) {
            if (!checkPiece(STRUCTURE_PIECE_MAIN, 3, 7, 1, errors)) return;
            checkHatches(errors);
            if (GTUtility.getTier(getMaxInputVoltage()) < getMinTier()) {
                errors.add(StructureErrors.energyHatchTierTooLow(getMinTier()));
            }
        }

        public VMLUV(String aName, int tier) {
            super(aName, tier);
            casingTextureIndex = Casings.MiningOsmiridiumCasing.getTextureId();
        }

        public VMLUV(int aID, String aName, String aNameRegional) {
            super(aID, aName, aNameRegional, 1);
        }

        @Override
        protected int getControllerTextureIndex() {
            return Casings.MiningOsmiridiumCasing.getTextureId();
        }

        @Override
        public IMetaTileEntity newMetaEntity(IGregTechTileEntity iGregTechTileEntity) {
            return new VMLUV(this.mName, this.TIER_MULTIPLIER);
        }

        protected static Block getCasingBlock() {
            return ModBlocks.blockCustomPipeGearCasings;
        }

        protected static int getCasingMeta() {
            return 5;
        }
    }

    @IMetaTileEntity.SkipGenerateDescription
    public static class VMZPM extends MTEVoidMinerBase<VMZPM> {

        private static final String STRUCTURE_PIECE_MAIN = "main";

        private static final IStructureDefinition<VMZPM> STRUCTURE_DEFINITION = StructureDefinition.<VMZPM>builder()
            // spotless:off
            .addShape(
                STRUCTURE_PIECE_MAIN,
                transpose(
                    new String[][]{
                        {"         ","         ","         ","    C    ","         ","         ","         ","         "},
                        {"         ","         ","         ","    C    ","         ","         ","         ","         "},
                        {"         ","         ","         ","    C    ","         ","         ","         ","         "},
                        {"         ","         ","         ","    C    ","         ","         ","         ","         "},
                        {"         ","         ","    C    ","   CEC   ","    C    ","         ","         ","         "},
                        {"         ","         ","    C    ","   CEC   ","    C    ","         ","         ","         "},
                        {"         ","         ","    C    ","   CEC   ","    C    ","         ","         ","         "},
                        {"         ","  C   C  ","    C    ","   CEC   ","    C    ","  C   C  ","         ","         "},
                        {"         ","  C   C  ","   DCD   ","   CEC   ","   DCD   ","  C   C  ","         ","         "},
                        {"         ","  CCCCC  ","  CDADC  ","  CAEAC  ","  CDADC  ","  CCCCC  ","         ","         "},
                        {"   D D   ","  CA~AC  ","  A   A  ","  B E B  ","  A   A  ","  CABAC  ","         ","         "},
                        {"   F F   ","  CABAC  ","FBA   ABF","  B E B  ","FBA   ABF","  CABAC  ","   B B   ","   F F   "},
                        {"   F F   ","  CCCCC  ","F C   C F","  C E C  ","F C   C F","  CCCCC  ","         ","   F F   "}}))
            // spotless:on
            .addElement('A', Casings.BlackPlutoniumItemPipeCasing.asElement())
            .addElement('B', Casings.MiningBlackPlutoniumCasing.asElement())
            .addElement('C', ofFrame(Materials.NaquadahAlloy))
            .addElement('D', ofBlockCasing(Materials.NaquadahAlloy))
            .addElement('E', ofBlockCasingAdvanced(Materials.NaquadahAlloy))
            .addElement(
                'F',
                buildHatchAdder(VMZPM.class).atLeast(InputHatch, OutputBus, InputBus, Maintenance, Energy)
                    .hint(1)
                    .casingIndex(Casings.MiningBlackPlutoniumCasing.getTextureId())
                    .buildAndChain(Casings.MiningBlackPlutoniumCasing.asElement()))
            .build();

        @Override
        public IStructureDefinition<VMZPM> getStructureDefinition() {
            return STRUCTURE_DEFINITION;
        }

        @Override
        protected MultiblockTooltipBuilder createTooltip() {
            // spotless:off
            final MultiblockTooltipBuilder tt = super.createTooltip();
            tt.beginStructureBlock(9, 13, 8, false)
                .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_3rd_layer"))
                .addCasing("72", OrePrefixes.frameGt.getLocalizedNameForItem(MaterialUtils.internalName(Materials.NaquadahAlloy)), false)
                .addCasing("13-26", Casings.MiningBlackPlutoniumCasing.getLocalizedName(), false)
                .addCasing("20", Casings.BlackPlutoniumItemPipeCasing.getLocalizedName(), false)
                .addCasing("10", MaterialLibAPI.getStack(Materials.NaquadahAlloy, BlockShapes.blockCasing, 1).getDisplayName(), false)
                .addCasing("9", MaterialLibAPI.getStack(Materials.NaquadahAlloy, BlockShapes.blockCasingAdvanced, 1).getDisplayName(), false)
                .addEnergyHatch("1+", StatCollector.translateToLocalFormatted("gt.mbtt.structure.any_leg_casing_min_tier", VN[this.getMinTier()]), 1)
                .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_leg_casing"), 1)
                .addInputBus("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_leg_casing"), 1)
                .addInputHatch("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_leg_casing"), 1)
                .addOutputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_leg_casing"), 1)
                .addStructureInfo("")
                .addStructureFooter(StatCollector.translateToLocal("GT5U.MBTT.Structure.Rain"))
                .toolTipFinisher();
            // spotless:on
            return tt;
        }

        @Override
        public void construct(ItemStack stackSize, boolean hintsOnly) {
            buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 4, 10, 1);
        }

        @Override
        public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
            if (mMachine) return -1;
            return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 4, 10, 1, elementBudget, env, false, true);
        }

        @Override
        public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack,
            List<StructureError> errors) {
            if (!checkPiece(STRUCTURE_PIECE_MAIN, 4, 10, 1, errors)) return;
            checkHatches(errors);
            if (GTUtility.getTier(getMaxInputVoltage()) < getMinTier()) {
                errors.add(StructureErrors.energyHatchTierTooLow(getMinTier()));
            }
        }

        public VMZPM(String aName, int tier) {
            super(aName, tier);
            casingTextureIndex = Casings.MiningBlackPlutoniumCasing.getTextureId();
        }

        public VMZPM(int aID, String aName, String aNameRegional) {
            super(aID, aName, aNameRegional, 2);

        }

        @Override
        protected int getControllerTextureIndex() {
            return Casings.MiningBlackPlutoniumCasing.getTextureId();
        }

        @Override
        public IMetaTileEntity newMetaEntity(IGregTechTileEntity iGregTechTileEntity) {
            return new VMZPM(this.mName, this.TIER_MULTIPLIER);
        }
    }

    @IMetaTileEntity.SkipGenerateDescription
    public static class VMUV extends MTEVoidMinerBase<VMUV> {

        private static final String STRUCTURE_PIECE_MAIN = "main";

        private static final IStructureDefinition<VMUV> STRUCTURE_DEFINITION = StructureDefinition.<VMUV>builder()
            // spotless:off
            .addShape(
                STRUCTURE_PIECE_MAIN,
                transpose(
                    new String[][]{
                        {"         ","         ","         ","         ","    C    ","         ","         ","         ","         "},
                        {"         ","         ","         ","         ","    C    ","         ","         ","         ","         "},
                        {"         ","         ","         ","         ","    C    ","         ","         ","         ","         "},
                        {"         ","         ","         ","         ","    C    ","         ","         ","         ","         "},
                        {"         ","         ","         ","    C    ","   CDC   ","    C    ","         ","         ","         "},
                        {"         ","         ","         ","    C    ","   CDC   ","    C    ","         ","         ","         "},
                        {"         ","         ","         ","    C    ","   CDC   ","    C    ","         ","         ","         "},
                        {"         ","         ","         ","   DCD   ","   CDC   ","   DCD   ","         ","         ","         "},
                        {"         ","         ","         ","   DCD   ","   CDC   ","   DCD   ","         ","         ","         "},
                        {"         ","         ","         ","   DCD   ","   CDC   ","   DCD   ","         ","         ","         "},
                        {"         ","         ","         ","   DCD   ","   CDC   ","   DCD   ","         ","         ","         "},
                        {"         ","         ","  C   C  ","   DDD   ","   DDD   ","   DDD   ","  C   C  ","         ","         "},
                        {"         ","         ","  CEEEC  ","  EAAAE  ","  EADAE  ","  EAAAE  ","  CEEEC  ","         ","         "},
                        {"   E E   ","   B B   ","  CB~BC  ","EBB   BBE","  B D B  ","EBB   BBE","  CBBBC  ","   B B   ","   E E   "},
                        {"   F F   ","         ","  CBBBC  ","F B   B F","  B D B  ","F B   B F","  CBBBC  ","         ","   F F   "},
                        {"   F F   ","  C   C  "," CCCCCCC ","F C   C F","  C D C  ","F C   C F"," CCCCCCC ","  C   C  ","   F F   "}}))
            // spotless:on
            .addElement('A', Casings.BlackPlutoniumItemPipeCasing.asElement())
            .addElement('B', Casings.MiningNeutroniumCasing.asElement())
            .addElement('C', ofFrame(Materials.Adamantium))
            .addElement('D', ofBlockCasingAdvanced(Materials.Iridium))
            .addElement('E', ofBlockCasing(Materials.Iridium))
            .addElement(
                'F',
                buildHatchAdder(VMUV.class).atLeast(InputHatch, OutputBus, InputBus, Maintenance, Energy)
                    .hint(1)
                    .casingIndex(Casings.MiningNeutroniumCasing.getTextureId())
                    .buildAndChain(Casings.MiningNeutroniumCasing.asElement()))
            .build();

        @Override
        public IStructureDefinition<VMUV> getStructureDefinition() {
            return STRUCTURE_DEFINITION;
        }

        @Override
        protected MultiblockTooltipBuilder createTooltip() {
            // spotless:off
            final MultiblockTooltipBuilder tt = super.createTooltip();
            tt.beginStructureBlock(9, 16, 9, false)
                .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_3rd_layer"))
                .addCasing("72", OrePrefixes.frameGt.getLocalizedNameForItem(MaterialUtils.internalName(Materials.Adamantium)), false)
                .addCasing("31-44", Casings.MiningNeutroniumCasing.getLocalizedName(), false)
                .addCasing("36", MaterialLibAPI.getStack(Materials.Iridium, BlockShapes.blockCasingAdvanced, 1).getDisplayName(), false)
                .addCasing("20", MaterialLibAPI.getStack(Materials.Iridium, BlockShapes.blockCasing, 1).getDisplayName(), false)
                .addCasing("8", Casings.BlackPlutoniumItemPipeCasing.getLocalizedName(), false)
                .addEnergyHatch("1+", StatCollector.translateToLocalFormatted("gt.mbtt.structure.any_leg_casing_min_tier", VN[this.getMinTier()]), 1)
                .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_leg_casing"), 1)
                .addInputBus("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_leg_casing"), 1)
                .addInputHatch("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_leg_casing"), 1)
                .addOutputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_leg_casing"), 1)
                .addStructureInfo("")
                .addStructureFooter(StatCollector.translateToLocal("GT5U.MBTT.Structure.Rain"))
                .toolTipFinisher();
            // spotless:on
            return tt;
        }

        @Override
        public void construct(ItemStack stackSize, boolean hintsOnly) {
            buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 4, 13, 2);
        }

        @Override
        public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
            if (mMachine) return -1;
            return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 4, 13, 2, elementBudget, env, false, true);
        }

        @Override
        public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack,
            List<StructureError> errors) {
            if (!checkPiece(STRUCTURE_PIECE_MAIN, 4, 13, 2, errors)) return;
            checkHatches(errors);
            if (GTUtility.getTier(getMaxInputVoltage()) < getMinTier()) {
                errors.add(StructureErrors.energyHatchTierTooLow(getMinTier()));
            }
        }

        public VMUV(String aName, int tier) {
            super(aName, tier);
            casingTextureIndex = Casings.MiningNeutroniumCasing.getTextureId();
        }

        public VMUV(int aID, String aName, String aNameRegional) {
            super(aID, aName, aNameRegional, 3);
        }

        @Override
        protected int getControllerTextureIndex() {
            return Casings.MiningNeutroniumCasing.getTextureId();
        }

        @Override
        public IMetaTileEntity newMetaEntity(IGregTechTileEntity iGregTechTileEntity) {
            return new VMUV(this.mName, this.TIER_MULTIPLIER);
        }
    }
}
