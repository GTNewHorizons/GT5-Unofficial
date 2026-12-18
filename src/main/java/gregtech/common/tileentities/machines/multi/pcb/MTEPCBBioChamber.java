package gregtech.common.tileentities.machines.multi.pcb;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_PURIFICATION_PLANT;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_PURIFICATION_PLANT_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_PURIFICATION_PLANT_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_PURIFICATION_PLANT_GLOW;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofFrame;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.factory.artificialorganisms.MTEHatchAOInput;
import gregtech.api.interfaces.INEIPreviewModifier;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.objects.ArtificialOrganism;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.misc.GTStructureChannels;

@IMetaTileEntity.SkipGenerateDescription
public class MTEPCBBioChamber extends MTEPCBUpgradeBase<MTEPCBBioChamber>
    implements ISurvivalConstructable, INEIPreviewModifier, ICasingTextureProvider, MTEHatchAOInput.BioHatchHolder {

    private static final String STRUCTURE_PIECE_BIO_CHAMBER = "bioUpgrade";
    private static final String[][] structure = new String[][] {
        // spotless:off
            {"     ","     ","F   F","FGGGF","FGGGF","FGGGF","FS~SF"},
            {"     ","     "," SSS ","G   G","G   G","G   G","SSSSS"},
            {"     ","  S  "," SSS ","G   G","G   G","G   G","SSSSS"},
            {"  S  ","     "," SSS ","G   G","G   G","G   G","SSSSS"},
            {"  S  ","     ","F   F","FGGGF","FGGGF","FGGGF","FSSSF"},
            {"  S  ","     ","     ","     ","     ","     ","     "},
            {"  S  ","     ","     ","     ","     ","     ","     "},
            {"  S  ","     ","F   F","FGGGF","FGGGF","FGGGF","FSSSF"},
            {"  S  ","     "," SSS ","G   G","G   G","G   G","SSSSS"},
            {"     ","  S  "," SSS ","G   G","G   G","G   G","SSSSS"},
            {"     ","     "," SSS ","G   G","G   G","G   G","SSSSS"},
            {"     ","     ","F   F","FGGGF","FGGGF","FGGGF","FSSSF"}
            //spotless:on
    };
    private static final IStructureDefinition<MTEPCBBioChamber> STRUCTURE_DEFINITION = StructureDefinition
        .<MTEPCBBioChamber>builder()
        .addShape(STRUCTURE_PIECE_BIO_CHAMBER, structure)
        // Damascus steel frame box
        .addElement('F', ofFrame(Materials.DamascusSteel))
        // any glass
        .addElement('G', chainAllGlasses())
        // Clean stainless steel casing
        .addElement(
            'S',
            buildHatchAdder(MTEPCBBioChamber.class).adder(MTEHatchAOInput::addBioHatch)
                .hatchClasses(MTEHatchAOInput.class)
                .shouldReject(chamber -> chamber.bioHatch != null)
                .casingIndex(GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings4, 1))
                .hint(2)
                .buildAndChain(ofBlock(GregTechAPI.sBlockCasings4, 1)))
        .build();

    private MTEHatchAOInput bioHatch;

    public ArtificialOrganism getAO() {
        return bioHatch == null ? null : bioHatch.getAO();
    }

    @Override
    public MTEHatchAOInput getBioHatch() {
        return bioHatch;
    }

    @Override
    public void setBioHatch(MTEHatchAOInput hatch) {
        bioHatch = hatch;
    }

    public MTEPCBBioChamber(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEPCBBioChamber(String aName) {
        super(aName);
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_BIO_CHAMBER, stackSize, hintsOnly, 2, 6, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        int built = survivalBuildPiece(STRUCTURE_PIECE_BIO_CHAMBER, stackSize, 2, 6, 0, elementBudget, env, true, true);
        if (built == -1) {
            GTUtility.sendChatTrans(env.getActor(), "GT5U.chat.auto_place.done");
            return 0;
        }
        return built;
    }

    @Override
    public IStructureDefinition<MTEPCBBioChamber> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.pcb_factory_upgrade"))
            .addMarkdown(
                new ResourceLocation("gregtech", "pcb-bio-chamber"),
                ImmutableMap.of("range", MTEPCBFactory.UPGRADE_RANGE))
            .beginStructureBlock(5, 7, 12, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addCasing("72", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), false)
            .addCasing("67", Casings.CleanStainlessSteelMachineCasing.getLocalizedName(), false)
            .addCasing("40", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.DamascusSteel), false)
            .addMiscHatch("0-1", "AO Receiver Hatch", StatCollector.translateToLocal("gt.blockcasings4.1.name"), 2)
            .addStructureInfo("")
            .addStructureFooter(StatCollector.translateToLocal("gt.mbtt.structure.no_maintenance_or_power"))
            .addStructureFooter(StatCollector.translateToLocal("GT5U.MBTT.Structure.DataStick.PCB"))
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .toolTipFinisher();
        return tt;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEPCBBioChamber(this.mName);
    }

    // TODO use a different texture, though idk how that works
    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            OVERLAY_FRONT_PURIFICATION_PLANT,
            OVERLAY_FRONT_PURIFICATION_PLANT_GLOW,
            OVERLAY_FRONT_PURIFICATION_PLANT_ACTIVE,
            OVERLAY_FRONT_PURIFICATION_PLANT_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Textures.BlockIcons
            .getCasingTextureForId(GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings4, 1));
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        bioHatch = null;
        // Check self
        checkPiece(STRUCTURE_PIECE_BIO_CHAMBER, 2, 6, 0, errors);
    }

}
