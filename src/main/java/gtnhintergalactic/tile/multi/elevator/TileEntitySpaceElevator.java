package gtnhintergalactic.tile.multi.elevator;

import static gregtech.api.metatileentity.BaseTileEntity.TOOLTIP_DELAY;
import static net.minecraft.util.EnumChatFormatting.ITALIC;
import static net.minecraftforge.common.util.Constants.NBT.TAG_BYTE;
import static net.minecraftforge.common.util.Constants.NBT.TAG_COMPOUND;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.IAlignmentLimits;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.alignment.enumerable.Rotation;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureUtility;
import com.gtnewhorizons.modularui.api.ModularUITextures;
import com.gtnewhorizons.modularui.api.drawable.IDrawable;
import com.gtnewhorizons.modularui.api.drawable.UITexture;
import com.gtnewhorizons.modularui.api.math.Color;
import com.gtnewhorizons.modularui.api.screen.ModularWindow;
import com.gtnewhorizons.modularui.api.screen.UIBuildContext;
import com.gtnewhorizons.modularui.common.widget.ButtonWidget;
import com.gtnewhorizons.modularui.common.widget.CycleButtonWidget;
import com.gtnewhorizons.modularui.common.widget.DrawableWidget;
import com.gtnewhorizons.modularui.common.widget.DynamicPositionedColumn;
import com.gtnewhorizons.modularui.common.widget.FakeSyncWidget;
import com.gtnewhorizons.modularui.common.widget.SlotWidget;
import com.gtnewhorizons.modularui.common.widget.TextWidget;

import cpw.mods.fml.common.Optional;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.Mods;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IDataCopyable;
import gregtech.api.interfaces.IHatchElement;
import gregtech.api.interfaces.INEIPreviewModifier;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.DataStickDisplay;
import gregtech.api.util.GTStructureUtility;
import gregtech.api.util.GTUtil;
import gregtech.api.util.HatchElementBuilder;
import gregtech.api.util.IGTHatchAdder;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.misc.spaceprojects.SpaceProjectManager;
import gtnhintergalactic.GTNHIntergalactic;
import gtnhintergalactic.client.TooltipUtil;
import gtnhintergalactic.config.IGConfig;
import gtnhintergalactic.gui.IG_UITextures;
import gtnhintergalactic.tile.TileEntitySpaceElevatorCable;
import gtnhintergalactic.tile.multi.elevatormodules.TileEntityModuleBase;
import gtnhintergalactic.tile.multi.elevatormodules.TileEntityModuleMiner;
import micdoodle8.mods.galacticraft.core.client.gui.screen.GuiCelestialSelection;
import micdoodle8.mods.galacticraft.core.entities.player.GCPlayerStats;
import micdoodle8.mods.galacticraft.core.util.WorldUtil;
import tectech.thing.gui.TecTechUITextures;
import tectech.thing.metaTileEntity.multi.base.TTMultiblockBase;
import tectech.thing.metaTileEntity.multi.base.render.TTRenderedExtendedFacingTexture;

/**
 * Space Elevator multiblock used to start space projects for end game crafts
 *
 * @author minecraft7771
 */
@IMetaTileEntity.SkipGenerateDescription
public class TileEntitySpaceElevator extends TTMultiblockBase
    implements ISurvivalConstructable, INEIPreviewModifier, IDataCopyable {

    private static final String COPY_PASTE_IDENTIFIER = "space_elevator";
    private static final String EXTENSION_ENABLED_KEY = "isExtensionEnabled";
    private static final String DATA_INPUT_HATCHES_KEY = "eInputData";
    private static final String MAINTENANCE_HATCHES_KEY = "mMaintenanceHatches";
    // region Structure and textures variables

    /** List of project modules in this elevator */
    public ArrayList<TileEntityModuleBase> mProjectModuleHatches = new ArrayList<>();
    /** TE of the cable */
    protected TileEntitySpaceElevatorCable elevatorCable;

    /** Motor tier of the Space Elevator */
    protected int motorTier = 0;

    public List<MTEHatchInput> getElevatorInputHatches() {
        return mInputHatches;
    }

    public long getAvailableDataForModules() {
        if (mProjectModuleHatches == null || mProjectModuleHatches.isEmpty()) {
            return getAvailableData_EM();
        }

        // filtering by isActive so computation is spread only among working modules
        long minerModuleAmount = mProjectModuleHatches.stream()
            .filter(
                module -> module instanceof TileEntityModuleMiner && module.getBaseMetaTileEntity() != null
                    && module.getBaseMetaTileEntity()
                        .isActive()
                    && module.isDataInputListEmpty())
            .count();
        if (minerModuleAmount == 0) {
            return getAvailableData_EM();
        }
        return getAvailableData_EM() / minerModuleAmount;
    }

    /** Flag if the extension for more modules is enabled */
    private boolean isExtensionEnabled = false;

    /** Interval in which the modules will be supplied with power in ticks */
    private static final int MODULE_CHARGE_INTERVAL = 20;
    /** Multiplier for the internal EU buffer */
    private static final int INTERNAL_BUFFER_MULTIPLIER = 8;

    /** Index of the Space Elevator base casing */
    public static final int CASING_INDEX_BASE = 32 * 128;

    /** Name of the main structure piece */
    private static final String STRUCTURE_PIECE_MAIN = "main";

    /** Name of the extended structure piece */
    private static final String STRUCTURE_PIECE_EXTENDED = "extended";

    /** Window ID of the contributors child window */
    private static final int CONTRIBUTORS_WINDOW_ID = 10;

    /** Vertical offset of the main structure piece */
    private static final int STRUCTURE_PIECE_MAIN_VERT_OFFSET = 39;
    /** Horizontal offset of the main structure piece */
    private static final int STRUCTURE_PIECE_MAIN_HOR_OFFSET = 17;
    /** Depth offset of the main structure piece */
    private static final int STRUCTURE_PIECE_MAIN_DEPTH_OFFSET = 14;

    /** Vertical offset of the extended structure piece */
    private static final int STRUCTURE_PIECE_EXTENDED_VERT_OFFSET = 1;
    /** Horizontal offset of the extended structure piece */
    private static final int STRUCTURE_PIECE_EXTENDED_HOR_OFFSET = 23;
    /** Depth offset of the extended structure piece */
    private static final int STRUCTURE_PIECE_EXTENDED_DEPTH_OFFSET = 20;

    private static final int BASE_MODULE_CAPACITY = 12;
    private static final int EXPANDED_MODULE_CAPACITY = 24;

    private static final int MAX_MODULES_MK1 = 6;
    private static final int MAX_MODULES_MK2 = 12;
    private static final int MAX_MODULES_MK3 = 15;
    private static final int MAX_MODULES_MK4 = 18;
    private static final int MAX_MODULES_MK5 = 24;

    // spotless:off
    /** Structure definition of this machine */
    private static final IStructureDefinition<TileEntitySpaceElevator> STRUCTURE_DEFINITION =
        StructureDefinition.<TileEntitySpaceElevator>builder()
            .addShape(STRUCTURE_PIECE_MAIN, new String[][] {
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "               FF FF               ", "               AAAAA               " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "               D   D               ", "            FFFFF FFFFF            ", "            AAAAAAAAAAA            " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "            DDDDE EDDDD            ", "          FFFFFFF FFFFFFF          ", "          AAAAAAAAAAAAAAA          " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                E E                ", "          DD   DE ED   DD          ", "         FFFFFFD   DFFFFFF         ", "        AAAAAAAAAAAAAAAAAAA        " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                E E                ", "               DE ED               ", "               D   D               ", "         FFF           FFF         ", "       AAAAAAAAAAAAAAAAAAAAA       " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                E E                ", "               DE ED               ", "               DE ED               ", "                                   ", "                                   ", "      AAAAAAAAAAAAAAAAAAAAAAA      " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                E E                ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "                                   ", "                                   ", "                                   ", "     AAAAAAAAAAAAAAAAAAAAAAAAA     " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                E E                ", "              HDE EDH              ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "    AAAAAAAAAAAAAAAAAAAAAAAAAAA    " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                E E                ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "            HH DE ED HH            ", "                                   ", "                                   ", "                                   ", "                                   ", "               M M M               ", "               M M M               ", "               M M M               ", "               M M M               ", "   AAAAAAAAAAAAM M MAAAAAAAAAAAA   " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                E E                ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "                                   ", "         E               E         ", "         EHH           HHE         ", "         E               E         ", "         E               E         ", "         E               E         ", "         E               E         ", "         E     M M M     E         ", "         E     I I I     E         ", "         E     M M M     E         ", "   FF    E     M M M     E    FF   ", "   AAAAAAAAAAAAM M MAAAAAAAAAAAA   " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                E E                ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "          E             E          ", "          E             E          ", "          E             E          ", "          E             E          ", "          E             E          ", "         HE             EH         ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "   D                           D   ", "  FFF          F F F          FFF  ", "  AAAAAAAAAAAAA     AAAAAAAAAAAAA  " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                E E                ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "                                   ", "                                   ", "           E           E           ", "           E           E           ", "           E           E           ", "           E           E           ", "           E           E           ", "                                   ", "                                   ", "         H               H         ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "   D                           D   ", "  FFF          F F F          FFF  ", "  AAAAAAAAAAAAA     AAAAAAAAAAAAA  " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                E E                ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "             HH     HH             ", "            E         E            ", "            E         E            ", "            E         E            ", "            E         E            ", "            E         E            ", "            E         E            ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "        H                 H        ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "  D                             D  ", " FFF          FFFFFFF          FFF ", " AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                FFF                ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "             E       E             ", "             E       E             ", "             E       E             ", "             E       E             ", "             E       E             ", "             E       E             ", "             E       E             ", "            HE       EH            ", "             E       E             ", "             E       E             ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "        H                 H        ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "  D                             D  ", " FFF         FFFFFFFFF         FFF ", " AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA " },
                {"                FFF                ", "                 E                 ", "                 E                 ", "                 E                 ", "                 E                 ", "                 E                 ", "               F   F               ", "              E     E              ", "              E     E              ", "              E     E              ", "              E     E              ", "              E     E              ", "              E     E              ", "              E     E              ", "              E     E              ", "              E     E              ", "                                   ", "                                   ", "                FFF                ", "                                   ", "                                   ", "            H         H            ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                FFF                ", "                                   ", "                                   ", "                                   ", "                                   ", "       H                   H       ", "                                   ", "                                   ", "                                   ", "                                   ", "                XXX                ", "                X~X                ", "  D             XXX             D  ", " FFF        FFFFFFFFFFF        FFF ", " AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA " },
                {"               F D F               ", "                 D                 ", "                 D                 ", "                 D                 ", "                 D                 ", "                 D                 ", "              F  D  F              ", "                 D                 ", "            D    D    D            ", "            D    D    D            ", "            D    D    D            ", "            D    D    D            ", "            D    D    D            ", "            D    D    D            ", "            D    D    D            ", "           DD    D    DD           ", "           D     D     D           ", "           D     D     D           ", "           D   F D F   D           ", "           D     C     D           ", "           D     C     D           ", "           D     C     D           ", "           D     C     D           ", "          DD     C     DD          ", "          D      C      D          ", "          D      C      D          ", "          D      C      D          ", "         DD      C      DD         ", "         D     FDCDF     D         ", "         D      DCD      D         ", "        DD      DCD      DD        ", "        D       DCD       D        ", "        D       DCD       D        ", "       DD      DDCDD      DD       ", "       D       D C D       D       ", "       D       D C D       D       ", "      DD       D C D       DD      ", "      D        D C D        D      ", "     DD MM     XDCDX     MM DD     ", "    DD  MI     XDCDX     IM  DD    ", " DDDD   MM     XDCDX     MM   DDDD ", "FFFD    MMFFFFFDDDDDFFFFFMM    DFFF", "AAAAAAAAMM  AAAXXXXXAAA  MMAAAAAAAA" },
                {"              F     F              ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "             F       F             ", "            E         E            ", "            E         E            ", "            E         E            ", "            E         E            ", "            E         E            ", "            E         E            ", "            E         E            ", "           EE         EE           ", "           EE         EE           ", "           E           E           ", "           E           E           ", "           E  F     F  E           ", "           E           E           ", "           E           E           ", "           E           E           ", "          EE           EE          ", "          EE           EE          ", "          E             E          ", "          E             E          ", "         EE             EE         ", "         EE             EE         ", "         E    FD   DF    E         ", "        EE     D   D     EE        ", "        EE     D   D     EE        ", "        E      D   D      E        ", "       EE      D   D      EE       ", "       EE      D   D      EE       ", "       E                   E       ", "      EE                   EE      ", "      EE                   EE      ", "     EE                     EE     ", "    EEE       XD   DX       EEE    ", "   EEE        XD   DX        EEE   ", "  EE          XD   DX          EE  ", "FFF         FFFDDDDDFFF         FFF", "AAAAAAAA    AAAXXXXXAAA    AAAAAAAA" },
                {"              FD   DF              ", "              ED   DE              ", "              ED   DE              ", "              ED   DE              ", "              ED   DE              ", "              ED   DE              ", "             F D   D F             ", "               D   D               ", "               D   D               ", "               D   D               ", "               D   D               ", "               D   D               ", "               D   D               ", "               D   D               ", "               D   D               ", "               D   D               ", "               D   D               ", "               D B D               ", "              FD - DF              ", "               C - C               ", "               C - C               ", "               C - C               ", "               C - C               ", "               C - C               ", "               C - C               ", "               C - C               ", "               C - C               ", "               C - C               ", "              FC - CF              ", "               C - C               ", "               C - C               ", "               C - C               ", "               C - C               ", "               C - C               ", "               C - C               ", "               C - C               ", "               C - C               ", "               C - C               ", "        MM    XC - CX    MM        ", "        MI    XC - CX    IM        ", "        MM    XC - CX    MM        ", "        MMFFFFFDDDDDFFFFFMM        ", "AAAAAAAAMM  AAAXXXXXAAA  MMAAAAAAAA" },
                {"              F     F              ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "             F       F             ", "            E         E            ", "            E         E            ", "            E         E            ", "            E         E            ", "            E         E            ", "            E         E            ", "            E         E            ", "           EE         EE           ", "           EE         EE           ", "           E           E           ", "           E           E           ", "           E  F     F  E           ", "           E           E           ", "           E           E           ", "           E           E           ", "          EE           EE          ", "          EE           EE          ", "          E             E          ", "          E             E          ", "         EE             EE         ", "         EE             EE         ", "         E    FD   DF    E         ", "        EE     D   D     EE        ", "        EE     D   D     EE        ", "        E      D   D      E        ", "       EE      D   D      EE       ", "       EE      D   D      EE       ", "       E                   E       ", "      EE                   EE      ", "      EE                   EE      ", "     EE                     EE     ", "    EEE       XD   DX       EEE    ", "   EEE        XD   DX        EEE   ", "  EE          XD   DX          EE  ", "FFF         FFFDDDDDFFF         FFF", "AAAAAAAA    AAAXXXXXAAA    AAAAAAAA" },
                {"               F D F               ", "                 D                 ", "                 D                 ", "                 D                 ", "                 D                 ", "                 D                 ", "              F  D  F              ", "                 D                 ", "            D    D    D            ", "            D    D    D            ", "            D    D    D            ", "            D    D    D            ", "            D    D    D            ", "            D    D    D            ", "            D    D    D            ", "           DD    D    DD           ", "           D     D     D           ", "           D     D     D           ", "           D   F D F   D           ", "           D     C     D           ", "           D     C     D           ", "           D     C     D           ", "           D     C     D           ", "          DD     C     DD          ", "          D      C      D          ", "          D      C      D          ", "          D      C      D          ", "         DD      C      DD         ", "         D     FDCDF     D         ", "         D      DCD      D         ", "        DD      DCD      DD        ", "        D       DCD       D        ", "        D       DCD       D        ", "       DD      DDCDD      DD       ", "       D       D C D       D       ", "       D       D C D       D       ", "      DD       D C D       DD      ", "      D        D C D        D      ", "     DD MM     XDCDX     MM DD     ", "    DD  MI     XDCDX     IM  DD    ", " DDDD   MM     XDCDX     MM   DDDD ", "FFFD    MMFFFFFDDDDDFFFFFMM    DFFF", "AAAAAAAAMM  AAAXXXXXAAA  MMAAAAAAAA" },
                {"                FFF                ", "                 E                 ", "                 E                 ", "                 E                 ", "                 E                 ", "                 E                 ", "               F   F               ", "              E     E              ", "              E     E              ", "              E     E              ", "              E     E              ", "              E     E              ", "              E     E              ", "              E     E              ", "              E     E              ", "              E     E              ", "                                   ", "                                   ", "                FFF                ", "                                   ", "                                   ", "            H         H            ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                FFF                ", "                                   ", "                                   ", "                                   ", "                                   ", "       H                   H       ", "                                   ", "                                   ", "                                   ", "                                   ", "                XXX                ", "                XXX                ", "  D             XXX             D  ", " FFF        FFFFFFFFFFF        FFF ", " AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                FFF                ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "             E       E             ", "             E       E             ", "             E       E             ", "             E       E             ", "             E       E             ", "             E       E             ", "             E       E             ", "            HE       EH            ", "             E       E             ", "             E       E             ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "        H                 H        ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "  D                             D  ", " FFF         FFFFFFFFF         FFF ", " AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                E E                ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "             HH     HH             ", "            E         E            ", "            E         E            ", "            E         E            ", "            E         E            ", "            E         E            ", "            E         E            ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "        H                 H        ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "  D                             D  ", " FFF          FFFFFFF          FFF ", " AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                E E                ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "                                   ", "                                   ", "           E           E           ", "           E           E           ", "           E           E           ", "           E           E           ", "           E           E           ", "                                   ", "                                   ", "         H               H         ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "   D                           D   ", "  FFF          F F F          FFF  ", "  AAAAAAAAAAAAA     AAAAAAAAAAAAA  " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                E E                ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "          E             E          ", "          E             E          ", "          E             E          ", "          E             E          ", "          E             E          ", "         HE             EH         ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "   D                           D   ", "  FFF          F F F          FFF  ", "  AAAAAAAAAAAAA     AAAAAAAAAAAAA  " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                E E                ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "                                   ", "         E               E         ", "         EHH           HHE         ", "         E               E         ", "         E               E         ", "         E               E         ", "         E               E         ", "         E     M M M     E         ", "         E     I I I     E         ", "         E     M M M     E         ", "   FF    E     M M M     E    FF   ", "   AAAAAAAAAAAAM M MAAAAAAAAAAAA   " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                E E                ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "            HH DE ED HH            ", "                                   ", "                                   ", "                                   ", "                                   ", "               M M M               ", "               M M M               ", "               M M M               ", "               M M M               ", "   AAAAAAAAAAAAM M MAAAAAAAAAAAA   " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                E E                ", "              HDE EDH              ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "    AAAAAAAAAAAAAAAAAAAAAAAAAAA    " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                E E                ", "               DE ED               ", "               DE ED               ", "               DE ED               ", "                                   ", "                                   ", "                                   ", "     AAAAAAAAAAAAAAAAAAAAAAAAA     " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                E E                ", "               DE ED               ", "               DE ED               ", "                                   ", "                                   ", "      AAAAAAAAAAAAAAAAAAAAAAA      " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                E E                ", "               DE ED               ", "               D   D               ", "         FFF           FFF         ", "       AAAAAAAAAAAAAAAAAAAAA       " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                E E                ", "          DD   DE ED   DD          ", "         FFFFFFD   DFFFFFF         ", "        AAAAAAAAAAAAAAAAAAA        " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "            DDDDE EDDDD            ", "          FFFFFFF FFFFFFF          ", "          AAAAAAAAAAAAAAA          " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "               D   D               ", "            FFFFF FFFFF            ", "            AAAAAAAAAAA            " },
                {"                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "                                   ", "               FF FF               ", "               AAAAA               " }
            })
            .addShape(STRUCTURE_PIECE_EXTENDED, new String[][]{
                {"                                               ", "                                               ", "                                               ", "                    FFFFFFF                    ", "                    AAAAAAA                    "},
                {"                     M M M                     ", "                     M M M                     ", "                     M M M                     ", "                   FFM M MFF                   ", "                 AAAAM M MAAAA                 "},
                {"                     M M M                     ", "                     I I I                     ", "                     M M M                     ", "                   FFM M MFF                   ", "              AAAAAAAM M MAAAAAAA              "},
                {"                                               ", "                                               ", "                                               ", "                   FFF F FFF                   ", "            AAAAAAAAAA   AAAAAAAAAA            "},
                {"                                               ", "                                               ", "                                               ", "                  FFFF F FFFF                  ", "          AAAA   AAAAA   AAAAA   AAAA          "},
                {"                                               ", "                                               ", "                                               ", "                  FFFF F FFFF                  ", "        AAAA     AAAAA   AAAAA     AAAA        "},
                {"                                               ", "                                               ", "                                               ", "                  FFFFFFFFFFF                  ", "       AAA      AAAAAAAAAAAAAAA      AAA       "},
                {"                                               ", "                                               ", "                                               ", "                                               ", "      AAA       AA           AA       AAA      "},
                {"                                               ", "                                               ", "                                               ", "                                               ", "     AAA                               AAA     "},
                {"                                               ", "                                               ", "                                               ", "                                               ", "     AA                                 AA     "},
                {"                                               ", "                                               ", "                                               ", "                                               ", "    AA                                   AA    "},
                {"                                               ", "                                               ", "                                               ", "                                               ", "    AA                                   AA    "},
                {"                                               ", "                                               ", "                                               ", "                                               ", "   AA                                     AA   "},
                {"                                               ", "                                               ", "                                               ", "                                               ", "   AA                                     AA   "},
                {"                                               ", "                                               ", "                                               ", "                                               ", "  AA                                       AA  "},
                {"                                               ", "                                               ", "                                               ", "                                               ", "  AA                                       AA  "},
                {"                                               ", "                                               ", "                                               ", "                                               ", "  AA  AA                               AA  AA  "},
                {"                                               ", "                                               ", "                                               ", "                                               ", " AAAAAAA                               AAAAAAA "},
                {"                                               ", "                                               ", "                                               ", "    FFF                                 FFF    ", " AAAAAA                                 AAAAAA "},
                {"                                               ", "                                               ", "                                               ", " FFFFFF                                 FFFFFF ", " AAAAAA                                 AAAAAA "},
                {"                                               ", "                                               ", "                                               ", "FFFFFFF                                 FFFFFFF", "AAAAAAA                                 AAAAAAA"},
                {" MM                                         MM ", " MI                                         IM ", " MM                                         MM ", "FMMFFFF                                 FFFFMMF", "AMMAAAA                                 AAAAMMA"},
                {"                                               ", "                                               ", "                                               ", "F     F                                 F     F", "A     A                                 A     A"},
                {" MM                                         MM ", " MI                                         IM ", " MM                                         MM ", "FMMFFFF                                 FFFFMMF", "AMM   A                                 A   MMA"},
                {"                                               ", "                                               ", "                                               ", "F     F                                 F     F", "A     A                                 A     A"},
                {" MM                                         MM ", " MI                                         IM ", " MM                                         MM ", "FMMFFFF                                 FFFFMMF", "AMMAAAA                                 AAAAMMA"},
                {"                                               ", "                                               ", "                                               ", "FFFFFFF                                 FFFFFFF", "AAAAAAA                                 AAAAAAA"},
                {"                                               ", "                                               ", "                                               ", " FFFFFF                                 FFFFFF ", " AAAAAA                                 AAAAAA "},
                {"                                               ", "                                               ", "                                               ", "    FFF                                 FFF    ", " AAAAAA                                 AAAAAA "},
                {"                                               ", "                                               ", "                                               ", "                                               ", " AAAAAAA                               AAAAAAA "},
                {"                                               ", "                                               ", "                                               ", "                                               ", "  AA  AA                               AA  AA  "},
                {"                                               ", "                                               ", "                                               ", "                                               ", "  AA                                       AA  "},
                {"                                               ", "                                               ", "                                               ", "                                               ", "  AA                                       AA  "},
                {"                                               ", "                                               ", "                                               ", "                                               ", "   AA                                     AA   "},
                {"                                               ", "                                               ", "                                               ", "                                               ", "   AA                                     AA   "},
                {"                                               ", "                                               ", "                                               ", "                                               ", "    AA                                   AA    "},
                {"                                               ", "                                               ", "                                               ", "                                               ", "    AA                                   AA    "},
                {"                                               ", "                                               ", "                                               ", "                                               ", "     AA                                 AA     "},
                {"                                               ", "                                               ", "                                               ", "                                               ", "     AAA                               AAA     "},
                {"                                               ", "                                               ", "                                               ", "                                               ", "      AAA       AA           AA       AAA      "},
                {"                                               ", "                                               ", "                                               ", "                  FFFFFFFFFFF                  ", "       AAA      AAAAAAAAAAAAAAA      AAA       "},
                {"                                               ", "                                               ", "                                               ", "                  FFFF F FFFF                  ", "        AAAA     AAAAA   AAAAA     AAAA        "},
                {"                                               ", "                                               ", "                                               ", "                  FFFF F FFFF                  ", "          AAAA   AAAAA   AAAAA   AAAA          "},
                {"                                               ", "                                               ", "                                               ", "                   FFF F FFF                   ", "            AAAAAAAAAA   AAAAAAAAAA            "},
                {"                     M M M                     ", "                     I I I                     ", "                     M M M                     ", "                   FFM M MFF                   ", "              AAAAAAAM M MAAAAAAA              "},
                {"                     M M M                     ", "                     M M M                     ", "                     M M M                     ", "                   FFM M MFF                   ", "                 AAAAM M MAAAA                 "},
                {"                                               ", "                                               ", "                                               ", "                    FFFFFFF                    ", "                    AAAAAAA                    "}
            })
            .addElement(
                'E', StructureUtility.ofBlock(GregTechAPI.sBlockCasingsSE, 1)) // Support Structure
            .addElement('B', ElevatorUtil.ofBlockAdder(TileEntitySpaceElevator::addCable, GregTechAPI.sSpaceElevatorCable, 0))
            .addElement(
                'X',
                classicHatches(CASING_INDEX_BASE, 1, GregTechAPI.sBlockCasingsSE, 0))
            .addElement(
                'M',
                HatchElementBuilder.<TileEntitySpaceElevator>builder()
                    .atLeast(ImmutableMap.of(ElevatorHatchElement.IgnoredHatch, 0))
                    .casingIndex(CASING_INDEX_BASE)
                    .hint(3)
                    .buildAndChain(GregTechAPI.sBlockCasingsSE, 0))
            .addElement('H', GTStructureUtility.ofFrame(Materials.Neutronium)) // Neutronium frame boxes
            .addElement('F', StructureUtility.ofBlock(GregTechAPI.sBlockCasingsSE, 2)) // Internal Structure
            .addElement(
                'C',
                GTStructureChannels.SE_MOTOR.use(StructureUtility.ofBlocksTiered(
                    ElevatorUtil.motorTierConverter(),
                    ElevatorUtil.getMotorTiers(),
                    0,
                    TileEntitySpaceElevator::setMotorTier,
                    TileEntitySpaceElevator::getMotorTier))) // Motors
            .addElement('A', StructureUtility.ofBlock(GregTechAPI.sBlockCasingsDyson, 9)) // Concrete
            .addElement('D', StructureUtility.ofBlock(GregTechAPI.sBlockCasingsSE, 0)) // Base Casing
            .addElement(
                'I',
                HatchElementBuilder.<TileEntitySpaceElevator>builder()
                    .atLeast(ElevatorUtil.ProjectModuleElement.ProjectModule)
                    .casingIndex(CASING_INDEX_BASE)
                    .hint(2)
                    .buildAndChain(GregTechAPI.sBlockCasingsSE, 0)) // Base Casing or project module
            .build();
    // spotless:on

    public enum ElevatorHatchElement implements IHatchElement<TileEntitySpaceElevator> {

        // Hatches are allowed in the module base slots, but the elevator ignores these for its base operation,
        // so we need a custom adder to not add them to our hatch lists
        IgnoredHatch("GT5U.MBTT.IgnoredHatch", TileEntitySpaceElevator::ignoreAndAcceptHatch, MTEHatch.class) {

            @Override
            public long count(TileEntitySpaceElevator tileEntity) {
                return 0;
            }
        };

        private final String name;

        private final List<Class<? extends IMetaTileEntity>> mteClasses;
        private final IGTHatchAdder<TileEntitySpaceElevator> adder;

        @SafeVarargs
        ElevatorHatchElement(String name, IGTHatchAdder<TileEntitySpaceElevator> adder,
            Class<? extends IMetaTileEntity>... mteClasses) {
            this.mteClasses = Collections.unmodifiableList(Arrays.asList(mteClasses));
            this.adder = adder;
            this.name = name;
        }

        @Override
        public List<? extends Class<? extends IMetaTileEntity>> mteClasses() {
            return mteClasses;
        }

        @Override
        public IGTHatchAdder<? super TileEntitySpaceElevator> adder() {
            return adder;
        }

        @Override
        public String getDisplayName() {
            return StatCollector.translateToLocal(name);
        }

        @Override
        public String getDescriptionLangKey() {
            return name;
        }
    }

    public boolean ignoreAndAcceptHatch(IGregTechTileEntity mte, int aBaseCasingIndex) {
        if (mte == null) return false;
        IMetaTileEntity aMetaTileEntity = mte.getMetaTileEntity();
        if (aMetaTileEntity instanceof MTEHatch hatch) {
            hatch.updateTexture(aBaseCasingIndex);
            return true;
        }
        return false;
    }

    // endregion

    /**
     * Create a new Space Elevator
     *
     * @param aID           ID of the controller
     * @param aName         Name of the controller
     * @param aNameRegional Localized name of the controller
     */
    public TileEntitySpaceElevator(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
        useLongPower = true;
    }

    /**
     * Create a new Space Elevator
     *
     * @param aName Name of the controller
     */
    protected TileEntitySpaceElevator(String aName) {
        super(aName);
        useLongPower = true;
    }

    /**
     * Get a new meta tile entity of this controller
     *
     * @param aTileEntity this
     * @return New meta tile entity
     */
    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new TileEntitySpaceElevator(this.mName);
    }

    /**
     * Load the controller data from NBT
     *
     * @param aNBT NBT data containing information
     */
    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        motorTier = aNBT.getInteger("motorTier");
        isExtensionEnabled = aNBT.getBoolean(EXTENSION_ENABLED_KEY);
        super.loadNBTData(aNBT);
    }

    /**
     * Save the controller data to NBT
     *
     * @param aNBT NBT data to which will be saved
     */
    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        aNBT.setInteger("motorTier", motorTier);
        aNBT.setBoolean(EXTENSION_ENABLED_KEY, isExtensionEnabled);
        super.saveNBTData(aNBT);
    }

    @Override
    public String getCopiedDataIdentifier(EntityPlayer player) {
        return COPY_PASTE_IDENTIFIER;
    }

    @Override
    public NBTTagCompound getCopiedData(EntityPlayer player) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("type", COPY_PASTE_IDENTIFIER);
        tag.setBoolean(EXTENSION_ENABLED_KEY, isExtensionEnabled);
        return tag;
    }

    @Override
    public boolean pasteCopiedData(EntityPlayer player, @Nullable NBTTagCompound nbt) {
        if (!hasElevatorConfiguration(nbt)) return false;

        boolean extensionEnabled = nbt.getBoolean(EXTENSION_ENABLED_KEY);
        if (isExtensionEnabled != extensionEnabled) {
            isExtensionEnabled = extensionEnabled;
            onMachineBlockUpdate();
        }
        return true;
    }

    private static boolean hasElevatorConfiguration(@Nullable NBTTagCompound tag) {
        return tag != null && COPY_PASTE_IDENTIFIER.equals(tag.getString("type"))
            && tag.hasKey(EXTENSION_ENABLED_KEY, TAG_BYTE);
    }

    @Override
    public void onLeftclick(IGregTechTileEntity baseTile, EntityPlayer player) {
        ItemStack heldItem = player.getHeldItem();
        if (ItemList.Tool_DataStick.isStackEqual(heldItem, false, true)) {
            if (baseTile.isServerSide()) {
                DataStickDisplay.write(heldItem, getCopiedData(player), "machine_config", getStackForm(1));
                player.addChatMessage(new ChatComponentTranslation("GT5U.gui.text.data_stick.saved"));
            }
        } else if (ItemList.Tool_DataOrb.isStackEqual(heldItem, false, true)) {
            if (baseTile.isServerSide() && saveElevatorConfigurationToOrb(player)) {
                player.addChatMessage(new ChatComponentTranslation("GT5U.MULTI_MACHINE_CONFIG.SAVE"));
            }
        } else {
            super.onLeftclick(baseTile, player);
        }
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity baseTile, EntityPlayer player) {
        ItemStack heldItem = player.getHeldItem();
        if (ItemList.Tool_DataStick.isStackEqual(heldItem, false, true)
            && hasElevatorConfiguration(heldItem.getTagCompound())) {
            if (baseTile.isServerSide() && pasteCopiedData(player, heldItem.getTagCompound())) {
                player.addChatMessage(new ChatComponentTranslation("GT5U.gui.text.data_stick.loaded"));
            }
            return true;
        }
        if (GTUtil.hasMultiblockInputConfiguration(heldItem) && heldItem.getTagCompound()
            .hasKey(COPY_PASTE_IDENTIFIER)) {
            if (baseTile.isServerSide()) {
                boolean loaded = loadElevatorConfigurationFromOrb(player, heldItem.getTagCompound());
                player.addChatMessage(
                    new ChatComponentTranslation(
                        loaded ? "GT5U.MULTI_MACHINE_CONFIG.LOAD" : "GT5U.MULTI_MACHINE_CONFIG.LOAD.FAIL"));
            }
            return true;
        }
        return super.onRightclick(baseTile, player);
    }

    private boolean saveElevatorConfigurationToOrb(EntityPlayer player) {
        NBTTagList dataInput = GTUtil.saveConfigurationToDataStick(player, eInputData);
        NBTTagList maintenance = GTUtil.saveConfigurationToDataStick(player, mMaintenanceHatches);
        if (dataInput == null || maintenance == null) return false;

        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag(COPY_PASTE_IDENTIFIER, getCopiedData(player));
        tag.setTag(DATA_INPUT_HATCHES_KEY, dataInput);
        tag.setTag(MAINTENANCE_HATCHES_KEY, maintenance);
        return GTUtil
            .saveMultiblockInputConfiguration(this, player, tag, 1 + dataInput.tagCount() + maintenance.tagCount());
    }

    private boolean loadElevatorConfigurationFromOrb(EntityPlayer player, NBTTagCompound tag) {
        NBTTagCompound elevatorData = tag.getCompoundTag(COPY_PASTE_IDENTIFIER);
        return hasElevatorConfiguration(elevatorData) && GTUtil.loadMultiblockInputConfiguration(this, player)
            && GTUtil.loadCompatibleHatchConfiguration(
                tag.getTagList(DATA_INPUT_HATCHES_KEY, TAG_COMPOUND),
                player,
                eInputData)
            && GTUtil.loadCompatibleHatchConfiguration(
                tag.getTagList(MAINTENANCE_HATCHES_KEY, TAG_COMPOUND),
                player,
                mMaintenanceHatches)
            && pasteCopiedData(player, elevatorData);
    }

    /**
     * Get the size of the internal energy buffer
     *
     * @return Size of the internal energy buffer
     */
    @Override
    public long maxEUStore() {
        return INTERNAL_BUFFER_MULTIPLIER * super.maxEUStore();
    }

    /**
     * Get the number of installed project modules
     *
     * @return Number of installed project modules
     */
    public int getNumberOfModules() {
        return mProjectModuleHatches != null ? mProjectModuleHatches.size() : 0;
    }

    /**
     * @return True if the elevator has data input hatches, else false
     */
    public boolean hasDataHatches() {
        return !eInputData.isEmpty();
    }

    /**
     * Get the chunk X coordinate in which the controller resides
     *
     * @return Chunk X coordinate
     */
    public int getChunkX() {
        return getBaseMetaTileEntity().getXCoord() >> 4;
    }

    /**
     * Get the chunk Z coordinate in which the controller resides
     *
     * @return Chunk Z coordinate
     */
    public int getChunkZ() {
        return getBaseMetaTileEntity().getZCoord() >> 4;
    }

    // region Structure

    /**
     * Get the structure of the Space Elevator
     *
     * @return Structure definition
     */
    @Override
    public IStructureDefinition<? extends TTMultiblockBase> getStructure_EM() {
        return STRUCTURE_DEFINITION;
    }

    /**
     * Get possible alignments of this controller
     *
     * @return List of alignments that are possible or denied
     */
    @Override
    public IAlignmentLimits getAlignmentLimits() {
        // The elevator should only be buildable upright
        return IAlignmentLimits.Builder.allowAll()
            .deny(ForgeDirection.DOWN)
            .deny(ForgeDirection.UP)
            .deny(Rotation.UPSIDE_DOWN)
            .deny(Rotation.CLOCKWISE)
            .deny(Rotation.COUNTER_CLOCKWISE)
            .build();
    }

    /**
     * Construct the structure of Space Elevator
     *
     * @param stackSize Hologram projector item stack
     * @param hintsOnly Should only hints be displayed?
     */
    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            hintsOnly,
            STRUCTURE_PIECE_MAIN_HOR_OFFSET,
            STRUCTURE_PIECE_MAIN_VERT_OFFSET,
            STRUCTURE_PIECE_MAIN_DEPTH_OFFSET);
        if (isExtensionEnabled) {
            buildPiece(
                STRUCTURE_PIECE_EXTENDED,
                stackSize,
                hintsOnly,
                STRUCTURE_PIECE_EXTENDED_HOR_OFFSET,
                STRUCTURE_PIECE_EXTENDED_VERT_OFFSET,
                STRUCTURE_PIECE_EXTENDED_DEPTH_OFFSET);
        }
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        int consumedBudget = survivalBuildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            STRUCTURE_PIECE_MAIN_HOR_OFFSET,
            STRUCTURE_PIECE_MAIN_VERT_OFFSET,
            STRUCTURE_PIECE_MAIN_DEPTH_OFFSET,
            elementBudget,
            env,
            false,
            true);
        if (isExtensionEnabled) {
            consumedBudget += survivalBuildPiece(
                STRUCTURE_PIECE_EXTENDED,
                stackSize,
                STRUCTURE_PIECE_EXTENDED_HOR_OFFSET,
                STRUCTURE_PIECE_EXTENDED_VERT_OFFSET,
                STRUCTURE_PIECE_EXTENDED_DEPTH_OFFSET,
                elementBudget,
                env,
                false,
                true);
        }
        return consumedBudget;
    }

    /**
     * Check if the structure of this machine is valid
     *
     * @param aBaseMetaTileEntity This
     * @param aStack              Item stack present in the controller GUI
     * @return True if valid, else false
     */
    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        mProjectModuleHatches.clear();
        elevatorCable = null;
        motorTier = 0;
        // Check structure
        if (!checkPiece(
            STRUCTURE_PIECE_MAIN,
            STRUCTURE_PIECE_MAIN_HOR_OFFSET,
            STRUCTURE_PIECE_MAIN_VERT_OFFSET,
            STRUCTURE_PIECE_MAIN_DEPTH_OFFSET,
            errors)) {
            if (elevatorCable != null) {
                elevatorCable.setShouldRender(false);
            }
            return;
        }
        if (motorTier > 2 && isExtensionEnabled) {
            if (!checkPiece(
                STRUCTURE_PIECE_EXTENDED,
                STRUCTURE_PIECE_EXTENDED_HOR_OFFSET,
                STRUCTURE_PIECE_EXTENDED_VERT_OFFSET,
                STRUCTURE_PIECE_EXTENDED_DEPTH_OFFSET,
                errors)) {
                if (elevatorCable != null) {
                    elevatorCable.setShouldRender(false);
                }
                return;
            }
        }
        // Check if the allowed module amount is exceeded. Motor tier 5 unlocks all module slots
        if (ElevatorUtil.getModuleSlotsUnlocked(motorTier) < mProjectModuleHatches.size()) {
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.spelv_module_exceed"));
        }
        if (elevatorCable != null) {
            elevatorCable.setShouldRender(errors.isEmpty());
        }
    }

    /**
     * Add a project module to the module list
     *
     * @param aTileEntity      Project module
     * @param aBaseCasingIndex Index of the casing texture it should take
     * @return True if input entity is a valid module and could be added, else false
     */
    public boolean addProjectModuleToMachineList(IGregTechTileEntity aTileEntity, int aBaseCasingIndex) {
        if (aTileEntity == null) {
            return false;
        }
        IMetaTileEntity aMetaTileEntity = aTileEntity.getMetaTileEntity();
        if (aMetaTileEntity == null) {
            return false;
        }
        if (aMetaTileEntity instanceof TileEntityModuleBase) {
            return mProjectModuleHatches.add((TileEntityModuleBase) aMetaTileEntity);
        }
        return false;
    }

    /**
     * Add the cable block the elevator
     *
     * @param block            Cable block
     * @param aBaseCasingIndex Index of the casing texture it should take
     * @param world            World that the block is in
     * @param x                X coordinate of the block
     * @param y                Y coordinate of the block
     * @param z                Z coordinate of the block
     * @return True if block is valid, else false
     */
    public boolean addCable(Block block, int aBaseCasingIndex, World world, int x, int y, int z) {
        // Check if the cable block is valid and can see the sky
        if (block != GregTechAPI.sSpaceElevatorCable || world == null) {
            return false;
        }
        if (!world.canBlockSeeTheSky(x, y + 1, z)) {
            return false;
        }

        TileEntity te = world.getTileEntity(x, y, z);

        if (te instanceof TileEntitySpaceElevatorCable) {
            elevatorCable = (TileEntitySpaceElevatorCable) te;
            return true;
        }

        return false;
    }

    /**
     * Set the motor tier of the elevator
     *
     * @param tier Tier to be set
     */
    public void setMotorTier(int tier) {
        motorTier = tier;
    }

    /**
     * Get the current motor tier of the elevator
     *
     * @return Motor tier of the elevator
     */
    public int getMotorTier() {
        return motorTier;
    }

    /**
     * Callback that will be invoked when the controller is removed
     */
    @Override
    public void onRemoval() {
        if (elevatorCable != null) {
            elevatorCable.setShouldRender(false);
        }
        if (mProjectModuleHatches != null && !mProjectModuleHatches.isEmpty()) {
            for (TileEntityModuleBase projectModule : mProjectModuleHatches) {
                projectModule.disconnect();
            }
        }
        super.onRemoval();
    }

    /**
     * Callback that will be invoked on post tick
     *
     * @param aBaseMetaTileEntity This
     * @param aTick               Tick
     */
    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);
        if (aBaseMetaTileEntity.isServerSide()) {
            if (aTick == 1) {
                SpaceProjectManager.checkOrCreateTeam(aBaseMetaTileEntity.getOwnerUuid());
            }

            if (aBaseMetaTileEntity.isAllowedToWork()) {
                if (elevatorCable != null && IGConfig.spaceElevator.isCableRenderingEnabled
                    && elevatorCable.getAnimation() == TileEntitySpaceElevatorCable.ClimberAnimation.NO_ANIMATION
                    && aTick % 2000 == 0) {
                    elevatorCable.startAnimation(TileEntitySpaceElevatorCable.ClimberAnimation.DELIVER_ANIMATION);
                }

                // Charge project modules
                if (aTick % MODULE_CHARGE_INTERVAL == 0) {
                    List<TileEntityModuleBase> chargeableModules = new ArrayList<>();
                    for (TileEntityModuleBase projectModule : mProjectModuleHatches) {
                        if (projectModule.getNeededMotorTier() > motorTier) {
                            continue;
                        }
                        // Unformed modules still need to be connected so they can run their own structure check
                        projectModule.connect(this);
                        if (projectModule.mMachine) {
                            chargeableModules.add(projectModule);
                        }
                    }
                    if (!chargeableModules.isEmpty()) {
                        long tEnergy = getEUVar() / chargeableModules.size() * MODULE_CHARGE_INTERVAL;
                        for (TileEntityModuleBase projectModule : chargeableModules) {
                            long tAvailableEnergy = getEUVar();
                            if (tAvailableEnergy > 0) {
                                setEUVar(
                                    Math.max(
                                        0,
                                        tAvailableEnergy
                                            - projectModule.increaseStoredEU(Math.min(tEnergy, tAvailableEnergy))));
                            }
                        }
                    }
                }
            } else {
                if (!mProjectModuleHatches.isEmpty()) {
                    for (TileEntityModuleBase projectModule : mProjectModuleHatches) {
                        projectModule.disconnect();
                    }
                }
            }
            if (mEfficiency < 0) mEfficiency = 0;
            fixAllIssues();
        }
    }

    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.TECTECH_MACHINES_FX_WHOOUM;
    }

    // endregion

    // region Recipe

    /**
     * Keep the machine going if enabled, it won't execute any recipes
     *
     * @return True if enabled, else false
     */
    @Override
    public @NotNull CheckRecipeResult checkProcessing_EM() {
        if (getBaseMetaTileEntity().isAllowedToWork()) {
            mEfficiencyIncrease = 10000;
            mMaxProgresstime = 20;
            return CheckRecipeResultRegistry.SUCCESSFUL;
        }

        mEfficiencyIncrease = 0;
        mMaxProgresstime = 0;
        return CheckRecipeResultRegistry.NO_RECIPE;
    }

    // endregion

    // region Client

    /**
     * Create the tooltip of this controller
     *
     * @return Tooltip builder
     */
    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.blockmachines.multimachine.ig.elevator.name"));
        if (TooltipUtil.elevatorLoreText != null) tt.addInfo(ITALIC + TooltipUtil.elevatorLoreText);
        // spotless:off
        tt.addMarkdown(
                new ResourceLocation("gregtech", "space/elevator"),
                ImmutableMap.<String, Object>builder()
                    .put("baseModuleCapacity", BASE_MODULE_CAPACITY)
                    .put("expandedModuleCapacity", EXPANDED_MODULE_CAPACITY)
                    .put("maxModulesMk1", MAX_MODULES_MK1)
                    .put("maxModulesMk2", MAX_MODULES_MK2)
                    .put("maxModulesMk3", MAX_MODULES_MK3)
                    .put("maxModulesMk4", MAX_MODULES_MK4)
                    .put("maxModulesMk5", MAX_MODULES_MK5)
                    .build())
            .addSupportAny()
            .beginVariableStructureBlock(35, 47, 48, 48, 35, 47, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_of_central_column_4th_layer"))
            .addCasing("620", StatCollector.translateToLocal("gt.blockcasings.ig.1.name"), false)
            .addCasing("88", StatCollector.translateToLocal("ig.elevator.structure.Motor"), true)
            .addCasing("56", StatCollector.translateToLocal("ig.elevator.structure.FrameNeutronium"), false)
            .addCasing("1", StatCollector.translateToLocal("gt.blockcasings.ig.cable.name"), false)
            .addMiscHatch("0+", StatCollector.translateToLocal("ig.elevator.structure.DataInputHatch"), StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_center_casing"), 1)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_center_casing"), 1)
            .addInputHatch("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_center_casing"), 1)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Structure.Base"))
            .addCasing("800", StatCollector.translateToLocal("tile.DysonSwarmFloor.name"), false)
            .addCasing("593-783", StatCollector.translateToLocal("gt.blockcasings.ig.0.name"), false)
            .addCasing("360", StatCollector.translateToLocal("gt.blockcasings.ig.2.name"), false)
            .addMiscHatch("0-12", StatCollector.translateToLocal("gt.blockmachines.module.name"), StatCollector.translateToLocal("gt.mbtt.structure.surrounding_central_column"), 2)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Tiers.Extended"))
            .addCasing("1232", StatCollector.translateToLocal("tile.DysonSwarmFloor.name"), false)
            .addCasing("593-903", StatCollector.translateToLocal("gt.blockcasings.ig.0.name"), false)
            .addCasing("548", StatCollector.translateToLocal("gt.blockcasings.ig.2.name"), false)
            .addMiscHatch("0-24", StatCollector.translateToLocal("gt.blockmachines.module.name"), StatCollector.translateToLocal("gt.mbtt.structure.surrounding_central_column"), 2)
            .addStructureInfo("")
            .addStructureFooter(StatCollector.translateToLocal("ig.elevator.structure.SwitchToExtended"))
            .addSubChannel(GTStructureChannels.SE_MOTOR)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    /**
     * Get the texture of this controller
     *
     * @param aBaseMetaTileEntity This
     * @param side                Side for which the texture will be gotten
     * @param facing              Facing side of the controller
     * @param colorIndex          Color index
     * @param aActive             Flag if the controller is active
     * @param aRedstone           Flag if Redstone is present
     * @return Texture array of this controller
     */
    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean aActive, boolean aRedstone) {
        if (side == facing) {
            return new ITexture[] { Textures.BlockIcons.getCasingTextureForId(CASING_INDEX_BASE),
                new TTRenderedExtendedFacingTexture(aActive ? TTMultiblockBase.ScreenON : TTMultiblockBase.ScreenOFF) };
        }
        return new ITexture[] { Textures.BlockIcons.getCasingTextureForId(CASING_INDEX_BASE) };
    }
    // endregion

    // region Misc

    /**
     * Get the information data of this controller
     *
     * @return String, that contains the provided information data
     */
    @Override
    public String[] getInfoData() {
        return new String[] { "ig.infodata.hdr.operational_data",
            getRepairStatus() == getIdealStatus() ? "ig.infodata.maintenance.ok" : "ig.infodata.maintenance.problems",
            "---------------------------------------------" };
    }

    /**
     * @return True as the elevator doesn't have maintenance issues
     */
    @Override
    public boolean doRandomMaintenanceDamage() {
        return true;
    }

    /**
     * @return Whether to bind the inventory in the GUI or not
     */
    @Override
    public boolean doesBindPlayerInventory() {
        return false;
    }

    /**
     * Add the logo to this GUI
     *
     * @param builder Used GUI builder
     */
    @Override
    public void addGregTechLogo(ModularWindow.Builder builder) {
        builder.widget(
            new DrawableWidget().setDrawable(IG_UITextures.PICTURE_ELEVATOR_LOGO_DARK)
                .setSize(18, 18)
                .setPos(150, 154));
    }

    /**
     * Draw the GUI texts
     *
     * @param screenElements Elements that contain the text
     * @param inventorySlot  Controller slot
     */
    @Override
    protected void drawTexts(DynamicPositionedColumn screenElements, SlotWidget inventorySlot) {
        screenElements.setSynced(false)
            .setSpace(0);

        screenElements
            .widget(
                new TextWidget(StatCollector.translateToLocal("GT5U.gui.multimachine.incomplete_structure"))
                    .setDefaultColor(COLOR_TEXT_WHITE.get())
                    .setEnabled(widget -> !mMachine))
            .widget(new FakeSyncWidget.BooleanSyncer(() -> mMachine, val -> mMachine = val));

        screenElements.widget(
            new TextWidget(StatCollector.translateToLocal("gt.blockmachines.multimachine.ig.elevator.gui.ready"))
                .setDefaultColor(COLOR_TEXT_WHITE.get())
                .setEnabled(widget -> mMachine));

        screenElements
            .widget(
                TextWidget
                    .dynamicString(
                        () -> StatCollector.translateToLocal(
                            "gt.blockmachines.multimachine.ig.elevator.gui.numOfModules") + ": " + getNumberOfModules())
                    .setDefaultColor(COLOR_TEXT_WHITE.get())
                    .setEnabled(widget -> getErrorDisplayID() == 0));
    }

    /**
     * Add UI widgets to this GUI
     *
     * @param builder      Used UI builder
     * @param buildContext Build context
     */
    @Override
    public void addUIWidgets(ModularWindow.Builder builder, UIBuildContext buildContext) {
        super.addUIWidgets(builder, buildContext);

        // Extension button
        builder.widget(
            new CycleButtonWidget().setToggle(() -> isExtensionEnabled, val -> isExtensionEnabled = val)
                .setPlayClickSound(true)
                .setTextureGetter(
                    (state) -> state > 0 ? IG_UITextures.OVERLAY_BUTTON_SPACE_ELEVATOR_EXTENSION_ENABLED
                        : IG_UITextures.OVERLAY_BUTTON_SPACE_ELEVATOR_EXTENSION_DISABLED)
                .setPos(115, 155)
                .setSize(16, 16)
                .addTooltip(StatCollector.translateToLocal("ig.button.extension"))
                .setTooltipShowUpDelay(TOOLTIP_DELAY));

        if (Mods.GalacticraftCore.isModLoaded()) {
            addTeleportationButton(builder);
        }

        // Open contributor window button
        builder.widget(new ButtonWidget().setOnClick((clickData, widget) -> {
            if (!widget.getContext()
                .isClient()) {
                widget.getContext()
                    .openSyncedWindow(CONTRIBUTORS_WINDOW_ID);
            }
        })
            .addTooltip(StatCollector.translateToLocal("ig.structure.contributors"))
            .setBackground(ModularUITextures.ICON_INFO)
            .setPos(133, 155)
            .setSize(16, 16));

        // Contributor window
        buildContext.addSyncedWindow(CONTRIBUTORS_WINDOW_ID, (player) -> {
            DynamicPositionedColumn texts = new DynamicPositionedColumn();
            texts.setSynced(false)
                .setSpace(2)
                .setPos(10, 7);

            texts.widget(
                new TextWidget(StatCollector.translateToLocal("ig.structure.contributors"))
                    .setDefaultColor(Color.PURPLE.normal));
            texts.widget(
                new TextWidget(StatCollector.translateToLocal("ig.structure.programming"))
                    .setDefaultColor(Color.PINK.normal));
            texts.widget(new TextWidget("minecraft7771").setDefaultColor(Color.GRAY.bright(1)));
            texts.widget(new TextWidget("BlueWeabo").setDefaultColor(Color.GRAY.bright(1)));
            texts.widget(
                new TextWidget(StatCollector.translateToLocal("ig.structure.design"))
                    .setDefaultColor(Color.PINK.normal));
            texts.widget(new TextWidget("Sampsa").setDefaultColor(Color.GRAY.bright(1)));
            texts.widget(new TextWidget("Jimbno").setDefaultColor(Color.GRAY.bright(1)));
            texts.widget(new TextWidget("Adam").setDefaultColor(Color.GRAY.bright(1)));
            texts.widget(new TextWidget("Baunti").setDefaultColor(Color.GRAY.bright(1)));
            texts.widget(
                new TextWidget(StatCollector.translateToLocal("ig.structure.specialThanks"))
                    .setDefaultColor(Color.PINK.normal));
            texts.widget(new TextWidget("glowredman").setDefaultColor(Color.GRAY.bright(1)));
            texts.widget(new TextWidget("miozune").setDefaultColor(Color.GRAY.bright(1)));

            return ModularWindow.builder(120, 130)
                .setBackground(TecTechUITextures.BACKGROUND_SCREEN_BLUE)
                .widget(
                    ButtonWidget.closeWindowButton(true)
                        .setPos(100, 7))
                .widget(texts)
                .build();
        });
    }

    @Optional.Method(modid = Mods.ModIDs.GALACTICRAFT_CORE)
    private void addTeleportationButton(ModularWindow.Builder builder) {
        // Teleportation button
        builder.widget(new ButtonWidget().setOnClick((clickData, widget) -> {
            if (!widget.getContext()
                .isClient()) {
                if (getBaseMetaTileEntity().isAllowedToWork() && motorTier > 0) {
                    EntityPlayer player = widget.getContext()
                        .getPlayer();
                    if (player instanceof EntityPlayerMP playerBase) {
                        final GCPlayerStats stats = GCPlayerStats.get(playerBase);
                        stats.coordsTeleportedFromX = playerBase.posX;
                        stats.coordsTeleportedFromZ = playerBase.posZ;
                        try {
                            WorldUtil.toCelestialSelection(
                                playerBase,
                                stats,
                                ElevatorUtil.getPlanetaryTravelTier(motorTier),
                                GuiCelestialSelection.MapMode.TELEPORTATION);
                        } catch (final Exception e) {
                            GTNHIntergalactic.LOG.error(e);
                        }
                    }
                }
            }
        })
            .setPlayClickSound(false)
            .setBackground(() -> {
                List<UITexture> ret = new ArrayList<>();
                ret.add(TecTechUITextures.BUTTON_STANDARD_16x16);
                ret.add(IG_UITextures.OVERLAY_BUTTON_PLANET_TELEPORT);
                return ret.toArray(new IDrawable[0]);
            })
            .setPos(174, doesBindPlayerInventory() ? 132 : 156)
            .setSize(16, 16)
            .addTooltip(StatCollector.translateToLocal("ig.button.travel"))
            .setTooltipShowUpDelay(TOOLTIP_DELAY));
    }

    /**
     * @return Safe void button of this GUI
     */
    @Override
    protected ButtonWidget createSafeVoidButton() {
        return null;
    }

    /**
     * Will this machine explode in rain?
     *
     * @return False
     */
    @Override
    public boolean willExplodeInRain() {
        return false;
    }

    // endregion

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    @Override
    public boolean getDefaultHasMaintenanceChecks() {
        return false;
    }

    @Override
    public void onPreviewConstruct(@NotNull ItemStack trigger) {
        if (trigger.stackSize >= 3) {
            isExtensionEnabled = true;
        }
    }

    @Override
    public void onPreviewStructureComplete(@NotNull ItemStack trigger) {
        if (elevatorCable != null) {
            elevatorCable.setShouldRender(false);
        }
    }
}
