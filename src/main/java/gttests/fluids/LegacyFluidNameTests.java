package gttests.fluids;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;
import com.ruling_0.materiallib.api.Material;
import com.ruling_0.materiallib.api.MaterialLibAPI;
import com.ruling_0.materiallib.api.Shape;

import gregtech.api.enums.Mods;
import gregtech.api.enums.materials.FluidShapes;
import gregtech.api.enums.materials.Materials;

/// Fluids saved under their legacy names load as the MaterialLib fluids that replaced them.
@GameTestHolder(Mods.ModIDs.GREG_TECH)
public class LegacyFluidNameTests {

    @GameTest(timeoutTicks = 20, batch = "gt5.fluids")
    public static void savedLegacyFluidStacksLoadAsTheirMaterialFluids(GameTestHelper helper) {
        assertLoadsAs(helper, "molten.iron", Materials.Iron, FluidShapes.fluidMolten);
        assertLoadsAs(helper, "hydrogen", Materials.Hydrogen, FluidShapes.fluidGas);
        assertLoadsAs(helper, "plasma.helium", Materials.Helium, FluidShapes.fluidPlasma);
        helper.succeed();
    }

    @GameTest(timeoutTicks = 20, batch = "gt5.fluids")
    @SuppressWarnings("deprecation")
    public static void renamedFluidsReportTheirLegacyName(GameTestHelper helper) {
        Fluid hydrogen = MaterialLibAPI.getFluid(Materials.Hydrogen, FluidShapes.fluidGas);
        helper.assertEquals("hydrogen", FluidShapes.legacyFluidName(hydrogen), "legacy name of hydrogen gas");
        helper.succeed();
    }

    private static void assertLoadsAs(GameTestHelper helper, String legacyName, Material material, Shape shape) {
        Fluid expected = MaterialLibAPI.getFluid(material, shape);
        helper.assertTrue(
            !expected.getName()
                .equals(legacyName),
            legacyName + " was not renamed");
        NBTTagCompound saved = new NBTTagCompound();
        saved.setString("FluidName", legacyName);
        saved.setInteger("Amount", 144);
        FluidStack loaded = FluidStack.loadFluidStackFromNBT(saved);
        helper.assertTrue(
            loaded != null && loaded.getFluid() == expected,
            legacyName + " did not load as " + expected.getName());
        helper.assertTrue(FluidRegistry.getFluid(legacyName) == expected, "lookup of " + legacyName);
    }
}
