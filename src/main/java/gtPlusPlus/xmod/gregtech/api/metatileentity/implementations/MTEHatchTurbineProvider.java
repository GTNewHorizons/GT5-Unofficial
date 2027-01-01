package gtPlusPlus.xmod.gregtech.api.metatileentity.implementations;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.util.ForgeDirection;

import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;

import gregtech.GTMod;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.items.MetaGeneratedTool;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.util.GTSplit;
import gregtech.api.util.GTUtility;
import gregtech.common.gui.modularui.hatch.MTETurbineHousingGui;
import gregtech.common.tileentities.machines.multi.MTELargeTurbineLegacy;
import gregtech.common.tileentities.machines.multi.turbines.MTELargeTurbineBase;
import gtPlusPlus.core.lib.GTPPCore;

@IMetaTileEntity.SkipGenerateDescription
public class MTEHatchTurbineProvider extends MTEHatchInputBus {

    public MTEHatchTurbineProvider(int aID, String aName, String aNameRegional, int aTier) {
        super(aID, aName, aNameRegional, aTier);
    }

    public MTEHatchTurbineProvider(String aName, int aTier, String[] aDescription, ITexture[][][] aTextures) {
        super(aName, aTier, aDescription, aTextures);
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEHatchTurbineProvider(this.mName, this.mTier, this.mDescriptionArray, this.mTextures);
    }

    @Override
    public ModularPanel buildUI(PosGuiData data, PanelSyncManager syncManager, UISettings uiSettings) {
        return new MTETurbineHousingGui(this).build(data, syncManager, uiSettings);
    }

    @Override
    public String[] getDescription() {
        return GTSplit.splitLocalizedWithSuffix("gt.blockmachines.input_bus_turbine.desc", GTPPCore.GT_Tooltip.get());
    }

    private MTEMultiBlockBase mParent = null;

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTimer) {
        super.onPostTick(aBaseMetaTileEntity, aTimer);
        if (aTimer % mRefreshTime == 0 && this.getBaseMetaTileEntity()
            .isServerSide()) {
            tryRefillTurbine();
        }
    }

    private void tryFindParentTurbine() {
        IGregTechTileEntity T = this.getBaseMetaTileEntity();
        World W = T.getWorld();
        Chunk C = W.getChunkFromBlockCoords(T.getXCoord(), T.getZCoord());
        for (Object o : C.chunkTileEntityMap.values()) {
            if (o instanceof IGregTechTileEntity G) {
                final IMetaTileEntity aMetaTileEntity = G.getMetaTileEntity();
                if (aMetaTileEntity == null) {
                    continue;
                }
                if (aMetaTileEntity instanceof MTEMultiBlockBase aTurb
                    && (aMetaTileEntity instanceof MTELargeTurbineLegacy
                        || aMetaTileEntity instanceof MTELargeTurbineBase)) {
                    for (MTEHatchInputBus ee : aTurb.mInputBusses) {
                        if (ee.equals(this)) {
                            mParent = aTurb;
                            return;
                        }
                    }
                }
            }
        }
    }

    private void tryRefillTurbine() {
        if (mParent == null) {
            tryFindParentTurbine();
        }
        if (mParent != null && mParent.mInventory[1] == null) {
            for (ItemStack aStack : this.mInventory) {
                if (isItemStackTurbine(aStack)) {
                    setGUIItemStack(aStack);
                }
            }
        }
    }

    protected boolean setGUIItemStack(ItemStack aNewGuiSlotContents) {
        boolean result = false;
        if (mParent.mInventory[1] == null) {
            mParent.mInventory[1] = aNewGuiSlotContents != null ? aNewGuiSlotContents.copy() : null;
            mParent.depleteInput(aNewGuiSlotContents);
            mParent.updateSlots();
            this.updateSlots();
            result = true;
        }
        return result;
    }

    public boolean isItemStackTurbine(ItemStack aStack) {
        if (aStack != null && aStack.getItem() instanceof MetaGeneratedTool) {
            return aStack.getItemDamage() >= 170 && aStack.getItemDamage() <= 176;
        }
        return false;
    }

    public boolean isItemStackScrewdriver(ItemStack aStack) {
        if (aStack.getItem() instanceof MetaGeneratedTool) {
            return aStack.getItemDamage() == 22 || aStack.getItemDamage() == 150;
        }
        return false;
    }

    @Override
    public boolean allowPullStack(IGregTechTileEntity aBaseMetaTileEntity, int aIndex, ForgeDirection side,
        ItemStack aStack) {
        return false;
    }

    @Override
    public boolean allowPutStack(IGregTechTileEntity aBaseMetaTileEntity, int aIndex, ForgeDirection side,
        ItemStack aStack) {
        return isItemStackTurbine(aStack);
    }

    private static final int MAX_REFRESH_TIME = 1200;

    private int mRefreshTime = MAX_REFRESH_TIME;
    private boolean mDescending = true;

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setInteger("mRefreshTime", mRefreshTime);
        aNBT.setBoolean("mDescending", mDescending);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        // The NBT of a placed item has no settings, and old worlds may have saved an interval of 0.
        mRefreshTime = aNBT.getInteger("mRefreshTime");
        if (mRefreshTime <= 0) mRefreshTime = MAX_REFRESH_TIME;
        mDescending = !aNBT.hasKey("mDescending") || aNBT.getBoolean("mDescending");
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        if (aPlayer != null) {
            if (GTMod.proxy.CTRL_KEYBIND.isKeyDown(aPlayer)) {
                mDescending = !mDescending;
                GTUtility.sendChatTrans(
                    aPlayer,
                    mDescending ? "GT5U.chat.turbine.direction.down" : "GT5U.chat.turbine.direction.up");
            } else {
                int aAmount = 0;
                if (aPlayer.isSneaking()) {
                    aAmount = 10;
                } else {
                    aAmount = 100;
                }
                if (mDescending) {
                    mRefreshTime -= aAmount;
                    if (mRefreshTime <= 0) {
                        mRefreshTime = MAX_REFRESH_TIME;
                    }
                } else {
                    mRefreshTime += aAmount;
                    if (mRefreshTime > MAX_REFRESH_TIME) {
                        mRefreshTime = aAmount;
                    }
                }
                GTUtility.sendChatTrans(aPlayer, "GT5U.chat.turbine.check_interval.set", mRefreshTime);
            }
        }
    }

    @Override
    public void onLeftclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer) {
        boolean aDidScrewdriver = false;
        if (aPlayer != null) {
            if (aPlayer.getHeldItem() != null) {
                if (isItemStackScrewdriver(aPlayer.getHeldItem())) {
                    aDidScrewdriver = true;
                    mRefreshTime = MAX_REFRESH_TIME;
                    GTUtility.sendChatTrans(aPlayer, "GT5U.chat.turbine.check_interval.reset", mRefreshTime);
                }
            }
        }
        if (!aDidScrewdriver) {
            super.onLeftclick(aBaseMetaTileEntity, aPlayer);
        }
    }

    @Override
    public boolean allowSelectCircuit() {
        return false;
    }

    @Override
    public boolean isItemValidForSlot(int index, ItemStack itemStack) {
        return isItemStackTurbine(itemStack) && super.isItemValidForSlot(index, itemStack);
    }
}
