package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatFluid;
import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.ExoticEnergy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.Muffler;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_HEARTH;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_HEARTH_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_HEARTH_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_HEARTH_GLOW;
import static gregtech.api.util.GTStructureUtility.activeCoils;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofCoil;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import java.util.List;

import javax.annotation.Nonnull;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentFluid;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import bartworks.common.configs.Configuration;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.casing.Casings;
import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.enums.materials.Materials;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.material.MaterialUtils;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.common.gui.modularui.multiblock.MTEExothermicHearthGui;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.misc.GTStructureChannels;
import gtPlusPlus.xmod.thermalfoundation.fluid.TFFluids;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@IMetaTileEntity.SkipGenerateDescription
public class MTEExothermicHearth extends MTEExtendedPowerMultiBlockBase<MTEExothermicHearth>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final int VERTICAL_OFFSET = 39;
    private static final int HORIZONTAL_OFFSET = 11;
    private static final int DEPTH_OFFSET = 1;
    private static final IStructureDefinition<MTEExothermicHearth> STRUCTURE_DEFINITION = StructureDefinition
        .<MTEExothermicHearth>builder()
        .addShape(
            STRUCTURE_PIECE_MAIN,
            // spotless:off
            transpose(new String[][]{
                {"                       ","                       ","                       ","                       ","                       ","         G   G         ","         G   G         ","         G   G         ","         G   G         ","     GGGGGGGGGGGGG     ","         G   G         ","         G   G         ","         G   G         ","     GGGGGGGGGGGGG     ","         G   G         ","         G   G         ","         G   G         ","         G   G         ","                       ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","         HHHHH         ","      HHH H H HHH      ","     H   GH HG   H     ","    H   FFFFFFF   H    ","    H  FFFFFFFFF  H    ","    H FFFFFFFFFFF H    ","   H GFFFFFFFFFFFG H   ","   HHHFFFFFHFFFFFHHH   ","   H  FFFFHKHFFFF  H   ","   HHHFFFFFHFFFFFHHH   ","   H GFFFFFFFFFFFG H   ","    H FFFFFFFFFFF H    ","    H  FFFFFFFFF  H    ","    H   FFFFFFF   H    ","     H   GH HG   H     ","      HHH H H HHH      ","         HHHHH         ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","         HHHHH         ","      HHHHHHHHHHH      ","     HHHHHHHHHHHHH     ","    HHHHHHHHHHHHHHH    ","    HHHHHDDDDDHHHHH    ","    HHHHD  D  DHHHH    ","   HHHHD   D   DHHHH   ","   HHHHD  DDD  DHHHH   ","   HHHHDDDDDDDDDHHHH   ","   HHHHD  DDD  DHHHH   ","   HHHHD   D   DHHHH   ","    HHHHD  D  DHHHH    ","    HHHHHDDDDDHHHHH    ","    HHHHHHHHHHHHHHH    ","     HHHHHHHHHHHHH     ","      HHHHHHHHHHH      ","         HHHHH         ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","         HHHHH         ","      HHHHHHHHHHH      ","     HHHHHHHHHHHHH     ","    HHHHHHHHHHHHHHH    ","    HHHHH     HHHHH    ","    HHHH       HHHH    ","   HHHH         HHHH   ","   HHHH         HHHH   ","   HHHH    D    HHHH   ","   HHHH         HHHH   ","   HHHH         HHHH   ","    HHHH       HHHH    ","    HHHHH     HHHHH    ","    HHHHHHHHHHHHHHH    ","     HHHHHHHHHHHHH     ","      HHHHHHHHHHH      ","         HHHHH         ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","                       ","         HHHHH         ","        HHEEEHH        ","      FHHE   EHHF      ","      HHE     EHH      ","     HHE       EHH     ","    HHE         EHH    ","    HE           EH    ","    HE     D     EH    ","    HE           EH    ","    HHE         EHH    ","     HHE       EHH     ","      HHE     EHH      ","      FHHE   EHHF      ","        HHEEEHH        ","         HHHHH         ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","                       ","                       ","          EEE          ","      F  E   E  F      ","        E     E        ","       E   C   E       ","      E    C    E      ","     E     C     E     ","     E  CCCDCCC  E     ","     E     C     E     ","      E    C    E      ","       E   C   E       ","        E     E        ","      F  E   E  F      ","          EEE          ","                       ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","                       ","         HHHHH         ","        HHEEEHH        ","      FHHE   EHHF      ","      HHE     EHH      ","     HHE   C   EHH     ","    HHE         EHH    ","    HE           EH    ","    HE  C  D  C  EH    ","    HE           EH    ","    HHE         EHH    ","     HHE   C   EHH     ","      HHE     EHH      ","      FHHE   EHHF      ","        HHEEEHH        ","         HHHHH         ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","                       ","                       ","          EEE          ","      F  E   E  F      ","        E     E        ","       E   C   E       ","      E         E      ","     E           E     ","     E  C  D  C  E     ","     E           E     ","      E         E      ","       E   C   E       ","        E     E        ","      F  E   E  F      ","          EEE          ","                       ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","                       ","         HHHHH         ","        HHEEEHH        ","      FHHE   EHHF      ","      HHE     EHH      ","     HHE   C   EHH     ","    HHE         EHH    ","    HE           EH    ","    HE  C  D  C  EH    ","    HE           EH    ","    HHE         EHH    ","     HHE   C   EHH     ","      HHE     EHH      ","      FHHE   EHHF      ","        HHEEEHH        ","         HHHHH         ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","                       ","                       ","          EEE          ","      F  E   E  F      ","        E     E        ","       E   C   E       ","      E         E      ","     E           E     ","     E  C  D  C  E     ","     E           E     ","      E         E      ","       E   C   E       ","        E     E        ","      F  E   E  F      ","          EEE          ","                       ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","                       ","         HHHHH         ","        HHEEEHH        ","      FHHE   EHHF      ","      HHE     EHH      ","     HHE   C   EHH     ","    HHE         EHH    ","    HE           EH    ","    HE  C  D  C  EH    ","    HE           EH    ","    HHE         EHH    ","     HHE   C   EHH     ","      HHE     EHH      ","      FHHE   EHHF      ","        HHEEEHH        ","         HHHHH         ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","                       ","                       ","          EEE          ","      F  E   E  F      ","        E     E        ","       E   C   E       ","      E         E      ","     E           E     ","     E  C  D  C  E     ","     E           E     ","      E         E      ","       E   C   E       ","        E     E        ","      F  E   E  F      ","          EEE          ","                       ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","                       ","         HHHHH         ","        HHEEEHH        ","      FHHE   EHHF      ","      HHE     EHH      ","     HHE       EHH     ","    HHE    C    EHH    ","    HE     C     EH    ","    HE   CCDCC   EH    ","    HE     C     EH    ","    HHE    C    EHH    ","     HHE       EHH     ","      HHE     EHH      ","      FHHE   EHHF      ","        HHEEEHH        ","         HHHHH         ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","                       ","         HHHHH         ","        HHEEEHH        ","      FHHE   EHHF      ","      HHE     EHH      ","     HHE       EHH     ","    HHE         EHH    ","    HE           EH    ","    HE     D     EH    ","    HE           EH    ","    HHE         EHH    ","     HHE       EHH     ","      HHE     EHH      ","      FHHE   EHHF      ","        HHEEEHH        ","         HHHHH         ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","                       ","                       ","         HHHHH         ","      F HH   HH F      ","       HH     HH       ","      HH       HH      ","     HH         HH     ","     H           H     ","     H     D     H     ","     H           H     ","     HH         HH     ","      HH       HH      ","       HH     HH       ","      F HH   HH F      ","         HHHHH         ","                       ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","                       ","        F     F        ","        FFFFFFF        ","      FFFIIIIIFFF      ","      FII     IIF      ","    FFFI       IFFF    ","     FI         IF     ","     FI         IF     ","     FI    D    IF     ","     FI         IF     ","     FI         IF     ","    FFFI       IFFF    ","      FII     IIF      ","      FFFIIIIIFFF      ","        FFFFFFF        ","        F     F        ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","                       ","        FIIIIIF        ","      IIIIIIIIIII      ","     IIEEEEEEEEEII     ","     IEI       IEI     ","    FIE         EIF    ","    IIE         EII    ","    IIE    C    EII    ","    IIE   CDC   EII    ","    IIE    C    EII    ","    IIE         EII    ","    FIE         EIF    ","     IEI       IEI     ","     IIEEEEEEEEEII     ","      IIIIIIIIIII      ","        FIIIIIF        ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","                       ","        F     F        ","      I  EEEEE  I      ","     IIEEEEEEEEEII     ","      EI       IE      ","    F E         E F    ","     EE         EE     ","     EE    C    EE     ","     EE   CDC   EE     ","     EE    C    EE     ","     EE         EE     ","    F E         E F    ","      EI       IE      ","     IIEEEEEEEEEII     ","      I  EEEEE  I      ","        F     F        ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","                       ","        FIIIIIF        ","      IIIIIIIIIII      ","     IIEEEEEEEEEII     ","     IEI       IEI     ","    FIE         EIF    ","    IIE         EII    ","    IIE    C    EII    ","    IIE   CDC   EII    ","    IIE    C    EII    ","    IIE         EII    ","    FIE         EIF    ","     IEI       IEI     ","     IIEEEEEEEEEII     ","      IIIIIIIIIII      ","        FIIIIIF        ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","                       ","        F     F        ","      I  EEEEE  I      ","     IIEEEEEEEEEII     ","      EI       IE      ","    F E         E F    ","     EE         EE     ","     EE    C    EE     ","     EE   CDC   EE     ","     EE    C    EE     ","     EE         EE     ","    F E         E F    ","      EI       IE      ","     IIEEEEEEEEEII     ","      I  EEEEE  I      ","        F     F        ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","                       ","        FIIIIIF        ","      IIIIIIIIIII      ","     IIEEEEEEEEEII     ","     IEI       IEI     ","    FIE         EIF    ","    IIE         EII    ","    IIE    C    EII    ","    IIE   CDC   EII    ","    IIE    C    EII    ","    IIE         EII    ","    FIE         EIF    ","     IEI       IEI     ","     IIEEEEEEEEEII     ","      IIIIIIIIIII      ","        FIIIIIF        ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","                       ","        F     F        ","      I  EEEEE  I      ","     IIEEEEEEEEEII     ","      EI       IE      ","    F E         E F    ","     EE         EE     ","     EE    C    EE     ","     EE   CDC   EE     ","     EE    C    EE     ","     EE         EE     ","    F E         E F    ","      EI       IE      ","     IIEEEEEEEEEII     ","      I  EEEEE  I      ","        F     F        ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","                       ","        FIIIIIF        ","      IIIIIIIIIII      ","     IIEEEEEEEEEII     ","     IEI       IEI     ","    FIE         EIF    ","    IIE         EII    ","    IIE    C    EII    ","    IIE   CDC   EII    ","    IIE    C    EII    ","    IIE         EII    ","    FIE         EIF    ","     IEI       IEI     ","     IIEEEEEEEEEII     ","      IIIIIIIIIII      ","        FIIIIIF        ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","                       ","        F     F        ","      I  EEEEE  I      ","     IIEEEEEEEEEII     ","      EI       IE      ","    F E         E F    ","     EE         EE     ","     EE    C    EE     ","     EE   CDC   EE     ","     EE    C    EE     ","     EE         EE     ","    F E         E F    ","      EI       IE      ","     IIEEEEEEEEEII     ","      I  EEEEE  I      ","        F     F        ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","                       ","        FIIIIIF        ","      IIIIIIIIIII      ","     IIEEEEEEEEEII     ","     IEI       IEI     ","    FIE         EIF    ","    IIE         EII    ","    IIE    C    EII    ","    IIE   CDC   EII    ","    IIE    C    EII    ","    IIE         EII    ","    FIE         EIF    ","     IEI       IEI     ","     IIEEEEEEEEEII     ","      IIIIIIIIIII      ","        FIIIIIF        ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","                       ","      FFFFFFFFFFF      ","      IIIIIIIIIII      ","    FIIIIIIIIIIIIIF    ","    FII         IIF    ","    FII         IIF    ","    FII    C    IIF    ","    FII         IIF    ","    FII  C D C  IIF    ","    FII         IIF    ","    FII    C    IIF    ","    FII         IIF    ","    FII         IIF    ","    FIIIIIIIIIIIIIF    ","      IIIIIIIIIII      ","      FFFFFFFFFFF      ","                       ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","      II       II      ","    FFFIIIIIIIIIFFF    ","    FIIIIIIIIIIIIIF    ","   IFII         IIFI   ","   III           III   ","    II           II    ","    II    CCC    II    ","    II   C   C   II    ","    II   C D C   II    ","    II   C   C   II    ","    II    CCC    II    ","    II           II    ","   III           III   ","   IFII         IIFI   ","    FIIIIIIIIIIIIIF    ","    FFFIIIIIIIIIFFF    ","      II       II      ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","      II       II      ","    FAIIIAAAAAIIIAF    ","    AJEEEEEEEEEEEJA    ","   IIEI         IEII   ","   IIE           EII   ","    IE           EI    ","    AE     C     EA    ","    AE           EA    ","    AE   C D C   EA    ","    AE           EA    ","    AE     C     EA    ","    IE           EI    ","   IIE           EII   ","   IIEI         IEII   ","    AJEEEEEEEEEEEJA    ","    FAIIIAAAAAIIIAF    ","      II       II      ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","      II       II      ","    FABBAAAAAAABBAF    ","    ACEEEEEEEEEEECA    ","   IBEI         IEBI   ","   IBE           EBI   ","    AE     C     EA    ","    AE           EA    ","    AE           EA    ","    AE  C  D  C  EA    ","    AE           EA    ","    AE           EA    ","    AE     C     EA    ","   IBE           EBI   ","   IBEI         IEBI   ","    ACEEEEEEEEEEECA    ","    FABBAAAAAAABBAF    ","      II       II      ","                       ","                       ","                       "},
                {"                       ","                       ","                       ","      II       II      ","    FABBAAAAAAABBAF    ","    AJJJJJJJJJJJJJA    ","   IBJE         EJBI   ","   IBJ           JBI   ","    AJ     C     JA    ","    AJ           JA    ","    AJ           JA    ","    AJ  C  D  C  JA    ","    AJ           JA    ","    AJ           JA    ","    AJ     C     JA    ","   IBJ           JBI   ","   IBJE         EJBI   ","    AJJJJJJJJJJJJJA    ","    FABBAAAAAAABBAF    ","      II       II      ","                       ","                       ","                       "},
                {"                       ","                       ","      II       II      ","      BB       BB      ","    FABBAAAAAAABBAF    ","    ACEEEEEEEEEEECA    ","  IBBEI         IEBBI  ","  IBBE           EBBI  ","    AE   CCCCC   EA    ","    AE  C     C  EA    ","    AE  C     C  EA    ","    AE  C  D  C  EA    ","    AE  C     C  EA    ","    AE  C     C  EA    ","    AE   CCCCC   EA    ","  IBBE           EBBI  ","  IBBEI         IEBBI  ","    ACEEEEEEEEEEECA    ","    FABBAAAAAAABBAF    ","      BB       BB      ","      II       II      ","                       ","                       "},
                {"                       ","                       ","      II       II      ","      BB       BB      ","    FABIIAAAAAIIBAF    ","    AJEEEEEEEEEEEJA    ","  IBBEI         IEBBI  ","  IBIE           EIBI  ","    IE     C     EI    ","    AE           EA    ","    AE           EA    ","    AE  C  D  C  EA    ","    AE           EA    ","    AE           EA    ","    IE     C     EI    ","  IBIE           EIBI  ","  IBBEI         IEBBI  ","    AJEEEEEEEEEEEJA    ","    FABIIAAAAAIIBAF    ","      BB       BB      ","      II       II      ","                       ","                       "},
                {"                       ","                       ","      II       II      ","      BB       BB      ","    FIBIIIIIIIIIBIF    ","    IIIIIIIIIIIIIII    ","  IBBI           IBBI  ","  IBII           IIBI  ","    II     C     II    ","    II           II    ","    II           II    ","    II  C  D  C  II    ","    II           II    ","    II           II    ","    II     C     II    ","  IBII           IIBI  ","  IBBI           IBBI  ","    IIIIIIIIIIIIIII    ","    FIBIIIIIIIIIBIF    ","      BB       BB      ","      II       II      ","                       ","                       "},
                {"                       ","      II       II      ","      BB  III  BB      ","    FFIIIIIIIIIIIFF    ","   FFIIIIIIIIIIIIIFF   ","   FII           IIF   "," IBII             IIBI "," IBII      C      IIBI ","   II             II   ","   II             II   ","  III             III  ","  III  C   D   C  III  ","  III             III  ","   II             II   ","   II             II   "," IBII      C      IIBI "," IBII             IIBI ","   FII           IIF   ","   FFIIIIIIIIIIIIIFF   ","    FFIIIIIIIIIIIFF    ","      BB  III  BB      ","      II       II      ","                       "},
                {"                       ","      II       II      ","      BB  III  BB      ","    IABBAABBBAABBAI    ","   IFJJJJJJJJJJJJJFI   ","   AJI           IJA   "," IBBJ             JBBI "," IBBJ      C      JBBI ","   AJ             JA   ","   AJ             JA   ","  IBJ             JBI  ","  IBJ  C   D   C  JBI  ","  IBJ             JBI  ","   AJ             JA   ","   AJ             JA   "," IBBJ      C      JBBI "," IBBJ             JBBI ","   AJI           IJA   ","   IFJJJJJJJJJJJJJFI   ","    IABBAABBBAABBAI    ","      BB  III  BB      ","      II       II      ","                       "},
                {"                       ","      II       II      ","      BB  III  BB      ","    IABBAABBBAABBAI    ","   IFCCCCCCCCCCCCCFI   ","   ACI           ICA   "," IBBC             CBBI "," IBBC    CCCCC    CBBI ","   AC   C     C   CA   ","   AC  C       C  CA   ","  IBC  C       C  CBI  ","  IBC  C   D   C  CBI  ","  IBC  C       C  CBI  ","   AC  C       C  CA   ","   AC   C     C   CA   "," IBBC    CCCCC    CBBI "," IBBC             CBBI ","   ACI           ICA   ","   IFCCCCCCCCCCCCCFI   ","    IABBAABBBAABBAI    ","      BB  III  BB      ","      II       II      ","                       "},
                {"                       ","      II       II      ","      BB  III  BB      ","    IABBAABBBAABBAI    ","   IFJJJJJJJJJJJJJFI   ","   AJI           IJA   "," IBBJ             JBBI "," IBBJ      C      JBBI ","   AJ             JA   ","   AJ             JA   ","  IBJ             JBI  ","  IBJ  C   D   C  JBI  ","  IBJ             JBI  ","   AJ             JA   ","   AJ             JA   "," IBBJ      C      JBBI "," IBBJ             JBBI ","   AJI           IJA   ","   IFJJJJJJJJJJJJJFI   ","    IABBAABBBAABBAI    ","      BB  III  BB      ","      II       II      ","                       "},
                {"      II       II      ","      BB  III  BB      ","   FFFBBIIBBBIIBBFFF   ","  FFIIIIIIIIIIIIIIIFF  ","  FIFIIIIIIIIIIIIIFIF  ","  FIII           IIIF  ","IBBII             IIBBI","IBBII      C      IIBBI","  III             III  ","  III             III  "," IBII             IIBI "," IBII  C   D   C  IIBI "," IBII             IIBI ","  III             III  ","  III             III  ","IBBII      C      IIBBI","IBBII             IIBBI","  FIII           IIIF  ","  FIFIIIIIIIIIIIIIFIF  ","  FFIIIIIIIIIIIIIIIFF  ","   FFFBBIIBBBIIBBFFF   ","      BB  III  BB      ","      II       II      "},
                {"      II       II      ","      BB  III  BB      ","   IAABBAABBBAABBAAI   ","  IIJJJJJJJJJJJJJJJII  ","  AJI             IJA  ","  AJ               JA  ","IBBJ       C       JBBI","IBBJ               JBBI","  AJ               JA  ","  AJ               JA  "," IBJ               JBI "," IBJ  C    D    C  JBI "," IBJ               JBI ","  AJ               JA  ","  AJ               JA  ","IBBJ               JBBI","IBBJ       C       JBBI","  AJ               JA  ","  AJI             IJA  ","  IIJJJJJJJJJJJJJJJII  ","   IAABBAABBBAABBAAI   ","      BB  III  BB      ","      II       II      "},
                {"      II       II      ","      BB  I~I  BB      ","   IAABBAABBBAABBAAI   ","  IICCCCCCCCCCCCCCCII  ","  ACI             ICA  ","  AC               CA  ","IBBC       C       CBBI","IBBC               CBBI","  AC               CA  ","  AC               CA  "," IBC               CBI "," IBC  C    D    C  CBI "," IBC               CBI ","  AC               CA  ","  AC               CA  ","IBBC               CBBI","IBBC       C       CBBI","  AC               CA  ","  ACI             ICA  ","  IICCCCCCCCCCCCCCCII  ","   IAABBAABBBAABBAAI   ","      BB  III  BB      ","      II       II      "},
                {"      II       II      ","      BB  III  BB      ","   IAABBAABBBAABBAAI   ","  IIJJJJJJJJJJJJJJJII  ","  AJI             IJA  ","  AJ               JA  ","IBBJ     DDCDD     JBBI","IBBJ   DD  D  DD   JBBI","  AJ   D   D   D   JA  ","  AJ  D   DDD   D  JA  "," IBJ  D  D D D  D  JBI "," IBJ  CDDDDDDDDDC  JBI "," IBJ  D  D D D  D  JBI ","  AJ  D   DDD   D  JA  ","  AJ   D   D   D   JA  ","IBBJ   DD  D  DD   JBBI","IBBJ     DDCDD     JBBI","  AJ               JA  ","  AJI             IJA  ","  IIJJJJJJJJJJJJJJJII  ","   IAABBAABBBAABBAAI   ","      BB  III  BB      ","      II       II      "},
                {"    IIIIIIIIIIIIIII    ","   IBBBBBBIIIBBBBBBI   ","  IBBBBBBBBBBBBBBBBBI  "," IBBBBBBBBBBBBBBBBBBBI ","IBBBIIIIBBIIIBBIIIIBBBI","IBBBIIBBBBBBBBBBBIIBBBI","IBBBIBBBBBBBBBBBBBIBBBI","IBBBIBBBBBBBBBBBBBIBBBI","IBBBBBBBBIBBBIBBBBBBBBI","IBBBBBBBIBBBBBIBBBBBBBI","IIBBIBBBBBBBBBBBBBIBBII","IIBBIBBBBBBBBBBBBBIBBII","IIBBIBBBBBBBBBBBBBIBBII","IBBBBBBBIBBBBBIBBBBBBBI","IBBBBBBBBIBBBIBBBBBBBBI","IBBBIBBBBBBBBBBBBBIBBBI","IBBBIBBBBBBBBBBBBBIBBBI","IBBBIIBBBBBBBBBBBIIBBBI","IBBBIIIIBBIIIBBIIIIBBBI"," IBBBBBBBBBBBBBBBBBBBI ","  IBBBBBBBBBBBBBBBBBI  ","   IBBBBBBIIIBBBBBBI   ","    IIIIIIIIIIIIIII    "},
                {"    IIIIIIIIIIIIIII    ","   IIIIIIIIIIIIIIIII   ","  IIIIIIIIIIIIIIIIIII  "," IIIIIIIIIBBBIIIIIIIII ","IIIIBBBIIBBBBBIIBBBIIII","IIIIBBBBBBBBBBBBBBBIIII","IIIIBBBBBBIIIBBBBBBIIII","IIIIIBBBIIIIIIIBBBIIIII","IIIIIBBIIIIIIIIIBBIIIII","IIIIBBBIIIIIIIIIBBBIIII","IIIBBBIIIIBBBBBBBBBBIII","IIIBBBIIIIBBBBBBBBBBIII","IIIBBBIIIIBBBBBBBBBBIII","IIIIBBBIIIIIIIIIIIIIIII","IIIIIBBIIIIIIIIIIIIIIII","IIIIIBBBIIIIIIIBBBIIIII","IIIIBBBBBBIIIBBBBBBIIII","IIIIBBBBBBBBBBBBBBBIIII","IIIIBBBIIBBBBBIIBBBIIII"," IIIIIIIIIBBBIIIIIIIII ","  IIIIIIIIIIIIIIIIIII  ","   IIIIIIIIIIIIIIIII   ","    IIIIIIIIIIIIIII    "}
            }))
        //spotless:on
        .addElement('A', chainAllGlasses(-1, (te, t) -> te.glassTier = t, te -> te.glassTier))
        .addElement('B', Casings.HeatProofMachineCasing.asElement())
        .addElement('C', Casings.BlackPlutoniumItemPipeCasing.asElement())
        .addElement('D', Casings.TungstensteelPipeCasing.asElement())
        .addElement(
            'E',
            GTStructureChannels.HEATING_COIL
                .use(activeCoils(ofCoil(MTEExothermicHearth::setCoilLevel, MTEExothermicHearth::getCoilLevel))))
        .addElement('F', Casings.RadiantNaquadahAlloyCasing.asElement())
        .addElement('G', ofFrame(Materials.PrismaticNaquadah))
        .addElement('H', Casings.ThermalContainmentCasing.asElement())
        .addElement(
            'I',
            buildHatchAdder(MTEExothermicHearth.class)
                .atLeast(InputHatch, OutputHatch, InputBus, OutputBus, Maintenance, Energy.or(ExoticEnergy))
                .hint(1)
                .casingIndex(Casings.HearthCasing.getTextureId())
                .buildAndChain(onElementPass(MTEExothermicHearth::onCasingAdded, Casings.HearthCasing.asElement())))
        .addElement('J', Casings.BlastSmelterHeatContainmentCoil.asElement())
        .addElement(
            'K',
            buildHatchAdder(MTEExothermicHearth.class).anyOf(Muffler)
                .hint(2)
                .casingIndex(Casings.StructuralCokeOvenCasing.getTextureId())
                // this casing references the same texture as the alloy blast smelter,
                // and it has the perk of actually being registered in the atlas!
                // if this ever gets split out for texture pack reasons, it should be updated here as well.
                .exclusive()
                .build())
        .build();

    public MTEExothermicHearth(final int aID, final String aName, final String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEExothermicHearth(String aName) {
        super(aName);
    }

    @Override
    public IStructureDefinition<MTEExothermicHearth> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEExothermicHearth(this.mName);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.blast_furnace_exh"))
            .addStaticParallelInfo(Configuration.Multiblocks.megaMachinesMax)
            .addMarkdown(
                new ResourceLocation("gregtech", "exothermic-hearth"),
                ImmutableMap.<String, Object>builder()
                    .put("discount_heat", OverclockCalculator.HEAT_DISCOUNT_THRESHOLD)
                    .put("heat_per_tier", MTEElectricBlastFurnace.HEAT_PER_VOLTAGE_TIER)
                    .put("start_tier", MTEElectricBlastFurnace.BASE_TIER_FOR_HEAT_INCREASE)
                    .put("perfect_oc_heat", OverclockCalculator.HEAT_OVERCLOCK_THRESHOLD)
                    .put("max_multiplier", MAX_PARALLEL_MULTIPLIER)
                    .put("heatup_minutes", HEATUP_MINUTES)
                    .put("pyrotheum", PYROTHEUM_DRAIN_BASE)
                    .put("max_pyrotheum", PYROTHEUM_DRAIN_BASE * MAX_PARALLEL_MULTIPLIER)
                    .put("pyrotheum_speedup", PYROTHEUM_HEATUP_SPEEDUP)
                    .put("eu_discount_percent", OverclockCalculator.DEFAULT_HEAT_DISCOUNT_PERCENT_FOR_TOOLTIPS)
                    .build())
            .addUnlimitedTierSkips()
            .addSupportAny()
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(23, 43, 23, true)
            .addEnergyHatchGlassTier()
            .addMinGlassForLaser(VoltageIndex.UV)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_4th_layer"))
            .addCasing("1800-1900", Casings.HearthCasing.getLocalizedName(), false)
            .addCasing("937", Casings.HeatProofMachineCasing.getLocalizedName(), false)
            .addCasing("864", StatCollector.translateToLocal("GT5U.structure.heating_coil"), true)
            .addCasing("780", Casings.ThermalContainmentCasing.getLocalizedName(), false)
            .addCasing("428", Casings.RadiantNaquadahAlloyCasing.getLocalizedName(), false)
            .addCasing("332", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), true)
            .addCasing("308", Casings.BlackPlutoniumItemPipeCasing.getLocalizedName(), false)
            .addCasing("280", Casings.BlastSmelterHeatContainmentCoil.getLocalizedName(), false)
            .addCasing("131", Casings.TungstensteelPipeCasing.getLocalizedName(), false)
            .addCasing(
                "56",
                OrePrefixes.frameGt.getLocalizedNameForItem(MaterialUtils.internalName(Materials.PrismaticNaquadah)),
                false)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_hearth_casing"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_hearth_casing"), 1)
            .addMufflerHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.top_center_casing"), 2)
            .addInputAny("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_hearth_casing"), 1)
            .addOutputAny("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_hearth_casing"), 1)
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.HEATING_COIL)
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .toolTipFinisher();
        return tt;
    }

    private HeatingCoilLevel coilLevel;
    private int heatingCapacity;
    private int glassTier = -1;

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        this.glassTier = aNBT.getInteger("glass");
        this.parallelModifier = aNBT.getFloat("parallelModifier");
        this.isPyroSupplied = aNBT.getBoolean("pyro");
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setInteger("glass", this.glassTier);
        aNBT.setFloat("parallelModifier", this.parallelModifier);
        aNBT.setBoolean("pyro", this.isPyroSupplied);
    }

    private boolean checkFluid(int amount) {
        final FluidStack fluidToDrain = new FluidStack(TFFluids.fluidPyrotheum, amount);
        return this.depleteInput(fluidToDrain, true);
    }

    @Override
    protected void setProcessingLogicPower(ProcessingLogic logic) {
        logic.setAvailableVoltage(this.getMaxInputEu());
        logic.setAvailableAmperage(1);
        logic.setUnlimitedTierSkips();
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @Nonnull
            @Override
            protected OverclockCalculator createOverclockCalculator(@Nonnull GTRecipe recipe) {
                return super.createOverclockCalculator(recipe).setRecipeHeat(recipe.mSpecialValue)
                    .setMachineHeat(MTEExothermicHearth.this.heatingCapacity)
                    .setHeatOC(true)
                    .setHeatDiscount(true);
            }

            @Override
            protected @Nonnull CheckRecipeResult validateRecipe(@Nonnull GTRecipe recipe) {
                if (isPyroSupplied) {
                    if (!checkFluid((int) Math.floor(PYROTHEUM_DRAIN_BASE * parallelModifier)))
                        return SimpleCheckRecipeResult.ofFailure("invalidfluidsup");
                }
                return recipe.mSpecialValue <= MTEExothermicHearth.this.heatingCapacity
                    ? CheckRecipeResultRegistry.SUCCESSFUL
                    : CheckRecipeResultRegistry.insufficientHeat(recipe.mSpecialValue);
            }
        }.setMaxParallelSupplier(this::getTrueParallel);
    }

    private int runningTickCounter = 0;
    private float parallelModifier = 1;
    public boolean isPyroSupplied = false;
    private static final int PYROTHEUM_DRAIN_BASE = 250;
    /** Highest parallel multiplier reachable by heating up */
    private static final float MAX_PARALLEL_MULTIPLIER = 2;
    /** Minutes of constant running (without pyrotheum) to go from 1x to {@link #MAX_PARALLEL_MULTIPLIER} */
    private static final int HEATUP_MINUTES = 30;
    /** How much faster the machine heats up while pyrotheum is supplied */
    private static final int PYROTHEUM_HEATUP_SPEEDUP = 6;
    /** Ticks between each heat-up step */
    private static final int HEATUP_INTERVAL_TICKS = 100;
    private static final float INCREMENT_BASE = (MAX_PARALLEL_MULTIPLIER - 1)
        / (HEATUP_MINUTES * 60f * 20 / HEATUP_INTERVAL_TICKS);
    private static final float INCREMENT_PYRO = INCREMENT_BASE * PYROTHEUM_HEATUP_SPEEDUP;

    @Override
    public boolean onRunningTick(ItemStack aStack) {
        // every HEATUP_INTERVAL_TICKS, increment the parallel modifier.
        runningTickCounter++;
        if (runningTickCounter % 20 == 0) { // drain pyrotheum and crash machine if enough isnt supplied
            if (isPyroSupplied) {
                final FluidStack pyrotheum = new FluidStack(
                    TFFluids.fluidPyrotheum,
                    (int) Math.floor(PYROTHEUM_DRAIN_BASE * parallelModifier));
                if (!this.depleteInput(pyrotheum, false)) {
                    stopMachine(ShutDownReasonRegistry.outOfFluid(pyrotheum));
                    return false;
                }
            }
        }
        if (runningTickCounter % HEATUP_INTERVAL_TICKS == 0 && parallelModifier < MAX_PARALLEL_MULTIPLIER) {
            float increment = isPyroSupplied ? INCREMENT_PYRO : INCREMENT_BASE;
            parallelModifier = Math.min(MAX_PARALLEL_MULTIPLIER, parallelModifier + increment);
        }
        return super.onRunningTick(aStack);
    }

    @Override
    public void onPostTick(IGregTechTileEntity baseMTE, long tick) {
        super.onPostTick(baseMTE, tick);
        if (!baseMTE.isServerSide()) return;
        if (mMaxProgresstime == 0 && parallelModifier > 1) { // machine is not running
            // every second while not on, decrement parallel modifier
            if (tick % 20 == 0) parallelModifier = Math.max(1, parallelModifier - INCREMENT_BASE);
        }
    }

    @Override
    public void getExtraWailaNBT(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        tag.setBoolean("pyrotheum", isPyroSupplied);
        tag.setInteger("drain", (int) Math.floor(parallelModifier * PYROTHEUM_DRAIN_BASE));
        tag.setFloat("parallelModifier", parallelModifier);
        tag.setInteger("heatingCapacity", heatingCapacity);
    }

    @Override
    public void getExtraWailaBody(ItemStack itemStack, List<String> list, NBTTagCompound tag,
        IWailaDataAccessor accessor, IWailaConfigHandler config) {
        boolean pyrotheumActive = tag.getBoolean("pyrotheum");
        float parallelModifier = tag.getFloat("parallelModifier");
        list.add(translateToLocalFormatted("GT5U.waila.mebf.parallel", formatNumber(parallelModifier)));
        if (pyrotheumActive) {
            list.add(translateToLocalFormatted("GT5U.waila.mebf.pyrotheum", formatFluid(tag.getInteger("drain"))));
        }
        list.add(
            StatCollector
                .translateToLocalFormatted("GT5U.multiblock.heat", formatNumber(tag.getInteger("heatingCapacity"))));
    }

    @Override
    public int getMaxParallelRecipes() {
        return (int) Math.floor(parallelModifier * Configuration.Multiblocks.megaMachinesMax);
    }

    @Override
    public void getExtraInfoData(List<IChatComponent> info) {
        info.add(
            new ChatComponentTranslation(
                "GT5U.EBF.heat.s",
                new ChatComponentNumber(this.heatingCapacity)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))));
        info.add(
            new ChatComponentTranslation(
                this.isPyroSupplied ? "GT5U.gui.text.button.pyrotheum.enabled"
                    : "GT5U.gui.text.button.pyrotheum.disabled"));
        info.add(
            new ChatComponentTranslation(
                "GT5U.waila.mebf.parallel",
                new ChatComponentNumber(this.parallelModifier)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GOLD))));
        if (this.isPyroSupplied) {
            info.add(
                new ChatComponentTranslation(
                    "GT5U.waila.mebf.pyrotheum",
                    new ChatComponentFluid((int) Math.floor(PYROTHEUM_DRAIN_BASE * this.parallelModifier))
                        .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED))));
        }
    }

    private static final int pollutionPerSecond = 400 * 256;

    @Override
    public int getPollutionPerSecond(ItemStack aStack) {
        return pollutionPerSecond;
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTEExothermicHearthGui(this);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            OVERLAY_FRONT_HEARTH,
            OVERLAY_FRONT_HEARTH_GLOW,
            OVERLAY_FRONT_HEARTH_ACTIVE,
            OVERLAY_FRONT_HEARTH_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Textures.BlockIcons.getCasingTextureForId(Casings.HearthCasing.getTextureId());
    }

    int casingAmount = 0;

    private void onCasingAdded() {
        casingAmount++;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        this.buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, HORIZONTAL_OFFSET, VERTICAL_OFFSET, DEPTH_OFFSET);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (this.mMachine) return -1;
        int realBudget = elementBudget >= 200 ? elementBudget : Math.min(200, elementBudget * 5);
        this.glassTier = -1;
        this.setCoilLevel(HeatingCoilLevel.None);
        return this.survivalBuildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            HORIZONTAL_OFFSET,
            VERTICAL_OFFSET,
            DEPTH_OFFSET,
            realBudget,
            env,
            false,
            true);
    }

    public void setCoilLevel(HeatingCoilLevel aCoilLevel) {
        this.coilLevel = aCoilLevel;
    }

    public HeatingCoilLevel getCoilLevel() {
        return this.coilLevel;
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        this.heatingCapacity = 0;
        this.glassTier = -1;
        this.casingAmount = 0;
        this.setCoilLevel(HeatingCoilLevel.None);
        if (!this.checkPiece(STRUCTURE_PIECE_MAIN, HORIZONTAL_OFFSET, VERTICAL_OFFSET, DEPTH_OFFSET, errors)) return;
        if (this.getCoilLevel() == HeatingCoilLevel.None) {
            errors.add(StructureErrorRegistry.COIL_LEVEL_NOT_ENOUGH);
        }
        checkCasingMin(errors, casingAmount, 1800);
        checkHasAnyEnergy(errors);
        checkHasMaintenanceHatch(errors);
        checkHasMufflerHatch(errors);
        checkHasAnyInput(errors);
        checkHasAnyOutput(errors);
        if (this.glassTier < VoltageIndex.UV) {
            for (MTEHatch hatch : this.mExoticEnergyHatches) {
                if (hatch.getConnectionType() == MTEHatch.ConnectionType.LASER) {
                    errors.add(StructureErrors.glassTierNotEnough(VoltageIndex.UV));
                    return;
                }
            }
        }
        for (MTEHatch mEnergyHatch : this.getExoticAndNormalEnergyHatchList()) {
            if (this.glassTier < mEnergyHatch.getTierForStructure()) {
                errors.add(StructureErrorRegistry.ENERGY_TIER_EXCEED_GLASS);
                break;
            }
        }
        if (errors.isEmpty()) {
            this.heatingCapacity = (int) getCoilLevel().getHeat()
                + MTEElectricBlastFurnace.HEAT_PER_VOLTAGE_TIER * (GTUtility.getTierExtended(this.getMaxInputEu())
                    - MTEElectricBlastFurnace.BASE_TIER_FOR_HEAT_INCREASE);
        }
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.blastFurnaceRecipes;
    }

    @Override
    public int getRecipeCatalystPriority() {
        return -2;
    }

    @Override
    public boolean supportsInputSeparation() {
        return true;
    }

    @Override
    public boolean supportsBatchMode() {
        return true;
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @SideOnly(Side.CLIENT)
    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GT_MACHINES_EXOTHERMIC_HEARTH_LOOP;
    }
}
