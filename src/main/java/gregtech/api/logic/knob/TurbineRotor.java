package gregtech.api.logic.knob;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;

import bartworks.system.material.Werkstoff;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.items.MetaGeneratedTool;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.TurbineStatCalculator;
import gregtech.common.items.IDMetaTool01;
import gregtech.common.items.MetaGeneratedTool01;

/** Wear doesn't change the output, so the record leaves out the wear. */
public record TurbineRotor(Materials material, IDMetaTool01 size) {

    private static final List<IDMetaTool01> SIZES = List
        .of(IDMetaTool01.TURBINE_SMALL, IDMetaTool01.TURBINE, IDMetaTool01.TURBINE_LARGE, IDMetaTool01.TURBINE_HUGE);

    /** Returns null when {@code stack} isn't a rotor. */
    @Nullable
    public static TurbineRotor of(@Nullable ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof MetaGeneratedTool01)) return null;
        for (IDMetaTool01 size : SIZES) {
            // a tool has a second damage value for the empty electric version
            final boolean isSize = stack.getItemDamage() == size.ID || stack.getItemDamage() == size.ID + 1;
            if (isSize) return new TurbineRotor(MetaGeneratedTool.getPrimaryMaterial(stack), size);
        }
        return null;
    }

    public ItemStack getItem() {
        return MetaGeneratedTool01.INSTANCE.getToolWithStats(size.ID, 1, material, material, null);
    }

    public String getName() {
        return getItem().getDisplayName();
    }

    public TurbineStatCalculator getStats() {
        return new TurbineStatCalculator(MetaGeneratedTool01.INSTANCE, getItem());
    }

    /** Returns the materials that have turbine blades. */
    public static List<Materials> collectMaterials() {
        // TODO: merge the two loops into one loop over MaterialLibAPI.getMaterials() after the merge of PR #8414
        final List<Materials> materials = new ArrayList<>();
        for (Materials material : GregTechAPI.sGeneratedMaterials) {
            if (material == null || material.mDurability <= 0 || material.mToolSpeed <= 0) continue;
            if (GTOreDictUnificator.get(OrePrefixes.turbineBlade, material, 1L) != null) materials.add(material);
        }

        // sGeneratedMaterials doesn't have the BartWorks materials
        for (Werkstoff werkstoff : Werkstoff.werkstoffHashSet) {
            if (!werkstoff.hasItemType(OrePrefixes.turbineBlade)) continue;
            final Materials material = werkstoff.getBridgeMaterial();
            if (material != null && material.mDurability > 0 && material.mToolSpeed > 0) materials.add(material);
        }
        return materials;
    }

    /** Returns the rotors in order of (tool quality, material name, size). */
    static List<TurbineRotor> createRotors() {
        final List<Materials> materials = collectMaterials();
        materials.sort(
            Comparator.comparingInt((Materials material) -> material.mToolQuality)
                .thenComparing(material -> material.mName));

        final List<TurbineRotor> rotors = new ArrayList<>();
        for (Materials material : materials) {
            for (IDMetaTool01 size : SIZES) rotors.add(new TurbineRotor(material, size));
        }
        return rotors;
    }
}
