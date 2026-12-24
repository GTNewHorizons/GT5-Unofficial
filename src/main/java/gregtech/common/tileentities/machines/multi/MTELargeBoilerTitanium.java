package gregtech.common.tileentities.machines.multi;

import gregtech.GTMod;
import gregtech.api.casing.Casings;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

@IMetaTileEntity.SkipGenerateDescription
public class MTELargeBoilerTitanium extends MTELargeBoilerBase {

    public static final int EUT_GENERATED = 4800;
    public static final int EFFICIENCY_INCREASE = 8;
    public static final boolean SUPERHEATED = true;

    public MTELargeBoilerTitanium(int aID, String aName, String aNameRegional) {
        super(
            aID,
            aName,
            aNameRegional,
            Casings.StableTitaniumMachineCasing,
            Casings.TitaniumPipeCasing,
            Casings.TitaniumFireboxCasing,
            EUT_GENERATED,
            EFFICIENCY_INCREASE,
            SUPERHEATED,
            GTMod.proxy().mPollutionLargeTitaniumBoilerPerSecond);
    }

    public MTELargeBoilerTitanium(String aName) {
        super(
            aName,
            Casings.StableTitaniumMachineCasing,
            Casings.TitaniumPipeCasing,
            Casings.TitaniumFireboxCasing,
            EUT_GENERATED,
            EFFICIENCY_INCREASE,
            SUPERHEATED,
            GTMod.proxy().mPollutionLargeTitaniumBoilerPerSecond);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTELargeBoilerTitanium(this.mName);
    }

    @Override
    public String getCasingMaterial() {
        return "Titanium";
    }

    @Override
    public String getCasingBlockType() {
        return "Machine Casing";
    }

    @Override
    int runtimeBoost(int mTime) {
        return mTime * 3 / 10;
    }
}
