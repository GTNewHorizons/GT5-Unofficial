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

package bartworks.common.tileentities.tiered;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static gregtech.api.enums.MetaTileEntityIDs.Diode12A_MAX;
import static gregtech.api.enums.MetaTileEntityIDs.Diode12A_ULV;
import static gregtech.api.enums.MetaTileEntityIDs.Diode16A_MAX;
import static gregtech.api.enums.MetaTileEntityIDs.Diode16A_ULV;
import static gregtech.api.enums.MetaTileEntityIDs.Diode2A_MAX;
import static gregtech.api.enums.MetaTileEntityIDs.Diode2A_ULV;
import static gregtech.api.enums.MetaTileEntityIDs.Diode4A_MAX;
import static gregtech.api.enums.MetaTileEntityIDs.Diode4A_ULV;
import static gregtech.api.enums.MetaTileEntityIDs.Diode8A_MAX;
import static gregtech.api.enums.MetaTileEntityIDs.Diode8A_ULV;
import static mcp.mobius.waila.api.SpecialChars.BLUE;
import static mcp.mobius.waila.api.SpecialChars.GOLD;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;

import gregtech.GTMod;
import gregtech.api.enums.GTValues;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicHull;
import gregtech.api.util.GTSplit;
import gregtech.api.util.GTUtility;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@IMetaTileEntity.SkipGenerateDescription
@IMetaTileEntity.SkipGenerateName
public class MTEDiode extends MTEBasicHull {

    private long maxAmps;
    private long aAmps;

    public MTEDiode(int aID, String aName, String aNameRegional, int aTier) {
        super(aID, aName, aNameRegional, aTier);
        this.maxAmps = this.getAmpsfromMeta(aID);
        this.aAmps = this.maxAmps;
    }

    public MTEDiode(String aName, int aTier, String[] aDescription, ITexture[][][] aTextures) {
        super(aName, aTier, 0, aDescription, aTextures);
    }

    @Override
    public void onFirstTick(IGregTechTileEntity aBaseMetaTileEntity) {
        super.onFirstTick(aBaseMetaTileEntity);
        if (this.maxAmps == 0 && !this.getBaseMetaTileEntity()
            .getWorld().isRemote) {
            this.maxAmps = this.getAmpsfromMeta(
                this.getBaseMetaTileEntity()
                    .getMetaTileID());
            this.aAmps = this.maxAmps;
        }
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        super.onScrewdriverRightClick(side, aPlayer, aX, aY, aZ, aTool);

        if (this.getBaseMetaTileEntity()
            .getWorld().isRemote) return;
        if (!aPlayer.isSneaking()) {
            --this.aAmps;
            if (this.aAmps < 0) this.aAmps = this.maxAmps;
        } else {
            ++this.aAmps;
            if (this.aAmps > this.maxAmps) this.aAmps = 0;
        }
        GTUtility.sendChatTrans(aPlayer, "BW.chat.diode.max_amps", new ChatComponentNumber(this.aAmps));
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setLong("maxAmp", this.maxAmps);
        aNBT.setLong("Amps", this.aAmps);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        this.maxAmps = aNBT.getLong("maxAmp");
        this.aAmps = aNBT.getLong("Amps");
        super.loadNBTData(aNBT);
    }

    // Diodes only pass energy, the tank inherited from the hull has no use here.
    @Override
    public int getCapacity() {
        return 0;
    }

    @Override
    public boolean canTankBeFilled() {
        return false;
    }

    @Override
    public long maxAmperesOut() {
        return this.aAmps;
    }

    @Override
    public long maxAmperesIn() {
        return this.aAmps;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        MTEDiode diode = new MTEDiode(this.mName, this.mTier, this.mDescriptionArray, this.mTextures);
        // The name is built from the amperage, so it has to be known before the first tick.
        diode.maxAmps = this.maxAmps;
        diode.aAmps = this.maxAmps;
        return diode;
    }

    private long getAmpsfromMeta(int meta) {
        if (meta >= Diode2A_ULV.ID && meta <= Diode2A_MAX.ID) return 2L;
        if (meta >= Diode4A_ULV.ID && meta <= Diode4A_MAX.ID) return 4L;
        if (meta >= Diode8A_ULV.ID && meta <= Diode8A_MAX.ID) return 8L;
        if (meta >= Diode12A_ULV.ID && meta <= Diode12A_MAX.ID) return 12L;
        if (meta >= Diode16A_ULV.ID && meta <= Diode16A_MAX.ID) return 16L;
        return 0L;
    }

    @Override
    public void getWailaBody(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        final NBTTagCompound tag = accessor.getNBTData();
        final long voltage = tag.getLong("maxEUOutput");
        final Object displayedVoltage = GTMod.proxy().mWailaTransformerVoltageTier
            ? GTUtility.getColoredTierNameFromVoltage(voltage)
            : voltage;

        if (accessor.getSide() == getBaseMetaTileEntity().getFrontFacing()) {
            currenttip.add(
                BLUE + StatCollector
                    .translateToLocalFormatted("GT5U.waila.transformer.output", displayedVoltage, tag.getLong("amps")));
        } else {
            currenttip.add(
                GOLD + StatCollector
                    .translateToLocalFormatted("GT5U.waila.transformer.input", displayedVoltage, tag.getLong("amps")));
        }

        super.getWailaBody(itemStack, currenttip, accessor, config);
    }

    @Override
    public void getWailaNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        super.getWailaNBTData(player, tile, tag, world, x, y, z);
        tag.setLong("maxEUOutput", maxEUOutput());
        tag.setLong("amps", this.aAmps);
    }

    @Override
    public String getLocalName() {
        if (!hasOwnLocalName()) return super.getLocalName();
        return StatCollector
            .translateToLocalFormatted("gt.blockmachines.diode.name", GTValues.VN[mTier], formatNumber(maxAmps));
    }

    @Override
    public String[] getDescription() {
        return GTSplit.splitLocalized("tooltip.tile.diode.0.name");
    }
}
