package gregtech.api.logic.knob;

import static gregtech.api.enums.GTValues.V;
import static gregtech.api.enums.GTValues.VN;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.HatchElement;
import gregtech.api.interfaces.IHatchElement;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.metatileentity.implementations.MTEHatchEnergyDebug;
import tectech.thing.metaTileEntity.hatch.MTEHatchEnergyMulti;

/** A registered energy hatch: regular, multi-amp or laser. Exotic hatches are the multi-amp and laser ones. */
public record EnergyHatch(int metaTileId, int tier, long amperage, boolean isExotic) {

    @Nullable
    public static EnergyHatch of(@Nullable MTEHatch hatch) {
        if (hatch == null || hatch.getBaseMetaTileEntity() == null) return null;
        final int id = hatch.getBaseMetaTileEntity()
            .getMetaTileID();
        return new EnergyHatch(id, hatch.mTier, hatch.maxWorkingAmperesIn(), hatch instanceof MTEHatchEnergyMulti);
    }

    public long getEUt() {
        return V[tier] * amperage;
    }

    public String getName() {
        return StatCollector.translateToLocalFormatted("gt.knob.energy_hatch.label", VN[tier], amperage);
    }

    public ItemStack getItem() {
        return new ItemStack(GregTechAPI.sBlockMachines, 1, metaTileId);
    }

    /**
     * @param descriptions the lang keys of {@link IHatchElement#getDescriptionLangKeys} of the elements of a structure
     */
    public boolean isDescribedIn(Set<String> descriptions) {
        if (!isExotic) return descriptions.contains(HatchElement.Energy.getDescriptionLangKey());
        final boolean isMultiAmp = GregTechAPI.METATILEENTITIES[metaTileId] instanceof MTEHatchEnergyMulti hatch
            && hatch.getHatchType() == 1;
        return descriptions.contains(HatchElement.ExoticEnergy.getDescriptionLangKey())
            || (isMultiAmp && descriptions.contains(HatchElement.MultiAmpEnergy.getDescriptionLangKey()));
    }

    /** Returns the hatches in order of EU/t. */
    static List<EnergyHatch> readRegisteredHatches() {
        final List<EnergyHatch> hatches = new ArrayList<>();
        for (int id = 0; id < GregTechAPI.METATILEENTITIES.length; id++) {
            final IMetaTileEntity prototype = GregTechAPI.METATILEENTITIES[id];
            final boolean isRegular = prototype instanceof MTEHatchEnergy
                && !(prototype instanceof MTEHatchEnergyDebug);
            if (!(isRegular || prototype instanceof MTEHatchEnergyMulti)) continue;

            final MTEHatch hatch = (MTEHatch) prototype;
            hatches.add(new EnergyHatch(id, hatch.mTier, hatch.maxWorkingAmperesIn(), !isRegular));
        }
        hatches.sort(Comparator.comparingLong(EnergyHatch::getEUt));
        return hatches;
    }
}
