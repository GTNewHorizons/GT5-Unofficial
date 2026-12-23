package gregtech.api.enums.materials;

import static gregtech.api.enums.materials.GTShapeStore.reg;

import com.ruling_0.materiallib.api.MaterialLibAPI;
import com.ruling_0.materiallib.api.Shape;
import com.ruling_0.materiallib.api.ShapeBlock;

import gregtech.common.blocks.FrameShapeBlock;
import gregtech.common.blocks.PipeShapeBlock;
import gregtech.common.blocks.PipeShapeBlock.PipeFamily;

/// Block [Shape] declarations for wires, cables, fluid pipes, item pipes and the frame box. Each is backed by a
/// [PipeShapeBlock] or [FrameShapeBlock] holding the id of the MTE that
/// [gregtech.loaders.preload.LoaderPipeShapeEntities] registers for it.
///
/// Fluid and item pipes share the `pipeTiny`..`pipeHuge` oredict prefixes, for disjoint material sets. The item
/// pipe shapes take their own names (`itemPipeTiny`..) but keep the shared prefixes.
public class TEBlockShapes {

    // spotless:off
    public static Shape wireGt01;
    public static Shape wireGt02;
    public static Shape wireGt04;
    public static Shape wireGt08;
    public static Shape wireGt12;
    public static Shape wireGt16;
    public static Shape cableGt01;
    public static Shape cableGt02;
    public static Shape cableGt04;
    public static Shape cableGt08;
    public static Shape cableGt12;
    public static Shape cableGt16;
    public static Shape pipeTiny;
    public static Shape pipeSmall;
    public static Shape pipeMedium;
    public static Shape pipeLarge;
    public static Shape pipeHuge;
    public static Shape pipeQuadruple;
    public static Shape pipeNonuple;
    public static Shape itemPipeTiny;
    public static Shape itemPipeSmall;
    public static Shape itemPipeMedium;
    public static Shape itemPipeLarge;
    public static Shape itemPipeHuge;
    public static Shape itemPipeRestrictiveTiny;
    public static Shape itemPipeRestrictiveSmall;
    public static Shape itemPipeRestrictiveMedium;
    public static Shape itemPipeRestrictiveLarge;
    public static Shape itemPipeRestrictiveHuge;
    public static Shape frameGt;
    // spotless:on

    public static void init() {
        // spotless:off
        wireGt01 = register(new PipeShapeBlock("wireGt01", "gt.oreprefix.1x_material_wire", 5800, PipeFamily.WIRE, 0, 1, 0.125F, "wireSide_15", "wireGt01"));
        wireGt02 = register(new PipeShapeBlock("wireGt02", "gt.oreprefix.2x_material_wire", 5801, PipeFamily.WIRE, 1, 1, 0.25F, "wireSide_15", "wireGt02"));
        wireGt04 = register(new PipeShapeBlock("wireGt04", "gt.oreprefix.4x_material_wire", 5802, PipeFamily.WIRE, 2, 1, 0.375F, "wireSide_15", "wireGt04"));
        wireGt08 = register(new PipeShapeBlock("wireGt08", "gt.oreprefix.8x_material_wire", 5803, PipeFamily.WIRE, 3, 1, 0.5F, "wireSide_15", "wireGt08"));
        wireGt12 = register(new PipeShapeBlock("wireGt12", "gt.oreprefix.12x_material_wire", 5804, PipeFamily.WIRE, 4, 1, 0.625F, "wireSide_15", "wireGt12"));
        wireGt16 = register(new PipeShapeBlock("wireGt16", "gt.oreprefix.16x_material_wire", 5805, PipeFamily.WIRE, 5, 1, 0.75F, "wireSide_15", "wireGt16"));
        cableGt01 = register(new PipeShapeBlock("cableGt01", "gt.oreprefix.1x_material_cable", 5806, PipeFamily.CABLE, 0, 1, 0.25F, "wireSide_15", "cableGt01"));
        cableGt02 = register(new PipeShapeBlock("cableGt02", "gt.oreprefix.2x_material_cable", 5807, PipeFamily.CABLE, 1, 1, 0.375F, "wireSide_15", "cableGt02"));
        cableGt04 = register(new PipeShapeBlock("cableGt04", "gt.oreprefix.4x_material_cable", 5808, PipeFamily.CABLE, 2, 1, 0.5F, "wireSide_15", "cableGt04"));
        cableGt08 = register(new PipeShapeBlock("cableGt08", "gt.oreprefix.8x_material_cable", 5809, PipeFamily.CABLE, 3, 1, 0.625F, "wireSide_15", "cableGt08"));
        cableGt12 = register(new PipeShapeBlock("cableGt12", "gt.oreprefix.12x_material_cable", 5810, PipeFamily.CABLE, 4, 1, 0.75F, "wireSide_15", "cableGt12"));
        cableGt16 = register(new PipeShapeBlock("cableGt16", "gt.oreprefix.16x_material_cable", 5811, PipeFamily.CABLE, 5, 1, 0.875F, "wireSide_15", "cableGt16"));
        pipeTiny = register(new PipeShapeBlock("pipeTiny", "gt.oreprefix.tiny_material_fluid_pipe", 5812, PipeFamily.FLUID, 0, 1, 0.25F, "pipeTiny", "pipeTiny"));
        pipeSmall = register(new PipeShapeBlock("pipeSmall", "gt.oreprefix.small_material_fluid_pipe", 5813, PipeFamily.FLUID, 1, 1, 0.375F, "pipeSmall", "pipeSmall"));
        pipeMedium = register(new PipeShapeBlock("pipeMedium", "gt.oreprefix.material_fluid_pipe", 5814, PipeFamily.FLUID, 2, 1, 0.5F, "pipeMedium", "pipeMedium"));
        pipeLarge = register(new PipeShapeBlock("pipeLarge", "gt.oreprefix.large_material_fluid_pipe", 5815, PipeFamily.FLUID, 3, 1, 0.625F, "pipeLarge", "pipeLarge"));
        pipeHuge = register(new PipeShapeBlock("pipeHuge", "gt.oreprefix.huge_material_fluid_pipe", 5816, PipeFamily.FLUID, 4, 1, 0.875F, "pipeHuge", "pipeHuge"));
        pipeQuadruple = register(new PipeShapeBlock("pipeQuadruple", "gt.oreprefix.quadruple_material_fluid_pipe", 5817, PipeFamily.FLUID_MULTI, 2, 4, 1.0F, "pipeQuadruple", "pipeQuadruple"));
        pipeNonuple = register(new PipeShapeBlock("pipeNonuple", "gt.oreprefix.nonuple_material_fluid_pipe", 5818, PipeFamily.FLUID_MULTI, 2, 9, 1.0F, "pipeNonuple", "pipeNonuple"));
        itemPipeTiny = register(new PipeShapeBlock("itemPipeTiny", "gt.oreprefix.tiny_material_item_pipe", 5819, PipeFamily.ITEM, 0, 1, 0.25F, "pipeTiny", "pipeTiny"));
        itemPipeSmall = register(new PipeShapeBlock("itemPipeSmall", "gt.oreprefix.small_material_item_pipe", 5820, PipeFamily.ITEM, 1, 1, 0.375F, "pipeSmall", "pipeSmall"));
        itemPipeMedium = register(new PipeShapeBlock("itemPipeMedium", "gt.oreprefix.material_item_pipe", 5821, PipeFamily.ITEM, 2, 1, 0.5F, "pipeMedium", "pipeMedium"));
        itemPipeLarge = register(new PipeShapeBlock("itemPipeLarge", "gt.oreprefix.large_material_item_pipe", 5822, PipeFamily.ITEM, 3, 1, 0.625F, "pipeLarge", "pipeLarge"));
        itemPipeHuge = register(new PipeShapeBlock("itemPipeHuge", "gt.oreprefix.huge_material_item_pipe", 5823, PipeFamily.ITEM, 4, 1, 0.875F, "pipeHuge", "pipeHuge"));
        itemPipeRestrictiveTiny = register(new PipeShapeBlock("itemPipeRestrictiveTiny", "gt.oreprefix.tiny_restrictive_material_item_pipe", 5824, PipeFamily.ITEM_RESTRICTIVE, 0, 1, 0.25F, "pipeTiny", "pipeRestrictiveTiny"));
        itemPipeRestrictiveSmall = register(new PipeShapeBlock("itemPipeRestrictiveSmall", "gt.oreprefix.small_restrictive_material_item_pipe", 5825, PipeFamily.ITEM_RESTRICTIVE, 1, 1, 0.375F, "pipeSmall", "pipeRestrictiveSmall"));
        itemPipeRestrictiveMedium = register(new PipeShapeBlock("itemPipeRestrictiveMedium", "gt.oreprefix.restrictive_material_item_pipe", 5826, PipeFamily.ITEM_RESTRICTIVE, 2, 1, 0.5F, "pipeMedium", "pipeRestrictiveMedium"));
        itemPipeRestrictiveLarge = register(new PipeShapeBlock("itemPipeRestrictiveLarge", "gt.oreprefix.large_restrictive_material_item_pipe", 5827, PipeFamily.ITEM_RESTRICTIVE, 3, 1, 0.625F, "pipeLarge", "pipeRestrictiveLarge"));
        itemPipeRestrictiveHuge = register(new PipeShapeBlock("itemPipeRestrictiveHuge", "gt.oreprefix.huge_restrictive_material_item_pipe", 5828, PipeFamily.ITEM_RESTRICTIVE, 4, 1, 0.875F, "pipeHuge", "pipeRestrictiveHuge"));
        frameGt = register(new FrameShapeBlock("frameGt", 5829, "frameGt")).setLocalizationFormatKey("gt.oreprefix.material_frame_box");
        // spotless:on
    }

    /// Registers every shape declared here with the game under the `gregtech` domain. Call at the start of GregTech's
    /// preInit, before its oredict catch-up.
    public static void registerWithGame() {
        MaterialLibAPI.registerShapeWithGame(wireGt01);
        MaterialLibAPI.registerShapeWithGame(wireGt02);
        MaterialLibAPI.registerShapeWithGame(wireGt04);
        MaterialLibAPI.registerShapeWithGame(wireGt08);
        MaterialLibAPI.registerShapeWithGame(wireGt12);
        MaterialLibAPI.registerShapeWithGame(wireGt16);
        MaterialLibAPI.registerShapeWithGame(cableGt01);
        MaterialLibAPI.registerShapeWithGame(cableGt02);
        MaterialLibAPI.registerShapeWithGame(cableGt04);
        MaterialLibAPI.registerShapeWithGame(cableGt08);
        MaterialLibAPI.registerShapeWithGame(cableGt12);
        MaterialLibAPI.registerShapeWithGame(cableGt16);
        MaterialLibAPI.registerShapeWithGame(pipeTiny);
        MaterialLibAPI.registerShapeWithGame(pipeSmall);
        MaterialLibAPI.registerShapeWithGame(pipeMedium);
        MaterialLibAPI.registerShapeWithGame(pipeLarge);
        MaterialLibAPI.registerShapeWithGame(pipeHuge);
        MaterialLibAPI.registerShapeWithGame(pipeQuadruple);
        MaterialLibAPI.registerShapeWithGame(pipeNonuple);
        MaterialLibAPI.registerShapeWithGame(itemPipeTiny);
        MaterialLibAPI.registerShapeWithGame(itemPipeSmall);
        MaterialLibAPI.registerShapeWithGame(itemPipeMedium);
        MaterialLibAPI.registerShapeWithGame(itemPipeLarge);
        MaterialLibAPI.registerShapeWithGame(itemPipeHuge);
        MaterialLibAPI.registerShapeWithGame(itemPipeRestrictiveTiny);
        MaterialLibAPI.registerShapeWithGame(itemPipeRestrictiveSmall);
        MaterialLibAPI.registerShapeWithGame(itemPipeRestrictiveMedium);
        MaterialLibAPI.registerShapeWithGame(itemPipeRestrictiveLarge);
        MaterialLibAPI.registerShapeWithGame(itemPipeRestrictiveHuge);
        MaterialLibAPI.registerShapeWithGame(frameGt);
    }

    private static Shape register(ShapeBlock block) {
        return reg(MaterialLibAPI.registerBlockShape(block));
    }

    private TEBlockShapes() {}
}
