package goodgenerator.main;

import java.io.File;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import cpw.mods.fml.relauncher.FMLInjectionData;

public class GGConfigLoader {

    private static final String CONFIG_VERSION = "2";
    private static final int DEFAULT_TACHYON_EFFICIENCY = 325;
    private static final int DEFAULT_CRYOTHEUM_EFFICIENCY = 175;

    public static final Configuration GG_Config = new Configuration(
        new File(new File((File) FMLInjectionData.data()[6], "config"), "GoodGenerator.cfg"),
        CONFIG_VERSION);

    public static int LiquidAirConsumptionPerSecond = 2400;
    public static int[] NaquadahFuelVoltage = new int[] { 12960, 2200, 32400, 975000, 2300000, 9511000, 88540000,
        399576000, 2077795200 };
    public static int[] NaquadahFuelTime = new int[] { 100, 500, 150, 60, 70, 80, 100, 160, 240 };
    public static int[] CoolantEfficiency = new int[] { DEFAULT_TACHYON_EFFICIENCY, DEFAULT_CRYOTHEUM_EFFICIENCY, 150,
        105 };
    public static int[] ExcitedLiquidCoe = new int[] { 64, 16, 4, 3, 2 };

    public static void run() {
        loadCategory();
        loadProperty();
    }

    private static void loadProperty() {
        NaquadahFuelVoltage[0] = GG_Config
            .get("LargeNaquadahReactor", "Uranium Based Liquid Fuel Basic Output Voltage", NaquadahFuelVoltage[0])
            .getInt();
        NaquadahFuelTime[0] = GG_Config
            .get("LargeNaquadahReactor", "Uranium Based Liquid Fuel Burning Time", NaquadahFuelTime[0])
            .getInt();
        NaquadahFuelVoltage[1] = GG_Config
            .get("LargeNaquadahReactor", "Thorium Based Liquid Fuel Basic Output Voltage", NaquadahFuelVoltage[1])
            .getInt();
        NaquadahFuelTime[1] = GG_Config
            .get("LargeNaquadahReactor", "Thorium Based Liquid Fuel Burning Time", NaquadahFuelTime[1])
            .getInt();
        NaquadahFuelVoltage[2] = GG_Config
            .get("LargeNaquadahReactor", "Plutonium Based Liquid Fuel Basic Output Voltage", NaquadahFuelVoltage[2])
            .getInt();
        NaquadahFuelTime[2] = GG_Config
            .get("LargeNaquadahReactor", "Plutonium Based Liquid Fuel Burning Time", NaquadahFuelTime[2])
            .getInt();
        NaquadahFuelVoltage[3] = GG_Config
            .get("LargeNaquadahReactor", "Naquadah Fuel MkI Basic Output Voltage", NaquadahFuelVoltage[3])
            .getInt();
        NaquadahFuelTime[3] = GG_Config
            .get("LargeNaquadahReactor", "Naquadah Fuel MkI Burning Time", NaquadahFuelTime[3])
            .getInt();
        NaquadahFuelVoltage[4] = GG_Config
            .get("LargeNaquadahReactor", "Naquadah Fuel MkII Basic Output Voltage", NaquadahFuelVoltage[4])
            .getInt();
        NaquadahFuelTime[4] = GG_Config
            .get("LargeNaquadahReactor", "Naquadah Fuel MkII Burning Time", NaquadahFuelTime[4])
            .getInt();
        NaquadahFuelVoltage[5] = GG_Config
            .get("LargeNaquadahReactor", "Naquadah Fuel MkIII Basic Output Voltage", NaquadahFuelVoltage[5])
            .getInt();
        NaquadahFuelTime[5] = GG_Config
            .get("LargeNaquadahReactor", "Naquadah Fuel MkIII Burning Time", NaquadahFuelTime[5])
            .getInt();
        NaquadahFuelVoltage[6] = GG_Config
            .get("LargeNaquadahReactor", "Naquadah Fuel MkIV Basic Output Voltage", NaquadahFuelVoltage[6])
            .getInt();
        NaquadahFuelTime[6] = GG_Config
            .get("LargeNaquadahReactor", "Naquadah Fuel MkIV Burning Time", NaquadahFuelTime[6])
            .getInt();
        NaquadahFuelVoltage[7] = GG_Config
            .get("LargeNaquadahReactor", "Naquadah Fuel MkV Basic Output Voltage", NaquadahFuelVoltage[7])
            .getInt();
        NaquadahFuelTime[7] = GG_Config
            .get("LargeNaquadahReactor", "Naquadah Fuel MkV Burning Time", NaquadahFuelTime[7])
            .getInt();
        NaquadahFuelVoltage[8] = GG_Config
            .get("LargeNaquadahReactor", "Naquadah Fuel MkVI Basic Output Voltage", NaquadahFuelVoltage[8])
            .getInt();
        NaquadahFuelTime[8] = GG_Config
            .get("LargeNaquadahReactor", "Naquadah Fuel MkVI Burning Time", NaquadahFuelTime[8])
            .getInt();
        String loadedConfigVersion = GG_Config.getLoadedConfigVersion();
        boolean unversioned = loadedConfigVersion == null;
        boolean migrateTachyonEfficiency = unversioned || "1".equals(loadedConfigVersion);
        Property tachyonEfficiency = GG_Config
            .get("LargeNaquadahReactor", "Tachyon Fluid Efficiency", DEFAULT_TACHYON_EFFICIENCY);
        Property cryotheumEfficiency = GG_Config
            .get("LargeNaquadahReactor", "Cryotheum Efficiency", DEFAULT_CRYOTHEUM_EFFICIENCY);
        // Migrate each old generated default once while preserving other configured values.
        if (migrateTachyonEfficiency && tachyonEfficiency.getInt() == 500) {
            tachyonEfficiency.set(DEFAULT_TACHYON_EFFICIENCY);
        }
        if (unversioned && cryotheumEfficiency.getInt() == 275) {
            cryotheumEfficiency.set(DEFAULT_CRYOTHEUM_EFFICIENCY);
        }
        CoolantEfficiency[0] = tachyonEfficiency.getInt();
        CoolantEfficiency[1] = cryotheumEfficiency.getInt();
        CoolantEfficiency[2] = GG_Config.get("LargeNaquadahReactor", "Super Coolant Efficiency", CoolantEfficiency[2])
            .getInt();
        CoolantEfficiency[3] = GG_Config.get("LargeNaquadahReactor", "IC2 Coolant Efficiency", CoolantEfficiency[3])
            .getInt();
        ExcitedLiquidCoe[0] = GG_Config
            .get("LargeNaquadahReactor", "Spatially Enlarged Fluid Magnification", ExcitedLiquidCoe[0])
            .getInt();
        ExcitedLiquidCoe[1] = GG_Config
            .get("LargeNaquadahReactor", "Atomic Separation Catalyst Magnification", ExcitedLiquidCoe[1])
            .getInt();
        ExcitedLiquidCoe[2] = GG_Config.get("LargeNaquadahReactor", "Naquadah Magnification", ExcitedLiquidCoe[2])
            .getInt();
        ExcitedLiquidCoe[3] = GG_Config.get("LargeNaquadahReactor", "Uranium-235 Magnification", ExcitedLiquidCoe[3])
            .getInt();
        ExcitedLiquidCoe[4] = GG_Config.get("LargeNaquadahReactor", "Caesium Magnification", ExcitedLiquidCoe[4])
            .getInt();
        LiquidAirConsumptionPerSecond = Math.max(
            GG_Config.get("LargeNaquadahReactor", "Liquid Air Consumption Per Second", LiquidAirConsumptionPerSecond)
                .getInt(),
            0);

        if (GG_Config.hasChanged() || migrateTachyonEfficiency) GG_Config.save();
    }

    private static void loadCategory() {
        GG_Config
            .addCustomCategoryComment("LargeNaquadahReactor", "Set fuel value, coolant or excited liquid property.");
        GG_Config.addCustomCategoryComment("NaquadahRework", "About the naquadah line");
    }
}
