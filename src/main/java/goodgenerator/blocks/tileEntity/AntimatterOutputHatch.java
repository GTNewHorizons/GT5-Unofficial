package goodgenerator.blocks.tileEntity;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatFluid;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.ruling_0.materiallib.api.MaterialLibAPI;

import gregtech.api.enums.materials.FluidShapes;
import gregtech.api.enums.materials.Materials;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.util.DataStickDisplay;
import gregtech.api.util.GTSplit;
import gregtech.api.util.GTUtility;
import gregtech.common.gui.modularui.hatch.AntimatterOutputHatchGui;

@IMetaTileEntity.SkipGenerateDescription
public class AntimatterOutputHatch extends MTEHatchOutput {

    private static final FluidStack ANTIMATTER = MaterialLibAPI
        .getFluidStack(Materials.Antimatter, FluidShapes.fluidLiquid, 1);

    private static final String DATA_STICK_DATA_TYPE = "AntimatterOutputHatch";

    public AntimatterOutputHatch(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional, 11);
    }

    public AntimatterOutputHatch(String aName, int aTier, String[] aDescription, ITexture[][][] aTextures) {
        super(aName, aTier, aDescription, aTextures);
        super.setLockedFluid(ANTIMATTER.getFluid());
    }

    @Override
    public void setLockedFluid(Fluid lockedFluid) {
        this.lockedFluid = ANTIMATTER.getFluid();
        markDirty();
    }

    @Override
    public NBTTagCompound getCopiedData(EntityPlayer player) {
        final NBTTagCompound nbt = new NBTTagCompound();
        nbt.setString("type", DATA_STICK_DATA_TYPE);
        nbt.setByte(MODE_NBT_KEY, (byte) Math.min(1, mMode));
        return nbt;
    }

    @Override
    public boolean pasteCopiedData(EntityPlayer player, NBTTagCompound nbt) {
        if (nbt == null || !DATA_STICK_DATA_TYPE.equals(nbt.getString("type"))) return false;

        mMode = (byte) Math.min(1, nbt.getByte(MODE_NBT_KEY));
        markDirty();
        return true;
    }

    @Override
    public String getCopiedDataIdentifier(EntityPlayer player) {
        return DATA_STICK_DATA_TYPE;
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new AntimatterOutputHatch(this.mName, this.mTier, this.mDescriptionArray, this.mTextures);
    }

    @Override
    public int getCapacity() {
        return 16_384_000;
    }

    @Override
    public boolean isFluidLocked() {
        return true;
    }

    @Override
    protected void onEmptyingContainerWhenEmpty() {
        // Disable removing the lock
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        if (!getBaseMetaTileEntity().getCoverAtSide(side)
            .isGUIClickable()) return;
        mMode ^= 1;
        GTUtility.sendChatTrans(
            aPlayer,
            mMode == 1 ? "gg.chat.antimatter_output_hatch.front_face_input.enable"
                : "gg.chat.antimatter_output_hatch.front_face_input.disable");
    }

    @Override
    public boolean isLiquidInput(ForgeDirection side) {
        return mMode == 1 || side != this.getBaseMetaTileEntity()
            .getFrontFacing();
    }

    @Override
    public boolean isLiquidOutput(ForgeDirection side) {
        return side == getBaseMetaTileEntity().getFrontFacing();
    }

    @Override
    public String[] getDescription() {
        return GTSplit
            .splitLocalizedFormatted("gt.blockmachines.output_hatch_antimatter.desc", formatFluid(getCapacity()));
    }

    @Override
    public boolean isFluidInputAllowed(FluidStack aFluid) {
        return aFluid.isFluidEqual(ANTIMATTER);
    }

    @Override
    public ModularPanel buildUI(PosGuiData guiData, PanelSyncManager syncManager, UISettings uiSettings) {
        return new AntimatterOutputHatchGui(this).build(guiData, syncManager, uiSettings);
    }

    public static String getLangKeyForModeAntimatter(byte mode) {
        return switch (mode) {
            case 0 -> "gg.chat.antimatter_output_hatch.front_face_input.disable";
            case 1 -> "gg.chat.antimatter_output_hatch.front_face_input.enable";
            default -> "";
        };
    }

    @Override
    public void setMode(byte mode) {
        this.mMode = (byte) Math.min(1, mode);
    }

    @Override
    public void lockFluid(boolean lock) {
        setLockedFluid(ANTIMATTER.getFluid());
    }

    @Override
    public boolean outputsSteam() {
        return false;
    }

    @Override
    public boolean outputsLiquids() {
        return true;
    }

    @Override
    public boolean outputsItems() {
        return false;
    }

    @Override
    protected void setDataStickName(ItemStack dataStick) {
        DataStickDisplay.setName(dataStick, "antimatter_output_hatch");
    }

    @Override
    public boolean setFilter(FluidStack aStack) {
        setLockedFluid(ANTIMATTER.getFluid());
        lockFluid(true);
        return true;
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        mMode = (byte) Math.min(1, mMode);
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        mMode = (byte) Math.min(1, mMode);
        super.saveNBTData(aNBT);
    }

}
