package gregtech.common.pollution.pvnrt;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.entity.EntityLivingBase;

import com.gtnewhorizons.pvnrt.api.AirHazard;
import com.gtnewhorizons.pvnrt.api.GasProtection;

import gregtech.api.hazards.Hazard;
import gregtech.api.hazards.HazardProtection;

@ParametersAreNonnullByDefault
public final class HazmatGasProtection implements GasProtection {

    private static final int HELMET_SLOT = 4;
    private static final double MASK_ONLY = 0.5;

    @Override
    public double getProtection(EntityLivingBase entity, AirHazard hazard) {
        Hazard gtHazard = toGregTech(hazard);
        if (gtHazard == null) return 0;
        if (HazardProtection.isWearingFullHazmatAgainst(entity, gtHazard)) return 1;
        if (gtHazard == Hazard.GAS
            && HazardProtection.protectsAgainstHazard(entity, entity.getEquipmentInSlot(HELMET_SLOT), gtHazard)) {
            return MASK_ONLY;
        }
        return 0;
    }

    @Nullable
    private static Hazard toGregTech(AirHazard hazard) {
        return switch (hazard) {
            case SUFFOCATION, PRESSURE -> Hazard.SPACE;
            case HEAT -> Hazard.HEAT;
            case COLD -> Hazard.FROST;
            case SULFUR_DIOXIDE, CARBON_MONOXIDE, ACID_RAIN -> Hazard.GAS;
            default -> null;
        };
    }
}
