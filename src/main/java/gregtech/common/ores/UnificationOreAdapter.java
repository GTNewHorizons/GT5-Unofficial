package gregtech.common.ores;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.OreDictionary.OreRegisterEvent;

import org.jetbrains.annotations.NotNull;
import org.spongepowered.libraries.com.google.common.collect.ImmutableList;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import com.gtnewhorizon.gtnhlib.util.data.BlockMeta;
import com.gtnewhorizon.gtnhlib.util.data.ImmutableBlockMeta;
import com.ruling_0.materiallib.api.Material;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import gregtech.GTLoggers;
import gregtech.GTMod;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.StoneType;
import gregtech.api.interfaces.IStoneType;
import gregtech.api.material.MaterialUtils;
import gregtech.common.GTMockWorld;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;

public class UnificationOreAdapter implements IOreAdapter {

    private static final ImmutableList<OrePrefixes> ORE_ORE_PREFIXES = Arrays.stream(OrePrefixes.VALUES)
        .filter(
            p -> p.getName()
                .startsWith("ore"))
        .filter(p -> p != OrePrefixes.oreNether && p != OrePrefixes.oreEnd)
        .collect(ImmutableList.toImmutableList());

    public static final UnificationOreAdapter INSTANCE = new UnificationOreAdapter();

    private static final Table<OrePrefixes, Material, ImmutableBlockMeta> BLOCK_TABLE = HashBasedTable.create();

    private record OreEntry(OrePrefixes prefix, Material material, ImmutableBlockMeta block) {}

    /// Read from several threads at once, so lookups must not mutate shared state.
    private static final Reference2ObjectOpenHashMap<Block, Int2ObjectOpenHashMap<OreEntry>> ENTRIES_BY_BLOCK = new Reference2ObjectOpenHashMap<>();

    private static boolean initialized = false;

    public static void load() {
        MinecraftForge.EVENT_BUS.register(new EventHandler());
    }

    /// Runs the [#init] full-oredict scan, covering the ores [#onOreRegistered] ignored while
    /// [GTMod#sMaterialsReady] was unset. A no-op once that scan has run.
    public static void catchUp() {
        if (!initialized) {
            initialized = true;
            init();
        }
    }

    private UnificationOreAdapter() {

    }

    public static class EventHandler {

        @SubscribeEvent
        public void onOreRegistered(OreRegisterEvent event) {
            UnificationOreAdapter.onOreRegistered(event);
        }
    }

    public static void onOreRegistered(OreRegisterEvent event) {
        if (!GTMod.sMaterialsReady) return;
        if (!initialized) {
            initialized = true;
            init();
        }

        if (!(event.Ore.getItem() instanceof ItemBlock itemBlock)) return;

        Block block = itemBlock.field_150939_a;

        if (isGTOre(block)) return;

        ImmutableBlockMeta bm = new BlockMeta(block, itemBlock.getMetadata(event.Ore.getItemDamage()));

        for (OrePrefixes ore : ORE_ORE_PREFIXES) {
            if (!event.Name.startsWith(ore.getName())) continue;

            String matName = event.Name.substring(
                ore.getName()
                    .length());

            Material ml = MaterialUtils.byLegacyName(matName);

            if (ml == null) continue;

            BLOCK_TABLE.put(ore, ml, bm);
            putEntry(bm, new OreEntry(ore, ml, bm));
        }
    }

    /// Checks if the ore block is a GT block, which means that it should be supported by another adapter. These blocks
    /// will not be indexed when their ore dictionary names are added.
    private static boolean isGTOre(Block block) {
        return GTOreAdapter.INSTANCE.supports(block, 0);
    }

    private static void init() {
        for (String name : OreDictionary.getOreNames()) {
            for (OrePrefixes prefix : ORE_ORE_PREFIXES) {
                if (!name.startsWith(prefix.getName())) continue;

                String matName = name.substring(
                    prefix.getName()
                        .length());

                Material ml = MaterialUtils.byLegacyName(matName);

                if (ml == null) continue;

                for (ItemStack ore : OreDictionary.getOres(name)) {
                    if (!(ore.getItem() instanceof ItemBlock itemBlock)) continue;

                    Block block = itemBlock.field_150939_a;

                    if (isGTOre(block)) continue;

                    ImmutableBlockMeta bm = new BlockMeta(block, itemBlock.getMetadata(ore.getItemDamage()));

                    BLOCK_TABLE.put(prefix, ml, bm);
                    putEntry(bm, new OreEntry(prefix, ml, bm));
                }
            }
        }
    }

    private static void putEntry(ImmutableBlockMeta bm, OreEntry entry) {
        ENTRIES_BY_BLOCK.computeIfAbsent(bm.getBlock(), block -> new Int2ObjectOpenHashMap<>())
            .put(bm.getBlockMeta(), entry);
    }

    private static OreEntry entryFor(Block block, int meta) {
        Int2ObjectOpenHashMap<OreEntry> byMeta = ENTRIES_BY_BLOCK.get(block);
        return byMeta == null ? null : byMeta.get(meta);
    }

    @Override
    public boolean supports(Block block, int meta) {
        return entryFor(block, meta) != null;
    }

    @Override
    public boolean supports(OreInfo info) {
        IStoneType stoneType = info.stoneType == null ? StoneType.Stone : info.stoneType;

        // noinspection SuspiciousMethodCalls
        return BLOCK_TABLE.contains(stoneType.getPrefix(), info.material);
    }

    @Override
    public OreInfo getOreInfo(Block block, int meta) {
        OreEntry entry = entryFor(block, meta);

        if (entry == null) return null;

        OreInfo info = OreInfo.getNewInfo();

        info.stoneType = StoneType.findStoneTypeByPrefix(entry.prefix());
        if (info.stoneType == null) info.stoneType = StoneType.Stone;

        info.material = entry.material();
        info.isNatural = true;

        info.isSmall = entry.prefix() == OrePrefixes.oreSmall || entry.prefix() == OrePrefixes.orePoor;

        info.sourceBlock = entry.block();

        return info;
    }

    @Override
    public ImmutableBlockMeta getBlock(OreInfo info) {
        if (info.sourceBlock != null) {
            return info.sourceBlock;
        }
        IStoneType stoneType = info.stoneType == null ? StoneType.Stone : info.stoneType;

        // noinspection SuspiciousMethodCalls
        return BLOCK_TABLE.get(stoneType.getPrefix(), info.material);
    }

    private final GTMockWorld mockWorld = new GTMockWorld();

    @Override
    public @NotNull ArrayList<ItemStack> getOreDrops(Random rng, OreInfo info, boolean silktouch, int fortune) {
        ImmutableBlockMeta bm = getBlock(info);

        if (bm == null) return new ArrayList<>();

        try {
            mockWorld.clear();
            mockWorld.setBlock(0, 0, 0, bm.getBlock(), bm.getBlockMeta(), 0);

            return bm.getBlock()
                .getDrops(mockWorld, 0, 0, 0, bm.getBlockMeta(), fortune);
        } catch (Throwable t) {
            GTLoggers.GT_FML_LOGGER.error("Could not get drops for ore block: {}", bm, t);

            return new ArrayList<>();
        }
    }

    @Override
    public List<ItemStack> getPotentialDrops(OreInfo info) {
        return Collections.emptyList();
    }
}
