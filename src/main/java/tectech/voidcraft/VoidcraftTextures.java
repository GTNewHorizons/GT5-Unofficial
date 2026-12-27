package tectech.voidcraft;

import java.util.EnumMap;
import java.util.Map;

import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.render.TextureFactory;
import tectech.voidcraft.ship.VoidcraftComponent;
import tectech.voidcraft.ship.VoidcraftCoverComponent;

/**
 * Resolves each Voidcraft component's block texture exactly once and caches the result forever.
 *
 * <p>
 * <b>Why this class exists:</b> {@code Textures.BlockIcons.custom(name)} deduplicates its
 * {@code GTCustomBlockIconContainer}s in a name-keyed map — but {@code GTClient.onLoadComplete} calls
 * {@code Textures.BlockIcons.cleanup()}, which clears that map. Any lookup performed <em>after</em> that
 * (which is exactly when placed blocks are created, via {@code newMetaEntity}, or when a cover is mounted)
 * hands back a <em>fresh</em> container whose icon was never registered — the icon load phase has already
 * run — so {@code getIcon()} returns null and rendering NPEs in {@code GTIconFlipped}.
 *
 * <p>
 * Therefore: the texture must be resolved once, during the load phase (before the icon registration phase),
 * and that one {@link ITexture} must be reused everywhere forever. This cache is a plain static map that
 * {@code cleanup()} never touches, so it survives.
 */
public final class VoidcraftTextures {

    private static final Map<VoidcraftComponent, ITexture> COMPONENT_TEXTURES = new EnumMap<>(VoidcraftComponent.class);
    private static final Map<VoidcraftCoverComponent, ITexture> COVER_TEXTURES = new EnumMap<>(
        VoidcraftCoverComponent.class);

    private VoidcraftTextures() {}

    /**
     * PASS 23: the Voidcraft Frame's mostly-transparent framebox texture (a per-face square frame with a
     * fully-transparent interior — assembled from six faces it reads as a hollow wireframe box).
     */
    public static final String FRAME_ICON_NAME = "tectech:iconsets/VC_FRAME";

    /** The frame-tier block icons (Mk II = UMV, Mk III = UXV); Mk I (UIV) is {@link #FRAME_ICON_NAME}. */
    public static final String FRAME_2_ICON_NAME = "tectech:iconsets/VC_FRAME_2";
    public static final String FRAME_3_ICON_NAME = "tectech:iconsets/VC_FRAME_3";

    /**
     * The Mk I / single-family cover icon basenames, in {@link VoidcraftCoverComponent#getId()} order (ids 0..16) —
     * each cover has its OWN 16×16 icon (pass 24: the old {@code iconsets/EM_DIM_*} names pointed at the IORE
     * dimension-block planet sheets — 16×64 multi-tile textures, which rendered squashed in-world and made covers
     * like the armor plate look unrendered).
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
     * Cover icon basenames in {@link VoidcraftCoverComponent#getId()} order (also exposed for the item icons): the Mk
     * I and single-family covers use {@link #baseIcon}; a Mk II / Mk III variant has its own art, named after its Mk I
     * icon plus {@code _MK2} / {@code _MK3} (e.g. {@code VC_COVER_POD_MK3}).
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

    /** The controller's dedicated block icon (pass 24; was a planet-sheet squashed onto its faces). */
    public static final String CONTROLLER_ICON_NAME = "tectech:iconsets/VC_CONTROLLER";

    /** Multiblock component block icons — one dedicated 16×16 icon per entry: {@code VC_MBLK_<entry name>}. */
    public static final String MULTIBLOCK_ICON_PREFIX = "tectech:iconsets/VC_MBLK_";

    /**
     * The face texture of a cover part — its own dedicated 16×16 icon (also used as the cover ITEM icon, so the
     * inventory, the mounted face, and the in-flight model all show the same art).
     *
     * <p>
     * The first call must happen during the load phase (see {@link #resolveAll()}); later calls return the cached
     * instance and must not re-resolve the name.
     */
    public static ITexture coverTexture(VoidcraftCoverComponent cover) {
        return COVER_TEXTURES
            .computeIfAbsent(cover, c -> TextureFactory.of(Textures.BlockIcons.custom(COVER_ICON_NAMES[c.getId()])));
    }

    /**
     * The registered block-atlas name of a cover's icon — for client code that needs the {@code IIcon} itself
     * (UVs) rather than the {@link ITexture} (e.g. the in-flight ship model).
     */
    public static String coverIconName(VoidcraftCoverComponent cover) {
        return COVER_ICON_NAMES[cover.getId()];
    }

    /**
     * The shared block texture of a component, on all faces.
     *
     * <p>
     * Pass 23/24: the two placeable blocks have their own icons (controller panel, framebox), and the seven
     * cover-only catalog entries map to their cover part's icon (their face is what a mounted cover shows).
     *
     * <p>
     * The first call must happen during the load phase (e.g. when registering the component MTEs); that is when
     * the icon container gets registered. Later calls simply return the cached instance — they must not
     * re-resolve the name.
     */
    public static ITexture componentTexture(VoidcraftComponent component) {
        return COMPONENT_TEXTURES.computeIfAbsent(
            component,
            c -> TextureFactory.of(Textures.BlockIcons.custom(resolveComponentIconName(c))));
    }

    /**
     * The registered block-atlas name of a component's icon — for client code that needs the {@code IIcon} itself
     * (UVs) rather than the {@link ITexture} (e.g. the in-flight ship model).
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
            return FRAME_ICON_NAME; // the retired frame slot: inert, never placed
        }
        if (c.isMultiblock()) {
            // Multiblock component block — its own dedicated 16×16 icon (VC_MBLK_<entry name>)
            return MULTIBLOCK_ICON_PREFIX + c.name();
        }
        // cover-only catalog entry — the icon of the cover part that provides this function
        for (VoidcraftCoverComponent cover : VoidcraftCoverComponent.ALL) {
            if (cover.getMirroredComponent() == c) {
                return COVER_ICON_NAMES[cover.getId()];
            }
        }
        throw new IllegalStateException("No texture for component " + c);
    }

    /**
     * Resolves every component and cover texture up front.
     *
     * <p>
     * Must be called during the load phase — before the icon registration phase — so the icon containers are
     * actually registered. Idempotent; later calls only return cached textures.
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
