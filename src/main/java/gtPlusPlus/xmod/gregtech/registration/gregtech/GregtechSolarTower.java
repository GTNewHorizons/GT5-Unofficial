package gtPlusPlus.xmod.gregtech.registration.gregtech;

import static gregtech.api.enums.MetaTileEntityIDs.Industrial_Solar_Tower;

import gregtech.api.enums.GTValues;
import gregtech.api.recipe.RecipeMaps;
import gtPlusPlus.core.material.MaterialMisc;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.production.MTESolarTower;

public class GregtechSolarTower {

    public static void run() {
        run1();
    }

    private static void run1() {
        // Solar Tower
        GregtechItemList.Industrial_Solar_Tower.set(
            new MTESolarTower(Industrial_Solar_Tower.ID, "solartower.controller.tier.single", "Solar Tower")
                .getStackForm(1L));

        // NEI recipe
        GTValues.RA.stdBuilder()
            .fluidInputs(MaterialMisc.SOLAR_SALT_COLD.getFluidStack(1000))
            .fluidOutputs(MaterialMisc.SOLAR_SALT_HOT.getFluidStack(1000))
            .duration(0)
            .eut(0)
            .addTo(RecipeMaps.solarTowerRecipes);
    }
}
