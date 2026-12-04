package gregtech.common.tileentities.storage;

import static gregtech.api.interfaces.tileentity.IGregTechDeviceInformation.line;

import java.util.List;

import net.minecraft.util.IChatComponent;
import net.minecraft.util.StatCollector;

import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.util.GTUtility;

@IMetaTileEntity.SkipGenerateDescription
@IMetaTileEntity.SkipGenerateName
public class MTEQuantumTank extends MTEDigitalTankBase {

    public MTEQuantumTank(int aID, String aName, String aNameRegional, int aTier) {
        super(aID, aName, aNameRegional, aTier);
    }

    public MTEQuantumTank(String aName, int aTier, String[] aDescription, ITexture[][][] aTextures) {
        super(aName, aTier, aDescription, aTextures);
    }

    @Override
    public String getLocalName() {
        if (!hasOwnLocalName()) return super.getLocalName();
        return StatCollector
            .translateToLocalFormatted("gt.blockmachines.quantum.tank.name", GTUtility.getRomanNumeral(mTier - 5));
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEQuantumTank(mName, mTier, mDescriptionArray, mTextures);
    }

    @Override
    public void getInfoData(List<IChatComponent> info) {
        info.add(line("GT5U.infodata.quantum_tank.name"));
        addTankInfo(info);
    }
}
