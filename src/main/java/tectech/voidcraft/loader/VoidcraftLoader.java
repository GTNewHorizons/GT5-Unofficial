package tectech.voidcraft.loader;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.covers.CoverPlacer;
import gregtech.api.covers.CoverRegistry;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import tectech.Reference;
import tectech.TecTech;
import tectech.thing.CustomItemList;
import tectech.voidcraft.VoidcraftConfig;
import tectech.voidcraft.VoidcraftTextures;
import tectech.voidcraft.cover.CoverVoidcraftComponent;
import tectech.voidcraft.debug.VoidcraftDebugEffectRegistry;
import tectech.voidcraft.item.ItemUSSController;
import tectech.voidcraft.item.ItemVoidbaseBlueprint;
import tectech.voidcraft.item.ItemVoidcraft;
import tectech.voidcraft.item.ItemVoidcraftCovers;
import tectech.voidcraft.item.ItemVoidcraftDebugDysonSwarm;
import tectech.voidcraft.item.ItemVoidcraftDebugInfraShell;
import tectech.voidcraft.item.ItemVoidcraftDebugStarControl;
import tectech.voidcraft.item.ItemVoidcraftDebugStarDepletion;
import tectech.voidcraft.item.ItemVoidcraftInfraComponent;
import tectech.voidcraft.item.ItemVoidcraftSatellite;
import tectech.voidcraft.machine.MTEVoidbaseAssembler;
import tectech.voidcraft.machine.MTEVoidcraftAssembler;
import tectech.voidcraft.machine.MTEVoidcraftComponent;
import tectech.voidcraft.machine.MTEVoidcraftGateway;
import tectech.voidcraft.machine.MTEVoidcraftStorageBay;
import tectech.voidcraft.multiblock.MTEVoidcraftContinuumStabilizer;
import tectech.voidcraft.multiblock.MTEVoidcraftMiningArray;
import tectech.voidcraft.multiblock.MTEVoidcraftMultiblockCasing;
import tectech.voidcraft.multiblock.MTEVoidcraftSatelliteLauncher;
import tectech.voidcraft.multiblock.MTEVoidcraftStabilizationMatrix;
import tectech.voidcraft.multiblock.MTEVoidcraftStellarInjector;
import tectech.voidcraft.multiblock.MTEVoidcraftStellarLens;
import tectech.voidcraft.multiblock.VoidcraftMultiblockRegistry;
import tectech.voidcraft.render.BlockVoidcraftShipRender;
import tectech.voidcraft.render.TileEntityVoidcraftShip;
import tectech.voidcraft.ship.VoidcraftComponent;
import tectech.voidcraft.ship.VoidcraftCoverComponent;
import tectech.voidcraft.ship.VoidcraftCoverRegistry;
import tectech.voidcraft.ship.VoidcraftFuel;
import tectech.voidcraft.uss.MTEUnstableSolarSystem;
import tectech.voidcraft.uss.USSInfraBuild;
import tectech.voidcraft.uss.USSPlanetCatalog;
import tectech.voidcraft.uss.USSStarCatalog;

/**
 * The Voidcraft loader registers items, machines, covers, and fuel fluids.
 *
 * <p>
 * Wired into {@code MainLoader}:
 * <ul>
 * <li>preLoad — cover item registration + cover item→component registry</li>
 * <li>load — the two full-block MTEs (controller + frame), the 8 covers, the Voidcraft Assembler MTE, and the Unstable
 * Solar System MTE</li>
 * <li>postLoad — the fuel fluids (the engine tank fluids + the reactor launch fee fluids — the load phase runs before
 * BartWorks' Werkstoff fluid registration, which is declared after:tectech)</li>
 * </ul>
 *
 * <p>
 * Covers are the primary ship components. The controller and frame are placeable full blocks. Full blocks use the
 * standard GT machine block. The assembler scan reads blocks and covers.
 *
 * <p>
 * Recipes are absent for creative-mode testing.
 *
 * <p>
 * Module registration is disabled by {@code enabled=false}. See {@link VoidcraftConfig}.
 *
 * <p>
 * The legacy Eye of Harmony classes are unchanged.
 */
public final class VoidcraftLoader {

    /**
     * The invisible ship-hologram block (docked ship above the gateway / ship in flight above the USS anchor). Created
     * in the load phase. the block self-registers with Forge in its constructor.
     */
    public static BlockVoidcraftShipRender sBlockVoidcraftShipRender;

    /**
     * The placeable full blocks have creative-tab items (controller + the three frame tiers). every other classic
     * function ships as a cover (see {@link ItemVoidcraftCovers}). The multiblock component entries (mining array
     * controller + casings) register in {@link #registerMultiblockMTEs()}. The entry array is indexed by component
     * meta.
     */
    private static final CustomItemList[] COMPONENT_ENTRIES = { CustomItemList.VoidcraftComponent_Controller, null,
        CustomItemList.VoidcraftComponent_Frame, null, null, null, null, null, null, null, null,
        CustomItemList.VoidcraftMiningArray_Controller, CustomItemList.VoidcraftMiningArray_Casing,
        CustomItemList.VoidcraftMiningArray_Panel, null, CustomItemList.VoidcraftSatelliteLauncher_Controller,
        CustomItemList.VoidcraftSatelliteLauncher_Casing, CustomItemList.VoidcraftSatelliteLauncher_Panel,
        CustomItemList.VoidcraftComponent_Frame2, CustomItemList.VoidcraftComponent_Frame3, null, null, null, null,
        null, null, null, CustomItemList.VoidcraftStellarInjector_Controller,
        CustomItemList.VoidcraftStellarInjector_Casing, CustomItemList.VoidcraftContinuumStabilizer_Controller,
        CustomItemList.VoidcraftContinuumStabilizer_Casing, CustomItemList.VoidcraftStellarLens_Controller,
        CustomItemList.VoidcraftStellarLens_Casing, CustomItemList.VoidcraftStabilizationMatrix_Controller,
        CustomItemList.VoidcraftStabilizationMatrix_Casing };

    private VoidcraftLoader() {}

    /**
     * Returns the placed block item for a placeable component.
     *
     * @param component the catalog entry
     * @return the placed block item, or null for a cover-only entry
     */
    @Nullable
    public static ItemStack blockItem(VoidcraftComponent component) {
        if (component == null) {
            return null;
        }
        int meta = component.getMeta();
        CustomItemList entry = (meta >= 0 && meta < COMPONENT_ENTRIES.length) ? COMPONENT_ENTRIES[meta] : null;
        if (entry == null) {
            return null;
        }
        return entry.get(1);
    }

    // region things (preLoad)

    public static void preLoad() {
        // Master switch first: config/voidcraft.cfg → enabled=false unregisters the whole module.
        VoidcraftConfig.init();
        if (!VoidcraftConfig.enabled) {
            TecTech.LOGGER.info("Voidcraft rework disabled by config — skipping all voidcraft registrations");
            return;
        }

        ItemVoidcraft.run();
        CustomItemList.Voidcraft.set(ItemVoidcraft.INSTANCE);
        TecTech.LOGGER.info("Voidcraft item registered");

        ItemVoidbaseBlueprint.run();
        CustomItemList.VoidbaseBlueprint.set(ItemVoidbaseBlueprint.INSTANCE);
        TecTech.LOGGER.info("Voidbase blueprint item registered");

        // Cover parts (one subtype per cover) + item→component registry (covers are placed on hull blocks in the load
        // phase)
        ItemVoidcraftCovers.run();
        for (VoidcraftCoverComponent cover : VoidcraftCoverComponent.ALL) {
            VoidcraftCoverRegistry.register(ItemVoidcraftCovers.stack(cover), cover);
        }
        VoidcraftCoverRegistry.markReady();
        TecTech.LOGGER.info("Voidcraft covers registered");

        ItemVoidcraftSatellite.run();
        CustomItemList.PowerSatellite.set(ItemVoidcraftSatellite.INSTANCE);
        TecTech.LOGGER.info("Power Satellite item registered");

        ItemVoidcraftInfraComponent.run();
        TecTech.LOGGER.info("Infrastructure component items registered");

        ItemVoidcraftDebugDysonSwarm.run();
        VoidcraftDebugEffectRegistry.register(ItemVoidcraftDebugDysonSwarm.INSTANCE, (machine, player) -> {
            long capacity = machine.starSatelliteCapacity();
            long added = machine.debugAddDysonSatellites(ItemVoidcraftDebugDysonSwarm.injectAmountFor(capacity));
            if (added > 0L) {
                player.addChatMessage(
                    new ChatComponentText(
                        StatCollector.translateToLocalFormatted(
                            "tt.voidcraft_debug_dyson_swarm.feedback",
                            added,
                            machine.starSatelliteCount(),
                            capacity)));
            } else if (capacity <= 0L) {
                player.addChatMessage(
                    new ChatComponentText(StatCollector.translateToLocal("tt.voidcraft_debug_dyson_swarm.no_star")));
            } else {
                player.addChatMessage(
                    new ChatComponentText(StatCollector.translateToLocal("tt.voidcraft_debug_dyson_swarm.saturated")));
            }
        });
        TecTech.LOGGER.info("Dyson Swarm debug item registered");

        ItemVoidcraftDebugInfraShell.run();
        VoidcraftDebugEffectRegistry
            .register(ItemVoidcraftDebugInfraShell.INJECTOR, (machine, player) -> debugInjectorEffect(player, machine));
        VoidcraftDebugEffectRegistry.register(
            ItemVoidcraftDebugInfraShell.STABILIZER,
            (machine, player) -> debugInfraShellInject(player, machine, USSInfraBuild.STABILIZER, "stabilizer"));
        VoidcraftDebugEffectRegistry.register(
            ItemVoidcraftDebugInfraShell.LENS,
            (machine, player) -> debugInfraShellInject(player, machine, USSInfraBuild.LENS, "lens"));
        TecTech.LOGGER.info("Infrastructure shell debug items registered");

        ItemVoidcraftDebugStarDepletion.run();
        VoidcraftDebugEffectRegistry.register(ItemVoidcraftDebugStarDepletion.INSTANCE, (machine, player) -> {
            long depleted = machine.debugDepleteStarPrimary(ItemVoidcraftDebugStarDepletion.DEPLETE_FRACTION);
            if (depleted > 0L) {
                player.addChatMessage(
                    new ChatComponentText(
                        StatCollector.translateToLocalFormatted(
                            "tt.voidcraft_debug_star_depletion.feedback",
                            depleted,
                            String.format("%.0f%%", machine.starPrimaryFraction() * 100.0))));
            } else if (machine.starSize() <= 0.0) {
                player.addChatMessage(
                    new ChatComponentText(StatCollector.translateToLocal("tt.voidcraft_debug_star_depletion.no_star")));
            } else {
                player.addChatMessage(
                    new ChatComponentText(
                        StatCollector.translateToLocal("tt.voidcraft_debug_star_depletion.depleted")));
            }
        });
        TecTech.LOGGER.info("Star depletion debug item registered");

        ItemVoidcraftDebugStarControl.run();
        VoidcraftDebugEffectRegistry.register(
            ItemVoidcraftDebugStarControl.RIPPLE_SCAN,
            (machine, player) -> debugRippleScanEffect(player, machine));
        VoidcraftDebugEffectRegistry.register(
            ItemVoidcraftDebugStarControl.STAR_SIZE_MAX,
            (machine, player) -> debugStarSizeEffect(player, machine));
        VoidcraftDebugEffectRegistry.register(
            ItemVoidcraftDebugStarControl.LIFESPAN,
            (machine, player) -> debugLifespanEffect(player, machine));
        VoidcraftDebugEffectRegistry.register(
            ItemVoidcraftDebugStarControl.FORCE_EXPIRY,
            (machine, player) -> debugForceExpiryEffect(player, machine));
        TecTech.LOGGER.info("Star control debug items registered");

        // Star + planet DEFINITION catalogs (the registration-based passes): populate the bare-JVM registries that
        // USSPlanets.generate / USSPlanets.sampleStarSize / USSRipples.generate / USSShipCargo consult for planet
        // count, planet pools, star size ranges and ripple ranges. MUST run before any USS is ignited, scanned, or
        // rendered. an empty USSPlanetRegistry makes USSPlanets.generate throw (no planets) and an empty
        // USSStarRegistry degrades star size/ripple range to defensive defaults. (The unit tests register these in
        // setUp. production has to do it here.)
        USSStarCatalog.registerAll();
        USSPlanetCatalog.registerAll();
        TecTech.LOGGER.info("Voidcraft star + planet catalogs registered");
    }

    /**
     * The infrastructure shell debug effect updates shell capacity. The result is sent to the player.
     *
     * @param player  the player who right-clicked
     * @param machine the machine right-clicked
     * @param type    the infrastructure shell type
     * @param langKey the debug item language key prefix
     */
    private static void debugInfraShellInject(EntityPlayer player, MTEUnstableSolarSystem machine, int type,
        String langKey) {
        boolean starShell = type != USSInfraBuild.STABILIZER;
        int index = starShell ? -1 : machine.debugStabilizerTargetRipple();
        long capacity = starShell ? machine.infraShellCapacity(type, USSInfraBuild.TARGET_STAR, -1)
            : machine.infraShellCapacity(type, USSInfraBuild.TARGET_RIPPLE, index);
        if (capacity <= 0L) {
            // 0 capacity = no ignited star (infraShellCapacity is 0 unless the star is ignited).
            player.addChatMessage(
                new ChatComponentText(
                    StatCollector.translateToLocal("tt.voidcraft_debug_" + langKey + "_shell.no_star")));
            return;
        }
        if (!starShell && index < 0) {
            // all ripple shells are full at this point
            player.addChatMessage(
                new ChatComponentText(
                    StatCollector.translateToLocal("tt.voidcraft_debug_" + langKey + "_shell.saturated")));
            return;
        }
        long added = starShell
            ? machine.debugAddStarShellUnits(type, ItemVoidcraftDebugInfraShell.injectAmountFor(capacity))
            : machine.debugAddStabilizerToNextRipple(ItemVoidcraftDebugInfraShell.injectAmountFor(capacity));
        if (added > 0L) {
            long count = starShell ? machine.infraShellCount(type, USSInfraBuild.TARGET_STAR, -1)
                : machine.infraShellCount(type, USSInfraBuild.TARGET_RIPPLE, index);
            if (starShell) {
                player.addChatMessage(
                    new ChatComponentText(
                        StatCollector.translateToLocalFormatted(
                            "tt.voidcraft_debug_" + langKey + "_shell.feedback",
                            added,
                            count,
                            capacity)));
            } else {
                player.addChatMessage(
                    new ChatComponentText(
                        StatCollector.translateToLocalFormatted(
                            "tt.voidcraft_debug_" + langKey + "_shell.feedback",
                            index,
                            added,
                            count,
                            capacity)));
            }
        } else {
            player.addChatMessage(
                new ChatComponentText(
                    StatCollector.translateToLocal("tt.voidcraft_debug_" + langKey + "_shell.saturated")));
        }
    }

    /**
     * The Stellar Injector debug effect updates the star shell or star size. The result is sent to the player.
     *
     * @param player  the player who right-clicked
     * @param machine the machine right-clicked
     */
    private static void debugInjectorEffect(EntityPlayer player, MTEUnstableSolarSystem machine) {
        long capacity = machine.infraShellCapacity(USSInfraBuild.INJECTOR, USSInfraBuild.TARGET_STAR, -1);
        if (capacity <= 0L) {
            player.addChatMessage(
                new ChatComponentText(StatCollector.translateToLocal("tt.voidcraft_debug_injector_shell.no_star")));
            return;
        }
        if (machine.infraShellCount(USSInfraBuild.INJECTOR, USSInfraBuild.TARGET_STAR, -1) < capacity) {
            debugInfraShellInject(player, machine, USSInfraBuild.INJECTOR, "injector");
            return;
        }
        double newSize = machine.debugStepInjector();
        if (newSize > 0.0) {
            player.addChatMessage(
                new ChatComponentText(
                    StatCollector.translateToLocalFormatted(
                        "tt.voidcraft_debug_injector_shell.step",
                        String.format("%.2f", newSize),
                        String.format("%.2f", machine.starSizeCap()))));
        } else {
            player.addChatMessage(
                new ChatComponentText(StatCollector.translateToLocal("tt.voidcraft_debug_injector_shell.at_cap")));
        }
    }

    /**
     * The ripple scanner debug effect updates the revealed ripple points. The result is sent to the player.
     *
     * @param player  the player who right-clicked
     * @param machine the machine right-clicked
     */
    private static void debugRippleScanEffect(EntityPlayer player, MTEUnstableSolarSystem machine) {
        int revealed = machine.debugScanRandomRipples(ItemVoidcraftDebugStarControl.RIPPLES_PER_CLICK);
        if (revealed > 0) {
            player.addChatMessage(
                new ChatComponentText(
                    StatCollector.translateToLocalFormatted(
                        "tt.voidcraft_debug_ripple_scan.feedback",
                        revealed,
                        machine.rippleRevealedCount(),
                        machine.ripplePointCount())));
        } else if (machine.starSize() <= 0.0) {
            player.addChatMessage(
                new ChatComponentText(StatCollector.translateToLocal("tt.voidcraft_debug_ripple_scan.no_star")));
        } else {
            player.addChatMessage(
                new ChatComponentText(StatCollector.translateToLocal("tt.voidcraft_debug_ripple_scan.revealed")));
        }
    }

    /**
     * The star-size debug effect updates the star size. The result is sent to the player.
     *
     * @param player  the player who right-clicked
     * @param machine the machine right-clicked
     */
    private static void debugStarSizeEffect(EntityPlayer player, MTEUnstableSolarSystem machine) {
        double newSize = machine.debugSetStarSizeToCap();
        if (newSize > 0.0) {
            player.addChatMessage(
                new ChatComponentText(
                    StatCollector.translateToLocalFormatted(
                        "tt.voidcraft_debug_star_size.feedback",
                        String.format("%.2f", newSize))));
        } else if (machine.starSize() <= 0.0) {
            player.addChatMessage(
                new ChatComponentText(StatCollector.translateToLocal("tt.voidcraft_debug_star_size.no_star")));
        } else {
            player.addChatMessage(
                new ChatComponentText(StatCollector.translateToLocal("tt.voidcraft_debug_star_size.at_cap")));
        }
    }

    /**
     * The lifespan debug effect updates the remaining star lifespan. The result is sent to the player.
     *
     * @param player  the player who right-clicked
     * @param machine the machine right-clicked
     */
    private static void debugLifespanEffect(EntityPlayer player, MTEUnstableSolarSystem machine) {
        long ticks = machine.debugSetLifespanTicks(ItemVoidcraftDebugStarControl.LIFESPAN_SECONDS * 20L);
        if (ticks > 0L) {
            player.addChatMessage(
                new ChatComponentText(
                    StatCollector.translateToLocalFormatted("tt.voidcraft_debug_lifespan.feedback", ticks / 20L)));
        } else {
            player.addChatMessage(
                new ChatComponentText(StatCollector.translateToLocal("tt.voidcraft_debug_lifespan.no_star")));
        }
    }

    /**
     * The expiry debug effect updates the star state. The result is sent to the player.
     *
     * @param player  the player who right-clicked
     * @param machine the machine right-clicked
     */
    private static void debugForceExpiryEffect(EntityPlayer player, MTEUnstableSolarSystem machine) {
        if (machine.debugForceExpiry()) {
            player.addChatMessage(
                new ChatComponentText(StatCollector.translateToLocal("tt.voidcraft_debug_force_expiry.feedback")));
        } else {
            player.addChatMessage(
                new ChatComponentText(StatCollector.translateToLocal("tt.voidcraft_debug_force_expiry.no_star")));
        }
    }

    // endregion

    // region machines (load)

    public static void load() {
        if (!VoidcraftConfig.enabled) {
            return;
        }

        // Resolve every component/cover texture NOW (load phase, before the icon registration phase) so the icon
        // containers get registered. Any later lookup (placed blocks via newMetaEntity, mounted covers) must hit this
        // cache. re-resolving by name after GTClient.onLoadComplete's cleanup() would create unregistered containers
        // and NPE at render time.
        VoidcraftTextures.resolveAll();

        registerComponentMTEs();

        registerMultiblockMTEs();

        // The Assembly Bay Casing (the assemblers' bay + control room blocks). before the assemblers, whose structure
        // definitions reference it.
        tectech.voidcraft.block.BlockAssemblyBayCasing.run();
        TecTech.LOGGER.info("Assembly Bay Casing registered");

        CustomItemList.Machine_Multi_VoidcraftAssembler.set(
            new MTEVoidcraftAssembler(
                gregtech.api.enums.MetaTileEntityIDs.VoidcraftAssembler.ID,
                "multimachine.em.voidcraft_assembler",
                "Voidcraft Assembler").getStackForm(1L));
        TecTech.LOGGER.info("Voidcraft Assembler MTE registered");

        CustomItemList.Machine_Multi_VoidbaseAssembler.set(
            new MTEVoidbaseAssembler(
                gregtech.api.enums.MetaTileEntityIDs.VoidbaseAssembler.ID,
                "multimachine.em.voidbase_assembler",
                "Voidbase Assembler").getStackForm(1L));
        TecTech.LOGGER.info("Voidbase Assembler MTE registered");

        ItemUSSController.run();
        TecTech.LOGGER.info("USS controller item registered");

        CustomItemList.Machine_Multi_UnstableSolarSystem.set(
            new MTEUnstableSolarSystem(
                gregtech.api.enums.MetaTileEntityIDs.UnstableSolarSystem.ID,
                "multimachine.em.unstable_solar_system",
                "Unstable Solar System").getStackForm(1L));
        TecTech.LOGGER.info("Unstable Solar System MTE registered");

        CustomItemList.Machine_Multi_VoidcraftGateway.set(
            new MTEVoidcraftGateway(
                gregtech.api.enums.MetaTileEntityIDs.VoidcraftGateway.ID,
                "multimachine.em.voidcraft_gateway",
                "Voidcraft Gateway").getStackForm(1L));
        CustomItemList.Machine_Multi_VoidcraftStorageBay.set(
            new MTEVoidcraftStorageBay(
                gregtech.api.enums.MetaTileEntityIDs.VoidcraftStorageBay.ID,
                "multimachine.em.voidcraft_storage_bay",
                "Voidcraft Storage Bay").getStackForm(1L));
        TecTech.LOGGER.info("Voidcraft Gateway + Storage Bay MTEs registered");

        sBlockVoidcraftShipRender = new BlockVoidcraftShipRender();
        GameRegistry.registerTileEntity(TileEntityVoidcraftShip.class, Reference.MODID + ":VoidcraftShipRenderBlock");
        TecTech.LOGGER.info("Voidcraft ship render block + tile entity registered");

        // Voidcraft covers (placement restricted to component blocks)
        registerCovers();
    }

    private static void registerComponentMTEs() {
        // cover-only entries are rejected as full blocks and return null from blockItem
        MTEVoidcraftComponent controller = new MTEVoidcraftComponent(
            gregtech.api.enums.MetaTileEntityIDs.VoidcraftComponent_Controller.ID,
            "voidcraft_component_controller",
            VoidcraftComponent.CONTROLLER.getDisplayName(),
            VoidcraftComponent.CONTROLLER);
        COMPONENT_ENTRIES[VoidcraftComponent.CONTROLLER.getMeta()].set(controller.getStackForm(1L));
        MTEVoidcraftComponent frame = new MTEVoidcraftComponent(
            gregtech.api.enums.MetaTileEntityIDs.VoidcraftComponent_Frame.ID,
            "voidcraft_component_frame",
            VoidcraftComponent.FRAME.getDisplayName(),
            VoidcraftComponent.FRAME);
        COMPONENT_ENTRIES[VoidcraftComponent.FRAME.getMeta()].set(frame.getStackForm(1L));
        MTEVoidcraftComponent frame2 = new MTEVoidcraftComponent(
            gregtech.api.enums.MetaTileEntityIDs.VoidcraftComponent_Frame2.ID,
            "voidcraft_component_frame_2",
            VoidcraftComponent.FRAME_2.getDisplayName(),
            VoidcraftComponent.FRAME_2);
        COMPONENT_ENTRIES[VoidcraftComponent.FRAME_2.getMeta()].set(frame2.getStackForm(1L));
        MTEVoidcraftComponent frame3 = new MTEVoidcraftComponent(
            gregtech.api.enums.MetaTileEntityIDs.VoidcraftComponent_Frame3.ID,
            "voidcraft_component_frame_3",
            VoidcraftComponent.FRAME_3.getDisplayName(),
            VoidcraftComponent.FRAME_3);
        COMPONENT_ENTRIES[VoidcraftComponent.FRAME_3.getMeta()].set(frame3.getStackForm(1L));
        TecTech.LOGGER.info(
            "Voidcraft full-block MTEs registered (controller + the three frame tiers — all other functions are covers)");
    }

    private static void registerMultiblockMTEs() {
        MTEVoidcraftMiningArray miningArray = new MTEVoidcraftMiningArray(
            gregtech.api.enums.MetaTileEntityIDs.VoidcraftMiningArrayController.ID,
            "multimachine.em.voidcraft_mining_array",
            VoidcraftComponent.MINING_ARRAY.getDisplayName());
        COMPONENT_ENTRIES[VoidcraftComponent.MINING_ARRAY.getMeta()].set(miningArray.getStackForm(1L));
        MTEVoidcraftMultiblockCasing casing = new MTEVoidcraftMultiblockCasing(
            gregtech.api.enums.MetaTileEntityIDs.VoidcraftMiningArrayCasing.ID,
            "voidcraft_mining_array_casing",
            VoidcraftComponent.MINING_ARRAY_CASING.getDisplayName(),
            VoidcraftComponent.MINING_ARRAY_CASING);
        COMPONENT_ENTRIES[VoidcraftComponent.MINING_ARRAY_CASING.getMeta()].set(casing.getStackForm(1L));
        MTEVoidcraftMultiblockCasing panel = new MTEVoidcraftMultiblockCasing(
            gregtech.api.enums.MetaTileEntityIDs.VoidcraftMiningArrayPanel.ID,
            "voidcraft_mining_array_panel",
            VoidcraftComponent.MINING_ARRAY_PANEL.getDisplayName(),
            VoidcraftComponent.MINING_ARRAY_PANEL);
        COMPONENT_ENTRIES[VoidcraftComponent.MINING_ARRAY_PANEL.getMeta()].set(panel.getStackForm(1L));
        VoidcraftMultiblockRegistry.register(miningArray);

        MTEVoidcraftSatelliteLauncher launcher = new MTEVoidcraftSatelliteLauncher(
            gregtech.api.enums.MetaTileEntityIDs.VoidcraftSatelliteLauncherController.ID,
            "multimachine.em.voidcraft_satellite_launcher",
            VoidcraftComponent.SATELLITE_LAUNCHER.getDisplayName());
        COMPONENT_ENTRIES[VoidcraftComponent.SATELLITE_LAUNCHER.getMeta()].set(launcher.getStackForm(1L));
        MTEVoidcraftMultiblockCasing launcherCasing = new MTEVoidcraftMultiblockCasing(
            gregtech.api.enums.MetaTileEntityIDs.VoidcraftSatelliteLauncherCasing.ID,
            "voidcraft_satellite_launcher_casing",
            VoidcraftComponent.SATELLITE_LAUNCHER_CASING.getDisplayName(),
            VoidcraftComponent.SATELLITE_LAUNCHER_CASING);
        COMPONENT_ENTRIES[VoidcraftComponent.SATELLITE_LAUNCHER_CASING.getMeta()].set(launcherCasing.getStackForm(1L));
        MTEVoidcraftMultiblockCasing launcherPanel = new MTEVoidcraftMultiblockCasing(
            gregtech.api.enums.MetaTileEntityIDs.VoidcraftSatelliteLauncherPanel.ID,
            "voidcraft_satellite_launcher_panel",
            VoidcraftComponent.SATELLITE_LAUNCHER_PANEL.getDisplayName(),
            VoidcraftComponent.SATELLITE_LAUNCHER_PANEL);
        COMPONENT_ENTRIES[VoidcraftComponent.SATELLITE_LAUNCHER_PANEL.getMeta()].set(launcherPanel.getStackForm(1L));
        VoidcraftMultiblockRegistry.register(launcher);

        MTEVoidcraftStellarInjector injector = new MTEVoidcraftStellarInjector(
            gregtech.api.enums.MetaTileEntityIDs.VoidcraftStellarInjector.ID,
            "multimachine.em.voidcraft_stellar_injector",
            VoidcraftComponent.STELLAR_INJECTOR.getDisplayName());
        COMPONENT_ENTRIES[VoidcraftComponent.STELLAR_INJECTOR.getMeta()].set(injector.getStackForm(1L));
        MTEVoidcraftMultiblockCasing injectorCasing = new MTEVoidcraftMultiblockCasing(
            gregtech.api.enums.MetaTileEntityIDs.VoidcraftStellarInjectorCasing.ID,
            "voidcraft_stellar_injector_casing",
            VoidcraftComponent.STELLAR_INJECTOR_CASING.getDisplayName(),
            VoidcraftComponent.STELLAR_INJECTOR_CASING);
        COMPONENT_ENTRIES[VoidcraftComponent.STELLAR_INJECTOR_CASING.getMeta()].set(injectorCasing.getStackForm(1L));
        VoidcraftMultiblockRegistry.register(injector);

        MTEVoidcraftContinuumStabilizer stabilizer = new MTEVoidcraftContinuumStabilizer(
            gregtech.api.enums.MetaTileEntityIDs.VoidcraftContinuumStabilizer.ID,
            "multimachine.em.voidcraft_continuum_stabilizer",
            VoidcraftComponent.CONTINUUM_STABILIZER.getDisplayName());
        COMPONENT_ENTRIES[VoidcraftComponent.CONTINUUM_STABILIZER.getMeta()].set(stabilizer.getStackForm(1L));
        MTEVoidcraftMultiblockCasing stabilizerCasing = new MTEVoidcraftMultiblockCasing(
            gregtech.api.enums.MetaTileEntityIDs.VoidcraftContinuumStabilizerCasing.ID,
            "voidcraft_continuum_stabilizer_casing",
            VoidcraftComponent.CONTINUUM_STABILIZER_CASING.getDisplayName(),
            VoidcraftComponent.CONTINUUM_STABILIZER_CASING);
        COMPONENT_ENTRIES[VoidcraftComponent.CONTINUUM_STABILIZER_CASING.getMeta()]
            .set(stabilizerCasing.getStackForm(1L));
        VoidcraftMultiblockRegistry.register(stabilizer);

        MTEVoidcraftStellarLens lens = new MTEVoidcraftStellarLens(
            gregtech.api.enums.MetaTileEntityIDs.VoidcraftStellarLens.ID,
            "multimachine.em.voidcraft_stellar_lens",
            VoidcraftComponent.STELLAR_LENS.getDisplayName());
        COMPONENT_ENTRIES[VoidcraftComponent.STELLAR_LENS.getMeta()].set(lens.getStackForm(1L));
        MTEVoidcraftMultiblockCasing lensCasing = new MTEVoidcraftMultiblockCasing(
            gregtech.api.enums.MetaTileEntityIDs.VoidcraftStellarLensCasing.ID,
            "voidcraft_stellar_lens_casing",
            VoidcraftComponent.STELLAR_LENS_CASING.getDisplayName(),
            VoidcraftComponent.STELLAR_LENS_CASING);
        COMPONENT_ENTRIES[VoidcraftComponent.STELLAR_LENS_CASING.getMeta()].set(lensCasing.getStackForm(1L));
        VoidcraftMultiblockRegistry.register(lens);

        MTEVoidcraftStabilizationMatrix matrix = new MTEVoidcraftStabilizationMatrix(
            gregtech.api.enums.MetaTileEntityIDs.VoidcraftStabilizationMatrix.ID,
            "multimachine.em.voidcraft_stabilization_matrix",
            VoidcraftComponent.STABILIZATION_MATRIX.getDisplayName());
        COMPONENT_ENTRIES[VoidcraftComponent.STABILIZATION_MATRIX.getMeta()].set(matrix.getStackForm(1L));
        MTEVoidcraftMultiblockCasing matrixCasing = new MTEVoidcraftMultiblockCasing(
            gregtech.api.enums.MetaTileEntityIDs.VoidcraftStabilizationMatrixCasing.ID,
            "voidcraft_stabilization_matrix_casing",
            VoidcraftComponent.STABILIZATION_MATRIX_CASING.getDisplayName(),
            VoidcraftComponent.STABILIZATION_MATRIX_CASING);
        COMPONENT_ENTRIES[VoidcraftComponent.STABILIZATION_MATRIX_CASING.getMeta()].set(matrixCasing.getStackForm(1L));
        VoidcraftMultiblockRegistry.register(matrix);

        TecTech.LOGGER.info(
            "Voidcraft multiblock components registered (Mining Array 3x3x2, Satellite Launcher 7x7x12, Stellar Injector 7x7x12, Continuum Stabilizer 5x5x7, Stellar Lens 7x7x12, Stabilization Matrix 7x7x10)");
    }

    private static void registerCovers() {
        for (VoidcraftCoverComponent cover : VoidcraftCoverComponent.ALL) {
            ITexture texture = VoidcraftTextures.coverTexture(cover);
            CoverRegistry.registerCover(
                ItemVoidcraftCovers.stack(cover),
                texture,
                CoverVoidcraftComponent::new,
                CoverPlacer.builder()
                    .onlyPlaceIf(
                        (side, item, coverable) -> coverable instanceof IGregTechTileEntity igte
                            && igte.getMetaTileEntity() instanceof MTEVoidcraftComponent)
                    .build());
        }
        TecTech.LOGGER.info("Voidcraft cover placements registered");
    }

    // endregion

    // region fuel fluids (postLoad)

    /**
     * The engine and reactor fuel fluids are resolved in the postLoad phase.
     *
     * <p>
     * The BartWorks Werkstoff fluids are registered during the BartWorks init phase, which runs after the load phase.
     * Fluid names are resolved on both sides for tooltips.
     */
    public static void postLoad() {
        if (!VoidcraftConfig.enabled) {
            return;
        }
        VoidcraftFuel.init();
        TecTech.LOGGER.info("Voidcraft fuel fluids resolved");
    }

    // endregion
}
