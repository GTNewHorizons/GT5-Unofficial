package bartworks.common.configs;

import com.gtnewhorizon.gtnhlib.config.Config;

import gregtech.api.enums.Mods;

@Config(modid = Mods.ModIDs.BART_WORKS, filename = Mods.ModIDs.BART_WORKS)
@Config.LangKeyPattern(pattern = "GT5U.gui.config.%cat.%field", fullyQualified = true)
@Config.RequiresMcRestart
public class Configuration {

    public static final CrossModInteractions crossModInteractions = new CrossModInteractions();

    public static final Multiblocks multiblocks = new Multiblocks();

    public static final Tooltip tooltip = new Tooltip();

    public static final SingleBlocks singleBlocks = new SingleBlocks();

    public static final RossRuinMetas rossRuinMetas = new RossRuinMetas();

    @Config.Comment("Crossmod interactions section.")
    public static class CrossModInteractions {

        @Config.Comment("The Dim ID for Ross128b")
        @Config.DefaultInt(64)
        public int ross128BID;

        @Config.Comment("The Dim ID for Ross128ba (Ross128b's Moon)")
        @Config.DefaultInt(63)
        public int ross128BAID;

        @Config.Ignore()
        public static int ross128btier = 3;

        @Config.Ignore()
        public static int ross128batier = 5;

        @Config.Comment("Higher Values mean lesser Ruins.")
        @Config.DefaultInt(512)
        public int ross128bRuinChance;

        @Config.Comment("If the Ross128 System should be activated, DO NOT CHANGE AFTER WORLD GENERATION")
        @Config.DefaultBoolean(true)
        public boolean Ross128Enabled;

        @Config.Comment("1 = Moon Lander, 2 = Landing Balloons, 3 = Asteroid Lander")
        @Config.DefaultEnum("AsteroidsLander")
        public LanderType landerType;

        @Config.Comment("True disables the magical Forest Biome on Ross for more performance during World generation.")
        @Config.DefaultBoolean(false)
        public boolean disableMagicalForest;
    }

    @Config.Comment("Multiblocks section.")
    public static class Multiblocks {

        @Config.Ignore()
        public static int megaMachinesMax = 256;

        @Config.Ignore()
        public static int bioVatMaxParallelBonus = 1_000;

        @Config.Comment({
            "This is a blacklist for the Void Miner, blacklisted ores will not enter the drop prize pool.",
            "Please fill in the Unique Identifier of Ore and connect Damage with a colon,",
            "For example: minecraft:quartz_ore:0" })
        @Config.DefaultStringList({})
        public String[] voidMinerBlacklist;

        @Config.Comment({ "Void Miner blacklist by MaterialLib material name; stable when the material set changes.",
            "Entry forms: \"<Material>\" = every ore and oreSmall variant of that material;",
            "\"<Material>:ore\" or \"<Material>:oreSmall\" = every variant of that shape;",
            "\"<Material>:ore_<stonetype>\" = one variant, e.g. \"Tellurium:ore_stone\"." })
        @Config.DefaultStringList({})
        public String[] voidMinerBlacklistMaterials;

        @Config.Comment("This switch completely disables piston animation in Electric Implosion Compressor multiblock")
        @Config.DefaultBoolean(false)
        public boolean disablePistonInEIC;
    }

    @Config.Comment("Tooltip section.")
    public static class Tooltip {

        @Config.Comment("If true, add glass tier in tooltips.")
        @Config.DefaultBoolean(true)
        public boolean addGlassTierInTooltips;
    }

    @Config.Comment("Single blocks section.")
    public static class SingleBlocks {

        @Config.Comment("mL Water per Sec for the StirlingPump")
        @Config.DefaultInt(150)
        public int mbWaterperSec;
    }

    @Config.Comment("Ross' ruins machine metaIDs section.")
    public static class RossRuinMetas {

        @Config.Ignore()
        public static final byte maxTierRoss = 5;

        public HighPressureSteam highPressureSteam = new HighPressureSteam();
        public LV lv = new LV();
        public MV mv = new MV();
        public HV hv = new HV();
        public EV ev = new EV();

        @Config.Comment("Possible machines for high pressure steam ruins.")
        public static class HighPressureSteam {

            @Config.Comment("MetaIDs of the GT machines for the buffer slots")
            @Config.DefaultIntList({ 5133, 5123 })
            public int[] buffers;

            @Config.Comment("Pipe blocks for the cable slots, as <material>:<shape>")
            @Config.DefaultStringList({ "Steel:pipeLarge", "Bronze:pipeLarge" })
            public String[] cablePipes;

            @Config.Comment("MetaIDs of the GT machines for the generator slots")
            @Config.DefaultIntList({ 100, 101, 102, 105 })
            public int[] generators;

            @Config.Comment("MetaIDs of the GT machines for the machine slots")
            @Config.DefaultIntList({ 103, 104, 106, 107, 109, 110, 112, 113, 115, 116, 118, 119 })
            public int[] machines;
        }

        @Config.Comment("Possible machines for LV ruins.")
        public static class LV {

            @Config.Comment("MetaIDs of the GT machines for the buffer slots")
            @Config.DefaultIntList({ 161, 171, 181, 191 })
            public int[] buffers;

            @Config.Comment("Pipe blocks for the cable slots, as <material>:<shape>")
            @Config.DefaultStringList({ "Cobalt:cableGt12", "Lead:cableGt12", "Tin:cableGt12", "Zinc:cableGt12",
                "SolderingAlloy:cableGt12" })
            public String[] cablePipes;

            @Config.Comment("MetaIDs of the GT machines for the generator slots")
            @Config.DefaultIntList({ 1110, 1115, 1120, 1127 })
            public int[] generators;

            @Config.Comment("MetaIDs of the GT machines for the machine slots")
            @Config.DefaultIntList({ 201, 211, 221, 231, 241, 251, 261, 271, 281, 291, 301, 311, 321, 331, 341, 351,
                361, 371, 381, 391, 401, 411, 421, 441, 451, 461, 471, 481, 491, 501, 511, 521, 531, 541, 551, 561, 571,
                581, 591, 601, 611, 621, 641, 651, 671 })
            public int[] machines;
        }

        @Config.Comment("Possible machines for MV ruins.")
        public static class MV {

            @Config.Comment("MetaIDs of the GT machines for the buffer slots")
            @Config.DefaultIntList({ 162, 172, 182, 192 })
            public int[] buffers;

            @Config.Comment("Pipe blocks for the cable slots, as <material>:<shape>")
            @Config.DefaultStringList({ "Iron:cableGt12", "Nickel:cableGt12", "Cupronickel:cableGt12",
                "Copper:cableGt12", "AnnealedCopper:cableGt12" })
            public String[] cablePipes;

            @Config.Comment("MetaIDs of the GT machines for the generator slots")
            @Config.DefaultIntList({ 1111, 12726, 1116, 1121, 1128 })
            public int[] generators;

            @Config.Comment("MetaIDs of the GT machines for the machine slots")
            @Config.DefaultIntList({ 202, 212, 222, 232, 242, 252, 262, 272, 282, 292, 302, 312, 322, 332, 342, 352,
                362, 372, 382, 392, 402, 412, 422, 442, 452, 462, 472, 482, 492, 502, 512, 522, 532, 542, 552, 562, 572,
                582, 592, 602, 612, 622, 642, 652, 672 })
            public int[] machines;
        }

        @Config.Comment("Possible machines for HV ruins.")
        public static class HV {

            @Config.Comment("MetaIDs of the GT machines for the buffer slots")
            @Config.DefaultIntList({ 163, 173, 183, 193 })
            public int[] buffers;

            @Config.Comment("Pipe blocks for the cable slots, as <material>:<shape>")
            @Config.DefaultStringList({ "Kanthal:cableGt12", "Gold:cableGt12", "Electrum:cableGt12", "Silver:cableGt12",
                "BlueAlloy:cableGt12" })
            public String[] cablePipes;

            @Config.Comment("MetaIDs of the GT machines for the generator slots")
            @Config.DefaultIntList({ 1112, 12727, 1117, 1122, 1129 })
            public int[] generators;

            @Config.Comment("MetaIDs of the GT machines for the machine slots")
            @Config.DefaultIntList({ 203, 213, 223, 233, 243, 253, 263, 273, 283, 293, 303, 313, 323, 333, 343, 353,
                363, 373, 383, 393, 403, 413, 423, 443, 453, 463, 473, 483, 493, 503, 513, 523, 533, 543, 553, 563, 573,
                583, 593, 603, 613, 623, 643, 653, 673 })
            public int[] machines;
        }

        @Config.Comment("Possible machines for EV ruins.")
        public static class EV {

            @Config.Comment("MetaIDs of the GT machines for the buffer slots")
            @Config.DefaultIntList({ 164, 174, 184, 194 })
            public int[] buffers;

            @Config.Comment("Pipe blocks for the cable slots, as <material>:<shape>")
            @Config.DefaultStringList({ "Nichrome:cableGt12", "Steel:cableGt12", "BlackSteel:cableGt12",
                "Titanium:cableGt12", "Aluminium:cableGt12" })
            public String[] cablePipes;

            @Config.Comment("MetaIDs of the GT machines for the generator slots")
            @Config.DefaultIntList({ 12728, 1190, 1130, 12685 })
            public int[] generators;

            @Config.Comment("MetaIDs of the GT machines for the machine slots")
            @Config.DefaultIntList({ 204, 214, 224, 234, 244, 254, 264, 274, 284, 294, 304, 314, 324, 334, 344, 354,
                364, 374, 384, 394, 404, 414, 424, 444, 454, 464, 474, 484, 494, 504, 514, 524, 534, 544, 554, 564, 574,
                584, 594, 604, 614, 624, 644, 654, 674 })
            public int[] machines;
        }
    }
}
