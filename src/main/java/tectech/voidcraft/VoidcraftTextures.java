package tectech.voidcraft;

import java.util.EnumMap;
import java.util.Map;

import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.render.TextureFactory;
import tectech.voidcraft.ship.VoidcraftComponent;
import tectech.voidcraft.ship.VoidcraftCoverComponent;

/**
 * Resolves and caches each Voidcraft component texture.
 *
 * <p>
 * {@code Textures.BlockIcons.custom(name)} deduplicates icons in a name-keyed map. {@code GTClient.onLoadComplete}
 * calls {@code Textures.BlockIcons.cleanup()} and clears that map.
 *
 * <p>
 * Placed blocks and mounted covers resolve textures after that cleanup. Their icons were not registered during the icon
 * load phase, so {@code getIcon()} returns null and rendering fails in {@code GTIconFlipped}.
 *
 * <p>
 * Resolve each {@link ITexture} during the load phase and reuse the cached instance. {@code cleanup()} does not clear
 * the static maps.
 */
public final class VoidcraftTextures {

    private static final Map<VoidcraftComponent, ITexture> COMPONENT_TEXTURES = new EnumMap<>(VoidcraftComponent.class);
    private static final Map<VoidcraftCoverComponent, ITexture> COVER_TEXTURES = new EnumMap<>(
        VoidcraftCoverComponent.class);

    private VoidcraftTextures() {}

    /**
     * The Voidcraft Frame texture.
     *
     * <p>
     * Each face is a square frame with a transparent interior. Six faces form a hollow wireframe box.
     */
    public static final String FRAME_ICON_NAME = "tectech:iconsets/VC_FRAME";

    /**
     * The frame-tier block icons use UMV for Mk II and UXV for Mk III.
     *
     * <p>
     * Mk I uses {@link #FRAME_ICON_NAME}.
     */
    public static final String FRAME_2_ICON_NAME = "tectech:iconsets/VC_FRAME_2";
    public static final String FRAME_3_ICON_NAME = "tectech:iconsets/VC_FRAME_3";

    /**
     * Mk I and single-family cover icon basenames in {@link VoidcraftCoverComponent#getId()} order.
     *
     * <p>
     * The ids run from 0 through 16. Each cover has a dedicated 16x16 icon. IORE planet sheets have 16x64 multi-tile
     * layouts.
     */
    private static String baseIcon(VoidcraftCoverComponent mk1) {
        switch (mk1) {
            case THRUSTER_NOZZLE:
                return "VC_COVER_NOZZLE";
            case ARMOR_PLATE:
                return "VC_COVER_ARMOR";
            case CARGO_POD:
                return "VC_COVER_POD";
            case MINING_ARRAY:
                return "VC_COVER_MINING";
            case STAR_SIPHON:
                return "VC_COVER_SIPHON";
            case SCANNER_DISH:
                return "VC_COVER_DISH";
            case FABRICATOR_UNIT:
                return "VC_COVER_FABRICATOR";
            case POWER_CELL:
                return "VC_COVER_CELL";
            case REPAIR_BAY:
                return "VC_COVER_REPAIR";
            case CARGO_DRONE_BAY:
                return "VC_COVER_DRONE_BAY";
            case ANTIMATTER_ENGINE:
                return "VC_COVER_ANTIMATTER_TORCH";
            case ION_THRUSTER:
                return "VC_COVER_ION_DRIVE";
            default:
                // the engine and power ladder: named after the cover (VC_COVER_FUSION_ROCKET, VC_COVER_SOLAR_PANEL,
                // ...)
                return "VC_COVER_" + mk1.name();
        }
    }

    /**
     * Cover icon basenames in {@link VoidcraftCoverComponent#getId()} order.
     *
     * <p>
     * Mk I and single-family covers use {@link #baseIcon}. Mk II and Mk III variants append {@code _MK2} or
     * {@code _MK3} to the Mk I basename. The {@code VC_COVER_POD_MK3} basename names a Mk III cargo pod icon.
     */
    public static final String[] COVER_ICON_BASE = coverIconBases();

    private static String[] coverIconBases() {
        String[] names = new String[VoidcraftCoverComponent.ALL.length];
        for (VoidcraftCoverComponent cover : VoidcraftCoverComponent.ALL) {
            VoidcraftCoverComponent mk1 = cover.variants()
                .get(0);
            String base = baseIcon(mk1);
            names[cover.getId()] = cover == mk1 ? base : base + "_MK" + cover.getTier();
        }
        return names;
    }

    private static final String[] COVER_ICON_NAMES = coverIconNames();

    private static String[] coverIconNames() {
        String[] names = new String[COVER_ICON_BASE.length];
        for (int i = 0; i < COVER_ICON_BASE.length; i++) {
            names[i] = "tectech:iconsets/" + COVER_ICON_BASE[i];
        }
        return names;
    }

    /** The controller's dedicated block icon. */
    public static final String CONTROLLER_ICON_NAME = "tectech:iconsets/VC_CONTROLLER";

    /** Dedicated 16x16 multiblock component icons use this prefix. */
    public static final String MULTIBLOCK_ICON_PREFIX = "tectech:iconsets/VC_MBLK_";

    /**
     * The cover part has a face texture and an item icon.
     *
     * <p>
     * Each cover has a dedicated 16x16 icon shared by inventory, mounted faces, and in-flight models.
     *
     * <p>
     * The first call must happen during the load phase (see {@link #resolveAll()}). Later calls return the cached
     * instance.
     */
    public static ITexture coverTexture(VoidcraftCoverComponent cover) {
        return COVER_TEXTURES
            .computeIfAbsent(cover, c -> TextureFactory.of(Textures.BlockIcons.custom(COVER_ICON_NAMES[c.getId()])));
    }

    /**
     * The cover icon has a registered block-atlas name.
     *
     * <p>
     * Client code uses this name for an {@code IIcon} and UVs.
     */
    public static String coverIconName(VoidcraftCoverComponent cover) {
        return COVER_ICON_NAMES[cover.getId()];
    }

    /**
     * The component has a shared block texture on all faces.
     *
     * <p>
     * The controller and frame have dedicated icons. Cover-only entries use the icon of the cover part that provides
     * the entry.
     *
     * <p>
     * The first call must happen during the load phase. Component MTE registration is one such call. Later calls return
     * the cached instance.
     */
    public static ITexture componentTexture(VoidcraftComponent component) {
        return COMPONENT_TEXTURES.computeIfAbsent(
            component,
            c -> TextureFactory.of(Textures.BlockIcons.custom(resolveComponentIconName(c))));
    }

    /**
     * The component icon has a registered block-atlas name.
     *
     * <p>
     * Client code uses this name for an {@code IIcon} and UVs.
     */
    public static String componentIconName(VoidcraftComponent component) {
        return resolveComponentIconName(component);
    }

    private static String resolveComponentIconName(VoidcraftComponent c) {
        if (c == VoidcraftComponent.CONTROLLER) {
            return CONTROLLER_ICON_NAME;
        }
        if (c == VoidcraftComponent.FRAME) {
            return FRAME_ICON_NAME;
        }
        if (c == VoidcraftComponent.FRAME_2) {
            return FRAME_2_ICON_NAME;
        }
        if (c == VoidcraftComponent.FRAME_3) {
            return FRAME_3_ICON_NAME;
        }
        if (c == VoidcraftComponent.RESERVED_20) {
            return FRAME_ICON_NAME; // retired frame slot is inert and is never placed
        }
        if (c.isMultiblock()) {
            // Multiblock components use dedicated 16x16 icons named VC_MBLK_ plus the entry name.
            return MULTIBLOCK_ICON_PREFIX + c.name();
        }
        // Cover-only entries use the icon of the cover part that provides the function.
        for (VoidcraftCoverComponent cover : VoidcraftCoverComponent.ALL) {
            if (cover.getMirroredComponent() == c) {
                return COVER_ICON_NAMES[cover.getId()];
            }
        }
        throw new IllegalStateException("No texture for component " + c);
    }

    /**
     * Resolves every component and cover texture during the load phase.
     *
     * <p>
     * Call this method before the icon registration phase so the icon containers are registered. Later calls reuse
     * cached textures.
     */
    public static void resolveAll() {
        for (VoidcraftComponent component : VoidcraftComponent.ALL) {
            componentTexture(component);
        }
        for (VoidcraftCoverComponent cover : VoidcraftCoverComponent.ALL) {
            coverTexture(cover);
        }
    }
}
