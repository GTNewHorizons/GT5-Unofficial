package gregtech.api.enums.materials;

import static gregtech.api.enums.materials.GTShapeStore.reg;

import java.util.Locale;

import com.ruling_0.materiallib.api.MaterialLibAPI;
import com.ruling_0.materiallib.api.Shape;

import gregtech.api.GregTechAPI;
import gregtech.api.material.MaterialUtils;
import gregtech.common.blocks.SheetmetalShapeBlock;

/// Simple block shapes. More advanced TE-holding ones are set in [TEBlockShapes].
public class BlockShapes {

    public static Shape block;
    public static Shape blockCasing;
    public static Shape blockCasingAdvanced;
    public static Shape sheetmetal;

    public static void init() {
        block = reg(
            MaterialLibAPI.newBlockShape("gregtech", "block")
                .localizationFormatKey("gt.oreprefix.block_of_material")
                .oreDict("block")
                .harvestLevel((material, variant) -> 1)
                .iconPath(
                    (shape, material) -> "gregtech:materials/blocks/" + MaterialUtils.internalName(material)
                        .toLowerCase(Locale.ROOT))
                .onPlace(GregTechAPI::causeMachineUpdate)
                .onBreak(GregTechAPI::causeMachineUpdate)
                .beaconBase()
                .build());
        blockCasing = casingShape("blockCasing", "gt.oreprefix.bolted_material_casing");
        blockCasingAdvanced = casingShape("blockCasingAdvanced", "gt.oreprefix.rebolted_material_casing");
        sheetmetal = reg(
            MaterialLibAPI.registerBlockShape(new SheetmetalShapeBlock("sheetmetal", "sheetmetal"))
                .setLocalizationFormatKey("gt.oreprefix.material_sheetmetal"));
    }

    /// Registers `sheetmetal` with the game under the `gregtech` domain, then its dynamic lang names. Call at the start
    /// of GregTech's preInit, before its oredict catch-up.
    public static void registerWithGame() {
        MaterialLibAPI.registerShapeWithGame(sheetmetal);
        ((SheetmetalShapeBlock) MaterialLibAPI.getBlock(sheetmetal)).registerDynamicNames();
    }

    private static Shape casingShape(String name, String displayFormatKey) {
        return reg(
            MaterialLibAPI.newBlockShape("gregtech", name)
                .localizationFormatKey(displayFormatKey)
                .oreDict(name)
                .harvestTool("wrench")
                .harvestLevel((material, variant) -> 2)
                .onPlace(GregTechAPI::causeMachineUpdate)
                .onBreak(GregTechAPI::causeMachineUpdate)
                .build());
    }

    private BlockShapes() {}
}
