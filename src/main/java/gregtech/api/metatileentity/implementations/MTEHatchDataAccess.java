package gregtech.api.metatileentity.implementations;

import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_DATA_ACCESS;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentItemName;

import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.AssemblyLineUtils;
import gregtech.api.util.GTRecipe.RecipeAssemblyLine;
import gregtech.api.util.GTSplit;
import gregtech.common.gui.modularui.hatch.MTEHatchDataAccessGui;
import gregtech.common.tileentities.machines.ISmartInputHatch;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@IMetaTileEntity.SkipGenerateDescription
public class MTEHatchDataAccess extends MTEHatch implements ISmartInputHatch {

    private int timeout = 4;

    private List<RecipeAssemblyLine> cachedRecipes = null;

    public MTEHatchDataAccess(int aID, String aName, String aNameRegional, int aTier) {
        super(
            aID,
            aName,
            aNameRegional,
            aTier,
            16,
            new String[] { "Data Access for Multiblocks",
                "Adds " + (aTier == 4 ? 4 : 16) + " extra slots for Data Sticks" });
    }

    public MTEHatchDataAccess(String aName, int aTier, String[] aDescription, ITexture[][][] aTextures) {
        super(aName, aTier, aTier == 4 ? 4 : 16, aDescription, aTextures);
    }

    @Override
    public String[] getDescription() {
        return GTSplit.splitLocalizedFormatted("gt.blockmachines.hatch.dataaccess.desc", mTier == 4 ? 4 : 16);
    }

    @Override
    public ITexture[] getTexturesActive(ITexture aBaseTexture) {
        return new ITexture[] { aBaseTexture, TextureFactory.of(OVERLAY_DATA_ACCESS) };
    }

    @Override
    public ITexture[] getTexturesInactive(ITexture aBaseTexture) {
        return new ITexture[] { aBaseTexture, TextureFactory.of(OVERLAY_DATA_ACCESS) };
    }

    @Override
    public boolean isFacingValid(ForgeDirection facing) {
        return true;
    }

    @Override
    public boolean isValidSlot(int aIndex) {
        return true;
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEHatchDataAccess(mName, mTier, mDescriptionArray, mTextures);
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer) {
        openGui(aPlayer);
        return true;
    }

    @Override
    public boolean allowPullStack(IGregTechTileEntity aBaseMetaTileEntity, int aIndex, ForgeDirection side,
        ItemStack aStack) {
        return mTier >= 8 && !aBaseMetaTileEntity.isActive();
    }

    @Override
    public boolean allowPutStack(IGregTechTileEntity aBaseMetaTileEntity, int aIndex, ForgeDirection side,
        ItemStack aStack) {
        return mTier >= 8 && !aBaseMetaTileEntity.isActive();
    }

    @Override
    public int getInventoryStackLimit() {
        return 1;
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        if (aBaseMetaTileEntity.isServerSide() && aBaseMetaTileEntity.isActive()) {
            timeout--;
            if (timeout <= 0) {
                aBaseMetaTileEntity.setActive(false);
            }
        }
    }

    public void setActive(boolean mActive) {
        getBaseMetaTileEntity().setActive(mActive);
        timeout = mActive ? 4 : 0;
    }

    @Override
    public void onContentsChanged(int slot) {
        super.onContentsChanged(slot);

        cachedRecipes = null;
        // Adding/removing a data stick changes which assembly-line recipes are available, so push a recipe check.
        notifyWatchers();
    }

    @Override
    public List<ItemStack> getItemsForHoloGlasses() {
        int size = getSizeInventory();
        List<ItemStack> items = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            ItemStack stack = getStackInSlot(i);
            if (stack == null) continue;

            ItemStack output = AssemblyLineUtils.getDataStickOutput(stack);
            if (output != null) {
                output.stackSize = stack.stackSize;
                items.add(output);
            } else {
                items.add(stack);
            }
        }
        return items;
    }

    public List<RecipeAssemblyLine> getAssemblyLineRecipes() {
        if (cachedRecipes == null) {
            cachedRecipes = new ArrayList<>();

            for (int i = 0; i < getSizeInventory(); i++) {
                cachedRecipes.addAll(AssemblyLineUtils.findALRecipeFromDataStick(getStackInSlot(i)));
            }
        }

        return cachedRecipes;
    }

    /**
     * @return whether the available recipe set changed between two snapshots, compared by content rather than count so
     *         a same-size data-stick swap is still detected. Data input hatches call this to decide when to notify.
     */
    protected static boolean recipesChanged(List<RecipeAssemblyLine> a, List<RecipeAssemblyLine> b) {
        int aSize = a == null ? 0 : a.size();
        int bSize = b == null ? 0 : b.size();
        if (aSize != bSize) return true;
        if (aSize == 0) return false;
        return !new HashSet<>(a).equals(new HashSet<>(b));
    }

    @Override
    protected boolean useMui2() {
        return true;
    }

    @Override
    public ModularPanel buildUI(PosGuiData data, PanelSyncManager syncManager, UISettings uiSettings) {
        return new MTEHatchDataAccessGui(this).build(data, syncManager, uiSettings);
    }

    @Override
    public void getWailaNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        super.getWailaNBTData(player, tile, tag, world, x, y, z);
        tag.setInteger("recipeCount", getAssemblyLineRecipes().size());
    }

    protected String getWailaDataI18nKey() {
        return "tt.keyphrase.AL_Recipe_Providing";
    }

    @Override
    public void getWailaBody(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        super.getWailaBody(itemStack, currenttip, accessor, config);

        NBTTagCompound tag = accessor.getNBTData();
        currenttip.add(translate(getWailaDataI18nKey(), tag.getInteger("recipeCount")));
    }

    @Override
    public boolean isGivingInformation() {
        return true;
    }

    @Override
    public void getInfoData(List<IChatComponent> info) {
        info.add(new ChatComponentTranslation("tt.keyphrase.AL_Recipe_Header"));
        if (getAssemblyLineRecipes().isEmpty()) {
            info.add(new ChatComponentTranslation("tt.keyphrase.AL_Recipe_None"));
            return;
        }
        getAssemblyLineRecipes().stream()
            .map(recipe -> recipe.mOutput)
            .sorted(Comparator.comparing(ItemStack::getDisplayName))
            .forEach(
                output -> info.add(
                    new ChatComponentTranslation(
                        "tt.keyphrase.AL_Recipe_Desc",
                        new ChatComponentItemName(output)
                            .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)))));
    }

    @Override
    public boolean isItemValidForSlot(int index, ItemStack itemStack) {
        return ItemList.Tool_DataStick.isStackEqual(itemStack, false, true)
            && super.isItemValidForSlot(index, itemStack);
    }
}
