package gregtech.common.pollution.pvnrt;

import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.entity.EntityLivingBase;

import com.gtnewhorizons.pvnrt.api.GasProtection;
import com.gtnewhorizons.pvnrt.api.Hazard;

import gregtech.api.hazards.HazardProtection;

@ParametersAreNonnullByDefault
public final class HazmatGasProtection implements GasProtection {

    private static final int HELMET_SLOT = 4;
    private static final double MASK_ONLY = 0.5;

    @Override
    public double getProtection(EntityLivingBase entity, Hazard hazard) {
        gregtech.api.hazards.Hazard gtHazard = toGregTech(hazard);
        if (HazardProtection.isWearingFullHazmatAgainst(entity, gtHazard)) return 1;
        if (gtHazard == gregtech.api.hazards.Hazard.GAS
            && HazardProtection.protectsAgainstHazard(entity, entity.getEquipmentInSlot(HELMET_SLOT), gtHazard)) {
            return MASK_ONLY;
        }
        return 0;
    }

    private static gregtech.api.hazards.Hazard toGregTech(Hazard hazard) {
        return switch (hazard) {
            case SUFFOCATION, PRESSURE -> gregtech.api.hazards.Hazard.SPACE;
            case HEAT -> gregtech.api.hazards.Hazard.HEAT;
            case COLD -> gregtech.api.hazards.Hazard.FROST;
            case TOXIC_GAS, ACID_RAIN -> gregtech.api.hazards.Hazard.GAS;
        };
    }
}
