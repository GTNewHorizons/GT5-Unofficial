package gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.processing;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.Muffler;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.commons.lang3.ArrayUtils;
import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.casing.Casings;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IHatchElement;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.render.RenderOverlay;
import gregtech.api.structure.error.ErrorType;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.GTUtilityClient;
import gregtech.api.util.IGTHatchAdder;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.common.pollution.PollutionConfig;
import gtPlusPlus.api.objects.minecraft.BlockPos;
import gtPlusPlus.core.item.chemistry.general.ItemGenericChemBase;
import gtPlusPlus.core.util.math.MathUtils;
import gtPlusPlus.core.util.minecraft.EntityUtils;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.nbthandlers.MTEHatchMillingBalls;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock.CustomIcon;

@IMetaTileEntity.SkipGenerateDescription
public class MTEIsaMill extends MTEExtendedPowerMultiBlockBase<MTEIsaMill>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private int casingAmount;
    // spotless:off
    private static final String[][] structure = {
        { "---", "DDD", "CCC", "CCC", "CCC", "CCC", "CCC", "CCC" },
        { "---", "D~D", "CGC", "CGC", "CGC", "CGC", "CGC", "CCC" },
        { "---", "DDD", "CCC", "CCC", "CCC", "CCC", "CCC", "CCC" }, };
    // spotless:on
    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static IStructureDefinition<MTEIsaMill> STRUCTURE_DEFINITION = null;

    private static final Set<GTUtility.ItemId> MILLING_BALLS = new HashSet<>();

    private static final IIconContainer frontFaceActive = new CustomIcon("iconsets/Grinder/GRINDER_ACTIVE5");
    private static final IIconContainer frontFace = new CustomIcon("iconsets/Grinder/GRINDER5");
    private static final IIconContainer[] faceOverlay = new IIconContainer[9];
    private static final IIconContainer[] faceOverlayActive = new IIconContainer[9];

    static {
        for (int i = 0; i < 9; i++) {
            faceOverlay[i] = new CustomIcon("iconsets/Grinder/GRINDER" + (i + 1));
            faceOverlayActive[i] = new CustomIcon("iconsets/Grinder/GRINDER_ACTIVE" + (i + 1));
        }
    }

    protected final List<RenderOverlay.OverlayTicket> overlayTickets = new ArrayList<>();

    private final ArrayList<MTEHatchMillingBalls> millingBallBuses = new ArrayList<>();
    private static final DamageSource ISA_MILL_DAMAGE_SOURCE = new DamageSource("gtpp.grinder")
        .setDamageBypassesArmor();
    private final ArrayList<BlockPos> frontBlockPosCache = new ArrayList<>();

    public MTEIsaMill(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEIsaMill(String aName) {
        super(aName);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.grinding_machine"))
            .addMarkdown(new ResourceLocation("gregtech", "isamill"))
            .addPerfectOCInfo()
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(3, 3, 8, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_2nd_layer"))
            .addCasing("40-43", Casings.IsaMillExteriorCasing.getLocalizedName(), false)
            .addCasing("8", Casings.IsaMillPiping.getLocalizedName(), false)
            .addCasing("5", Casings.IsaMillGearboxCasing.getLocalizedName(), false)
            .addMiscHatch(
                "1",
                GregtechItemList.Bus_Milling_Balls.get(1)
                    .getDisplayName(),
                StatCollector.translateToLocal("gt.mbtt.structure.any_casing"),
                1)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addMufflerHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addInputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addOutputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addAir(StatCollector.translateToLocal("gt.mbtt.structure.area_3x3_in_front_of_controller"))
            .toolTipFinisher();
        return tt;
    }

    @Override
    public IStructureDefinition<MTEIsaMill> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTEIsaMill>builder()
                .addShape(STRUCTURE_PIECE_MAIN, transpose(structure))
                .addElement(
                    'C',
                    ofChain(
                        buildHatchAdder(MTEIsaMill.class).atLeast(Maintenance)
                            .casingIndex(Casings.IsaMillExteriorCasing.textureId)
                            .hint(1)
                            .build(),
                        buildHatchAdder(MTEIsaMill.class).atLeast(InputBus, OutputBus, OutputHatch, Energy, Muffler)
                            .casingIndex(Casings.IsaMillExteriorCasing.textureId)
                            .hint(1)
                            .build(),
                        buildHatchAdder(MTEIsaMill.class).atLeast(MillingBallHatchElement.MILLING_BALL_BUS)
                            .shouldReject(t -> !t.millingBallBuses.isEmpty())
                            .casingIndex(Casings.IsaMillExteriorCasing.textureId)
                            .hint(1)
                            .build(),
                        onElementPass(x -> ++x.casingAmount, Casings.IsaMillExteriorCasing.asElement())))
                .addElement('D', Casings.IsaMillPiping.asElement())
                .addElement('G', Casings.IsaMillGearboxCasing.asElement())
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    private boolean addMillingBallBus(IGregTechTileEntity igte, int casingIndex) {
        if (igte == null) return false;
        if (igte.getMetaTileEntity() instanceof MTEHatchMillingBalls imte) {
            imte.updateTexture(casingIndex);
            imte.updateCraftingIcon(this.getMachineCraftingIcon(), this.getBaseMetaTileEntity());
            addIfSmartInput(imte);
            return millingBallBuses.add(imte);
        }

        return false;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 1, 1, 1);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 1, 1, 1, elementBudget, env, false, true);
    }

    @Override
    public void clearHatches() {
        super.clearHatches();
        millingBallBuses.clear();
    }

    public void updateFrontBlockPosCache() {
        if (!frontBlockPosCache.isEmpty()) return;
        IGregTechTileEntity igte = this.getBaseMetaTileEntity();
        if (igte == null) return;

        int tileX = igte.getXCoord();
        int tileY = igte.getYCoord();
        int tileZ = igte.getZCoord();

        // Check Casings
        int[] in = { -1, -1, -1 };
        int[] out = new int[3];
        for (int horizontalOffset = -1; horizontalOffset < 2; horizontalOffset++) {
            for (int verticalOffset = -1; verticalOffset < 2; verticalOffset++) {
                in[0] = horizontalOffset;
                in[1] = verticalOffset;

                this.getExtendedFacing()
                    .getWorldOffset(in, out);

                frontBlockPosCache.add(new BlockPos(tileX + out[0], tileY + out[1], tileZ + out[2], igte.getWorld()));
            }
        }
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        casingAmount = 0;
        frontBlockPosCache.clear();
        if (!checkPiece(STRUCTURE_PIECE_MAIN, 1, 1, 1, errors)) return;
        if (millingBallBuses.size() != 1) {
            errors.add(
                StructureErrors.hatchCount(
                    ErrorType.NOT_MATCH,
                    GregtechItemList.Bus_Milling_Balls.get(1),
                    millingBallBuses.size(),
                    1));
        }
        checkCasingMin(errors, casingAmount, 40);
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasMufflerHatch(errors);
        checkHasInputBus(errors);
        checkHasOutputBus(errors);
        updateFrontBlockPosCache();
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity baseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean active, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            facing,
            active,
            frontFace,
            frontFace,
            frontFaceActive,
            frontFaceActive);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.IsaMillExteriorCasing.getCasingTexture();
    }

    @Override
    public boolean isCorrectMachinePart(ItemStack aStack) {
        return getMaxEfficiency(aStack) > 0;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.millingRecipes;
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        if (aBaseMetaTileEntity.isServerSide()) {
            if (aTick % 20 == 0 && aBaseMetaTileEntity.isActive()) {
                checkForEntities(aBaseMetaTileEntity);
            }
        }
        super.onPostTick(aBaseMetaTileEntity, aTick);
    }

    private void updateFaceOverlay() {
        IGregTechTileEntity tile = getBaseMetaTileEntity();
        if (tile == null || tile.isServerSide()) return;

        GTUtilityClient.setTurbineOverlay(
            tile.getWorld(),
            tile.getXCoord(),
            tile.getYCoord(),
            tile.getZCoord(),
            getExtendedFacing(),
            tile.isActive() ? faceOverlayActive : faceOverlay,
            overlayTickets);
    }

    @Override
    public void onFirstTick(IGregTechTileEntity aBaseMetaTileEntity) {
        super.onFirstTick(aBaseMetaTileEntity);
        updateFaceOverlay();
    }

    @Override
    public void onTextureUpdate() {
        updateFaceOverlay();
    }

    @Override
    public void setExtendedFacing(ExtendedFacing newFacing) {
        boolean changed = newFacing != getExtendedFacing();
        super.setExtendedFacing(newFacing);
        if (changed) updateFaceOverlay();
    }

    @Override
    public void onRemoval() {
        super.onRemoval();
        if (getBaseMetaTileEntity().isClientSide()) GTUtilityClient.clearTurbineOverlay(overlayTickets);
    }

    public void checkForEntities(IGregTechTileEntity igte) {
        final ArrayList<EntityLivingBase> entities = getEntities(frontBlockPosCache, igte.getWorld());
        final boolean generateParticles = igte.isClientSide() && igte.isActive();

        for (EntityLivingBase foundEntity : entities) {
            if (foundEntity.getHealth() <= 0) continue;

            if (foundEntity instanceof EntityPlayer player) {
                if (player.capabilities.isCreativeMode || player.capabilities.disableDamage) continue;
                final int damage = getPlayerDamageValue(player);
                foundEntity.attackEntityFrom(ISA_MILL_DAMAGE_SOURCE, damage);
            } else {
                final int damage = Math.max(1, (int) (foundEntity.getMaxHealth() / 3));
                foundEntity.attackEntityFrom(ISA_MILL_DAMAGE_SOURCE, damage);
            }

            if (generateParticles) generateParticles(foundEntity);
        }
    }

    // 20 armor points add 80% damage reduction, more points add more damage reduction
    private int getPlayerDamageValue(EntityPlayer player) {
        int armorValue = player.getTotalArmorValue();
        int damage = 10;
        int reducedDamage = (int) (damage - damage * (armorValue * 0.04));
        return Math.max(reducedDamage, 0);
    }

    private static ArrayList<EntityLivingBase> getEntities(ArrayList<BlockPos> positionsToCheck, World world) {
        ArrayList<EntityLivingBase> entities = new ArrayList<>();
        HashSet<Chunk> chunksToCheck = new HashSet<>();
        if (!positionsToCheck.isEmpty()) {
            Chunk localChunk;
            for (BlockPos pos : positionsToCheck) {
                localChunk = world.getChunkFromBlockCoords(pos.xPos, pos.zPos);
                chunksToCheck.add(localChunk);
            }
        }
        // early exit
        if (chunksToCheck.isEmpty()) return entities;

        for (Chunk chunk : chunksToCheck) {
            if (!chunk.isChunkLoaded) continue;

            // noinspection unchecked
            List<Entity>[] entityLists = chunk.entityLists;
            for (List<Entity> entitySubList : entityLists) {
                for (Entity entity : entitySubList) {
                    if (!(entity instanceof EntityLivingBase livingBase)) continue;

                    BlockPos playerPos = EntityUtils.findBlockPosOfEntity(livingBase);
                    if (positionsToCheck.contains(playerPos)) {
                        entities.add(livingBase);
                    }
                }
            }
        }

        return entities;
    }

    private static void generateParticles(EntityLivingBase entity) {
        BlockPos playerPosBottom = EntityUtils.findBlockPosOfEntity(entity);
        BlockPos playerPosTop = playerPosBottom.getUp();
        ArrayList<BlockPos> entityPositions = new ArrayList<>();
        entityPositions.add(playerPosBottom);
        entityPositions.add(playerPosTop);
        for (int i = 0; i < 64; i++) {
            BlockPos effectPos = entityPositions.get(entity.height > 1f ? MathUtils.randInt(0, 1) : 0);
            float offsetX = MathUtils.randFloat(-0.35f, 0.35f);
            float offsetY = MathUtils.randFloat(-0.25f, 0.35f);
            float offsetZ = MathUtils.randFloat(-0.35f, 0.35f);
            entity.worldObj.spawnParticle(
                "reddust",
                effectPos.xPos + offsetX,
                effectPos.yPos + 0.3f + offsetY,
                effectPos.zPos + offsetZ,
                0.0D,
                0.0D,
                0.0D);
        }
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEIsaMill(this.mName);
    }

    @Override
    public int getPollutionPerSecond(ItemStack aStack) {
        return PollutionConfig.pollutionPerSecondMultiIsaMill;
    }

    public int getMaxBallDurability(ItemStack stack) {
        return ItemGenericChemBase.getMaxBallDurability(stack);
    }

    public static void registerMillingBall(ItemStack stack) {
        if (stack == null) return;
        MILLING_BALLS.add(GTUtility.ItemId.createWithoutNBT(stack));
    }

    public static boolean isMillingBall(ItemStack stack) {
        return stack != null && MILLING_BALLS.contains(GTUtility.ItemId.createWithoutNBT(stack));
    }

    static {
        registerMillingBall(GregtechItemList.Milling_Ball_Alumina.get(1));
        registerMillingBall(GregtechItemList.Milling_Ball_Soapstone.get(1));
    }

    @NotNull
    private ItemStack[] getAvailableMillingBalls() {
        if (millingBallBuses.size() != 1) return new ItemStack[0];

        MTEHatchMillingBalls bus = millingBallBuses.get(0);

        if (bus == null) return new ItemStack[0];
        @NotNull
        ArrayList<ItemStack> availableItems = bus.getContentUsageSlots();
        return availableItems.toArray(new ItemStack[0]);

    }

    private ItemStack searchForMillingBall(ItemStack[] itemInputs, ItemStack millingBallType) {
        for (final ItemStack input : itemInputs) {
            if (GTUtility.areStacksEqual(millingBallType, input, true)) return input;
        }
        return null;
    }

    private void damageMillingBall(ItemStack stack) {
        int damage = getMillingBallDamage(stack) + 1;
        if (damage >= getMaxBallDurability(stack)) {
            stack.stackSize -= 1;
        } else {
            setDamage(stack, damage);
        }
    }

    private int getMillingBallDamage(ItemStack stack) {
        return ItemGenericChemBase.getMillingBallDamage(stack);
    }

    private void setDamage(ItemStack stack, int amount) {
        ItemGenericChemBase.setMillingBallDamage(stack, amount);
    }

    @Override
    public OverclockCalculator createCalculator(KnobValues knobs) {
        return super.createCalculator(knobs).enablePerfectOC();
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            ItemStack millingBall;

            @NotNull
            @Override
            public CheckRecipeResult process() {
                if (getAvailableMillingBalls().length == 0) return SimpleCheckRecipeResult.ofFailure("no_milling_ball");
                return super.process();
            }

            @NotNull
            @Override
            protected CheckRecipeResult validateRecipe(@NotNull GTRecipe recipe) {
                ItemStack typeOfBall = null;
                for (ItemStack item : recipe.mInputs) {
                    if (isMillingBall(item)) {
                        typeOfBall = item;
                        break;
                    }
                }

                if (typeOfBall != null) {
                    millingBall = searchForMillingBall(getAvailableMillingBalls(), typeOfBall);
                    if (millingBall == null) {
                        return SimpleCheckRecipeResult.ofFailure("no_milling_ball");
                    }
                } else {
                    millingBall = null;
                    return CheckRecipeResultRegistry.NO_RECIPE;
                }
                return CheckRecipeResultRegistry.SUCCESSFUL;
            }

            @NotNull
            @Override
            public ItemStack[] prepareCatalyst(ItemStack[] inputs) {
                return ArrayUtils.addAll(inputs, getAvailableMillingBalls());
            }

            @NotNull
            @Override
            protected CheckRecipeResult onRecipeStart(@NotNull GTRecipe recipe) {
                if (GTUtility.isStackValid(millingBall)) {
                    damageMillingBall(millingBall);
                }
                millingBall = null;
                return super.onRecipeStart(recipe);
            }

        };
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @Override
    public boolean supportsBatchMode() {
        return true;
    }

    private enum MillingBallHatchElement implements IHatchElement<MTEIsaMill> {

        MILLING_BALL_BUS("gt.blockmachines.hatch.catalysts.name");

        private final String name;

        MillingBallHatchElement(String name) {
            this.name = name;
        }

        @Override
        public List<? extends Class<? extends IMetaTileEntity>> mteClasses() {
            return Collections.singletonList(MTEHatchMillingBalls.class);
        }

        @Override
        public IGTHatchAdder<? super MTEIsaMill> adder() {
            return MTEIsaMill::addMillingBallBus;
        }

        @Override
        public long count(MTEIsaMill mte) {
            return mte.millingBallBuses.size();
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
}
