package gregtech.api.material;

/// Boolean material flags, declared through [GTMaterialProperties#FLAGS] and read with [MaterialUtils#hasFlag].
public enum GTMaterialFlag {
    /// Ores that get electric blast furnace recipes with calcite or quicklime, doubling the smelted output.
    BLASTFURNACE_CALCITE_DOUBLE,
    /// Ores that get electric blast furnace recipes with calcite or quicklime, tripling the smelted output.
    BLASTFURNACE_CALCITE_TRIPLE,
    /// Ores whose dust gets no default bricked blast furnace recipe.
    DONT_ADD_DEFAULT_BBF_RECIPE,
    /// Ore byproducts washed out in a sodium persulfate chemical bath, at a 70% chance.
    WASHING_SODIUMPERSULFATE,
    /// Ore byproducts washed out in a mercury chemical bath, at a 70% chance.
    WASHING_MERCURY,
    /// Ore byproducts washed out in a mercury chemical bath, at a 99% chance.
    WASHING_MERCURY_99_PERCENT,
    /// Materials which yield gold from purified dust electromagnetic separation.
    ELECTROMAGNETIC_SEPERATION_GOLD,
    /// Materials which yield iron from purified dust electromagnetic separation.
    ELECTROMAGNETIC_SEPERATION_IRON,
    /// Materials which yield neodymium from purified dust electromagnetic separation.
    ELECTROMAGNETIC_SEPERATION_NEODYMIUM,
    /// Materials whose parts are not shaped with hand tools or the lathe, such as bolts, screws, rods, and gears.
    NO_WORKING,
    /// Materials that get no hammer, forge hammer, bender, or wiremill recipes.
    NO_SMASHING,
    /// Materials that get no part recipes from [gregtech.loaders.oreprocessing.ShapeRecipeTable].
    NO_RECIPES,
    /// Materials that count for nothing in the IC2 recycler. Items with under one unit of recyclable material are
    /// blacklisted from it.
    NO_RECYCLING,
    /// Materials whose items get no arc furnace recycling recipes.
    NO_RECYCLING_RECIPES,
    /// Materials that get no furnace, alloy smelter, or ingot-shaping recipes, and arc furnace recycling
    /// discards them.
    NO_SMELTING,
    /// Materials whose ores and crushed, purified, and impure ore products get no processing recipes.
    NO_ORE_PROCESSING,
    /// Materials whose parts melt into the molten fluid of their smelt-into material in the fluid extractor.
    SMELTING_TO_FLUID,
    /// Materials that smelt into gems, not ingots. Nine nuggets also craft into a gem.
    SMELTING_TO_GEM,
    /// Wooden materials. Their pipes are crafted with a soft mallet and saw, and their tool heads make soft mallets.
    WOOD,
    /// Gem materials whose dusts crystallise into gems in the autoclave.
    CRYSTALLISABLE,
    /// Crystalline materials. Their rods are lathed from gems, and items made of a non-metal crystal forge hammer
    /// back into dust.
    CRYSTAL,
    /// Metals. Arc furnace recycling recovers them, and they make the microwave explode.
    METAL,
    /// Materials that burn to an eighth of their amount in ash in arc furnace recycling, and set the microwave on
    /// fire.
    FLAMMABLE,
    /// Materials that arc furnace recycling recovers as their arc-smelt-into material. Arc furnace recycling
    /// discards a material with none of [#UNBURNABLE], [#FLAMMABLE], [#EXPLOSIVE], or [#METAL].
    UNBURNABLE,
    /// Materials that burn to a sixteenth of their amount in ash in arc furnace recycling, and make the microwave
    /// explode.
    EXPLOSIVE,
    /// Rubbery materials. Their tool heads make soft mallets, and they get no file or other hammered tool recipes.
    BOUNCY,
    /// Materials whose lens registers in the oredict as `craftingLens<Color>`, after the material's dye.
    TRANSPARENT,
    /// Materials that bend and compress into plates despite [#NO_SMASHING].
    STRETCHY,
    /// Materials whose tool heads make soft mallets.
    SOFT,
    /// Materials whose ingots, gems, and plates grind into dust with a mortar.
    MORTAR_GRINDABLE,
    /// Solders used at twice the base amount of a soldering recipe.
    SOLDERING_MATERIAL,
    /// Solders used at four times the base amount of a soldering recipe.
    SOLDERING_MATERIAL_BAD,
    /// Solders used at the base amount of a soldering recipe.
    SOLDERING_MATERIAL_GOOD,
    /// Materials whose superdense plates need black hole compression, which otherwise starts at UEV.
    BLACK_HOLE,
    /// Ores that generate in ice stones and extract into the material's fluid.
    ICE_ORE,
    /// Metals whose nuggets Witching Gadgets transmutes in the crucible.
    TRANSMUTABLE_NUGGETS,
    /// Materials Tinkers' Gregworks offers as tool materials.
    TOOL_MATERIAL,
    /// Alloys whose processing keeps the platinum-group metals they contain; see [ProcessingSubstitute].
    KEEPS_PLATINUM_GROUP_OUTPUTS,
    /// Furnace-smeltable materials that also get blast furnace recipes.
    ALSO_BLAST_SMELTED,
    /// Gems that never get an implosion recipe.
    NO_IMPLODE,
    /// Metals whose blast furnace recipes take any [gregtech.api.util.BlastFurnaceGasStat] gas.
    NOBLE_GAS_SMELTING,
    /// Materials that smelt only in the blast furnace.
    BLAST_REQUIRED,
    /// Materials that get no generated blast furnace recipes.
    NO_AUTO_BLAST_FURNACE_RECIPES,
    /// Materials that get no generated recycling recipes.
    NO_AUTO_RECYCLE_RECIPES,
    /// Materials that get no generated vacuum freezer recipes.
    NO_AUTO_VACUUM_FREEZER_RECIPES,
    /// Materials whose dust and cells separate into their [GTMaterialProperties#COMPOSITION] in the centrifuge.
    HAS_CENTRIFUGE_RECIPE,
    /// Materials whose dust and cells separate into their [GTMaterialProperties#COMPOSITION] in the electrolyzer.
    HAS_ELECTROLYZER_RECIPE,
    /// Materials whose dust a chemical reactor assembles from their [GTMaterialProperties#COMPOSITION].
    HAS_CHEMICAL_RECIPE,
    /// Materials whose dust extracts into and solidifies from their
    /// [gregtech.api.enums.materials.FluidShapes#fluidGt] fluid, [GTMaterialProperties#DUST_FLUID_AMOUNT] litres per
    /// dust.
    HAS_CORRESPONDING_FLUID,
    /// Materials whose electrolysis applies every [ProcessingSubstitute] to its outputs, not only the platinum-group
    /// ones.
    LANTHANIDE_DECOMPOSITION,
    /// Materials that poison the carrier of an item or block made from them.
    TOXIC,
    /// Materials whose oredict items in a player's inventory are swapped for the material's own item (see
    /// `bartworks.server.EventHandler.ServerEventHandler`).
    ENFORCE_ORE_DICT_UNIFICATION
}
