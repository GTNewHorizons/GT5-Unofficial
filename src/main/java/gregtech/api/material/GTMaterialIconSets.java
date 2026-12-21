package gregtech.api.material;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.ruling_0.materiallib.api.IconSet;
import com.ruling_0.materiallib.api.MaterialLibClient;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.render.PipeFaceState;

/// Per-material art that GregTech draws itself and no item or block shape owns: tool heads and handles, pipe and wire
/// faces, and decorative cover faces. Each [IconSet] resolves through the material's texture set the same way a
/// shape's icons do.
///
/// [#register] creates the [IconSet]s client-side.
public final class GTMaterialIconSets {

    private GTMaterialIconSets() {}

    /// The item-atlas names, one per tool part drawn from a material in a tool's NBT.
    // spotless:off
    public static final Set<String> ITEM_NAMES = Set.of(
        "toolWrench", "toolCrowbar", "toolWireCutter", "toolScoop", "toolBranchCutter", "toolKnife",
        "toolKnifeButchery", "toolPlunger", "toolJackHammer", "toolTurbine", "toolTrowel", "handleTrowel",
        "handleFile", "handleSaw", "handleScrewdriver", "handleMallet", "toolHeadMallet", "toolHeadScrewdriver",
        "toolHeadSoldering", "toolHeadAngleGrinder", "toolHeadElectricSnips", "pocketMultiToolClosed",
        "pocketMultiToolKnife", "pocketMultiToolSaw", "pocketMultiToolFile", "pocketMultiToolScrewdriver",
        "pocketMultiToolWireCutter", "pocketMultiToolBranchCutter", "toolProspector", "toolProspectorElectricLuV",
        "toolProspectorElectricZPM", "toolProspectorElectricUV", "toolProspectorElectricUHV");
    // spotless:on

    /// The pipe and wire side art, each drawn per [PipeFaceState] as `<name>_<state>` on unconnected faces.
    public static final Set<String> FACE_STATE_BASES = Set.of("pipeSide", "wireSide");

    /// The per-size art of connected wire faces and of the wire inside connected cable faces, named after each wire
    /// shape and indexed by [gregtech.common.blocks.PipeShapeBlock#getSizeIndex].
    public static final List<String> WIRE_END_NAMES = List
        .of("wireGt01", "wireGt02", "wireGt04", "wireGt08", "wireGt12", "wireGt16");

    /// The block-atlas names: the pipe and wire side face states, the wire ends, the two decorative cover faces, the
    /// block-atlas foil cover, and the two material casing faces.
    public static final Set<String> BLOCK_NAMES = blockNames();

    private static final Map<String, IconSet> itemSets = new HashMap<>();
    private static final Map<String, IconSet> blockSets = new HashMap<>();

    /// Creates the icon sets for [#ITEM_NAMES] and [#BLOCK_NAMES]. Must run during preInit, before the first
    /// texture stitch.
    @SideOnly(Side.CLIENT)
    public static void register() {
        for (String name : ITEM_NAMES) {
            itemSets.put(name, MaterialLibClient.newIconSet("gregtech", name, IconSet.Atlas.ITEMS));
        }
        for (String name : BLOCK_NAMES) {
            blockSets.put(name, MaterialLibClient.newIconSet("gregtech", name, IconSet.Atlas.BLOCKS));
        }
    }

    /// Returns the item-atlas icon set named `name`, or null when none was declared.
    @SideOnly(Side.CLIENT)
    public static IconSet item(String name) {
        return itemSets.get(name);
    }

    /// Returns the block-atlas icon set named `name`, or null when none was declared.
    @SideOnly(Side.CLIENT)
    public static IconSet block(String name) {
        return blockSets.get(name);
    }

    /// The texture-set name of `base`'s art in connection state `state`, e.g. `pipeSide_3`.
    public static String faceStateName(String base, int state) {
        return base + "_" + state;
    }

    private static Set<String> blockNames() {
        Set<String> names = new HashSet<>(Set.of("block1", "block2", "foil", "blockCasing", "blockCasingAdvanced"));
        names.addAll(WIRE_END_NAMES);
        for (String base : FACE_STATE_BASES) {
            for (int state = 0; state < PipeFaceState.COUNT; state++) names.add(faceStateName(base, state));
        }
        return Set.copyOf(names);
    }
}
