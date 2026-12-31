package gtPlusPlus.xmod.gregtech.api.metatileentity.implementations;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatFluid;
import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;

import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.util.GTSplit;
import gtPlusPlus.core.lib.GTPPCore;

@IMetaTileEntity.SkipGenerateDescription
public class MTEHatchAirIntakeExtreme extends MTEHatchAirIntake {

    public MTEHatchAirIntakeExtreme(final int aID, final String aName, final String aNameRegional, final int aTier) {
        super(aID, aName, aNameRegional, aTier);
    }

    public MTEHatchAirIntakeExtreme(final String aName, final int aTier, final String[] aDescription,
        final ITexture[][][] aTextures) {
        super(aName, aTier, aDescription, aTextures);
    }

    @Override
    public String[] getCustomTooltip() {
        return GTSplit.splitLocalizedFormattedWithSuffix(
            "gt.blockmachines.input_hatch_generator.airintake.extreme.desc",
            GTPPCore.GT_Tooltip.get(),
            formatFluid(getAmountOfFluidToGenerate()),
            formatNumber(getMaxTickTime()));
    }

    @Override
    public MetaTileEntity newMetaEntity(final IGregTechTileEntity aTileEntity) {
        return new MTEHatchAirIntakeExtreme(this.mName, this.mTier, this.mDescriptionArray, this.mTextures);
    }

    @Override
    public int getAmountOfFluidToGenerate() {
        return 40000;
    }

    @Override
    public int getCapacity() {
        return 256000;
    }
}
